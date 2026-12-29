package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsqu'un apprenant tente d'utiliser un coupon qu'il a déjà utilisé.
 * Retourne HTTP 400 Bad Request.
 *
 * Couvre la règle RG-07 : un coupon ne peut être utilisé qu'une seule fois
 * par apprenant, vérifiée via CouponUsageRepository.existsByCouponIdAndLearnerId().
 *
 * Cette vérification applicative précède l'insertion et produit un message
 * explicite. La contrainte uq_coupon_usage_coupon_learner en base constitue
 * le filet de sécurité en cas de concurrence.
 *
 * Utilisée par : CouponService lors de l'application d'un coupon.
 */
public class CouponAlreadyUsedException extends RuntimeException {

    public CouponAlreadyUsedException(String code, UUID learnerId) {
        super("Le coupon '" + code + "' a déjà été utilisé par l'apprenant " + learnerId);
    }

    public CouponAlreadyUsedException(String message) {
        super(message);
    }
}
