package tn.esprit.evolio.enrollment.client.dto;

import java.math.BigDecimal;

/**
 * DTO interne représentant les informations d'un cours
 * retournées par CourseClient.
 *
 * courseId est un String pour supporter les ObjectIds MongoDB (24 hex)
 * retournés par Course Service, sans conversion artificielle.
 *
 * title est snapshotté dans Enrollment.courseTitle au moment de l'inscription (D-01).
 * free détermine si un paiement simulé est requis (RG-02, RG-03).
 */
public class CourseInfo {

    private String courseId;
    private String title;
    private BigDecimal price;
    private boolean free;

    public CourseInfo(String courseId, String title, BigDecimal price, boolean free) {
        this.courseId = courseId;
        this.title = title;
        this.price = price;
        this.free = free;
    }

    public String getCourseId() {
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
