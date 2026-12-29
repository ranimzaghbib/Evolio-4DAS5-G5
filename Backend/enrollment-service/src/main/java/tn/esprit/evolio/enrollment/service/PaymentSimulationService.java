package tn.esprit.evolio.enrollment.service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Contrat de simulation de paiement pour les cours payants.
 *
 * Cette interface est interne à enrollment-service.
 * Aucun microservice Payment n'existe : la simulation est une
 * fonctionnalité propre à ce microservice.
 *
 * La méthode simulate() ne porte pas d'annotation @Transactional :
 *   - En cas de succès : aucune écriture base, aucune transaction nécessaire.
 *   - En cas d'échec  : délègue la persistance à FailedPaymentRecorder
 *     qui ouvre sa propre transaction REQUIRES_NEW.
 *
 * La méthode ne persiste jamais un Payment SUCCESS directement.
 * C'est EnrollmentService qui crée Payment SUCCESS dans sa transaction T1 (D-08).
 */
public interface PaymentSimulationService {

    /**
     * Simule un paiement pour un cours payant.
     *
     * Mode SUCCESS (défaut) : retourne PaymentSimulationResult(success=true)
     *   sans aucune écriture en base.
     *
     * Mode FAILURE : persiste Payment FAILED via FailedPaymentRecorder
     *   (transaction REQUIRES_NEW indépendante), puis retourne
     *   PaymentSimulationResult(success=false).
     *
     * Le mode est configurable via enrollment.payment.simulation.mode
     * dans application.properties (P-03).
     *
     * @param learnerId      identifiant de l'apprenant
     * @param courseId       identifiant du cours
     * @param originalAmount prix brut du cours
     * @param discountAmount réduction appliquée (BigDecimal.ZERO si aucun coupon)
     * @param finalAmount    montant final après réduction
     * @param couponCode     code du coupon utilisé (nullable)
     * @return résultat de la simulation
     */
    PaymentSimulationResult simulate(UUID learnerId, String courseId,
                                      BigDecimal originalAmount,
                                      BigDecimal discountAmount,
                                      BigDecimal finalAmount,
                                      String couponCode);
}
