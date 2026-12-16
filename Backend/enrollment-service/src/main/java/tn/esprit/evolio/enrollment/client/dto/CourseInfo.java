package tn.esprit.evolio.enrollment.client.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO interne représentant les informations d'un cours
 * retournées par CourseClient.
 *
 * Utilisé uniquement dans enrollment-service pour éviter tout couplage
 * direct avec le schéma du Course Service.
 *
 * title est snapshottée dans Enrollment.courseTitle au moment de l'inscription (D-01).
 * free détermine si un paiement simulé est requis (RG-02, RG-03).
 */
public class CourseInfo {

    private UUID courseId;
    private String title;
    private BigDecimal price;
    private boolean free;

    public CourseInfo(UUID courseId, String title, BigDecimal price, boolean free) {
        this.courseId = courseId;
        this.title = title;
        this.price = price;
        this.free = free;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isFree() {
        return free;
    }
}
