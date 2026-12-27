package tn.esprit.evolio.enrollment.exception;

/**
 * Levée par EnrollmentService après qu'une simulation de paiement a échoué.
 * Retourne HTTP 402 Payment Required.
 *
 * courseId est String pour accueillir les ObjectIds MongoDB.
 */
public class PaymentFailedException extends RuntimeException {

    public PaymentFailedException(String courseId) {
        super("La simulation de paiement a échoué pour le cours " + courseId);
    }
}
