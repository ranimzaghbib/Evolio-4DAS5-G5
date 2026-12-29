package tn.esprit.evolio.enrollment.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.evolio.enrollment.dto.response.PaymentResponse;
import tn.esprit.evolio.enrollment.exception.PaymentNotFoundException;
import tn.esprit.evolio.enrollment.mapper.PaymentMapper;
import tn.esprit.evolio.enrollment.repository.PaymentRepository;
import tn.esprit.evolio.enrollment.service.PaymentService;

import java.util.List;
import java.util.UUID;

/**
 * Implémentation de PaymentService.
 *
 * Strictement dédiée à la consultation des paiements simulés.
 * Aucune méthode de création, de modification ou de simulation n'est exposée.
 * La simulation reste interne à EnrollmentService (D-08).
 *
 * Réutilise PaymentRepository (findByLearnerIdOrderBySimulatedAtDesc, findById)
 * et PaymentMapper (toResponse, toResponseList).
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentServiceImpl(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /**
     * Retourne l'historique complet des transactions d'un apprenant,
     * SUCCESS et FAILED confondus, triés par date décroissante.
     * Les tentatives FAILED ont enrollmentId = null (D-02, RG-04).
     */
    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByLearner(UUID learnerId) {
        return PaymentMapper.toResponseList(
                paymentRepository.findByLearnerIdOrderBySimulatedAtDesc(learnerId)
        );
    }

    /**
     * Retourne le détail d'un paiement par son identifiant.
     * Lève PaymentNotFoundException si le paiement est introuvable.
     */
    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .map(PaymentMapper::toResponse)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }
}
