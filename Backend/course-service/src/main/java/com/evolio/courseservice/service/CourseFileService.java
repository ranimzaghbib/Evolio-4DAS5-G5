package com.evolio.courseservice.service;

import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.Resource;
import com.evolio.courseservice.exception.InvalidFieldException;
import com.evolio.courseservice.repository.CourseRepository;
import com.evolio.courseservice.security.CourseAccess;
import com.mongodb.client.gridfs.model.GridFSFile;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

// PDF et vidéos envoyés depuis le PC du formateur.
// Ils sont gardés dans MongoDB avec GridFS, qui découpe les gros fichiers en petits morceaux.
@Service
@RequiredArgsConstructor
public class CourseFileService {

    // Début de l'adresse enregistrée dans la ressource (champ url)
    private static final String PATH = "/api/courses/files/";
    private static final List<String> TYPES = List.of("application/pdf", "video/mp4", "video/webm");

    private final GridFsTemplate gridFs;
    private final CourseRepository courseRepository;
    private final CourseAccess courseAccess;

    // Enregistre le fichier et renvoie son adresse
    public String save(MultipartFile file) throws IOException {
        String type = String.valueOf(file.getContentType());
        if (file.isEmpty() || !TYPES.contains(type)) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "file", "Choisissez un PDF ou une vidéo MP4 ou WebM");
        }
        try (InputStream content = file.getInputStream()) {
            return PATH + gridFs.store(content, file.getOriginalFilename(), type).toHexString();
        }
    }

    // Même règle que le cours : le fichier d'un brouillon est introuvable pour les autres
    public GridFsResource read(String id) {
        List<Course> courses = courseRepository.findByModulesResourcesUrl(PATH + id);
        GridFSFile file = courseAccess.visible(courses).isEmpty() ? null : gridFs.findOne(byId(id));
        if (file == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable : " + id);
        }
        return gridFs.getResource(file);
    }

    // Adresses des fichiers d'un cours (les liens http ne sont pas concernés)
    public List<String> filesOf(Course course) {
        return course.getModules().stream()
                .flatMap(module -> module.getResources().stream())
                .map(Resource::getUrl)
                .filter(url -> url != null && url.startsWith(PATH))
                .toList();
    }

    // Supprime les fichiers qui ne sont plus dans aucun cours
    public void deleteUnused(List<String> urls) {
        for (String url : urls) {
            if (courseRepository.findByModulesResourcesUrl(url).isEmpty()) {
                gridFs.delete(byId(url.substring(PATH.length())));
            }
        }
    }

    private Query byId(String id) {
        return Query.query(Criteria.where("_id").is(ObjectId.isValid(id) ? new ObjectId(id) : id));
    }
}
