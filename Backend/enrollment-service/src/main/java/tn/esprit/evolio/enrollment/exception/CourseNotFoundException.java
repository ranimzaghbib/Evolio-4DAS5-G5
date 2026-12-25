package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsque CourseClient ne trouve pas le cours demandé.
 * Retourne HTTP 404 Not Found.
 *
 * Utilisée par : EnrollmentService lors de l'appel à CourseClient.getCourseInfo()
 * au moment d'une inscription.
 *
 * Correspond au scénario "cours inexistant" du StubCourseClient (D-04).
 */
public class CourseNotFoundException extends RuntimeException {

    public CourseNotFoundException(UUID courseId) {
        super("Cours introuvable : " + courseId);
    }

    public CourseNotFoundException(String message) {
        super(message);
    }
}
