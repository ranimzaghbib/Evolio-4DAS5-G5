package tn.esprit.evolio.enrollment.exception;

/**
 * Levée lorsqu'un coupon est fourni pour un cours gratuit.
 * Les coupons sont valides uniquement pour les cours payants.
 * Retourne HTTP 400 Bad Request.
 *
 * Utilisée par : EnrollmentService lors de la vérification du couple
 * (couponCode, courseInfo.isFree()) avant le débranchement gratuit/payant.
 */
public class CouponNotApplicableException extends RuntimeException {

    public CouponNotApplicableException(String couponCode) {
        super("Le coupon '" + couponCode + "' ne peut pas être appliqué à un cours gratuit");
    }
}
