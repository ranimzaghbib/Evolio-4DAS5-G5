package tn.esprit.evolio.enrollment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * Corps de la requête POST /api/enrollments.
 *
 * learnerId reste UUID (identifiant interne Evolio).
 * courseId est String pour accueillir les IDs MongoDB (24 hex) du Course Service
 * ainsi que les UUID stub des tests isolés.
 *
 * La validation @Pattern rejette les valeurs manifestement invalides
 * (vide, trop court, trop long) sans contraindre le format à UUID.
 *
 * couponCode est optionnel.
 */
public class EnrollmentRequest {

    @NotNull(message = "learnerId est obligatoire")
    private UUID learnerId;

    @NotBlank(message = "courseId est obligatoire")
    @Pattern(
        regexp = "^[a-fA-F0-9]{24}$|^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
        message = "courseId invalide : doit être un ObjectId MongoDB (24 hex) ou un UUID"
    )
    private String courseId;

    private String couponCode;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public EnrollmentRequest() {
    }

    public EnrollmentRequest(UUID learnerId, String courseId, String couponCode) {
        this.learnerId = learnerId;
        this.courseId = courseId;
        this.couponCode = couponCode;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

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

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }
}
