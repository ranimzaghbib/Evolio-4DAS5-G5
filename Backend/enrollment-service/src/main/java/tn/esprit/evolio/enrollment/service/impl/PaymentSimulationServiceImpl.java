package tn.esprit.evolio.enrollment.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.evolio.enrollment.service.FailedPaymentRecorder;
import tn.esprit.evolio.enrollment.service.PaymentSimulationResult;
import tn.esprit.evolio.enrollment.service.PaymentSimulationService;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Implémentation de PaymentSimulationService.
 *
 * Mode configurable via enrollment.payment.simulation.mode (P-03) :
 *   SUCCESS (défaut) : simulation toujours réussie, aucune écriture base.
 *   FAILURE          : simulation toujours échouée, Payment FAILED persisté
 *                      via FailedPaymentRecorder (REQUIRES_NEW).
 *
 * Pas d'annotation @Transactional sur simulate() :
 *   - Mode SUCCESS : aucune opération de base.
 *   - Mode FAILURE : FailedPaymentRecorder ouvre sa propre T2.
 *     L'appel passe par le proxy Spring car FailedPaymentRecorder est
 *     un bean distinct (P-01) — REQUIRES_NEW est garanti.
 */
@Service
public class PaymentSimulationServiceImpl implements PaymentSimulationService {

    private static final String MODE_SUCCESS = "SUCCESS";
    private static final String MODE_FAILURE = "FAILURE";

    @Value("${enrollment.payment.simulation.mode:SUCCESS}")
    private String simulationMode;

    private final FailedPaymentRecorder failedPaymentRecorder;

    public PaymentSimulationServiceImpl(FailedPaymentRecorder failedPaymentRecorder) {
        this.failedPaymentRecorder = failedPaymentRecorder;
    }

    @Override
    public PaymentSimulationResult simulate(UUID learnerId, String courseId,
                                             BigDecimal originalAmount,
                                             BigDecimal discountAmount,
                                             BigDecimal finalAmount,
                                             String couponCode) {
        if (MODE_FAILURE.equalsIgnoreCase(simulationMode)) {
            failedPaymentRecorder.record(
                    learnerId, courseId,
                    originalAmount, discountAmount, finalAmount,
                    couponCode
            );
            return new PaymentSimulationResult(
                    false, originalAmount, discountAmount, finalAmount, couponCode);
        }

        return new PaymentSimulationResult(
                true, originalAmount, discountAmount, finalAmount, couponCode);
    }
}
