package com.evolio.courseservice.security;

import com.evolio.courseservice.client.UserClient;
import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.CourseStatus;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Qui peut voir et changer un cours : ADMIN tous les cours, TEACHER seulement les siens.
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseAccess {

    private final UserClient userClient;

    // Garde les cours publiés, plus les brouillons et archivés de la personne connectée
    public List<Course> visible(List<Course> courses) {
        boolean allPublished = courses.stream().allMatch(c -> c.getStatus() == CourseStatus.PUBLISHED);
        if (allPublished || hasRole("ADMIN")) {
            return courses;
        }
        String me = hasRole("TEACHER") ? myId() : null;
        return courses.stream()
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED
                        || (me != null && me.equals(c.getInstructorId())))
                .toList();
    }

    // Avant chaque changement : 403 si le cours appartient à un autre formateur
    public void checkOwner(Course course) {
        if (hasRole("ADMIN")) {
            return;
        }
        String me = myId();
        if (me == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Votre compte n'a pas pu être vérifié, réessayez plus tard");
        }
        if (!me.equals(course.getInstructorId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce cours appartient à un autre formateur");
        }
    }

    private boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    // L'identifiant du jeton (Keycloak) n'est pas celui de UserService : on le demande avec OpenFeign
    private String myId() {
        try {
            return userClient.getMe().id();
        } catch (FeignException e) {
            log.warn("UserService n'a pas pu identifier la personne connectée : {}", e.getMessage());
            return null;
        }
    }
}
