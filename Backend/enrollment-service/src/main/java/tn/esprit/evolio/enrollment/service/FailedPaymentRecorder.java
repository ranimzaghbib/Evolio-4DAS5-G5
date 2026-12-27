package tn.esprit.evolio.enrollment.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.evolio.enrollment.domain.Payment;
import tn.esprit.evolio.enrollment.domain.enums.PaymentStatus;
import tn.esprit.evolio.enrollment.repository.PaymentRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Bean technique responsable de la persistance des paiements échoués
 * dans une transaction indépendante.
 *
 * Bean distinct de PaymentSimulationService pour garantir que l'appel
 * passe par le proxy Spring et que @Transactional(REQUIRES_NEW) est
 * effectivement respecté (P-01). L'auto-invocation dans la même classe
 * court-circuiterait le proxy.
 *
 * Déroulement :
 *   1. EnrollmentService démarre T1 (@Transactional REQUIRED).
 *   2. PaymentSimulationService.simulate() détecte un échec.
 *   3. PaymentSimulationService appelle FailedPaymentRecorder.record()
 *      via le proxy Spring.
 *   4. record() ouvre T2 (@Transactional REQUIRES_NEW), persiste
 *      Payment FAILED avec enrollmentId = NULL, et commite T2.
 *   5. Payment FAILED est définitivement en base, indépendamment
 *      du sort de T1.
 *   6. EnrollmentService lève PaymentFailedException.
 *   7. T1 est rollbackée — Enrollment et Progress non créés.
 */
@Component
public class FailedPaymentRecorder {

    private final PaymentRepository paymentRepository;

    public FailedPaymentRecorder(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /**
     * Persiste un Payment FAILED dans une transaction indépendante (REQUIRES_NEW).
     * enrollmentId est null conformément à la contrainte CHECK en base
     * (status='FAILED' AND enrollment_id IS NULL).
     *
     * @param learnerId      identifiant de l'apprenant
     * @param courseId       identifiant du cours
     * @param originalAmount prix brut du cours
     * @param discountAmount réduction appliquée (0.00 si aucun coupon)
     * @param finalAmount    montant simulé après réduction
     * @param couponCode     code du coupon utilisé (nullable)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID learnerId, String courseId,
                       BigDecimal originalAmount, BigDecimal discountAmount,
                       BigDecimal finalAmount, String couponCode) {
        Payment failed = new Payment(
                null,
                learnerId,
                courseId,
                originalAmount,
                discountAmount,
                finalAmount,
                PaymentStatus.FAILED,
                couponCode,
                LocalDateTime.now()
        );
        paymentRepository.save(failed);
    }
}
