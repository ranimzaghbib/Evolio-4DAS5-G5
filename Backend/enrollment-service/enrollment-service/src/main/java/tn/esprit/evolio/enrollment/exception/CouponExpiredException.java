package tn.esprit.evolio.enrollment.exception;

import java.time.LocalDate;

/**
 * Levée lorsque la date d'expiration d'un coupon est dépassée.
 * Retourne HTTP 400 Bad Request.
 *
 * Couvre la règle RG-05.
 * Distincte de CouponNotFoundException : le coupon existe en base
 * mais ne peut plus être utilisé.
 *
 * Utilisée par : CouponService lors de la validation d'un coupon.
 */
public class CouponExpiredException extends RuntimeException {

    public CouponExpiredException(String code, LocalDate expirationDate) {
        super("Le coupon '" + code + "' a expiré le " + expirationDate);
    }

    public CouponExpiredException(String message) {
        super(message);
    }
}
