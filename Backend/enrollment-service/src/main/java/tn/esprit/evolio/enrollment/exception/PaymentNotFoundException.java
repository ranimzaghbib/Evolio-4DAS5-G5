package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsqu'un paiement est introuvable par son identifiant.
 * Retourne HTTP 404 Not Found.
 *
 * Utilisée par : PaymentService.getPaymentById().
 */
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(UUID paymentId) {
        super("Paiement introuvable : " + paymentId);
    }
}
