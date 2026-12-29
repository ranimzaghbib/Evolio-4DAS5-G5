package tn.esprit.evolio.enrollment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evolio.enrollment.domain.CouponUsage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository Spring Data JPA pour l'entité CouponUsage.
 *
 * CouponUsage sert deux objectifs :
 *   1. Contrôler l'unicité d'utilisation d'un coupon par apprenant (RG-07).
 *   2. Conserver l'audit complet des utilisations de coupons.
 *
 * L'entité est immuable après création : aucune méthode de mise à jour
 * n'est nécessaire dans ce repository.
 */
public interface CouponUsageRepository extends JpaRepository<CouponUsage, UUID> {

    /**
     * Vérifie qu'un apprenant a déjà utilisé un coupon donné.
     * Utilisé pour la vérification RG-07 avant application d'un coupon.
     *
     * Correspond à la contrainte d'unicité uq_coupon_usage_coupon_learner
     * définie en base sur (coupon_id, learner_id).
     *
     * Cette vérification applicative précède l'insertion et produit
     * un message d'erreur métier explicite. La contrainte en base
     * constitue le filet de sécurité en cas de concurrence.
     *
     * @param couponId  identifiant du coupon
     * @param learnerId identifiant de l'apprenant
     * @return true si le coupon a déjà été utilisé par cet apprenant
     */
    boolean existsByCouponIdAndLearnerId(UUID couponId, UUID learnerId);

    /**
     * Retourne l'utilisation de coupon liée à une inscription donnée.
     * Utilisé pour l'affichage du détail d'une inscription
     * et pour la consultation du coupon appliqué.
     *
     * La contrainte uq_coupon_usage_enrollment_id garantit qu'au plus
     * un CouponUsage existe par inscription.
     *
     * @param enrollmentId identifiant de l'inscription
     * @return utilisation de coupon trouvée, ou vide si aucun coupon
     *         n'a été appliqué à cette inscription
     */
    Optional<CouponUsage> findByEnrollmentId(UUID enrollmentId);

    /**
     * Retourne l'historique complet des utilisations d'un coupon donné.
     * Utilisé pour l'audit et les statistiques d'utilisation (post-MVP).
     *
     * @param couponId identifiant du coupon
     * @return liste de toutes les utilisations de ce coupon
     */
    List<CouponUsage> findByCouponId(UUID couponId);
}
