package tn.esprit.evolio.enrollment.exception;

/**
 * Levée lorsqu'un coupon a été désactivé manuellement (active = false).
 * Retourne HTTP 400 Bad Request.
 *
 * Distincte de CouponExpiredException (date dépassée) et de
 * CouponExhaustedException (quota épuisé) : la désactivation est
 * une action administrative explicite indépendante de ces deux règles.
 *
 * Utilisée par : CouponService lors de la validation d'un coupon.
 */
public class CouponInactiveException extends RuntimeException {

    public CouponInactiveException(String code) {
        super("Le coupon '" + code + "' est désactivé");
    }
}
