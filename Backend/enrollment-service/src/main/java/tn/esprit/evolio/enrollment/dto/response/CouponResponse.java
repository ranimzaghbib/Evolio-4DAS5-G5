package tn.esprit.evolio.enrollment.dto.response;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Réponse de POST /api/coupons et GET /api/coupons/{code}/validate.
 *
 * Représente un coupon avec son état courant.
 * currentUsages est inclus pour permettre à l'administrateur
 * de suivre la consommation du quota.
 *
 * Le code est toujours retourné normalisé en majuscules,
 * conformément à la normalisation @PrePersist/@PreUpdate de l'entité Coupon.
 */
public class CouponResponse {

    private UUID id;
    private String code;
    private Integer discountPercentage;
    private LocalDate expirationDate;
    private Integer maxUsages;
    private Integer currentUsages;
    private Boolean active;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public CouponResponse() {
    }

    public CouponResponse(UUID id, String code, Integer discountPercentage,
                           LocalDate expirationDate, Integer maxUsages,
                           Integer currentUsages, Boolean active) {
        this.id = id;
        this.code = code;
        this.discountPercentage = discountPercentage;
        this.expirationDate = expirationDate;
        this.maxUsages = maxUsages;
        this.currentUsages = currentUsages;
        this.active = active;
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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(Integer discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDate expirationDate) {
        this.expirationDate = expirationDate;
    }

    public Integer getMaxUsages() {
        return maxUsages;
    }

    public void setMaxUsages(Integer maxUsages) {
        this.maxUsages = maxUsages;
    }

    public Integer getCurrentUsages() {
        return currentUsages;
    }

    public void setCurrentUsages(Integer currentUsages) {
        this.currentUsages = currentUsages;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
