package tn.esprit.evolio.enrollment.mapper;

import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.Progress;
import tn.esprit.evolio.enrollment.dto.response.AccessCheckResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentSummaryResponse;

/**
 * Convertit les entités Enrollment et Progress vers les DTO de réponse.
 *
 * Progress est toujours passé en paramètre distinct pour éviter
 * tout accès à la relation LAZY enrollment.getProgress().
 * La couche service charge explicitement les deux entités avant d'appeler ces méthodes.
 *
 * accessGranted est reçu en paramètre depuis EnrollmentService :
 * le mapper n'évalue pas lui-même la règle d'accès.
 */
public class EnrollmentMapper {

    private EnrollmentMapper() {
    }

    /**
     * Convertit un Enrollment et son Progress vers EnrollmentResponse.
     * Utilisé par POST /api/enrollments et GET /api/enrollments/{id}.
     *
     * @param enrollment entité inscription
     * @param progress   entité progression associée
     * @return DTO de réponse complet
     */
    public static EnrollmentResponse toResponse(Enrollment enrollment, Progress progress) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getLearnerId(),
                enrollment.getCourseId(),
                enrollment.getCourseTitle(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getCompletedAt(),
                enrollment.getCancelledAt(),
                progress.getCompletionPercentage(),
                progress.getLastLessonId()
        );
    }

    /**
     * Convertit un Enrollment et son Progress vers EnrollmentSummaryResponse.
     * Utilisé par GET /api/enrollments?learnerId= (vue « Mes abonnements »).
     *
     * @param enrollment entité inscription
     * @param progress   entité progression associée
     * @return DTO de réponse allégé
     */
    public static EnrollmentSummaryResponse toSummaryResponse(Enrollment enrollment,
                                                               Progress progress) {
        return new EnrollmentSummaryResponse(
                enrollment.getId(),
                enrollment.getCourseId(),
                enrollment.getCourseTitle(),
                enrollment.getStatus(),
                progress.getCompletionPercentage()
        );
    }

    /**
     * Convertit un Enrollment vers AccessCheckResponse.
     * Utilisé par GET /api/enrollments/{id}/access.
     *
     * accessGranted est déterminé par EnrollmentService et transmis en paramètre.
     * Ce mapper ne contient aucune logique d'évaluation de l'accès.
     *
     * @param enrollment   entité inscription
     * @param accessGranted résultat de la vérification d'accès calculé par le service
     * @return DTO de réponse de vérification d'accès
     */
    public static AccessCheckResponse toAccessCheckResponse(Enrollment enrollment,
                                                             boolean accessGranted) {
        return new AccessCheckResponse(
                enrollment.getId(),
                accessGranted,
                enrollment.getStatus()
        );
    }
}
