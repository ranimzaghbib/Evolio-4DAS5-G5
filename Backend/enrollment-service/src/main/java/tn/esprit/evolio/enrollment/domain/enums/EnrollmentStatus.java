package tn.esprit.evolio.enrollment.domain.enums;

/**
 * Statuts possibles d'une inscription.
 *
 * ACTIVE    : inscription active, cours en cours (progression 0–99 %).
 * COMPLETED : cours terminé, déclenché automatiquement à 100 % de progression (RG-12).
 *             La progression ne peut plus être modifiée (RG-13).
 * CANCELLED : inscription annulée manuellement. La progression est conservée
 *             en lecture seule (RG-14). Aucune suppression physique (D-07).
 *
 * Le statut PENDING n'existe pas dans ce microservice (décision validée).
 */
public enum EnrollmentStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED
}
