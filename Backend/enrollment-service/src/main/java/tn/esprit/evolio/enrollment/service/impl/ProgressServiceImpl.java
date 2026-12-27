package tn.esprit.evolio.enrollment.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.Progress;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.dto.request.ProgressUpdateRequest;
import tn.esprit.evolio.enrollment.dto.response.ProgressResponse;
import tn.esprit.evolio.enrollment.exception.EnrollmentNotFoundException;
import tn.esprit.evolio.enrollment.exception.InvalidEnrollmentStatusException;
import tn.esprit.evolio.enrollment.mapper.ProgressMapper;
import tn.esprit.evolio.enrollment.repository.EnrollmentRepository;
import tn.esprit.evolio.enrollment.repository.ProgressRepository;
import tn.esprit.evolio.enrollment.service.ProgressService;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Implémentation de ProgressService.
 *
 * updateProgress orchestre RG-09 à RG-14 :
 *   - Vérifie que l'inscription est ACTIVE avant toute modification.
 *   - Si completionPercentage atteint 100, passe Enrollment en COMPLETED
 *     et renseigne completedAt dans la même transaction (RG-12).
 */
@Service
public class ProgressServiceImpl implements ProgressService {

    private final ProgressRepository progressRepository;
    private final EnrollmentRepository enrollmentRepository;

    public ProgressServiceImpl(ProgressRepository progressRepository,
                                EnrollmentRepository enrollmentRepository) {
        this.progressRepository = progressRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ProgressResponse getProgress(UUID enrollmentId) {
        Progress progress = getProgressOrThrow(enrollmentId);
        return ProgressMapper.toResponse(progress);
    }

    @Override
    @Transactional
    public ProgressResponse updateProgress(UUID enrollmentId,
                                            ProgressUpdateRequest request) {
        Progress progress = getProgressOrThrow(enrollmentId);
        Enrollment enrollment = progress.getEnrollment();
        assertProgressEditable(enrollment);

        progress.setCompletionPercentage(request.getCompletionPercentage());
        progress.setUpdatedAt(LocalDateTime.now());

        if (request.getLastLessonId() != null) {
            progress.setLastLessonId(request.getLastLessonId());
        }

        // RG-12 : passage automatique en COMPLETED à 100 %
        if (Integer.valueOf(100).equals(request.getCompletionPercentage())) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(LocalDateTime.now());
            enrollmentRepository.save(enrollment);
        }

        progressRepository.save(progress);
        return ProgressMapper.toResponse(progress);
    }

    // -------------------------------------------------------------------------
    // Méthodes privées
    // -------------------------------------------------------------------------

    /**
     * Charge le Progress associé à enrollmentId ou lève EnrollmentNotFoundException.
     * La relation 1-to-1 garantit un seul Progress par inscription.
     */
    private Progress getProgressOrThrow(UUID enrollmentId) {
        return progressRepository.findByEnrollmentId(enrollmentId)
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollmentId));
    }

    /**
     * Vérifie que l'inscription est au statut ACTIVE.
     * Lève InvalidEnrollmentStatusException pour COMPLETED (RG-13) et CANCELLED (RG-14).
     */
    private void assertProgressEditable(Enrollment enrollment) {
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new InvalidEnrollmentStatusException(
                    enrollment.getId(),
                    enrollment.getStatus(),
                    "mise à jour de progression"
            );
        }
    }
}
