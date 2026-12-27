package tn.esprit.evolio.enrollment.dto.response;

import tn.esprit.evolio.enrollment.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Réponse de GET /api/payments?learnerId= et GET /api/payments?enrollmentId=.
 *
 * Représente une transaction de paiement simulé dans l'historique.
 * Inclut les tentatives SUCCESS et FAILED (D-08).
 *
 * enrollmentId est nullable : nul pour tout Payment FAILED (D-02, RG-04).
 * learnerId est omis de la réponse : l'appelant connaît déjà son identifiant.
 */
public class PaymentResponse {

    private UUID id;
    private UUID enrollmentId;
    private String courseId;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    private PaymentStatus status;
    private String couponCode;
    private LocalDateTime simulatedAt;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public PaymentResponse() {
    }

    public PaymentResponse(UUID id, UUID enrollmentId, String courseId,
                            BigDecimal originalAmount, BigDecimal discountAmount,
                            BigDecimal finalAmount, PaymentStatus status,
                            String couponCode, LocalDateTime simulatedAt) {
        this.id = id;
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.originalAmount = originalAmount;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
        this.status = status;
        this.couponCode = couponCode;
        this.simulatedAt = simulatedAt;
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

    public UUID getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(UUID enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public BigDecimal getOriginalAmount() {
        return originalAmount;
    }

    public void setOriginalAmount(BigDecimal originalAmount) {
        this.originalAmount = originalAmount;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public LocalDateTime getSimulatedAt() {
        return simulatedAt;
    }

    public void setSimulatedAt(LocalDateTime simulatedAt) {
        this.simulatedAt = simulatedAt;
    }
}
