package tn.esprit.evolio.enrollment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evolio.enrollment.domain.Payment;
import tn.esprit.evolio.enrollment.domain.enums.PaymentStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository Spring Data JPA pour l'entité Payment.
 *
 * Payment est une fonctionnalité interne à enrollment-service.
 * Aucun microservice Payment n'existe. Les méthodes déclarées ici
 * couvrent la consultation de l'historique (UC-12) et les accès
 * nécessaires à la couche service lors du flux d'inscription payante (D-08).
 *
 * Les Payment FAILED ont enrollment_id = NULL (D-02, RG-04).
 * Les Payment SUCCESS ont enrollment_id NOT NULL.
 * Aucun Payment n'existe pour un cours gratuit (RG-02).
 */
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /**
     * Retourne l'historique complet des transactions simulées d'un apprenant,
     * SUCCESS et FAILED confondus (D-08).
     * Utilisé pour GET /api/payments?learnerId= (UC-12).
     *
     * Les tentatives FAILED sont incluses même si elles n'ont pas d'enrollment_id.
     * learnerId est stocké directement dans Payment pour permettre cet accès (D-02).
     *
     * @param learnerId identifiant de l'apprenant
     * @return liste de toutes les transactions de l'apprenant, triées par date décroissante
     */
    List<Payment> findByLearnerIdOrderBySimulatedAtDesc(UUID learnerId);

    /**
     * Retourne les transactions d'un apprenant filtrées par statut.
     * Permet d'isoler les succès ou les échecs d'un apprenant donné.
     *
     * @param learnerId identifiant de l'apprenant
     * @param status    PaymentStatus.SUCCESS ou PaymentStatus.FAILED
     * @return liste des transactions correspondantes
     */
    List<Payment> findByLearnerIdAndStatus(UUID learnerId, PaymentStatus status);

    /**
     * Retourne le Payment SUCCESS lié à une inscription donnée.
     * Utilisé pour GET /api/payments?enrollmentId= et pour l'affichage
     * du détail d'une inscription payante.
     *
     * enrollment_id est NULL pour tout Payment FAILED : cette méthode
     * cible uniquement les SUCCESS via le paramètre status.
     * L'index unique partiel en base (enrollment_id WHERE status='SUCCESS')
     * garantit qu'au plus un résultat est possible (D-08).
     *
     * @param enrollmentId identifiant de l'inscription
     * @param status       PaymentStatus.SUCCESS dans le cas d'usage nominal
     * @return transaction trouvée, ou vide
     */
    Optional<Payment> findByEnrollmentIdAndStatus(UUID enrollmentId, PaymentStatus status);
}
