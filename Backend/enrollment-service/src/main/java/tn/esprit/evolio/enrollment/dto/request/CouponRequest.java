package tn.esprit.evolio.enrollment.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de la requête POST /api/coupons.
 *
 * currentUsages et active ne sont pas inclus : ils sont initialisés
 * par la couche service (0 et true respectivement) conformément à l'entité Coupon.
 *
 * expirationDate utilise @FutureOrPresent car la date d'expiration est inclusive :
 * un coupon créé avec la date du jour est valide pour toute la journée.
 * La vérification de validité réelle (RG-05) reste également dans CouponService.
 */
public class CouponRequest {

    @NotBlank(message = "Le code du coupon est obligatoire")
    @Size(max = 50, message = "Le code du coupon ne peut pas dépasser 50 caractères")
    private String code;

    @NotNull(message = "discountPercentage est obligatoire")
    @Min(value = 1, message = "La réduction doit être d'au moins 1 %")
    @Max(value = 100, message = "La réduction ne peut pas dépasser 100 %")
    private Integer discountPercentage;

    @NotNull(message = "expirationDate est obligatoire")
    @FutureOrPresent(message = "La date d'expiration doit être aujourd'hui ou dans le futur")
    private LocalDate expirationDate;

    @NotNull(message = "maxUsages est obligatoire")
    @Min(value = 1, message = "Le quota maximal doit être d'au moins 1")
    private Integer maxUsages;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public CouponRequest() {
    }

    public CouponRequest(String code, Integer discountPercentage,
                         LocalDate expirationDate, Integer maxUsages) {
        this.code = code;
        this.discountPercentage = discountPercentage;
        this.expirationDate = expirationDate;
        this.maxUsages = maxUsages;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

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
}
