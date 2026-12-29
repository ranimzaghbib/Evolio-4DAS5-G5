package tn.esprit.evolio.enrollment.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Réponse de GET /api/enrollments/{id}/progress
 * et PUT /api/enrollments/{id}/progress.
 *
 * Retourne uniquement la progression d'une inscription.
 * Utile pour les clients qui veulent rafraîchir la barre de progression
 * sans recharger le détail complet de l'inscription.
 *
 * Accessible en lecture seule pour les inscriptions COMPLETED et CANCELLED (RG-13, RG-14).
 */
public class ProgressResponse {

    private UUID enrollmentId;
    private Integer completionPercentage;
    private UUID lastLessonId;
    private LocalDateTime updatedAt;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public ProgressResponse() {
    }

    public ProgressResponse(UUID enrollmentId, Integer completionPercentage,
                             UUID lastLessonId, LocalDateTime updatedAt) {
        this.enrollmentId = enrollmentId;
        this.completionPercentage = completionPercentage;
        this.lastLessonId = lastLessonId;
        this.updatedAt = updatedAt;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(UUID enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public Integer getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(Integer completionPercentage) {
        this.completionPercentage = completionPercentage;
    }

    public UUID getLastLessonId() {
        return lastLessonId;
    }

    public void setLastLessonId(UUID lastLessonId) {
        this.lastLessonId = lastLessonId;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
