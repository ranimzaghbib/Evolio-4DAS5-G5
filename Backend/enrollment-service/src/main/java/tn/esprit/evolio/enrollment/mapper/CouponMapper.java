package tn.esprit.evolio.enrollment.mapper;

import tn.esprit.evolio.enrollment.domain.Coupon;
import tn.esprit.evolio.enrollment.dto.request.CouponRequest;
import tn.esprit.evolio.enrollment.dto.response.CouponResponse;

/**
 * Convertit entre l'entité Coupon et les DTO CouponRequest / CouponResponse.
 *
 * toEntity utilise le constructeur public Coupon(code, discountPercentage,
 * expirationDate, maxUsages) vérifié dans Coupon.java.
 * currentUsages (initialisé à 0) et active (initialisé à true)
 * sont pris en charge par ce constructeur — le mapper ne les renseigne pas.
 *
 * toResponse recopie le code tel quel : il est déjà normalisé en majuscules
 * par @PrePersist/@PreUpdate dans l'entité Coupon.
 */
public class CouponMapper {

    private CouponMapper() {
    }

    /**
     * Convertit un Coupon vers CouponResponse.
     * Utilisé par POST /api/coupons et GET /api/coupons/{code}/validate.
     *
     * @param coupon entité coupon
     * @return DTO de réponse coupon
     */
    public static CouponResponse toResponse(Coupon coupon) {
        return new CouponResponse(
                coupon.getId(),
                coupon.getCode(),
                coupon.getDiscountPercentage(),
                coupon.getExpirationDate(),
                coupon.getMaxUsages(),
                coupon.getCurrentUsages(),
                coupon.getActive()
        );
    }

    /**
     * Convertit un CouponRequest vers l'entité Coupon.
     * Utilisé par CouponService lors de la création d'un coupon.
     *
     * Délègue au constructeur public de Coupon.
     * currentUsages = 0 et active = true sont initialisés par le constructeur.
     * La normalisation du code (trim + toUpperCase) est appliquée par @PrePersist.
     *
     * @param request DTO de création de coupon
     * @return entité Coupon prête à être persistée
     */
    public static Coupon toEntity(CouponRequest request) {
        return new Coupon(
                request.getCode(),
                request.getDiscountPercentage(),
                request.getExpirationDate(),
                request.getMaxUsages()
        );
    }
}
