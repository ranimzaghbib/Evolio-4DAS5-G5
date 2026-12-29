package tn.esprit.evolio.enrollment.domain.enums;

/**
 * Statuts possibles d'une transaction de paiement simulé.
 *
 * SUCCESS : simulation réussie. enrollmentId est obligatoirement non nul (D-02, D-08).
 *           Au maximum un Payment SUCCESS par Enrollment (index unique partiel — Flyway).
 *
 * FAILED  : simulation échouée. enrollmentId est obligatoirement nul (D-02, RG-04).
 *           Plusieurs tentatives FAILED sont possibles pour le même (learnerId, courseId).
 *           Aucune inscription n'est créée en cas d'échec.
 *
 * Aucun Payment n'est créé pour un cours gratuit (RG-02).
 *
 * Contrainte CHECK de cohérence statut/enrollmentId : voir script Flyway.
 * CHECK ((status = 'FAILED' AND enrollment_id IS NULL)
 *     OR (status = 'SUCCESS' AND enrollment_id IS NOT NULL))
 */
public enum PaymentStatus {
    SUCCESS,
    FAILED
}
