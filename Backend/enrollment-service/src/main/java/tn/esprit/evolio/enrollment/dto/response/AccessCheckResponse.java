package tn.esprit.evolio.enrollment.dto.response;

import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.util.UUID;

/**
 * Réponse de GET /api/enrollments/{id}/access.
 *
 * Indique si l'apprenant a accès au contenu du cours associé
 * à l'inscription identifiée par {id}.
 *
 * accessGranted est true si le statut est ACTIVE ou COMPLETED.
 * accessGranted est false si le statut est CANCELLED.
 *
 * Le statut est inclus pour permettre au client de distinguer
 * un refus dû à une annulation d'un autre cas.
 *
 * Si l'inscription n'existe pas, l'API retourne HTTP 404 Not Found
 * directement, sans produire ce DTO.
 */
public class AccessCheckResponse {

    private UUID enrollmentId;
    private boolean accessGranted;
    private EnrollmentStatus status;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public AccessCheckResponse() {
    }

    public AccessCheckResponse(UUID enrollmentId, boolean accessGranted,
                                EnrollmentStatus status) {
        this.enrollmentId = enrollmentId;
        this.accessGranted = accessGranted;
        this.status = status;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public UUID getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(UUID enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public boolean isAccessGranted() {
        return accessGranted;
    }

    public void setAccessGranted(boolean accessGranted) {
        this.accessGranted = accessGranted;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }
}
