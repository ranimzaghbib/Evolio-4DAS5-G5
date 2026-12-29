package tn.esprit.evolio.enrollment.service;

import java.math.BigDecimal;

/**
 * Objet de transfert interne représentant le résultat d'une simulation de paiement.
 *
 * Utilisé exclusivement entre PaymentSimulationServiceImpl et EnrollmentServiceImpl.
 * N'est jamais exposé à l'API REST.
 *
 * Implémenté comme record Java 17 (P-02) : immuable, aucun setter.
 *
 * success = true  : simulation réussie, aucun Payment persisté dans T2.
 *                   EnrollmentService crée Payment SUCCESS dans T1.
 * success = false : simulation échouée, Payment FAILED déjà persisté dans T2
 *                   par FailedPaymentRecorder avant le retour de ce résultat.
 */
public record PaymentSimulationResult(
        boolean success,
        BigDecimal originalAmount,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String couponCode
) {
}
