package tn.esprit.evolio.enrollment.service;

import tn.esprit.evolio.enrollment.dto.response.PaymentResponse;

import java.util.List;
import java.util.UUID;

/**
 * Contrat de consultation des paiements simulés.
 *
 * Ce service est strictement dédié à la lecture de l'historique des paiements.
 * Aucune méthode de création, de modification ou de simulation de paiement
 * n'est exposée ici : la simulation reste interne à EnrollmentService.
 *
 * Les Payment FAILED ont enrollmentId = null (D-02, RG-04).
 * Les Payment SUCCESS ont enrollmentId non null.
 * Aucun Payment n'existe pour un cours gratuit (RG-02).
 */
public interface PaymentService {

    /**
     * Retourne l'historique complet des transactions simulées d'un apprenant,
     * SUCCESS et FAILED confondus, triés par date décroissante.
     * Utilisé par GET /api/payments?learnerId=.
     *
     * @param learnerId identifiant de l'apprenant
     * @return liste de toutes les transactions de l'apprenant
     */
    List<PaymentResponse> getPaymentsByLearner(UUID learnerId);

    /**
     * Retourne le détail d'un paiement par son identifiant.
     * Utilisé par GET /api/payments/{id}.
     * Lève PaymentNotFoundException si le paiement est introuvable.
     *
     * @param paymentId identifiant du paiement
     * @return détail de la transaction
     */
    PaymentResponse getPaymentById(UUID paymentId);
}
