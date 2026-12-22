package tn.esprit.evolio.enrollment.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Corps de la requête POST /api/enrollments.
 *
 * learnerId et courseId sont des références externes (UUID simples).
 * couponCode est optionnel : absent pour les cours gratuits et les
 * inscriptions payantes sans coupon.
 */
public class EnrollmentRequest {

    @NotNull(message = "learnerId est obligatoire")
    private UUID learnerId;

    @NotNull(message = "courseId est obligatoire")
    private UUID courseId;

    /**
     * Code du coupon à appliquer lors d'une inscription payante.
     * Nullable — aucune validation @NotBlank intentionnelle.
     * Sa présence déclenche la validation du coupon dans CouponService
     * (RG-05 à RG-08).
     */
    private String couponCode;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public EnrollmentRequest() {
    }

    public EnrollmentRequest(UUID learnerId, UUID courseId, String couponCode) {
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

    public UUID getCourseId() {
        return courseId;
    }

    public void setCourseId(UUID courseId) {
        this.courseId = courseId;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }
}
