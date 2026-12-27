package tn.esprit.evolio.enrollment.exception;

import java.util.UUID;

/**
 * Levée lorsqu'une inscription est introuvable par son identifiant.
 * Retourne HTTP 404 Not Found.
 *
 * Utilisée par : GET /api/enrollments/{id}, DELETE /api/enrollments/{id},
 * GET /api/enrollments/{id}/progress, PUT /api/enrollments/{id}/progress,
 * GET /api/enrollments/{id}/access.
 */
public class EnrollmentNotFoundException extends RuntimeException {

    public EnrollmentNotFoundException(UUID enrollmentId) {
        super("Inscription introuvable : " + enrollmentId);
    }

    public EnrollmentNotFoundException(String message) {
        super(message);
    }
}
