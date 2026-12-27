package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée par EnrollmentService après qu'une simulation de paiement a échoué.
 * Retourne HTTP 402 Payment Required.
 *
 * Couvre les règles RG-04 et D-08.
 *
 * IMPORTANT — ordre des opérations garanti avant que cette exception soit levée :
 *   1. PaymentSimulationService a persisté Payment FAILED dans une transaction
 *      indépendante (@Transactional(REQUIRES_NEW)) qui a déjà été commitée.
 *   2. Payment FAILED est définitivement en base avec enrollmentId = NULL.
 *   3. EnrollmentService lève cette exception APRÈS le commit de la transaction
 *      indépendante.
 *   4. Aucun Enrollment ni Progress n'a été créé.
 *
 * GlobalExceptionHandler intercepte cette exception et retourne HTTP 402.
 * Le rollback éventuel de la transaction principale n'affecte pas Payment FAILED,
 * déjà commitée dans sa propre transaction.
 *
 * Utilisée par : EnrollmentService uniquement.
 */
public class PaymentFailedException extends RuntimeException {

    public PaymentFailedException(UUID courseId) {
        super("La simulation de paiement a échoué pour le cours " + courseId);
    }

    public PaymentFailedException(String message) {
        super(message);
    }
}
