package tn.esprit.evolio.enrollment.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.evolio.enrollment.client.CourseClient;
import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.Payment;
import tn.esprit.evolio.enrollment.domain.Progress;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.domain.enums.PaymentStatus;
import tn.esprit.evolio.enrollment.dto.request.EnrollmentRequest;
import tn.esprit.evolio.enrollment.dto.response.AccessCheckResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentSummaryResponse;
import tn.esprit.evolio.enrollment.exception.EnrollmentAlreadyActiveException;
import tn.esprit.evolio.enrollment.exception.EnrollmentNotFoundException;
import tn.esprit.evolio.enrollment.exception.InvalidEnrollmentStatusException;
import tn.esprit.evolio.enrollment.exception.PaymentFailedException;
import tn.esprit.evolio.enrollment.exception.CouponNotApplicableException;
import tn.esprit.evolio.enrollment.mapper.EnrollmentMapper;
import tn.esprit.evolio.enrollment.repository.EnrollmentRepository;
import tn.esprit.evolio.enrollment.repository.PaymentRepository;
import tn.esprit.evolio.enrollment.repository.ProgressRepository;
import tn.esprit.evolio.enrollment.service.CouponService;
import tn.esprit.evolio.enrollment.service.EnrollmentService;
import tn.esprit.evolio.enrollment.service.PaymentSimulationResult;
import tn.esprit.evolio.enrollment.service.PaymentSimulationService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implémentation de EnrollmentService.
 *
 * Orchestre le cycle de vie complet d'une inscription.
 * Applique les règles RG-01 à RG-04, RG-15 et D-08.
 *
 * Gestion transactionnelle T1/T2 :
 *
 *   T1 (@Transactional REQUIRED, portée : createEnrollment) :
 *     Cours gratuit    : Enrollment ACTIVE + Progress à 0 % créés dans T1.
 *     Cours payant OK  : Enrollment ACTIVE + Progress + Payment SUCCESS +
 *                        (CouponUsage si coupon) créés atomiquement dans T1.
 *     Cours payant KO  : PaymentFailedException lève le rollback de T1.
 *                        Enrollment, Progress et CouponUsage non créés.
 *
 *   T2 (REQUIRES_NEW, portée : FailedPaymentRecorder.record()) :
 *     Appelé via PaymentSimulationService uniquement en cas d'échec.
 *     Persiste Payment FAILED (enrollmentId = null) et commite T2 indépendamment.
 *     T2 est commitée avant que T1 ne soit rollbackée.
 *     Payment FAILED reste en base définitivement (D-08, RG-04).
 */
@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final ProgressRepository progressRepository;
    private final PaymentRepository paymentRepository;
    private final CourseClient courseClient;
    private final PaymentSimulationService paymentSimulationService;
    private final CouponService couponService;

    public EnrollmentServiceImpl(EnrollmentRepository enrollmentRepository,
                                  ProgressRepository progressRepository,
                                  PaymentRepository paymentRepository,
                                  CourseClient courseClient,
                                  PaymentSimulationService paymentSimulationService,
                                  CouponService couponService) {
        this.enrollmentRepository = enrollmentRepository;
        this.progressRepository = progressRepository;
        this.paymentRepository = paymentRepository;
        this.courseClient = courseClient;
        this.paymentSimulationService = paymentSimulationService;
        this.couponService = couponService;
    }

    // -------------------------------------------------------------------------
    // Méthodes publiques
    // -------------------------------------------------------------------------

    /**
     * Crée une inscription pour un apprenant à un cours.
     *
     * Déroulement :
     *   1. Récupère les informations du cours via CourseClient.
     *      Lève CourseNotFoundException si introuvable.
     *   2. Vérifie l'absence de doublon ACTIVE/COMPLETED (RG-01).
     *      Lève EnrollmentAlreadyActiveException si doublon.
     *   3. Délègue au parcours gratuit ou payant selon courseInfo.isFree().
     */
    @Override
    @Transactional
    public EnrollmentResponse createEnrollment(EnrollmentRequest request) {
        CourseInfo courseInfo = courseClient.getCourseInfo(request.getCourseId());

        boolean alreadyEnrolled = enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                request.getLearnerId(),
                request.getCourseId(),
                List.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED)
        );
        if (alreadyEnrolled) {
            throw new EnrollmentAlreadyActiveException(
                    request.getLearnerId(), request.getCourseId());
        }

        LocalDateTime now = LocalDateTime.now();

        // RG-new : un coupon ne peut être appliqué qu'à un cours payant.
        // Si le cours est gratuit et qu'un coupon est fourni, refuser immédiatement.
        if (courseInfo.isFree()
                && request.getCouponCode() != null
                && !request.getCouponCode().isBlank()) {
            throw new CouponNotApplicableException(request.getCouponCode().trim());
        }

        if (courseInfo.isFree()) {
            return createFreeEnrollment(courseInfo, request.getLearnerId(), now);
        } else {
            return createPaidEnrollment(
                    courseInfo, request.getLearnerId(), request.getCouponCode(), now);
        }
    }

    /**
     * Retourne le détail complet d'une inscription avec sa progression.
     * Charge Progress explicitement pour éviter tout accès LAZY non maîtrisé
     * dans EnrollmentMapper.toResponse().
     */
    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollment(UUID enrollmentId) {
        Enrollment enrollment = getEnrollmentOrThrow(enrollmentId);
        Progress progress = getProgressOrThrow(enrollment);
        return EnrollmentMapper.toResponse(enrollment, progress);
    }

    /**
     * Retourne la vue « Mes abonnements » pour un apprenant.
     *
     * Optimisation N+1 (C-04) : les Progress sont chargés en une seule requête
     * groupée (findByEnrollmentIdIn) puis indexés dans une Map pour une
     * résolution en O(1) lors du mapping. Total : 2 requêtes SQL.
     */
    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentSummaryResponse> getEnrollmentsByLearner(UUID learnerId) {
        List<Enrollment> enrollments = enrollmentRepository.findByLearnerId(learnerId);
        if (enrollments.isEmpty()) {
            return List.of();
        }
        Map<UUID, Progress> progressByEnrollmentId = buildProgressMap(enrollments);
        return enrollments.stream()
                .map(enrollment -> EnrollmentMapper.toSummaryResponse(
                        enrollment,
                        progressByEnrollmentId.get(enrollment.getId())))
                .collect(Collectors.toList());
    }

    /**
     * Retourne les inscriptions d'un apprenant filtrées par statut.
     * Utilisé par GET /api/enrollments?learnerId=&status=.
     *
     * Optimisation N+1 (C-05) : même stratégie que getEnrollmentsByLearner.
     */
    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentSummaryResponse> getEnrollmentsByLearnerAndStatus(
            UUID learnerId, EnrollmentStatus status) {
        List<Enrollment> enrollments =
                enrollmentRepository.findByLearnerIdAndStatus(learnerId, status);
        if (enrollments.isEmpty()) {
            return List.of();
        }
        Map<UUID, Progress> progressByEnrollmentId = buildProgressMap(enrollments);
        return enrollments.stream()
                .map(enrollment -> EnrollmentMapper.toSummaryResponse(
                        enrollment,
                        progressByEnrollmentId.get(enrollment.getId())))
                .collect(Collectors.toList());
    }

    /**
     * Annule une inscription ACTIVE.
     * Lève InvalidEnrollmentStatusException si l'inscription est
     * déjà CANCELLED ou COMPLETED (RG-15).
     * Renseigne cancelledAt. Aucune suppression physique (D-07).
     */
    @Override
    @Transactional
    public void cancelEnrollment(UUID enrollmentId) {
        Enrollment enrollment = getEnrollmentOrThrow(enrollmentId);
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new InvalidEnrollmentStatusException(
                    enrollmentId,
                    enrollment.getStatus(),
                    "annulation"
            );
        }
        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollment.setCancelledAt(LocalDateTime.now());
        enrollmentRepository.save(enrollment);
    }

    /**
     * Vérifie si l'apprenant a accès au cours associé à l'inscription.
     * accessGranted = true si statut ACTIVE ou COMPLETED.
     * La règle d'accès est évaluée ici et transmise au mapper (décision validée).
     */
    @Override
    @Transactional(readOnly = true)
    public AccessCheckResponse checkAccess(UUID enrollmentId) {
        Enrollment enrollment = getEnrollmentOrThrow(enrollmentId);
        boolean accessGranted = enrollment.getStatus() == EnrollmentStatus.ACTIVE
                || enrollment.getStatus() == EnrollmentStatus.COMPLETED;
        return EnrollmentMapper.toAccessCheckResponse(enrollment, accessGranted);
    }

    // -------------------------------------------------------------------------
    // Méthodes privées — parcours d'inscription
    // -------------------------------------------------------------------------

    /**
     * Parcours cours gratuit (RG-02).
     * Crée Enrollment ACTIVE + Progress à 0 % dans T1.
     * Aucun Payment créé (RG-02).
     */
    private EnrollmentResponse createFreeEnrollment(CourseInfo courseInfo,
                                                      UUID learnerId,
                                                      LocalDateTime now) {
        Enrollment enrollment = new Enrollment(
                learnerId,
                courseInfo.getCourseId(),
                courseInfo.getTitle(),
                EnrollmentStatus.ACTIVE,
                now
        );
        enrollmentRepository.save(enrollment);

        Progress progress = new Progress(enrollment, now);
        progressRepository.save(progress);

        return EnrollmentMapper.toResponse(enrollment, progress);
    }

    /**
     * Parcours cours payant (RG-03).
     *
     * Ordre strict des opérations dans T1 :
     *   a. Verrouillage et validation du coupon + calcul de la réduction (si coupon).
     *   b. Calcul du montant final.
     *   c. Simulation du paiement via PaymentSimulationService.
     *   d. Si échec : Payment FAILED déjà persisté dans T2 par FailedPaymentRecorder.
     *                 Lève PaymentFailedException → rollback T1.
     *   e. Si succès : crée Enrollment + Progress + Payment SUCCESS dans T1.
     *                  Enregistre CouponUsage et incrémente le compteur dans T1 (si coupon).
     *
     * couponCode nullable : si null, aucune réduction, aucun CouponUsage.
     */
    private EnrollmentResponse createPaidEnrollment(CourseInfo courseInfo,
                                                      UUID learnerId,
                                                      String couponCode,
                                                      LocalDateTime now) {
        BigDecimal originalAmount = courseInfo.getPrice();
        BigDecimal discountAmount = BigDecimal.ZERO;

        // Étape a — verrou + validation + calcul réduction (MANDATORY dans T1)
        if (couponCode != null && !couponCode.isBlank()) {
            discountAmount = couponService.lockAndCalculateDiscount(
                    couponCode, learnerId, originalAmount);
        }

        // Étape b — montant final (plancher à 0 — RG-08)
        BigDecimal finalAmount = originalAmount.subtract(discountAmount)
                .max(BigDecimal.ZERO);

        // Étape c — simulation de paiement
        // Mode SUCCESS : retourne result.success()=true, rien en base.
        // Mode FAILURE : persiste Payment FAILED dans T2 (REQUIRES_NEW),
        //                retourne result.success()=false.
        PaymentSimulationResult result = paymentSimulationService.simulate(
                learnerId,
                courseInfo.getCourseId(),
                originalAmount,
                discountAmount,
                finalAmount,
                couponCode != null && !couponCode.isBlank() ? couponCode : null
        );

        // Étape d — échec du paiement
        if (!result.success()) {
            // Payment FAILED déjà commitée dans T2.
            // Cette exception déclenche le rollback de T1.
            throw new PaymentFailedException(courseInfo.getCourseId());
        }

        // Étape e — succès : création atomique dans T1
        Enrollment enrollment = new Enrollment(
                learnerId,
                courseInfo.getCourseId(),
                courseInfo.getTitle(),
                EnrollmentStatus.ACTIVE,
                now
        );
        enrollmentRepository.save(enrollment);

        Progress progress = new Progress(enrollment, now);
        progressRepository.save(progress);

        Payment successPayment = new Payment(
                enrollment,
                learnerId,
                courseInfo.getCourseId(),
                originalAmount,
                discountAmount,
                finalAmount,
                PaymentStatus.SUCCESS,
                couponCode != null && !couponCode.isBlank() ? couponCode : null,
                now
        );
        paymentRepository.save(successPayment);

        // Étape e (suite) — enregistrement du coupon dans T1 (MANDATORY)
        if (couponCode != null && !couponCode.isBlank()) {
            couponService.commitCouponUsage(couponCode, learnerId, enrollment);
        }

        return EnrollmentMapper.toResponse(enrollment, progress);
    }

    // -------------------------------------------------------------------------
    // Méthodes privées — chargement sécurisé
    // -------------------------------------------------------------------------

    /**
     * Charge un Enrollment par son id ou lève EnrollmentNotFoundException.
     */
    private Enrollment getEnrollmentOrThrow(UUID enrollmentId) {
        return enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollmentId));
    }

    /**
     * Charge le Progress associé à un Enrollment ou lève EnrollmentNotFoundException.
     * Utilisé à la place de enrollment.getProgress() (relation LAZY).
     * La relation 1-to-1 garantit un seul Progress par inscription.
     */
    private Progress getProgressOrThrow(Enrollment enrollment) {
        return progressRepository.findByEnrollmentId(enrollment.getId())
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollment.getId()));
    }

    /**
     * Charge tous les Progress d'une liste d'enrollments en une seule requête SQL
     * (SELECT ... WHERE enrollment_id IN (...)) et les indexe par enrollmentId.
     *
     * Utilisé par getEnrollmentsByLearner et getEnrollmentsByLearnerAndStatus
     * pour résoudre le problème N+1 (C-04, C-05).
     *
     * La Map résultante permet une résolution O(1) par enrollment lors du mapping.
     * L'invariant 1-to-1 entre Enrollment et Progress garantit qu'une entrée
     * de la Map ne contient jamais null pour un enrollment valide.
     *
     * @param enrollments liste non vide d'enrollments (vérification préalable obligatoire)
     * @return Map indexée par enrollment.getId()
     */
    private Map<UUID, Progress> buildProgressMap(List<Enrollment> enrollments) {
        List<UUID> enrollmentIds = enrollments.stream()
                .map(Enrollment::getId)
                .collect(Collectors.toList());
        return progressRepository.findByEnrollmentIdIn(enrollmentIds)
                .stream()
                .collect(Collectors.toMap(
                        progress -> progress.getEnrollment().getId(),
                        Function.identity()
                ));
    }
}