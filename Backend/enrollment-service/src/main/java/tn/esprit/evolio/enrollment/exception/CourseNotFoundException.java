package tn.esprit.evolio.enrollment.exception;

/**
 * Levée lorsque CourseClient ne trouve pas le cours demandé.
 * Retourne HTTP 404 Not Found.
 *
 * courseId est un String pour accueillir les IDs MongoDB aussi bien
 * que les UUID stub des tests isolés.
 */
public class CourseNotFoundException extends RuntimeException {

    public CourseNotFoundException(String courseId) {
        super("Cours introuvable : " + courseId);
    }
}
