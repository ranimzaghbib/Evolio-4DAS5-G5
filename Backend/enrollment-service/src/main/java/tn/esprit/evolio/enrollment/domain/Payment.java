package tn.esprit.evolio.enrollment.domain;

import jakarta.persistence.*;
import tn.esprit.evolio.enrollment.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Transaction de paiement simulé.
 *
 * Fonctionnalité interne à enrollment-service. Aucun microservice Payment n'existe.
 * La simulation est déclenchée exclusivement par la couche service lors d'une inscription
 * à un cours payant.
 *
 * Règles d'existence (applicables par la couche service) :
 *   - Aucun Payment n'est créé pour un cours gratuit (RG-02).
 *   - Plusieurs Payment FAILED sont possibles pour le même (learnerId, courseId) (D-08).
 *   - Au maximum un Payment SUCCESS par Enrollment (index unique partiel — Flyway).
 *   - Payment FAILED : enrollment_id est obligatoirement NULL (D-02, RG-04).
 *   - Payment SUCCESS : enrollment_id est obligatoirement NOT NULL (D-02).
 *
 * Contrainte CHECK de cohérence statut/enrollmentId : définie dans le script Flyway.
 * CHECK ((status = 'FAILED' AND enrollment_id IS NULL)
 *     OR (status = 'SUCCESS' AND enrollment_id IS NOT NULL))
 *
 * Index unique partiel sur enrollment_id WHERE status = 'SUCCESS' : défini dans Flyway.
 *
 * Atomicité : la création conjointe de Payment SUCCESS + Enrollment + Progress
 * est gérée dans une seule transaction par la couche service (D-08).
 *
 * Les montants sont immuables après création : ils représentent un snapshot
 * financier au moment de la tentative.
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    /**
     * Inscription associée à ce paiement.
     * Nullable : nul pour tout Payment FAILED (aucune inscription créée en cas d'échec).
     * Not null pour tout Payment SUCCESS.
     * FetchType.LAZY : l'Enrollment n'est chargé qu'à la demande explicite.
     * Pas de CascadeType (D-07).
     * updatable = false : le lien vers l'Enrollment est figé à la création.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = true, updatable = false)
    private Enrollment enrollment;

    /**
     * Référence externe vers l'apprenant.
     * Stocké directement pour permettre de retrouver les tentatives FAILED
     * sans inscription associée.
     * UUID simple — pas de relation JPA vers un autre microservice.
     */
    @Column(name = "learner_id", nullable = false, updatable = false)
    private UUID learnerId;

    /**
     * Référence externe vers le cours concerné par la tentative.
     * String pour accueillir les ObjectIds MongoDB. Colonne VARCHAR(50).
     */
    @Column(name = "course_id", nullable = false, updatable = false, length = 50)
    private String courseId;

    /**
     * Prix brut du cours au moment de la tentative.
     * Snapshot immuable — indépendant d'une modification ultérieure du prix dans Course Service.
     * NUMERIC(10,2) en base.
     */
    @Column(name = "original_amount", nullable = false, updatable = false,
            precision = 10, scale = 2)
    private BigDecimal originalAmount;

    /**
     * Réduction appliquée via coupon (0.00 si aucun coupon utilisé).
     * NUMERIC(10,2) en base.
     */
    @Column(name = "discount_amount", nullable = false, updatable = false,
            precision = 10, scale = 2)
    private BigDecimal discountAmount;

    /**
     * Montant effectivement simulé après réduction.
     * Plancher à 0.00 (RG-08) : calculé par la couche service avant persistance.
     * NUMERIC(10,2) en base.
     */
    @Column(name = "final_amount", nullable = false, updatable = false,
            precision = 10, scale = 2)
    private BigDecimal finalAmount;

    /**
     * Résultat de la simulation.
     * SUCCESS : enrollment_id non nul, Enrollment créé.
     * FAILED  : enrollment_id nul, aucune inscription créée.
     * Stocké en String pour la lisibilité en base.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false, length = 10)
    private PaymentStatus status;

    /**
     * Code du coupon utilisé lors de cette tentative.
     * Nullable : nul si aucun coupon n'a été appliqué.
     * Snapshot du code au moment de la tentative.
     */
    @Column(name = "coupon_code", nullable = true, updatable = false, length = 50)
    private String couponCode;

    @Column(name = "simulated_at", nullable = false, updatable = false)
    private LocalDateTime simulatedAt;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    protected Payment() {
    }

    public Payment(Enrollment enrollment, UUID learnerId, String courseId,
                   BigDecimal originalAmount, BigDecimal discountAmount,
                   BigDecimal finalAmount, PaymentStatus status,
                   String couponCode, LocalDateTime simulatedAt) {
        this.enrollment = enrollment;
        this.learnerId = learnerId;
        this.courseId = courseId;
        this.originalAmount = originalAmount;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
        this.status = status;
        this.couponCode = couponCode;
        this.simulatedAt = simulatedAt;
    }

    // -------------------------------------------------------------------------
    // Getters — pas de setters : Payment est immuable après création
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public UUID getLearnerId() {
        return learnerId;
    }

    public String getCourseId() {
        return courseId;
    }

    public BigDecimal getOriginalAmount() {
        return originalAmount;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getFinalAmount() {
        return finalAmount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public LocalDateTime getSimulatedAt() {
        return simulatedAt;
    }
}
