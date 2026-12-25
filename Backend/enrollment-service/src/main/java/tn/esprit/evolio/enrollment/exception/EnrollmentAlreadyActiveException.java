package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsqu'une inscription ACTIVE ou COMPLETED existe déjà
 * pour le même (learnerId, courseId).
 * Retourne HTTP 409 Conflict.
 *
 * Couvre la règle RG-01 : un apprenant ne peut pas avoir deux inscriptions
 * dont le statut est ACTIVE ou COMPLETED pour le même cours.
 *
 * Utilisée par : EnrollmentService lors de la vérification préalable
 * à toute création d'inscription.
 */
public class EnrollmentAlreadyActiveException extends RuntimeException {

    public EnrollmentAlreadyActiveException(UUID learnerId, UUID courseId) {
        super("Une inscription active ou terminée existe déjà pour l'apprenant "
                + learnerId + " au cours " + courseId);
    }

    public EnrollmentAlreadyActiveException(String message) {
        super(message);
    }
}
