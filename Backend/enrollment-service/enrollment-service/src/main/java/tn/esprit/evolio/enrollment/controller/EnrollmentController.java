package tn.esprit.evolio.enrollment.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.dto.request.EnrollmentRequest;
import tn.esprit.evolio.enrollment.dto.request.ProgressUpdateRequest;
import tn.esprit.evolio.enrollment.dto.response.AccessCheckResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentResponse;
import tn.esprit.evolio.enrollment.dto.response.EnrollmentSummaryResponse;
import tn.esprit.evolio.enrollment.dto.response.ProgressResponse;
import tn.esprit.evolio.enrollment.service.EnrollmentService;
import tn.esprit.evolio.enrollment.service.ProgressService;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST pour la gestion des inscriptions et de la progression.
 *
 * La progression est exposée via des routes imbriquées sous /api/enrollments/{id}/progress
 * et non via un ProgressController séparé.
 *
 * Aucune logique métier dans ce controller : toute la logique est déléguée
 * à EnrollmentService et ProgressService.
 */
@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final ProgressService progressService;

    public EnrollmentController(EnrollmentService enrollmentService,
                                 ProgressService progressService) {
        this.enrollmentService = enrollmentService;
        this.progressService = progressService;
    }

    // -------------------------------------------------------------------------
    // Inscriptions
    // -------------------------------------------------------------------------

    /**
     * Crée une inscription pour un apprenant à un cours (gratuit ou payant).
     * POST /api/enrollments
     */
    @PostMapping
    public ResponseEntity<EnrollmentResponse> createEnrollment(
            @Valid @RequestBody EnrollmentRequest request) {
        EnrollmentResponse response = enrollmentService.createEnrollment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retourne le détail complet d'une inscription.
     * GET /api/enrollments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<EnrollmentResponse> getEnrollment(
            @PathVariable UUID id) {
        return ResponseEntity.ok(enrollmentService.getEnrollment(id));
    }

    /**
     * Retourne les inscriptions d'un apprenant.
     * Si status est fourni, filtre par statut.
     * Sinon, retourne toutes les inscriptions de l'apprenant.
     *
     * GET /api/enrollments?learnerId={learnerId}
     * GET /api/enrollments?learnerId={learnerId}&status={status}
     */
    @GetMapping
    public ResponseEntity<List<EnrollmentSummaryResponse>> getEnrollmentsByLearner(
            @RequestParam UUID learnerId,
            @RequestParam(required = false) EnrollmentStatus status) {
        List<EnrollmentSummaryResponse> response = (status != null)
                ? enrollmentService.getEnrollmentsByLearnerAndStatus(learnerId, status)
                : enrollmentService.getEnrollmentsByLearner(learnerId);
        return ResponseEntity.ok(response);
    }

    /**
     * Annule une inscription ACTIVE.
     * Ne supprime jamais physiquement la ligne (D-07).
     * DELETE /api/enrollments/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelEnrollment(@PathVariable UUID id) {
        enrollmentService.cancelEnrollment(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Vérifie si l'apprenant a accès au cours associé à l'inscription.
     * GET /api/enrollments/{id}/access
     */
    @GetMapping("/{id}/access")
    public ResponseEntity<AccessCheckResponse> checkAccess(@PathVariable UUID id) {
        return ResponseEntity.ok(enrollmentService.checkAccess(id));
    }

    // -------------------------------------------------------------------------
    // Progression (routes imbriquées)
    // -------------------------------------------------------------------------

    /**
     * Retourne la progression d'une inscription.
     * Accessible en lecture pour tous les statuts (ACTIVE, COMPLETED, CANCELLED).
     * GET /api/enrollments/{id}/progress
     */
    @GetMapping("/{id}/progress")
    public ResponseEntity<ProgressResponse> getProgress(@PathVariable UUID id) {
        return ResponseEntity.ok(progressService.getProgress(id));
    }

    /**
     * Met à jour la progression d'une inscription ACTIVE.
     * Si completionPercentage = 100, passe automatiquement en COMPLETED (RG-12).
     * PUT /api/enrollments/{id}/progress
     */
    @PutMapping("/{id}/progress")
    public ResponseEntity<ProgressResponse> updateProgress(
            @PathVariable UUID id,
            @Valid @RequestBody ProgressUpdateRequest request) {
        return ResponseEntity.ok(progressService.updateProgress(id, request));
    }
}
