package tn.esprit.evolio.enrollment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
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
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;
import tn.esprit.evolio.enrollment.exception.EnrollmentAlreadyActiveException;
import tn.esprit.evolio.enrollment.exception.EnrollmentNotFoundException;
import tn.esprit.evolio.enrollment.exception.InvalidEnrollmentStatusException;
import tn.esprit.evolio.enrollment.exception.PaymentFailedException;
import tn.esprit.evolio.enrollment.repository.EnrollmentRepository;
import tn.esprit.evolio.enrollment.repository.PaymentRepository;
import tn.esprit.evolio.enrollment.repository.ProgressRepository;
import tn.esprit.evolio.enrollment.service.impl.EnrollmentServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires d'EnrollmentServiceImpl.
 *
 * Stratégie : tests unitaires purs avec Mockito.
 * Toutes les dépendances sont mockées — aucune base de données, aucun contexte Spring.
 * Les annotations @Transactional ne sont pas vérifiées dans ces tests.
 *
 * Problème des IDs :
 * L'entité Enrollment.id est un champ privé généré par JPA (GenerationType.UUID).
 * Dans les tests, save() est mocké et ne déclenche pas la génération d'UUID.
 * ReflectionTestUtils.setField() est utilisé pour injecter un UUID fixe dans les
 * objets retournés par les mocks, afin de simuler l'état post-persistance.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EnrollmentServiceImpl — Tests unitaires")
class EnrollmentServiceImplTest {

    // -------------------------------------------------------------------------
    // Mocks
    // -------------------------------------------------------------------------

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private ProgressRepository progressRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CourseClient courseClient;
    @Mock private PaymentSimulationService paymentSimulationService;
    @Mock private CouponService couponService;

    @InjectMocks
    private EnrollmentServiceImpl service;

    // -------------------------------------------------------------------------
    // Données de test partagées
    // -------------------------------------------------------------------------

    private static final UUID LEARNER_ID  = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID COURSE_ID   = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID ENROLLMENT_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final BigDecimal PRICE = new BigDecimal("99.99");
    private static final String COUPON_CODE = "PROMO10";

    private CourseInfo freeCourse;
    private CourseInfo paidCourse;
    private EnrollmentRequest freeRequest;
    private EnrollmentRequest paidRequest;
    private EnrollmentRequest paidRequestWithCoupon;

    @BeforeEach
    void setUp() {
        freeCourse = new CourseInfo(COURSE_ID, "Introduction à la programmation",
                BigDecimal.ZERO, true);
        paidCourse = new CourseInfo(COURSE_ID, "Spring Boot avancé", PRICE, false);

        freeRequest         = new EnrollmentRequest(LEARNER_ID, COURSE_ID, null);
        paidRequest         = new EnrollmentRequest(LEARNER_ID, COURSE_ID, null);
        paidRequestWithCoupon = new EnrollmentRequest(LEARNER_ID, COURSE_ID, COUPON_CODE);
    }

    // =========================================================================
    // Méthode utilitaire : crée un Enrollment avec un UUID fixe
    // =========================================================================

    /**
     * Construit un Enrollment et lui injecte un UUID fixe via réflexion,
     * simulant l'état post-persistance JPA.
     */
    private Enrollment enrollmentWithId(UUID id, EnrollmentStatus status) {
        Enrollment e = new Enrollment(LEARNER_ID, COURSE_ID, "Titre test", status,
                LocalDateTime.now());
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    /**
     * Construit un Progress lié à un Enrollment et lui injecte un UUID fixe.
     */
    private Progress progressWithId(UUID id, Enrollment enrollment) {
        Progress p = new Progress(enrollment, LocalDateTime.now());
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    // =========================================================================
    // createEnrollment — cours gratuit
    // =========================================================================

    @Nested
    @DisplayName("createEnrollment — cours gratuit")
    class CreateFreeEnrollment {

        @Test
        @DisplayName("CE-01 : cours gratuit, première inscription → Enrollment ACTIVE + Progress à 0 %, aucun Payment")
        void createEnrollment_freeCourse_createsEnrollmentAndProgressWithoutPayment() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            EnrollmentResponse response = service.createEnrollment(freeRequest);

            // THEN
            assertThat(response).isNotNull();
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            assertThat(response.getCourseTitle()).isEqualTo("Introduction à la programmation");
            assertThat(response.getCompletionPercentage()).isEqualTo(0);

            verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
            verify(progressRepository, times(1)).save(any(Progress.class));
            verify(paymentRepository, never()).save(any(Payment.class));
            verify(paymentSimulationService, never()).simulate(
                    any(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("CE-02 : cours inexistant → CourseNotFoundException")
        void createEnrollment_unknownCourse_throwsCourseNotFoundException() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID))
                    .thenThrow(new CourseNotFoundException(COURSE_ID));

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(freeRequest))
                    .isInstanceOf(CourseNotFoundException.class);

            verify(enrollmentRepository, never()).save(any());
            verify(progressRepository, never()).save(any());
        }

        @Test
        @DisplayName("CE-03 : inscription ACTIVE existante → EnrollmentAlreadyActiveException")
        void createEnrollment_activeEnrollmentExists_throwsAlreadyActiveException() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(true);

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(freeRequest))
                    .isInstanceOf(EnrollmentAlreadyActiveException.class);

            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("CE-04 : inscription COMPLETED existante → EnrollmentAlreadyActiveException")
        void createEnrollment_completedEnrollmentExists_throwsAlreadyActiveException() {
            // GIVEN — même comportement que CE-03 : existsByLearnerIdAndCourseIdAndStatusIn
            // inclut ACTIVE et COMPLETED dans la même vérification (RG-01)
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(true);

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(freeRequest))
                    .isInstanceOf(EnrollmentAlreadyActiveException.class);
        }

        @Test
        @DisplayName("CE-05 : réinscription après CANCELLED → nouvelle inscription créée")
        void createEnrollment_afterCancelled_createsNewEnrollment() {
            // GIVEN — existsByLearnerIdAndCourseIdAndStatusIn retourne false
            // (CANCELLED n'est pas dans la liste ACTIVE/COMPLETED)
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            EnrollmentResponse response = service.createEnrollment(freeRequest);

            // THEN
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
        }
    }

    // =========================================================================
    // createEnrollment — cours payant sans coupon
    // =========================================================================

    @Nested
    @DisplayName("createEnrollment — cours payant sans coupon")
    class CreatePaidEnrollmentNoCoupon {

        private PaymentSimulationResult successResult;
        private PaymentSimulationResult failureResult;

        @BeforeEach
        void setUpPaid() {
            successResult = new PaymentSimulationResult(
                    true, PRICE, BigDecimal.ZERO, PRICE, null);
            failureResult = new PaymentSimulationResult(
                    false, PRICE, BigDecimal.ZERO, PRICE, null);
        }

        @Test
        @DisplayName("CP-01 : simulation SUCCESS → Enrollment ACTIVE + Progress + Payment SUCCESS créés")
        void createEnrollment_paidCourse_simulationSuccess_createsAllEntities() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(paidCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(paymentSimulationService.simulate(
                    eq(LEARNER_ID), eq(COURSE_ID), eq(PRICE),
                    eq(BigDecimal.ZERO), eq(PRICE), eq(null)))
                    .thenReturn(successResult);
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class))).thenAnswer(inv -> inv.getArgument(0));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            EnrollmentResponse response = service.createEnrollment(paidRequest);

            // THEN
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            assertThat(response.getCompletionPercentage()).isEqualTo(0);

            verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
            verify(progressRepository, times(1)).save(any(Progress.class));

            ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepository, times(1)).save(paymentCaptor.capture());
            Payment savedPayment = paymentCaptor.getValue();
            assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
            assertThat(savedPayment.getOriginalAmount()).isEqualByComparingTo(PRICE);
            assertThat(savedPayment.getDiscountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(savedPayment.getFinalAmount()).isEqualByComparingTo(PRICE);
        }

        @Test
        @DisplayName("CP-02 : simulation FAILED → PaymentFailedException, aucun Enrollment ni Progress créé")
        void createEnrollment_paidCourse_simulationFailed_throwsPaymentFailedException() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(paidCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(paymentSimulationService.simulate(
                    eq(LEARNER_ID), eq(COURSE_ID), eq(PRICE),
                    eq(BigDecimal.ZERO), eq(PRICE), eq(null)))
                    .thenReturn(failureResult);

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(paidRequest))
                    .isInstanceOf(PaymentFailedException.class);

            verify(enrollmentRepository, never()).save(any(Enrollment.class));
            verify(progressRepository, never()).save(any(Progress.class));
            verify(paymentRepository, never()).save(any(Payment.class));
        }
    }

    // =========================================================================
    // createEnrollment — cours payant avec coupon
    // =========================================================================

    @Nested
    @DisplayName("createEnrollment — cours payant avec coupon")
    class CreatePaidEnrollmentWithCoupon {

        private static final BigDecimal DISCOUNT  = new BigDecimal("10.00");
        private static final BigDecimal FINAL_AMT = new BigDecimal("89.99");

        @Test
        @DisplayName("CC-01 : coupon valide + simulation SUCCESS → réduction appliquée, commitCouponUsage appelé")
        void createEnrollment_validCoupon_simulationSuccess_appliesCouponAndCreatesUsage() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(paidCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(couponService.lockAndCalculateDiscount(
                    eq(COUPON_CODE), eq(LEARNER_ID), eq(PRICE)))
                    .thenReturn(DISCOUNT);
            when(paymentSimulationService.simulate(
                    eq(LEARNER_ID), eq(COURSE_ID), eq(PRICE),
                    eq(DISCOUNT), eq(FINAL_AMT), eq(COUPON_CODE)))
                    .thenReturn(new PaymentSimulationResult(
                            true, PRICE, DISCOUNT, FINAL_AMT, COUPON_CODE));
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class))).thenAnswer(inv -> inv.getArgument(0));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            EnrollmentResponse response = service.createEnrollment(paidRequestWithCoupon);

            // THEN
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);

            ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getDiscountAmount()).isEqualByComparingTo(DISCOUNT);
            assertThat(captor.getValue().getFinalAmount()).isEqualByComparingTo(FINAL_AMT);
            assertThat(captor.getValue().getCouponCode()).isEqualTo(COUPON_CODE);

            // commitCouponUsage doit être appelé après succès du paiement
            verify(couponService, times(1)).commitCouponUsage(
                    eq(COUPON_CODE), eq(LEARNER_ID), any(Enrollment.class));
        }

        @Test
        @DisplayName("CC-02 : coupon invalide → exception levée, simulation non déclenchée")
        void createEnrollment_invalidCoupon_throwsException_noSimulation() {
            // GIVEN — lockAndCalculateDiscount lève une exception métier quelconque
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(paidCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(couponService.lockAndCalculateDiscount(
                    eq(COUPON_CODE), eq(LEARNER_ID), eq(PRICE)))
                    .thenThrow(new RuntimeException("Coupon invalide"));

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(paidRequestWithCoupon))
                    .isInstanceOf(RuntimeException.class);

            verify(paymentSimulationService, never()).simulate(
                    any(), any(), any(), any(), any(), any());
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("CC-03 : coupon présent + simulation FAILED → commitCouponUsage jamais appelé")
        void createEnrollment_couponPresent_simulationFailed_couponUsageNotCommitted() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(paidCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(couponService.lockAndCalculateDiscount(
                    eq(COUPON_CODE), eq(LEARNER_ID), eq(PRICE)))
                    .thenReturn(DISCOUNT);
            when(paymentSimulationService.simulate(
                    eq(LEARNER_ID), eq(COURSE_ID), eq(PRICE),
                    eq(DISCOUNT), eq(FINAL_AMT), eq(COUPON_CODE)))
                    .thenReturn(new PaymentSimulationResult(
                            false, PRICE, DISCOUNT, FINAL_AMT, COUPON_CODE));

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(paidRequestWithCoupon))
                    .isInstanceOf(PaymentFailedException.class);

            // commitCouponUsage ne doit jamais être appelé si le paiement échoue
            verify(couponService, never()).commitCouponUsage(any(), any(), any());
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }
    }

    // =========================================================================
    // getEnrollment
    // =========================================================================

    @Nested
    @DisplayName("getEnrollment")
    class GetEnrollment {

        @Test
        @DisplayName("GE-01 : ID existant → retourne EnrollmentResponse avec données Enrollment + Progress")
        void getEnrollment_existingId_returnsEnrollmentResponse() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress progress = progressWithId(UUID.randomUUID(), enrollment);

            when(enrollmentRepository.findById(ENROLLMENT_ID))
                    .thenReturn(Optional.of(enrollment));
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN
            EnrollmentResponse response = service.getEnrollment(ENROLLMENT_ID);

            // THEN
            assertThat(response).isNotNull();
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            assertThat(response.getCompletionPercentage()).isEqualTo(0);
        }

        @Test
        @DisplayName("GE-02 : ID inexistant → EnrollmentNotFoundException")
        void getEnrollment_unknownId_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.getEnrollment(ENROLLMENT_ID))
                    .isInstanceOf(EnrollmentNotFoundException.class);
        }
    }

    // =========================================================================
    // getEnrollmentsByLearner
    // =========================================================================

    @Nested
    @DisplayName("getEnrollmentsByLearner")
    class GetEnrollmentsByLearner {

        @Test
        @DisplayName("GL-01 : apprenant avec 2 inscriptions → 2 résumés, findByEnrollmentIdIn appelé une seule fois")
        void getEnrollmentsByLearner_twoEnrollments_returnsTwoSummaries_singleBatchQuery() {
            // GIVEN
            UUID id1 = UUID.randomUUID();
            UUID id2 = UUID.randomUUID();
            Enrollment e1 = enrollmentWithId(id1, EnrollmentStatus.ACTIVE);
            Enrollment e2 = enrollmentWithId(id2, EnrollmentStatus.COMPLETED);
            Progress p1 = progressWithId(UUID.randomUUID(), e1);
            Progress p2 = progressWithId(UUID.randomUUID(), e2);

            when(enrollmentRepository.findByLearnerId(LEARNER_ID)).thenReturn(List.of(e1, e2));
            when(progressRepository.findByEnrollmentIdIn(anyList())).thenReturn(List.of(p1, p2));

            // WHEN
            List<EnrollmentSummaryResponse> result = service.getEnrollmentsByLearner(LEARNER_ID);

            // THEN
            assertThat(result).hasSize(2);
            // findByEnrollmentIdIn appelé une seule fois : pas de N+1
            verify(progressRepository, times(1)).findByEnrollmentIdIn(anyList());
            // findByEnrollmentId (unitaire) jamais appelé
            verify(progressRepository, never()).findByEnrollmentId(any());
        }

        @Test
        @DisplayName("GL-02 : apprenant sans inscription → liste vide, findByEnrollmentIdIn jamais appelé")
        void getEnrollmentsByLearner_noEnrollments_returnsEmptyList_noProgressQuery() {
            // GIVEN
            when(enrollmentRepository.findByLearnerId(LEARNER_ID)).thenReturn(List.of());

            // WHEN
            List<EnrollmentSummaryResponse> result = service.getEnrollmentsByLearner(LEARNER_ID);

            // THEN
            assertThat(result).isEmpty();
            verify(progressRepository, never()).findByEnrollmentIdIn(anyList());
        }
    }

    // =========================================================================
    // getEnrollmentsByLearnerAndStatus
    // =========================================================================

    @Nested
    @DisplayName("getEnrollmentsByLearnerAndStatus")
    class GetEnrollmentsByLearnerAndStatus {

        @Test
        @DisplayName("GS-01 : filtre par ACTIVE → findByLearnerIdAndStatus appelé avec le bon statut")
        void getEnrollmentsByLearnerAndStatus_activeStatus_callsRepositoryWithCorrectStatus() {
            // GIVEN
            Enrollment e = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress p = progressWithId(UUID.randomUUID(), e);

            when(enrollmentRepository.findByLearnerIdAndStatus(LEARNER_ID, EnrollmentStatus.ACTIVE))
                    .thenReturn(List.of(e));
            when(progressRepository.findByEnrollmentIdIn(anyList())).thenReturn(List.of(p));

            // WHEN
            List<EnrollmentSummaryResponse> result =
                    service.getEnrollmentsByLearnerAndStatus(LEARNER_ID, EnrollmentStatus.ACTIVE);

            // THEN
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            verify(enrollmentRepository, times(1))
                    .findByLearnerIdAndStatus(LEARNER_ID, EnrollmentStatus.ACTIVE);
        }

        @Test
        @DisplayName("GS-02 : aucune inscription pour ce statut → liste vide")
        void getEnrollmentsByLearnerAndStatus_noMatch_returnsEmptyList() {
            // GIVEN
            when(enrollmentRepository.findByLearnerIdAndStatus(
                    LEARNER_ID, EnrollmentStatus.COMPLETED)).thenReturn(List.of());

            // WHEN
            List<EnrollmentSummaryResponse> result =
                    service.getEnrollmentsByLearnerAndStatus(LEARNER_ID, EnrollmentStatus.COMPLETED);

            // THEN
            assertThat(result).isEmpty();
            verify(progressRepository, never()).findByEnrollmentIdIn(anyList());
        }
    }

    // =========================================================================
    // cancelEnrollment
    // =========================================================================

    @Nested
    @DisplayName("cancelEnrollment")
    class CancelEnrollment {

        @Test
        @DisplayName("CA-01 : inscription ACTIVE → statut CANCELLED, cancelledAt renseigné, save appelé")
        void cancelEnrollment_activeEnrollment_setsStatusToCancelled() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.cancelEnrollment(ENROLLMENT_ID);

            // THEN
            ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
            verify(enrollmentRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);
            assertThat(captor.getValue().getCancelledAt()).isNotNull();
        }

        @Test
        @DisplayName("CA-02 : inscription COMPLETED → InvalidEnrollmentStatusException, aucun save")
        void cancelEnrollment_completedEnrollment_throwsInvalidStatusException() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.COMPLETED);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

            // WHEN / THEN
            assertThatThrownBy(() -> service.cancelEnrollment(ENROLLMENT_ID))
                    .isInstanceOf(InvalidEnrollmentStatusException.class);
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("CA-03 : inscription CANCELLED → InvalidEnrollmentStatusException, aucun save")
        void cancelEnrollment_cancelledEnrollment_throwsInvalidStatusException() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.CANCELLED);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

            // WHEN / THEN
            assertThatThrownBy(() -> service.cancelEnrollment(ENROLLMENT_ID))
                    .isInstanceOf(InvalidEnrollmentStatusException.class);
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("CA-04 : ID inexistant → EnrollmentNotFoundException")
        void cancelEnrollment_unknownId_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.cancelEnrollment(ENROLLMENT_ID))
                    .isInstanceOf(EnrollmentNotFoundException.class);
        }
    }

    // =========================================================================
    // checkAccess
    // =========================================================================

    @Nested
    @DisplayName("checkAccess")
    class CheckAccess {

        @Test
        @DisplayName("CH-01 : statut ACTIVE → accessGranted = true")
        void checkAccess_activeStatus_accessGranted() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

            // WHEN
            AccessCheckResponse response = service.checkAccess(ENROLLMENT_ID);

            // THEN
            assertThat(response.isAccessGranted()).isTrue();
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            assertThat(response.getEnrollmentId()).isEqualTo(ENROLLMENT_ID);
        }

        @Test
        @DisplayName("CH-02 : statut COMPLETED → accessGranted = true")
        void checkAccess_completedStatus_accessGranted() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.COMPLETED);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

            // WHEN
            AccessCheckResponse response = service.checkAccess(ENROLLMENT_ID);

            // THEN
            assertThat(response.isAccessGranted()).isTrue();
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
        }

        @Test
        @DisplayName("CH-03 : statut CANCELLED → accessGranted = false")
        void checkAccess_cancelledStatus_accessDenied() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.CANCELLED);
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

            // WHEN
            AccessCheckResponse response = service.checkAccess(ENROLLMENT_ID);

            // THEN
            assertThat(response.isAccessGranted()).isFalse();
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);
        }

        @Test
        @DisplayName("CH-04 : ID inexistant → EnrollmentNotFoundException")
        void checkAccess_unknownId_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.checkAccess(ENROLLMENT_ID))
                    .isInstanceOf(EnrollmentNotFoundException.class);
        }
    }

    // =========================================================================
    // createEnrollment — coupon sur cours gratuit (nouvelle règle)
    // =========================================================================

    @Nested
    @DisplayName("createEnrollment — coupon refusé sur cours gratuit")
    class CouponOnFreeCourse {

        @Test
        @DisplayName("CF-01 : coupon fourni pour un cours gratuit → CouponNotApplicableException, aucun save")
        void createEnrollment_couponOnFreeCourse_throwsCouponNotApplicableException() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);

            EnrollmentRequest requestWithCoupon =
                    new EnrollmentRequest(LEARNER_ID, COURSE_ID, "EVOLIO2026");

            // WHEN / THEN
            assertThatThrownBy(() -> service.createEnrollment(requestWithCoupon))
                    .isInstanceOf(tn.esprit.evolio.enrollment.exception.CouponNotApplicableException.class)
                    .hasMessageContaining("EVOLIO2026")
                    .hasMessageContaining("gratuit");

            // Aucune écriture en base ne doit avoir eu lieu
            verify(enrollmentRepository, never()).save(any());
            verify(progressRepository,  never()).save(any());
            verify(paymentRepository,   never()).save(any());
            // Le service coupon ne doit pas être consulté
            verify(couponService, never()).lockAndCalculateDiscount(any(), any(), any());
        }

        @Test
        @DisplayName("CF-02 : coupon vide pour un cours gratuit → inscription ACTIVE normale (coupon ignoré)")
        void createEnrollment_emptyCouponOnFreeCourse_createsEnrollmentNormally() {
            // GIVEN — coupon = chaîne vide : équivaut à l'absence de coupon
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            EnrollmentRequest requestEmptyCoupon =
                    new EnrollmentRequest(LEARNER_ID, COURSE_ID, "   ");

            // WHEN — coupon = "   " (blank) → garde !couponCode.isBlank() non franchie
            // → parcours gratuit normal, aucune exception
            EnrollmentResponse response = service.createEnrollment(requestEmptyCoupon);

            // THEN
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
            verify(couponService, never()).lockAndCalculateDiscount(any(), any(), any());
        }

        @Test
        @DisplayName("CF-03 : null coupon pour un cours gratuit → inscription ACTIVE normale")
        void createEnrollment_nullCouponOnFreeCourse_createsEnrollmentNormally() {
            // GIVEN
            when(courseClient.getCourseInfo(COURSE_ID)).thenReturn(freeCourse);
            when(enrollmentRepository.existsByLearnerIdAndCourseIdAndStatusIn(
                    eq(LEARNER_ID), eq(COURSE_ID), anyList())).thenReturn(false);
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", ENROLLMENT_ID);
                return e;
            });
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            EnrollmentResponse response = service.createEnrollment(freeRequest); // couponCode = null

            // THEN
            assertThat(response.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            verify(couponService, never()).lockAndCalculateDiscount(any(), any(), any());
        }
    }
}
