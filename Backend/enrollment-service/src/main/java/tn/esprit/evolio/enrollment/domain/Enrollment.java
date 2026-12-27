package tn.esprit.evolio.enrollment.domain;

import jakarta.persistence.*;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
// courseId est String pour accueillir les ObjectIds MongoDB (24 hex)

/**
 * Entité centrale du microservice enrollment-service.
 *
 * Représente l'inscription d'un apprenant à un cours.
 * learnerId et courseId sont des références externes (UUID simples) :
 * aucune relation JPA vers d'autres microservices (décision validée).
 *
 * courseTitle est un snapshot du titre du cours au moment de l'inscription (D-01).
 * Il n'est jamais mis à jour après création, même si le titre change dans Course Service.
 *
 * Cycle de vie du statut :
 *   ACTIVE → COMPLETED  : automatique à 100 % de progression (RG-12).
 *   ACTIVE → CANCELLED  : annulation manuelle (RG-15).
 *   COMPLETED et CANCELLED sont des états terminaux non révocables (RG-15).
 *
 * Pas de suppression physique dans le MVP (D-07).
 * L'historique est intégralement conservé via le statut CANCELLED.
 *
 * Index unique partiel sur (learner_id, course_id) WHERE status IN ('ACTIVE','COMPLETED') :
 * défini exclusivement dans le script Flyway (RG-01).
 */
@Entity
@Table(name = "enrollment")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    /**
     * Référence externe vers l'apprenant.
     * UUID simple — pas de relation JPA vers un autre microservice.
     */
    @Column(name = "learner_id", nullable = false, updatable = false)
    private UUID learnerId;

    /**
     * Référence externe vers le cours.
     * String pour accueillir les ObjectIds MongoDB (24 hex) du Course Service.
     * Colonne VARCHAR(50) en base.
     */
    @Column(name = "course_id", nullable = false, updatable = false, length = 50)
    private String courseId;

    /**
     * Snapshot du titre du cours au moment de l'inscription (D-01).
     * Conservé tel quel, indépendamment des modifications ultérieures dans Course Service.
     */
    @Column(name = "course_title", nullable = false, length = 255, updatable = false)
    private String courseTitle;

    /**
     * Statut courant de l'inscription.
     * Stocké en String pour la lisibilité en base et la stabilité face aux reordering d'enum.
     * Valeurs possibles : ACTIVE, COMPLETED, CANCELLED.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EnrollmentStatus status;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private LocalDateTime enrolledAt;

    /** Renseigné automatiquement par la couche service lors du passage en COMPLETED (RG-12). */
    @Column(name = "completed_at", nullable = true)
    private LocalDateTime completedAt;

    /** Renseigné automatiquement par la couche service lors du passage en CANCELLED (RG-15). */
    @Column(name = "cancelled_at", nullable = true)
    private LocalDateTime cancelledAt;

    // -------------------------------------------------------------------------
    // Relations
    // -------------------------------------------------------------------------

    /**
     * Progression associée à cette inscription (relation 1-to-1).
     * Progress est le côté propriétaire (porte la FK enrollment_id).
     * Créé dans la même transaction que l'Enrollment (D-08, atomicité).
     * FetchType.LAZY : la progression n'est chargée qu'à la demande explicite.
     * Pas de CascadeType : les créations sont gérées explicitement par la couche service (D-07).
     */
    @OneToOne(mappedBy = "enrollment", fetch = FetchType.LAZY)
    private Progress progress;

    /**
     * Transactions de paiement simulé liées à cette inscription.
     * Un Enrollment peut avoir plusieurs Payment FAILED (D-08)
     * et au maximum un Payment SUCCESS (index unique partiel — Flyway).
     * Aucun Payment pour un cours gratuit (RG-02).
     * FetchType.LAZY : la liste n'est chargée qu'à la demande explicite.
     * Pas de CascadeType (D-07).
     */
    @OneToMany(mappedBy = "enrollment", fetch = FetchType.LAZY)
    private List<Payment> payments = new ArrayList<>();

    /**
     * Utilisation de coupon liée à cette inscription.
     * Au maximum un CouponUsage par inscription (contrainte UNIQUE sur enrollment_id — Flyway).
     * FetchType.LAZY.
     * Pas de CascadeType (D-07).
     */
    @OneToMany(mappedBy = "enrollment", fetch = FetchType.LAZY)
    private List<CouponUsage> couponUsages = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    protected Enrollment() {
    }

    public Enrollment(UUID learnerId, String courseId, String courseTitle,
                      EnrollmentStatus status, LocalDateTime enrolledAt) {
        this.learnerId = learnerId;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.status = status;
        this.enrolledAt = enrolledAt;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public UUID getLearnerId() {
        return learnerId;
    }

    public String getCourseId() {
        return courseId;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public Progress getProgress() {
        return progress;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public List<CouponUsage> getCouponUsages() {
        return couponUsages;
    }
}
