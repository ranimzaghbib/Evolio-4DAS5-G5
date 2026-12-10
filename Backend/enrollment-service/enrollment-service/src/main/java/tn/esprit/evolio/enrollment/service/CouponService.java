package tn.esprit.evolio.enrollment.service;

import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.dto.request.CouponRequest;
import tn.esprit.evolio.enrollment.dto.response.CouponResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de gestion des coupons promotionnels.
 *
 * Les opérations de validation et d'application sont séparées en deux méthodes
 * distinctes pour respecter l'atomicité de la transaction T1 d'EnrollmentService :
 *
 *   lockAndCalculateDiscount() — Étape 1, avant la simulation de paiement :
 *     Verrouille le coupon, valide toutes les règles métier et calcule la réduction.
 *     Ne modifie aucune donnée. Le verrou reste détenu jusqu'à la fin de T1.
 *
 *   commitCouponUsage() — Étape 2, après succès du paiement :
 *     Incrémente currentUsages et crée CouponUsage dans T1.
 *     Si le paiement échoue, cette méthode n'est jamais appelée :
 *     aucun usage n'est enregistré et le compteur n'est pas incrémenté.
 *
 * Les deux méthodes utilisent Propagation.MANDATORY : elles ne peuvent être
 * appelées que depuis une méthode déjà @Transactional (EnrollmentService).
 */
public interface CouponService {

    /**
     * Crée un nouveau coupon.
     * Utilisé par POST /api/coupons.
     *
     * @param request données de création
     * @return coupon créé
     */
    CouponResponse createCoupon(CouponRequest request);

    /**
     * Valide un coupon sans l'appliquer.
     * Utilisé par GET /api/coupons/{code}/validate.
     * Distingue coupon inexistant (CouponNotFoundException)
     * de coupon inactif (CouponInactiveException).
     *
     * @param code code du coupon (normalisé en service)
     * @return informations du coupon si valide
     */
    CouponResponse validateCoupon(String code);

    /**
     * Désactive manuellement un coupon (active = false).
     * Utilisé par DELETE /api/coupons/{code}.
     *
     * @param code code du coupon
     */
    void deactivateCoupon(String code);

    /**
     * Retourne les informations d'un coupon par son code, sans validation métier.
     * Utilisé par GET /api/coupons/{code}.
     * Lève CouponNotFoundException si le coupon est inexistant.
     * Ne vérifie pas l'expiration, le quota ni l'état actif.
     *
     * @param code code du coupon (normalisé en service)
     * @return informations du coupon
     */
    CouponResponse getCouponByCode(String code);

    /**
     * Retourne la liste de tous les coupons existants.
     * Utilisé par GET /api/coupons.
     *
     * @return liste de tous les coupons
     */
    List<CouponResponse> getAllCoupons();

    /**
     * Étape 1 — Verrouille le coupon avec PESSIMISTIC_WRITE, vérifie sa validité
     * (active, expiration inclusive, quota, unicité apprenant) et calcule la réduction.
     * Ne modifie aucune donnée. Le verrou reste détenu jusqu'à la fin de T1.
     * Doit être appelée dans la transaction T1 d'EnrollmentService.
     *
     * @param code           code du coupon
     * @param learnerId      identifiant de l'apprenant
     * @param originalAmount prix brut du cours
     * @return réduction calculée (BigDecimal)
     */
    BigDecimal lockAndCalculateDiscount(String code, UUID learnerId,
                                         BigDecimal originalAmount);

    /**
     * Étape 2 — Incrémente currentUsages et crée CouponUsage.
     * Appelée après succès du paiement dans T1.
     * Le coupon est déjà verrouillé par lockAndCalculateDiscount dans T1.
     *
     * @param code       code du coupon
     * @param learnerId  identifiant de l'apprenant
     * @param enrollment inscription à laquelle le coupon est associé
     */
    void commitCouponUsage(String code, UUID learnerId, Enrollment enrollment);
}
