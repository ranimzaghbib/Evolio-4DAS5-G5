package tn.esprit.evolio.enrollment.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.evolio.enrollment.domain.Coupon;
import tn.esprit.evolio.enrollment.domain.CouponUsage;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.dto.request.CouponRequest;
import tn.esprit.evolio.enrollment.dto.response.CouponResponse;
import tn.esprit.evolio.enrollment.exception.CouponAlreadyUsedException;
import tn.esprit.evolio.enrollment.exception.CouponExhaustedException;
import tn.esprit.evolio.enrollment.exception.CouponExpiredException;
import tn.esprit.evolio.enrollment.exception.CouponInactiveException;
import tn.esprit.evolio.enrollment.exception.CouponNotFoundException;
import tn.esprit.evolio.enrollment.mapper.CouponMapper;
import tn.esprit.evolio.enrollment.repository.CouponRepository;
import tn.esprit.evolio.enrollment.repository.CouponUsageRepository;
import tn.esprit.evolio.enrollment.service.CouponService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Implémentation de CouponService.
 *
 * Orchestre les règles RG-05 à RG-08 et le verrouillage pessimiste (D-06).
 *
 * assertCouponUsable() applique les vérifications dans l'ordre :
 *   1. active        (CouponInactiveException)
 *   2. expiration    (CouponExpiredException)    — date inclusive (RG-05)
 *   3. quota         (CouponExhaustedException)  — RG-06
 *   4. unicité       (CouponAlreadyUsedException)— RG-07, ignorée si learnerId null
 */
@Service
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;

    public CouponServiceImpl(CouponRepository couponRepository,
                              CouponUsageRepository couponUsageRepository) {
        this.couponRepository = couponRepository;
        this.couponUsageRepository = couponUsageRepository;
    }

    // -------------------------------------------------------------------------
    // Méthodes publiques
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public CouponResponse createCoupon(CouponRequest request) {
        Coupon coupon = CouponMapper.toEntity(request);
        couponRepository.save(coupon);
        return CouponMapper.toResponse(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    public CouponResponse validateCoupon(String code) {
        String normalized = normalizeCode(code);
        Coupon coupon = couponRepository.findByCode(normalized)
                .orElseThrow(() -> new CouponNotFoundException(normalized));
        assertCouponUsable(coupon, null);
        return CouponMapper.toResponse(coupon);
    }

    @Override
    @Transactional
    public void deactivateCoupon(String code) {
        String normalized = normalizeCode(code);
        Coupon coupon = couponRepository.findByCode(normalized)
                .orElseThrow(() -> new CouponNotFoundException(normalized));
        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    public CouponResponse getCouponByCode(String code) {
        String normalized = normalizeCode(code);
        Coupon coupon = couponRepository.findByCode(normalized)
                .orElseThrow(() -> new CouponNotFoundException(normalized));
        return CouponMapper.toResponse(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponResponse> getAllCoupons() {
        return couponRepository.findAll()
                .stream()
                .map(CouponMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal lockAndCalculateDiscount(String code, UUID learnerId,
                                                BigDecimal originalAmount) {
        String normalized = normalizeCode(code);
        Coupon coupon = couponRepository.findByCodeWithLock(normalized)
                .orElseThrow(() -> new CouponNotFoundException(normalized));
        assertCouponUsable(coupon, learnerId);
        return calculateDiscount(coupon, originalAmount);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void commitCouponUsage(String code, UUID learnerId, Enrollment enrollment) {
        String normalized = normalizeCode(code);
        // Le coupon est déjà verrouillé dans T1 par lockAndCalculateDiscount.
        // PostgreSQL réutilise le verrou existant sur la même ligne.
        Coupon coupon = couponRepository.findByCodeWithLock(normalized)
                .orElseThrow(() -> new CouponNotFoundException(normalized));
        coupon.setCurrentUsages(coupon.getCurrentUsages() + 1);
        couponRepository.save(coupon);
        CouponUsage usage = new CouponUsage(
                coupon, enrollment, learnerId, LocalDateTime.now());
        couponUsageRepository.save(usage);
    }

    // -------------------------------------------------------------------------
    // Méthodes privées
    // -------------------------------------------------------------------------

    /**
     * Normalise le code : suppression des espaces et conversion en majuscules.
     * Aligné sur @PrePersist/@PreUpdate de l'entité Coupon.
     */
    private String normalizeCode(String code) {
        if (code == null) return null;
        return code.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Vérifie toutes les règles métier sur un coupon.
     * learnerId nullable : si null, la vérification d'unicité est ignorée
     * (cas validateCoupon sans contexte d'apprenant).
     *
     * Ordre intentionnel : active → expiration → quota → unicité.
     */
    private void assertCouponUsable(Coupon coupon, UUID learnerId) {
        if (!coupon.getActive()) {
            throw new CouponInactiveException(coupon.getCode());
        }
        // Date inclusive (RG-05) : expirationDate strictement antérieure à aujourd'hui
        if (coupon.getExpirationDate().isBefore(LocalDate.now())) {
            throw new CouponExpiredException(coupon.getCode(), coupon.getExpirationDate());
        }
        if (coupon.getCurrentUsages() >= coupon.getMaxUsages()) {
            throw new CouponExhaustedException(coupon.getCode());
        }
        if (learnerId != null &&
                couponUsageRepository.existsByCouponIdAndLearnerId(
                        coupon.getId(), learnerId)) {
            throw new CouponAlreadyUsedException(coupon.getCode(), learnerId);
        }
    }

    /**
     * Calcule la réduction : originalAmount * discountPercentage / 100.
     * Arrondi à 2 décimales (HALF_UP).
     * Plancher à 0 si négatif (RG-08 — impossible en pratique avec 1-100 %).
     */
    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal originalAmount) {
        BigDecimal discount = originalAmount
                .multiply(BigDecimal.valueOf(coupon.getDiscountPercentage()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return discount.max(BigDecimal.ZERO);
    }
}
