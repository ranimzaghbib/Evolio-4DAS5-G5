package tn.esprit.evolio.enrollment.dto.response;

import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Réponse de POST /api/enrollments et GET /api/enrollments/{id}.
 *
 * Représente le détail complet d'une inscription, incluant la progression
 * issue de l'entité Progress (relation 1-to-1 avec Enrollment).
 *
 * completionPercentage et lastLessonId sont inclus directement pour éviter
 * un appel séparé à GET /api/enrollments/{id}/progress dans les cas courants.
 *
 * La traduction du statut en libellé français (En cours, Terminé, Annulé)
 * est à la charge du frontend Angular.
 */
public class EnrollmentResponse {

    private UUID id;
    private UUID learnerId;
    private String courseId;
    private String courseTitle;
    private EnrollmentStatus status;
    private LocalDateTime enrolledAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;
    private Integer completionPercentage;
    private UUID lastLessonId;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public EnrollmentResponse() {
    }

    public EnrollmentResponse(UUID id, UUID learnerId, String courseId,
                               String courseTitle, EnrollmentStatus status,
                               LocalDateTime enrolledAt, LocalDateTime completedAt,
                               LocalDateTime cancelledAt, Integer completionPercentage,
                               UUID lastLessonId) {
        this.id = id;
        this.learnerId = learnerId;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.status = status;
        this.enrolledAt = enrolledAt;
        this.completedAt = completedAt;
        this.cancelledAt = cancelledAt;
        this.completionPercentage = completionPercentage;
        this.lastLessonId = lastLessonId;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getLearnerId() {
        return learnerId;
    }

    public void setLearnerId(UUID learnerId) {
        this.learnerId = learnerId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public void setCourseTitle(String courseTitle) {
        this.courseTitle = courseTitle;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }

    public void setEnrolledAt(LocalDateTime enrolledAt) {
        this.enrolledAt = enrolledAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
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
}
