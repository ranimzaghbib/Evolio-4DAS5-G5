package tn.esprit.evolio.enrollment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.evolio.enrollment.domain.Coupon;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository Spring Data JPA pour l'entité Coupon.
 *
 * Les méthodes déclarées ici couvrent la validation et l'application
 * des coupons (RG-05 à RG-08) ainsi que le verrouillage pessimiste
 * requis pour l'incrémentation sécurisée du quota (D-06).
 *
 * Le code coupon est toujours normalisé en majuscules par @PrePersist/@PreUpdate
 * dans l'entité. L'appelant doit normaliser le code avant d'invoquer
 * ces méthodes (trim().toUpperCase(Locale.ROOT)).
 */
public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    /**
     * Recherche un coupon par son code, tous statuts confondus.
     * Utilisé pour la validation initiale et la consultation.
     *
     * L'appelant est responsable de la normalisation du code en majuscules
     * avant d'appeler cette méthode.
     *
     * @param code code du coupon normalisé en majuscules
     * @return coupon trouvé, ou vide
     */
    Optional<Coupon> findByCode(String code);

    /**
     * Recherche un coupon actif par son code.
     * Filtre directement les coupons désactivés (active = false) en base,
     * évitant de charger un coupon inactif pour le rejeter ensuite en service.
     *
     * @param code code du coupon normalisé en majuscules
     * @return coupon actif trouvé, ou vide
     */
    Optional<Coupon> findByCodeAndActiveTrue(String code);

    /**
     * Recherche un coupon par son code avec verrouillage pessimiste en écriture
     * (PESSIMISTIC_WRITE), sans filtre sur le champ active.
     *
     * Utilisé par CouponService.lockAndCalculateDiscount() et commitCouponUsage()
     * dans le cadre de la transaction T1 d'EnrollmentService (D-06).
     *
     * Retourne Optional.empty() uniquement si aucun coupon ne porte ce code,
     * ce qui permet à la couche service de distinguer :
     *   - coupon inexistant → CouponNotFoundException
     *   - coupon existant mais inactif → CouponInactiveException (après vérification
     *     de coupon.getActive())
     *
     * Le verrou SELECT ... FOR UPDATE est maintenu jusqu'à la fin de la transaction
     * appelante. Cette méthode doit être invoquée depuis une méthode annotée
     * @Transactional.
     *
     * @param code code du coupon normalisé en majuscules
     * @return coupon verrouillé, ou vide si inexistant
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Coupon c WHERE c.code = :code")
    Optional<Coupon> findByCodeWithLock(@Param("code") String code);
}
