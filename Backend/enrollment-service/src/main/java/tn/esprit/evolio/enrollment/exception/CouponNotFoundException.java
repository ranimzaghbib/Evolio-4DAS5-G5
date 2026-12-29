package tn.esprit.evolio.enrollment.exception;

/**
 * Levée lorsqu'aucun coupon ne correspond au code fourni.
 * Retourne HTTP 404 Not Found.
 *
 * Distincte des exceptions CouponExpiredException, CouponExhaustedException,
 * CouponAlreadyUsedException et CouponInactiveException qui concernent
 * des coupons existants mais inutilisables (HTTP 400).
 *
 * Utilisée par : CouponService lors de la validation et de l'application d'un coupon.
 */
public class CouponNotFoundException extends RuntimeException {

    public CouponNotFoundException(String code) {
        super("Coupon introuvable : " + code);
    }
}
