package com.evolio.courseservice.service;

import com.evolio.courseservice.client.InstructorVerifier;
import com.evolio.courseservice.dto.CourseRequest;
import com.evolio.courseservice.dto.ModuleRequest;
import com.evolio.courseservice.dto.ResourceRequest;
import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.CourseStatus;
import com.evolio.courseservice.entity.Module;
import com.evolio.courseservice.entity.Resource;
import com.evolio.courseservice.exception.InvalidFieldException;
import com.evolio.courseservice.messaging.CourseEvent;
import com.evolio.courseservice.messaging.CourseEventPublisher;
import com.evolio.courseservice.repository.CategoryRepository;
import com.evolio.courseservice.repository.CourseRepository;
import com.evolio.courseservice.security.CourseAccess;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;
    private final InstructorVerifier instructorVerifier;
    private final CourseEventPublisher eventPublisher;
    private final CourseAccess courseAccess;
    private final CourseFileService fileService;

    // Filtres optionnels : statut, catégorie ou formateur (un seul à la fois, par ordre de priorité)
    public List<Course> findAll(CourseStatus status, String categoryId, String instructorId) {
        if (status != null) {
            return courseAccess.visible(courseRepository.findByStatus(status));
        }
        if (categoryId != null) {
            return courseAccess.visible(courseRepository.findByCategoryId(categoryId));
        }
        if (instructorId != null) {
            return courseAccess.visible(courseRepository.findByInstructorId(instructorId));
        }
        return courseAccess.visible(courseRepository.findAll());
    }

    // Un brouillon ou un cours archivé est "introuvable" (404) pour ceux qui n'ont pas le droit de le voir
    public Course findById(String id) {
        return courseRepository.findById(id)
                .filter(course -> !courseAccess.visible(List.of(course)).isEmpty())
                .orElseThrow(() -> notFound(id));
    }

    // Pour modifier, supprimer, publier, archiver : il faut être le formateur du cours, ou ADMIN
    private Course findOwned(String id) {
        Course course = courseRepository.findById(id).orElseThrow(() -> notFound(id));
        courseAccess.checkOwner(course);
        return course;
    }

    private ResponseStatusException notFound(String id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Cours introuvable : " + id);
    }

    // Un nouveau cours est toujours créé en brouillon
    public Course create(CourseRequest request) {
        Course course = new Course();
        apply(course, request);
        course.setStatus(CourseStatus.DRAFT);
        return courseRepository.save(course);
    }

    public Course update(String id, CourseRequest request) {
        Course course = findOwned(id);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un cours archivé ne peut plus être modifié");
        }
        List<String> oldFiles = fileService.filesOf(course);
        apply(course, request);
        Course saved = courseRepository.save(course);
        fileService.deleteUnused(oldFiles);
        // Asynchrone : on prévient quiz-service que le cours a changé
        eventPublisher.publish(CourseEvent.updated(saved));
        return saved;
    }

    public void delete(String id) {
        Course course = findOwned(id);
        courseRepository.delete(course);
        fileService.deleteUnused(fileService.filesOf(course));
        // Asynchrone : on prévient quiz-service que le cours est supprimé
        eventPublisher.publish(CourseEvent.deleted(course));
    }

    public Course publish(String id) {
        Course course = findOwned(id);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un cours archivé ne peut pas être publié");
        }
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le cours est déjà publié");
        }
        if (course.getModules() == null || course.getModules().isEmpty()) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "modules", "Un cours doit contenir au moins un module pour être publié");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        Course saved = courseRepository.save(course);
        // Asynchrone : on annonce que le cours est disponible
        eventPublisher.publish(CourseEvent.published(saved));
        return saved;
    }

    public Course archive(String id) {
        Course course = findOwned(id);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le cours est déjà archivé");
        }
        boolean wasPublished = course.getStatus() == CourseStatus.PUBLISHED;
        course.setStatus(CourseStatus.ARCHIVED);
        Course saved = courseRepository.save(course);
        // Asynchrone : on annonce que le cours n'est plus disponible (un brouillon n'a jamais été annoncé)
        if (wasPublished) {
            eventPublisher.publish(CourseEvent.unpublished(saved));
        }
        return saved;
    }

    // Un cours désarchivé redevient un brouillon : le formateur le vérifie, puis le publie.
    // Aucun événement ici : CoursePublished part au moment de la publication.
    public Course unarchive(String id) {
        Course course = findOwned(id);
        if (course.getStatus() != CourseStatus.ARCHIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seul un cours archivé peut être désarchivé");
        }
        course.setStatus(CourseStatus.DRAFT);
        return courseRepository.save(course);
    }

    private void apply(Course course, CourseRequest request) {
        if (request.categoryId() != null && !categoryRepository.existsById(request.categoryId())) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "categoryId", "Catégorie inexistante : " + request.categoryId());
        }
        // Appel synchrone (OpenFeign) à UserService, seulement si le formateur est nouveau ou a changé
        if (!request.instructorId().equals(course.getInstructorId())) {
            instructorVerifier.verify(request.instructorId());
        }
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setPrice(request.price());
        course.setLevel(request.level());
        course.setLanguage(request.language());
        course.setInstructorId(request.instructorId());
        course.setCategoryId(request.categoryId());
        // Les modules envoyés remplacent les anciens ; sans "modules" dans le JSON, ils sont conservés
        if (request.modules() != null) {
            course.setModules(toModules(request.modules()));
        }
    }

    private List<Module> toModules(List<ModuleRequest> requests) {
        List<Module> modules = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            ModuleRequest m = requests.get(i);
            Module module = new Module();
            module.setId(new ObjectId().toHexString());
            module.setTitle(m.title());
            module.setDescription(m.description());
            module.setPosition(m.position() != null ? m.position() : i + 1);
            module.setResources(toResources(m.resources()));
            modules.add(module);
        }
        return modules;
    }

    private List<Resource> toResources(List<ResourceRequest> requests) {
        List<Resource> resources = new ArrayList<>();
        if (requests == null) {
            return resources;
        }
        for (int i = 0; i < requests.size(); i++) {
            ResourceRequest r = requests.get(i);
            resources.add(new Resource(
                    new ObjectId().toHexString(),
                    r.title(),
                    r.description(),
                    r.type(),
                    r.url(),
                    r.position() != null ? r.position() : i + 1,
                    LocalDateTime.now()));
        }
        return resources;
    }
}
