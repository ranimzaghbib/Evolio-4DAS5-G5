package tn.esprit.evolio.enrollment.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.evolio.enrollment.dto.request.CouponRequest;
import tn.esprit.evolio.enrollment.dto.response.CouponResponse;
import tn.esprit.evolio.enrollment.service.CouponService;

import java.util.List;

/**
 * Controller REST pour la gestion des coupons.
 *
 * Pas d'endpoint de validation de coupon exposé (endpoint /validate non inclus
 * dans le MVP). La validation complète reste intégrée au processus d'inscription
 * via EnrollmentService, car elle dépend du learnerId et de l'historique d'utilisation.
 *
 * La désactivation (DELETE) ne supprime jamais physiquement le coupon (D-07) :
 * elle passe active = false via CouponService.deactivateCoupon().
 */
@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    /**
     * Crée un nouveau coupon.
     * POST /api/coupons
     */
    @PostMapping
    public ResponseEntity<CouponResponse> createCoupon(
            @Valid @RequestBody CouponRequest request) {
        CouponResponse response = couponService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retourne la liste de tous les coupons existants.
     * GET /api/coupons
     */
    @GetMapping
    public ResponseEntity<List<CouponResponse>> getAllCoupons() {
        return ResponseEntity.ok(couponService.getAllCoupons());
    }

    /**
     * Retourne les informations d'un coupon par son code.
     * Ne déclenche aucune validation métier (expiration, quota, état actif).
     * GET /api/coupons/{code}
     */
    @GetMapping("/{code}")
    public ResponseEntity<CouponResponse> getCouponByCode(@PathVariable String code) {
        return ResponseEntity.ok(couponService.getCouponByCode(code));
    }

    /**
     * Désactive un coupon (active = false).
     * Ne supprime jamais physiquement le coupon.
     * DELETE /api/coupons/{code}
     */
    @DeleteMapping("/{code}")
    public ResponseEntity<Void> deactivateCoupon(@PathVariable String code) {
        couponService.deactivateCoupon(code);
        return ResponseEntity.noContent().build();
    }
}
