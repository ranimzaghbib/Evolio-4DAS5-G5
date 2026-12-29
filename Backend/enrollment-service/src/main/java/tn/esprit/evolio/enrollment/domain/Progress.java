package tn.esprit.evolio.enrollment.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Suivi de progression globale d'un apprenant pour une inscription donnée.
 *
 * Relation 1-to-1 obligatoire avec Enrollment.
 * Progress est le côté propriétaire : il porte la FK enrollment_id.
 * Créé dans la même transaction que l'Enrollment, avec completionPercentage = 0 (D-08).
 *
 * Règles métier sur la progression :
 *   - Modifiable uniquement si Enrollment.status = ACTIVE (RG-09).
 *   - Valeur entre 0 et 99 % tant que l'inscription est ACTIVE (RG-11).
 *   - À 100 %, la couche service passe Enrollment.status à COMPLETED
 *     dans la même transaction (RG-12).
 *   - Non modifiable si COMPLETED (RG-13) ou CANCELLED (RG-14).
 *   - Conservée en lecture seule après annulation (RG-14).
 *
 * lastLessonId est une référence externe (UUID simple) — pas de relation JPA.
 *
 * Contrainte CHECK en base : voir script Flyway.
 * CHECK (completion_percentage BETWEEN 0 AND 100)
 *
 * Contrainte d'unicité sur enrollment_id : portée par @JoinColumn(unique = true),
 * garantissant la relation 1-to-1 au niveau de la base de données.
 */
@Entity
@Table(name = "progress")
public class Progress {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    /**
     * Côté propriétaire de la relation 1-to-1 avec Enrollment.
     * unique = true garantit qu'un seul Progress existe par Enrollment en base.
     * nullable = false : tout Enrollment doit avoir exactement un Progress.
     * FetchType.LAZY : l'Enrollment n'est chargé qu'à la demande explicite.
     * Pas de CascadeType (D-07).
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true, updatable = false)
    private Enrollment enrollment;

    /**
     * Pourcentage d'avancement global du cours (0 à 100).
     * Stocké en INTEGER en base (Types#INTEGER, aligné sur java.lang.Integer).
     * Bean Validation (@Min/@Max) : validation applicative en couche service.
     * Contrainte CHECK en base : définie dans le script Flyway.
     */
    @Min(0)
    @Max(100)
    @Column(name = "completion_percentage", nullable = false)
    private Integer completionPercentage;

    /**
     * Identifiant de la dernière leçon consultée.
     * UUID simple — référence externe, pas de relation JPA vers un autre microservice.
     * Nullable : non renseigné si aucune leçon n'a encore été consultée.
     */
    @Column(name = "last_lesson_id", nullable = true)
    private UUID lastLessonId;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    protected Progress() {
    }

    public Progress(Enrollment enrollment, LocalDateTime updatedAt) {
        this.enrollment = enrollment;
        this.completionPercentage = 0;
        this.updatedAt = updatedAt;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public Integer getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(Integer completionPercentage) {
        this.completionPercentage = completionPercentage;
    }

    public UUID getLastLessonId() {
        return lastLessonId;
    }

    public void setLastLessonId(UUID lastLessonId) {
        this.lastLessonId = lastLessonId;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
