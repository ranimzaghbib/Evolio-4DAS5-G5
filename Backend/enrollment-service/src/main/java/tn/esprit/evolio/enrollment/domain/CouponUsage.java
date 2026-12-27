package tn.esprit.evolio.enrollment.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Enregistrement d'une utilisation de coupon par un apprenant pour une inscription donnée.
 *
 * Sert deux objectifs :
 *   1. Contrôler l'unicité d'utilisation d'un coupon par apprenant (RG-07) :
 *      contrainte UNIQUE sur (coupon_id, learner_id).
 *   2. Garantir qu'une inscription ne bénéficie d'au plus un coupon :
 *      contrainte UNIQUE sur enrollment_id, portée par la FK de la relation @ManyToOne.
 *
 * Interaction avec la réinscription (D-05) :
 *   Un apprenant peut utiliser un coupon différent lors d'une réinscription après annulation.
 *   Il ne peut jamais réutiliser le même coupon (contrainte UNIQUE sur (coupon_id, learner_id)).
 *
 * CouponUsage est immuable après création : il représente un audit d'utilisation.
 * Pas de suppression physique dans le MVP (D-07).
 */
@Entity
@Table(
        name = "coupon_usage",
        uniqueConstraints = {
                /**
                 * Interdit l'utilisation du même coupon deux fois par le même apprenant (RG-07).
                 * Couvre également le cas de la réinscription : le coupon reste bloqué
                 * pour cet apprenant même après annulation de l'inscription initiale (D-05).
                 */
                @UniqueConstraint(
                        name = "uq_coupon_usage_coupon_learner",
                        columnNames = {"coupon_id", "learner_id"}
                )
        }
)
public class CouponUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    /**
     * Coupon utilisé.
     * Côté propriétaire de la relation @ManyToOne vers Coupon.
     * FetchType.LAZY.
     * Pas de CascadeType (D-07).
     * updatable = false : le lien est figé à la création.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id", nullable = false, updatable = false)
    private Coupon coupon;

    /**
     * Inscription associée à cette utilisation de coupon.
     * unique = true : garantit qu'une inscription ne peut avoir qu'un seul CouponUsage.
     * Côté propriétaire de la relation @ManyToOne vers Enrollment.
     * FetchType.LAZY.
     * Pas de CascadeType (D-07).
     * updatable = false : le lien est figé à la création.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false, updatable = false)
    private Enrollment enrollment;

    /**
     * Identifiant de l'apprenant ayant utilisé le coupon.
     * UUID simple — référence externe, pas de relation JPA.
     * Utilisé conjointement avec coupon_id dans la contrainte d'unicité (RG-07).
     */
    @Column(name = "learner_id", nullable = false, updatable = false)
    private UUID learnerId;

    @Column(name = "used_at", nullable = false, updatable = false)
    private LocalDateTime usedAt;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    protected CouponUsage() {
    }

    public CouponUsage(Coupon coupon, Enrollment enrollment,
                       UUID learnerId, LocalDateTime usedAt) {
        this.coupon = coupon;
        this.enrollment = enrollment;
        this.learnerId = learnerId;
        this.usedAt = usedAt;
    }

    // -------------------------------------------------------------------------
    // Getters — pas de setters : CouponUsage est immuable après création
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public Coupon getCoupon() {
        return coupon;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public UUID getLearnerId() {
        return learnerId;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }
}
