package tn.esprit.evolio.enrollment.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Coupon promotionnel permettant d'obtenir une réduction en pourcentage
 * sur le prix d'un cours payant.
 *
 * Le code est stocké normalisé en majuscules (trim + toUpperCase(Locale.ROOT))
 * via @PrePersist et @PreUpdate, garantissant l'insensibilité à la casse (D-03).
 *
 * Réduction en pourcentage uniquement pour le MVP (D-03).
 * Aucune réduction en montant fixe n'est prévue.
 *
 * Règles métier sur les coupons :
 *   - Coupon expiré (expirationDate dépassée) : rejeté (RG-05).
 *   - Coupon épuisé (currentUsages >= maxUsages) : rejeté (RG-06).
 *   - Coupon déjà utilisé par l'apprenant : rejeté (RG-07).
 *   - Montant final après réduction ne peut pas être négatif, plancher à 0 (RG-08).
 *   - Coupon désactivé manuellement (active = false) : rejeté par la couche service.
 *
 * Verrou pessimiste lors de la validation et de l'incrémentation du quota (D-06) :
 * géré par la couche service via SELECT ... FOR UPDATE.
 *
 * Contraintes CHECK en base : définies dans le script Flyway.
 * CHECK (discount_percentage BETWEEN 1 AND 100)
 * CHECK (max_usages > 0)
 * CHECK (current_usages >= 0 AND current_usages <= max_usages)
 */
@Entity
@Table(name = "coupon")
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    /**
     * Code unique du coupon.
     * Toujours stocké en majuscules (normalisé dans @PrePersist / @PreUpdate).
     * Insensible à la casse lors de la validation.
     */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    /**
     * Taux de réduction en pourcentage (1 à 100).
     * Bean Validation (@Min/@Max) : validation applicative.
     * Contrainte CHECK en base : définie dans le script Flyway.
     * INTEGER en base (converti depuis SMALLINT par la migration V6).
     */
    @Min(1)
    @Max(100)
    @Column(name = "discount_percentage", nullable = false)
    private Integer discountPercentage;

    /**
     * Date de fin de validité, incluse.
     * Un coupon est valide si LocalDate.now() est avant ou égal à expirationDate (RG-05).
     */
    @Column(name = "expiration_date", nullable = false)
    private LocalDate expirationDate;

    /**
     * Quota maximal d'utilisations.
     * Doit être strictement positif (Bean Validation + CHECK Flyway).
     */
    @Min(1)
    @Column(name = "max_usages", nullable = false)
    private Integer maxUsages;

    /**
     * Compteur d'utilisations effectives.
     * Initialisé à 0 à la création.
     * Incrémenté par la couche service sous verrou pessimiste (D-06).
     * Bean Validation : @Min(0).
     * Contrainte CHECK en base : current_usages >= 0 AND current_usages <= max_usages (Flyway).
     */
    @Min(0)
    @Column(name = "current_usages", nullable = false)
    private Integer currentUsages;

    /**
     * Indicateur d'activation manuelle.
     * true à la création. Peut être passé à false par un administrateur.
     * Un coupon inactif est rejeté par la couche service, indépendamment des autres règles.
     */
    @Column(name = "active", nullable = false)
    private Boolean active;

    // -------------------------------------------------------------------------
    // Relations
    // -------------------------------------------------------------------------

    /**
     * Historique des utilisations de ce coupon.
     * FetchType.LAZY : la liste n'est chargée qu'à la demande explicite.
     * Pas de CascadeType (D-07).
     */
    @OneToMany(mappedBy = "coupon", fetch = FetchType.LAZY)
    private List<CouponUsage> usages = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Normalisation du code — @PrePersist et @PreUpdate
    // -------------------------------------------------------------------------

    /**
     * Normalise le code avant toute insertion ou mise à jour :
     * suppression des espaces (trim) et conversion en majuscules (Locale.ROOT).
     */
    @PrePersist
    @PreUpdate
    private void normalizeCode() {
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase(Locale.ROOT);
        }
    }

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    protected Coupon() {
    }

    public Coupon(String code, Integer discountPercentage, LocalDate expirationDate,
                  Integer maxUsages) {
        this.code = code;
        this.discountPercentage = discountPercentage;
        this.expirationDate = expirationDate;
        this.maxUsages = maxUsages;
        this.currentUsages = 0;
        this.active = true;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public Integer getDiscountPercentage() {
        return discountPercentage;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public Integer getMaxUsages() {
        return maxUsages;
    }

    public Integer getCurrentUsages() {
        return currentUsages;
    }

    public void setCurrentUsages(Integer currentUsages) {
        this.currentUsages = currentUsages;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public List<CouponUsage> getUsages() {
        return usages;
    }
}
