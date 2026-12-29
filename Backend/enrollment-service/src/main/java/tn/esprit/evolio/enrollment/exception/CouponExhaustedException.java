package tn.esprit.evolio.enrollment.exception;

/**
 * Levée lorsque le quota maximal d'utilisations d'un coupon est atteint.
 * Retourne HTTP 400 Bad Request.
 *
 * Couvre la règle RG-06 : currentUsages >= maxUsages.
 * Distincte de CouponNotFoundException : le coupon existe mais est épuisé.
 *
 * Utilisée par : CouponService lors de la validation du quota,
 * après acquisition du verrou pessimiste sur la ligne Coupon (D-06).
 */
public class CouponExhaustedException extends RuntimeException {

    public CouponExhaustedException(String code) {
        super("Le coupon '" + code + "' a atteint son quota maximal d'utilisations");
    }
}
