package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsqu'une inscription ACTIVE ou COMPLETED existe déjà
 * pour le même (learnerId, courseId).
 * Retourne HTTP 409 Conflict.
 *
 * courseId est String pour accueillir les ObjectIds MongoDB.
 */
public class EnrollmentAlreadyActiveException extends RuntimeException {

    public EnrollmentAlreadyActiveException(UUID learnerId, String courseId) {
        super("Une inscription active ou terminée existe déjà pour l'apprenant "
                + learnerId + " au cours " + courseId);
    }

    public EnrollmentAlreadyActiveException(String message) {
        super(message);
    }
}
