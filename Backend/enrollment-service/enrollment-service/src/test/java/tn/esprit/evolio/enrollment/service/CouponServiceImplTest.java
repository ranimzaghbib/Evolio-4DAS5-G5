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
import tn.esprit.evolio.enrollment.domain.Coupon;
import tn.esprit.evolio.enrollment.domain.CouponUsage;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.dto.request.CouponRequest;
import tn.esprit.evolio.enrollment.dto.response.CouponResponse;
import tn.esprit.evolio.enrollment.exception.CouponAlreadyUsedException;
import tn.esprit.evolio.enrollment.exception.CouponExhaustedException;
import tn.esprit.evolio.enrollment.exception.CouponExpiredException;
import tn.esprit.evolio.enrollment.exception.CouponInactiveException;
import tn.esprit.evolio.enrollment.exception.CouponNotFoundException;
import tn.esprit.evolio.enrollment.repository.CouponRepository;
import tn.esprit.evolio.enrollment.repository.CouponUsageRepository;
import tn.esprit.evolio.enrollment.service.impl.CouponServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de CouponServiceImpl.
 *
 * Stratégie : Mockito pur, aucun contexte Spring, aucune base de données.
 *
 * Points importants sur le code testé :
 *
 * 1. normalizeCode() est privée mais ses effets sont observables :
 *    findByCode / findByCodeWithLock sont toujours appelés avec le code en MAJUSCULES.
 *
 * 2. lockAndCalculateDiscount() appelle findByCodeWithLock (verrou pessimiste),
 *    pas findByCode. Les mocks ciblent la bonne méthode.
 *
 * 3. validateCoupon() passe learnerId=null → assertCouponUsable ignore
 *    la vérification d'unicité par apprenant.
 *
 * 4. La validation @Min/@Max sur CouponRequest est Bean Validation :
 *    elle n'est PAS exécutée par le service. Les tests de refus de pourcentage
 *    invalide ne sont pas couverts ici (hors périmètre du service).
 *
 * 5. Coupon.id est un champ privé généré par JPA. ReflectionTestUtils.setField
 *    est utilisé pour injecter un UUID fixe là où coupon.getId() est appelé.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CouponServiceImpl — Tests unitaires")
class CouponServiceImplTest {

    // -------------------------------------------------------------------------
    // Mocks
    // -------------------------------------------------------------------------

    @Mock private CouponRepository couponRepository;
    @Mock private CouponUsageRepository couponUsageRepository;

    @InjectMocks
    private CouponServiceImpl service;

    // -------------------------------------------------------------------------
    // Données de test partagées
    // -------------------------------------------------------------------------

    private static final UUID COUPON_ID   = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID LEARNER_ID  = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ENROLLMENT_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    private static final String CODE_RAW        = "promo10";
    private static final String CODE_NORMALIZED = "PROMO10";
    private static final LocalDate FUTURE_DATE  = LocalDate.now().plusDays(30);
    private static final LocalDate TODAY        = LocalDate.now();
    private static final LocalDate PAST_DATE    = LocalDate.now().minusDays(1);

    // =========================================================================
    // Méthodes utilitaires
    // =========================================================================

    /**
     * Construit un Coupon actif avec un id fixe injecté via réflexion.
     * L'id est requis par assertCouponUsable → existsByCouponIdAndLearnerId(coupon.getId(), ...).
     */
    private Coupon activeCoupon(String code, int discount, LocalDate expiration,
                                 int maxUsages, int currentUsages) {
        Coupon c = new Coupon(code, discount, expiration, maxUsages);
        c.setCurrentUsages(currentUsages);
        ReflectionTestUtils.setField(c, "id", COUPON_ID);
        return c;
    }

    /**
     * Construit un Enrollment factice avec id injecté, pour commitCouponUsage.
     */
    private Enrollment enrollmentWithId(UUID id) {
        Enrollment e = new Enrollment(LEARNER_ID,
                UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                "Titre test", EnrollmentStatus.ACTIVE, LocalDateTime.now());
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    // =========================================================================
    // createCoupon
    // =========================================================================

    @Nested
    @DisplayName("createCoupon")
    class CreateCoupon {

        @Test
        @DisplayName("CR-01 : création d'un coupon valide → coupon sauvegardé et CouponResponse retourné")
        void createCoupon_validRequest_savesCouponAndReturnsResponse() {
            // GIVEN
            CouponRequest request = new CouponRequest(CODE_RAW, 10, FUTURE_DATE, 5);
            when(couponRepository.save(any(Coupon.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            CouponResponse response = service.createCoupon(request);

            // THEN
            assertThat(response).isNotNull();
            // CouponMapper.toEntity appelle new Coupon(code, discount, expiration, maxUsages)
            // Le code n'est pas encore normalisé ici (normalisation par @PrePersist JPA, non mocké)
            assertThat(response.getDiscountPercentage()).isEqualTo(10);
            assertThat(response.getMaxUsages()).isEqualTo(5);
            assertThat(response.getCurrentUsages()).isEqualTo(0);
            assertThat(response.getActive()).isTrue();

            verify(couponRepository, times(1)).save(any(Coupon.class));
        }

        @Test
        @DisplayName("CR-02 : createCoupon initialise currentUsages à 0 et active à true")
        void createCoupon_initialStateIsZeroUsagesAndActive() {
            // GIVEN
            CouponRequest request = new CouponRequest("NEWCODE", 20, FUTURE_DATE, 10);
            when(couponRepository.save(any(Coupon.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            CouponResponse response = service.createCoupon(request);

            // THEN — le constructeur Coupon initialise currentUsages=0 et active=true
            assertThat(response.getCurrentUsages()).isEqualTo(0);
            assertThat(response.getActive()).isTrue();
        }
    }

    // =========================================================================
    // getCouponByCode — consultation sans validation métier
    // =========================================================================

    @Nested
    @DisplayName("getCouponByCode")
    class GetCouponByCode {

        @Test
        @DisplayName("GB-01 : code normalisé avant recherche → findByCode appelé avec MAJUSCULES")
        void getCouponByCode_normalizesCodeBeforeSearch() {
            // GIVEN — le service doit normaliser "promo10" en "PROMO10" avant findByCode
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN
            CouponResponse response = service.getCouponByCode(CODE_RAW);

            // THEN
            assertThat(response).isNotNull();
            verify(couponRepository, times(1)).findByCode(CODE_NORMALIZED);
            // findByCode ne doit jamais être appelé avec le code non normalisé
            verify(couponRepository, never()).findByCode(CODE_RAW);
        }

        @Test
        @DisplayName("GB-02 : normalisation des espaces et de la casse")
        void getCouponByCode_trimsAndUppercases() {
            // GIVEN — code avec espaces et casse mixte
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN
            service.getCouponByCode("  Promo10  ");

            // THEN
            verify(couponRepository, times(1)).findByCode(CODE_NORMALIZED);
        }

        @Test
        @DisplayName("GB-03 : coupon existant → retourne CouponResponse avec les bonnes données")
        void getCouponByCode_existingCoupon_returnsCouponResponse() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 15, FUTURE_DATE, 10, 3);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN
            CouponResponse response = service.getCouponByCode(CODE_NORMALIZED);

            // THEN
            assertThat(response.getDiscountPercentage()).isEqualTo(15);
            assertThat(response.getCurrentUsages()).isEqualTo(3);
            assertThat(response.getMaxUsages()).isEqualTo(10);
            assertThat(response.getActive()).isTrue();
        }

        @Test
        @DisplayName("GB-04 : getCouponByCode retourne un coupon inactif sans lever d'exception (pas de validation métier)")
        void getCouponByCode_inactiveCoupon_returnsResponseWithoutException() {
            // GIVEN — getCouponByCode ne valide pas l'état actif, contrairement à validateCoupon
            Coupon inactiveCoupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            inactiveCoupon.setActive(false);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(inactiveCoupon));

            // WHEN
            CouponResponse response = service.getCouponByCode(CODE_NORMALIZED);

            // THEN — pas d'exception, le coupon est retourné tel quel
            assertThat(response.getActive()).isFalse();
        }

        @Test
        @DisplayName("GB-05 : coupon inexistant → CouponNotFoundException")
        void getCouponByCode_notFound_throwsCouponNotFoundException() {
            // GIVEN
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.getCouponByCode(CODE_NORMALIZED))
                    .isInstanceOf(CouponNotFoundException.class);
        }
    }

    // =========================================================================
    // getAllCoupons
    // =========================================================================

    @Nested
    @DisplayName("getAllCoupons")
    class GetAllCoupons {

        @Test
        @DisplayName("GA-01 : deux coupons en base → liste de deux CouponResponse")
        void getAllCoupons_twoCoupons_returnsTwoResponses() {
            // GIVEN
            Coupon c1 = activeCoupon("PROMO10", 10, FUTURE_DATE, 5, 0);
            Coupon c2 = activeCoupon("SUMMER20", 20, FUTURE_DATE, 10, 2);
            when(couponRepository.findAll()).thenReturn(List.of(c1, c2));

            // WHEN
            List<CouponResponse> responses = service.getAllCoupons();

            // THEN
            assertThat(responses).hasSize(2);
            verify(couponRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("GA-02 : aucun coupon → liste vide")
        void getAllCoupons_noCoupons_returnsEmptyList() {
            // GIVEN
            when(couponRepository.findAll()).thenReturn(List.of());

            // WHEN
            List<CouponResponse> responses = service.getAllCoupons();

            // THEN
            assertThat(responses).isEmpty();
        }
    }

    // =========================================================================
    // deactivateCoupon
    // =========================================================================

    @Nested
    @DisplayName("deactivateCoupon")
    class DeactivateCoupon {

        @Test
        @DisplayName("DA-01 : coupon existant → active passe à false, save appelé")
        void deactivateCoupon_existingCoupon_setsActiveToFalse() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.deactivateCoupon(CODE_NORMALIZED);

            // THEN
            ArgumentCaptor<Coupon> captor = ArgumentCaptor.forClass(Coupon.class);
            verify(couponRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getActive()).isFalse();
        }

        @Test
        @DisplayName("DA-02 : coupon inexistant → CouponNotFoundException, aucun save")
        void deactivateCoupon_notFound_throwsCouponNotFoundException() {
            // GIVEN
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.deactivateCoupon(CODE_NORMALIZED))
                    .isInstanceOf(CouponNotFoundException.class);

            verify(couponRepository, never()).save(any());
        }

        @Test
        @DisplayName("DA-03 : code normalisé avant recherche de désactivation")
        void deactivateCoupon_normalizesCodeBeforeSearch() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.deactivateCoupon("  promo10  ");

            // THEN
            verify(couponRepository, times(1)).findByCode(CODE_NORMALIZED);
        }
    }

    // =========================================================================
    // validateCoupon — règles métier RG-05, RG-06, inactif
    // (learnerId = null : RG-07 ignorée dans validateCoupon)
    // =========================================================================

    @Nested
    @DisplayName("validateCoupon — règles métier")
    class ValidateCoupon {

        @Test
        @DisplayName("VC-01 : coupon valide → retourne CouponResponse sans exception")
        void validateCoupon_validCoupon_returnsResponse() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN
            CouponResponse response = service.validateCoupon(CODE_NORMALIZED);

            // THEN
            assertThat(response).isNotNull();
            assertThat(response.getDiscountPercentage()).isEqualTo(10);
        }

        @Test
        @DisplayName("VC-02 : date d'expiration = aujourd'hui → coupon valide (date inclusive RG-05)")
        void validateCoupon_expirationToday_isValid() {
            // GIVEN — today.isBefore(today) == false → coupon valide
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, TODAY, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN — aucune exception
            CouponResponse response = service.validateCoupon(CODE_NORMALIZED);
            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("VC-03 : coupon expiré (date passée) → CouponExpiredException (RG-05)")
        void validateCoupon_expiredCoupon_throwsCouponExpiredException() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, PAST_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN
            assertThatThrownBy(() -> service.validateCoupon(CODE_NORMALIZED))
                    .isInstanceOf(CouponExpiredException.class);
        }

        @Test
        @DisplayName("VC-04 : coupon inactif → CouponInactiveException (vérifié en premier)")
        void validateCoupon_inactiveCoupon_throwsCouponInactiveException() {
            // GIVEN — active = false, mais aussi expiré : active est vérifié en premier
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, PAST_DATE, 5, 0);
            coupon.setActive(false);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN — CouponInactiveException, pas CouponExpiredException
            assertThatThrownBy(() -> service.validateCoupon(CODE_NORMALIZED))
                    .isInstanceOf(CouponInactiveException.class);
        }

        @Test
        @DisplayName("VC-05 : quota épuisé (currentUsages >= maxUsages) → CouponExhaustedException (RG-06)")
        void validateCoupon_exhaustedQuota_throwsCouponExhaustedException() {
            // GIVEN — currentUsages == maxUsages
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 5);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN
            assertThatThrownBy(() -> service.validateCoupon(CODE_NORMALIZED))
                    .isInstanceOf(CouponExhaustedException.class);
        }

        @Test
        @DisplayName("VC-06 : coupon inexistant → CouponNotFoundException")
        void validateCoupon_notFound_throwsCouponNotFoundException() {
            // GIVEN
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.validateCoupon(CODE_NORMALIZED))
                    .isInstanceOf(CouponNotFoundException.class);
        }

        @Test
        @DisplayName("VC-07 : validateCoupon ne vérifie pas l'unicité par apprenant (learnerId null)")
        void validateCoupon_doesNotCheckLearnerUniqueness() {
            // GIVEN — coupon valide, mais on vérifie que couponUsageRepository n'est PAS appelé
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCode(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN
            service.validateCoupon(CODE_NORMALIZED);

            // THEN — existsByCouponIdAndLearnerId jamais appelé dans validateCoupon
            verify(couponUsageRepository, never()).existsByCouponIdAndLearnerId(any(), any());
        }
    }

    // =========================================================================
    // lockAndCalculateDiscount — règles métier + calcul + RG-07
    // =========================================================================

    @Nested
    @DisplayName("lockAndCalculateDiscount")
    class LockAndCalculateDiscount {

        @Test
        @DisplayName("LC-01 : coupon valide, apprenant jamais utilisé → réduction calculée correctement")
        void lockAndCalculateDiscount_validCoupon_returnsCorrectDiscount() {
            // GIVEN — 10 % sur 100.00 = 10.00
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponUsageRepository.existsByCouponIdAndLearnerId(COUPON_ID, LEARNER_ID))
                    .thenReturn(false);

            // WHEN
            BigDecimal discount = service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00"));

            // THEN
            assertThat(discount).isEqualByComparingTo(new BigDecimal("10.00"));
        }

        @Test
        @DisplayName("LC-02 : calcul arrondi HALF_UP — 15 % sur 99.99 = 15.00")
        void lockAndCalculateDiscount_roundingHalfUp() {
            // GIVEN — 15 % sur 99.99 = 14.9985 → arrondi à 15.00 (HALF_UP)
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 15, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponUsageRepository.existsByCouponIdAndLearnerId(COUPON_ID, LEARNER_ID))
                    .thenReturn(false);

            // WHEN
            BigDecimal discount = service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("99.99"));

            // THEN — 99.99 * 15 / 100 = 14.9985 → HALF_UP → 15.00
            assertThat(discount).isEqualByComparingTo(new BigDecimal("15.00"));
        }

        @Test
        @DisplayName("LC-03 : coupon expiré → CouponExpiredException, findByCodeWithLock utilisé")
        void lockAndCalculateDiscount_expiredCoupon_throwsCouponExpiredException() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, PAST_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponExpiredException.class);
        }

        @Test
        @DisplayName("LC-04 : coupon inactif → CouponInactiveException")
        void lockAndCalculateDiscount_inactiveCoupon_throwsCouponInactiveException() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            coupon.setActive(false);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponInactiveException.class);
        }

        @Test
        @DisplayName("LC-05 : quota épuisé → CouponExhaustedException (RG-06)")
        void lockAndCalculateDiscount_exhaustedQuota_throwsCouponExhaustedException() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 3, 3);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponExhaustedException.class);
        }

        @Test
        @DisplayName("LC-06 : apprenant a déjà utilisé ce coupon → CouponAlreadyUsedException (RG-07)")
        void lockAndCalculateDiscount_learnerAlreadyUsedCoupon_throwsCouponAlreadyUsedException() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 1);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponUsageRepository.existsByCouponIdAndLearnerId(COUPON_ID, LEARNER_ID))
                    .thenReturn(true);

            // WHEN / THEN
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponAlreadyUsedException.class);
        }

        @Test
        @DisplayName("LC-07 : même coupon utilisé après annulation inscription → CouponAlreadyUsedException (D-05)")
        void lockAndCalculateDiscount_couponUsedAfterCancelledEnrollment_stillBlocked() {
            // GIVEN — le CouponUsage de la première inscription CANCELLED est toujours en base (D-07)
            // existsByCouponIdAndLearnerId retourne true même si l'inscription a été annulée
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 1);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponUsageRepository.existsByCouponIdAndLearnerId(COUPON_ID, LEARNER_ID))
                    .thenReturn(true);

            // WHEN / THEN — le coupon reste bloqué pour cet apprenant (D-05)
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponAlreadyUsedException.class);
        }

        @Test
        @DisplayName("LC-08 : coupon inexistant → CouponNotFoundException via findByCodeWithLock")
        void lockAndCalculateDiscount_notFound_throwsCouponNotFoundException() {
            // GIVEN — findByCodeWithLock utilisé (pas findByCode)
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponNotFoundException.class);

            // findByCode ne doit jamais être appelé dans lockAndCalculateDiscount
            verify(couponRepository, never()).findByCode(any());
        }

        @Test
        @DisplayName("LC-09 : ordre de vérification — inactive vérifié avant expiration")
        void lockAndCalculateDiscount_inactiveAndExpired_inactiveCheckedFirst() {
            // GIVEN — coupon inactif ET expiré
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, PAST_DATE, 5, 0);
            coupon.setActive(false);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));

            // WHEN / THEN — CouponInactiveException (active vérifié en premier)
            assertThatThrownBy(() -> service.lockAndCalculateDiscount(
                    CODE_NORMALIZED, LEARNER_ID, new BigDecimal("100.00")))
                    .isInstanceOf(CouponInactiveException.class);
        }
    }

    // =========================================================================
    // commitCouponUsage — incrémentation du compteur + création CouponUsage
    // =========================================================================

    @Nested
    @DisplayName("commitCouponUsage")
    class CommitCouponUsage {

        private Enrollment enrollment;

        @BeforeEach
        void setUpEnrollment() {
            enrollment = enrollmentWithId(ENROLLMENT_ID);
        }

        @Test
        @DisplayName("CU-01 : currentUsages incrémenté de 1 et coupon sauvegardé")
        void commitCouponUsage_incrementsCurrentUsagesAndSaves() {
            // GIVEN — coupon avec 2 usages existants sur 5
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 2);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));
            when(couponUsageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.commitCouponUsage(CODE_NORMALIZED, LEARNER_ID, enrollment);

            // THEN
            ArgumentCaptor<Coupon> couponCaptor = ArgumentCaptor.forClass(Coupon.class);
            verify(couponRepository, times(1)).save(couponCaptor.capture());
            assertThat(couponCaptor.getValue().getCurrentUsages()).isEqualTo(3);
        }

        @Test
        @DisplayName("CU-02 : CouponUsage créé avec le bon coupon, enrollment et learnerId")
        void commitCouponUsage_createsCouponUsageWithCorrectData() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));
            when(couponUsageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.commitCouponUsage(CODE_NORMALIZED, LEARNER_ID, enrollment);

            // THEN
            ArgumentCaptor<CouponUsage> usageCaptor = ArgumentCaptor.forClass(CouponUsage.class);
            verify(couponUsageRepository, times(1)).save(usageCaptor.capture());
            CouponUsage savedUsage = usageCaptor.getValue();
            assertThat(savedUsage.getCoupon()).isEqualTo(coupon);
            assertThat(savedUsage.getEnrollment()).isEqualTo(enrollment);
            assertThat(savedUsage.getLearnerId()).isEqualTo(LEARNER_ID);
            assertThat(savedUsage.getUsedAt()).isNotNull();
        }

        @Test
        @DisplayName("CU-03 : coupon inexistant → CouponNotFoundException, aucun save")
        void commitCouponUsage_notFound_throwsCouponNotFoundException() {
            // GIVEN
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.commitCouponUsage(CODE_NORMALIZED, LEARNER_ID, enrollment))
                    .isInstanceOf(CouponNotFoundException.class);

            verify(couponRepository, never()).save(any());
            verify(couponUsageRepository, never()).save(any());
        }

        @Test
        @DisplayName("CU-04 : findByCodeWithLock utilisé (pas findByCode) dans commitCouponUsage")
        void commitCouponUsage_usesLockingQuery() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(couponUsageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.commitCouponUsage(CODE_NORMALIZED, LEARNER_ID, enrollment);

            // THEN
            verify(couponRepository, times(1)).findByCodeWithLock(CODE_NORMALIZED);
            verify(couponRepository, never()).findByCode(any());
        }

        @Test
        @DisplayName("CU-05 : code normalisé avant findByCodeWithLock dans commitCouponUsage")
        void commitCouponUsage_normalizesCode() {
            // GIVEN
            Coupon coupon = activeCoupon(CODE_NORMALIZED, 10, FUTURE_DATE, 5, 0);
            when(couponRepository.findByCodeWithLock(CODE_NORMALIZED)).thenReturn(Optional.of(coupon));
            when(couponRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(couponUsageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.commitCouponUsage("  promo10  ", LEARNER_ID, enrollment);

            // THEN
            verify(couponRepository, times(1)).findByCodeWithLock(CODE_NORMALIZED);
        }
    }
}
