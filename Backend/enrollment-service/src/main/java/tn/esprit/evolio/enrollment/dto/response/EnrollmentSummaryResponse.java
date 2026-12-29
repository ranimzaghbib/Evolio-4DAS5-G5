package tn.esprit.evolio.enrollment.dto.response;

import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.util.UUID;

/**
 * Un élément de la liste retournée par GET /api/enrollments?learnerId={id}.
 *
 * Représentation allégée d'une inscription pour la vue « Mes abonnements ».
 * Contient uniquement les données nécessaires à l'affichage de la liste :
 * titre du cours, statut et pourcentage de progression.
 *
 * La traduction du statut en libellé français (En cours, Terminé, Annulé)
 * est à la charge du frontend Angular.
 */
public class EnrollmentSummaryResponse {

    private UUID id;
    private String courseId;
    private String courseTitle;
    private EnrollmentStatus status;
    private Integer completionPercentage;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public EnrollmentSummaryResponse() {
    }

    public EnrollmentSummaryResponse(UUID id, String courseId, String courseTitle,
                                      EnrollmentStatus status,
                                      Integer completionPercentage) {
        this.id = id;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.status = status;
        this.completionPercentage = completionPercentage;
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

    public Integer getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(Integer completionPercentage) {
        this.completionPercentage = completionPercentage;
    }
}
