package tn.esprit.evolio.enrollment.exception;

import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.util.UUID;

/**
 * Levée lorsqu'une opération est interdite en raison du statut courant
 * de l'inscription.
 * Retourne HTTP 409 Conflict.
 *
 * Couvre les règles suivantes :
 *   RG-13 : modification de progression interdite si COMPLETED.
 *   RG-14 : modification de progression interdite si CANCELLED.
 *   RG-15 : annulation interdite si déjà CANCELLED ou COMPLETED.
 *
 * Le message inclut le statut courant pour permettre au client
 * de distinguer les cas sans multiplier les types d'exceptions.
 *
 * Utilisée par : EnrollmentService (annulation) et ProgressService (mise à jour).
 */
public class InvalidEnrollmentStatusException extends RuntimeException {

    public InvalidEnrollmentStatusException(UUID enrollmentId, EnrollmentStatus currentStatus,
                                             String operation) {
        super("L'opération '" + operation + "' n'est pas autorisée pour l'inscription "
                + enrollmentId + " au statut " + currentStatus);
    }

    public InvalidEnrollmentStatusException(String message) {
        super(message);
    }
}
