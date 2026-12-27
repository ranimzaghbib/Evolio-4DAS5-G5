package tn.esprit.evolio.enrollment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.evolio.enrollment.dto.response.PaymentResponse;
import tn.esprit.evolio.enrollment.service.PaymentService;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST pour la consultation des paiements simulés.
 *
 * Expose uniquement des endpoints de lecture.
 * Aucun endpoint POST, PUT ou DELETE : la simulation de paiement
 * est interne au processus de création d'inscription dans EnrollmentService.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * Retourne l'historique des paiements simulés d'un apprenant.
     * Inclut les tentatives SUCCESS et FAILED.
     * Les FAILED ont enrollmentId = null (D-02, RG-04).
     * GET /api/payments?learnerId={learnerId}
     */
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getPaymentsByLearner(
            @RequestParam UUID learnerId) {
        return ResponseEntity.ok(paymentService.getPaymentsByLearner(learnerId));
    }

    /**
     * Retourne le détail d'un paiement par son identifiant.
     * GET /api/payments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable UUID id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }
}
