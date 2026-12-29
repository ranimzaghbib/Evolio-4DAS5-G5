package tn.esprit.evolio.enrollment.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Corps de la requête PUT /api/enrollments/{id}/progress.
 *
 * completionPercentage accepte la valeur 100 : c'est la couche service
 * qui détecte ce seuil et déclenche le passage automatique en COMPLETED (RG-12).
 * lastLessonId est optionnel — référence externe nullable.
 */
public class ProgressUpdateRequest {

    @NotNull(message = "completionPercentage est obligatoire")
    @Min(value = 0, message = "completionPercentage doit être compris entre 0 et 100")
    @Max(value = 100, message = "completionPercentage doit être compris entre 0 et 100")
    private Integer completionPercentage;

    /**
     * Identifiant de la dernière leçon consultée.
     * UUID simple — référence externe, pas de relation JPA.
     * Nullable : non renseigné si non disponible.
     */
    private UUID lastLessonId;

    // -------------------------------------------------------------------------
    // Constructeurs
    // -------------------------------------------------------------------------

    public ProgressUpdateRequest() {
    }

    public ProgressUpdateRequest(Integer completionPercentage, UUID lastLessonId) {
        this.completionPercentage = completionPercentage;
        this.lastLessonId = lastLessonId;
    }

    // -------------------------------------------------------------------------
    // Getters et setters
    // -------------------------------------------------------------------------

    public Integer getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(Integer completionPercentage) {
        this.completionPercentage = completionPercentage;
    }

    public UUID getLastLessonId() {
        return lastLessonId;
    }

    public void setLastLessonId(UUID lastLessonId) {
        this.lastLessonId = lastLessonId;
    }
}
