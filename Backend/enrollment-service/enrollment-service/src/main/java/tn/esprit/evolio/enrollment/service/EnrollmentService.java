package tn.esprit.evolio.enrollment.service;

import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.dto.request.EnrollmentRequest;
import tn.esprit.evolio.enrollment.dto.response.AccessCheckResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentSummaryResponse;

import java.util.List;
import java.util.UUID;

/**
 * Contrat de gestion du cycle de vie des inscriptions.
 *
 * EnrollmentService orchestre les interactions entre CourseClient,
 * PaymentSimulationService, CouponService, et les repositories
 * Enrollment, Progress et Payment.
 *
 * Règles métier appliquées :
 *   RG-01 : pas de doublon ACTIVE/COMPLETED pour le même (learnerId, courseId).
 *   RG-02 : cours gratuit → ACTIVE immédiat, aucun paiement.
 *   RG-03 : cours payant → simulation de paiement obligatoire.
 *   RG-04 : paiement échoué → aucune inscription ni progression créée.
 *   RG-15 : annulation interdite si CANCELLED ou COMPLETED.
 *   D-08  : Enrollment + Progress + Payment SUCCESS créés atomiquement dans T1.
 */
public interface EnrollmentService {

    /**
     * Crée une inscription pour un apprenant à un cours.
     * Gère les parcours gratuit et payant (avec ou sans coupon).
     * Utilisé par POST /api/enrollments.
     *
     * @param request données de la requête d'inscription
     * @return inscription créée avec sa progression initiale
     */
    EnrollmentResponse createEnrollment(EnrollmentRequest request);

    /**
     * Retourne le détail complet d'une inscription.
     * Utilisé par GET /api/enrollments/{id}.
     *
     * @param enrollmentId identifiant de l'inscription
     * @return détail de l'inscription avec progression
     */
    EnrollmentResponse getEnrollment(UUID enrollmentId);

    /**
     * Retourne la vue « Mes abonnements » d'un apprenant.
     * Utilisé par GET /api/enrollments?learnerId=.
     *
     * @param learnerId identifiant de l'apprenant
     * @return liste allégée des inscriptions avec titre, statut, progression
     */
    List<EnrollmentSummaryResponse> getEnrollmentsByLearner(UUID learnerId);

    /**
     * Retourne les inscriptions d'un apprenant filtrées par statut.
     * Utilisé par GET /api/enrollments?learnerId=&status=.
     *
     * @param learnerId identifiant de l'apprenant
     * @param status    statut cible : ACTIVE, COMPLETED ou CANCELLED
     * @return liste allégée des inscriptions correspondant au statut
     */
    List<EnrollmentSummaryResponse> getEnrollmentsByLearnerAndStatus(
            UUID learnerId, EnrollmentStatus status);

    /**
     * Annule une inscription ACTIVE.
     * Utilisé par DELETE /api/enrollments/{id}.
     *
     * @param enrollmentId identifiant de l'inscription
     */
    void cancelEnrollment(UUID enrollmentId);

    /**
     * Vérifie si l'apprenant a accès au contenu du cours.
     * accessGranted = true si statut ACTIVE ou COMPLETED.
     * Utilisé par GET /api/enrollments/{id}/access.
     *
     * @param enrollmentId identifiant de l'inscription
     * @return résultat de la vérification d'accès
     */
    AccessCheckResponse checkAccess(UUID enrollmentId);
}
