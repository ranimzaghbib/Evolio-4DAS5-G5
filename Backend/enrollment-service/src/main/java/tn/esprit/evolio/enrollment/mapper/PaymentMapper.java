package tn.esprit.evolio.enrollment.mapper;

import tn.esprit.evolio.enrollment.domain.Payment;
import tn.esprit.evolio.enrollment.dto.response.PaymentResponse;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Convertit l'entité Payment vers le DTO PaymentResponse.
 *
 * enrollmentId est nullable : payment.getEnrollment() est null
 * pour tout Payment FAILED (D-02, RG-04). La protection null
 * est appliquée systématiquement.
 */
public class PaymentMapper {

    private PaymentMapper() {
    }

    /**
     * Convertit un Payment vers PaymentResponse.
     * Utilisé par GET /api/payments?enrollmentId= et comme délégué de toResponseList.
     *
     * enrollmentId est null si payment.getEnrollment() est null (Payment FAILED).
     *
     * @param payment entité transaction simulée
     * @return DTO de réponse de transaction
     */
    public static PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getEnrollment() != null ? payment.getEnrollment().getId() : null,
                payment.getCourseId(),
                payment.getOriginalAmount(),
                payment.getDiscountAmount(),
                payment.getFinalAmount(),
                payment.getStatus(),
                payment.getCouponCode(),
                payment.getSimulatedAt()
        );
    }

    /**
     * Convertit une liste de Payment vers une liste de PaymentResponse.
     * Utilisé par GET /api/payments?learnerId= (historique complet).
     *
     * Délègue à toResponse pour chaque élément.
     * Retourne une liste vide si la liste d'entrée est vide.
     *
     * @param payments liste d'entités transactions simulées
     * @return liste de DTO de réponse
     */
    public static List<PaymentResponse> toResponseList(List<Payment> payments) {
        return payments.stream()
                .map(PaymentMapper::toResponse)
                .collect(Collectors.toList());
    }
}
