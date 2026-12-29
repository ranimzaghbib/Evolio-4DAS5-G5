package tn.esprit.evolio.enrollment.mapper;

import tn.esprit.evolio.enrollment.domain.Progress;
import tn.esprit.evolio.enrollment.dto.response.ProgressResponse;

/**
 * Convertit l'entité Progress vers le DTO ProgressResponse.
 *
 * enrollmentId est extrait via progress.getEnrollment().getId().
 * L'appel est sûr : la FK enrollment_id est NOT NULL en base,
 * progress.getEnrollment() ne peut jamais être null.
 */
public class ProgressMapper {

    private ProgressMapper() {
    }

    /**
     * Convertit un Progress vers ProgressResponse.
     * Utilisé par GET /api/enrollments/{id}/progress
     * et PUT /api/enrollments/{id}/progress.
     *
     * @param progress entité progression
     * @return DTO de réponse de progression
     */
    public static ProgressResponse toResponse(Progress progress) {
        return new ProgressResponse(
                progress.getEnrollment().getId(),
                progress.getCompletionPercentage(),
                progress.getLastLessonId(),
                progress.getUpdatedAt()
        );
    }
}
