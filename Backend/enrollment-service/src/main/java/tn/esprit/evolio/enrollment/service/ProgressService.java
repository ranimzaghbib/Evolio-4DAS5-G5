package tn.esprit.evolio.enrollment.service;

import tn.esprit.evolio.enrollment.dto.request.ProgressUpdateRequest;
import tn.esprit.evolio.enrollment.dto.response.ProgressResponse;

import java.util.UUID;

/**
 * Contrat de gestion de la progression d'un apprenant dans un cours.
 *
 * La progression est une fonctionnalité interne à enrollment-service.
 * Aucun microservice Progress n'existe.
 *
 * Règles métier appliquées :
 *   RG-09 : progression modifiable uniquement pour une inscription ACTIVE.
 *   RG-10 : completionPercentage entier entre 0 et 100.
 *   RG-11 : ACTIVE → progression 0 à 99 % (toute valeur soumise à 100 déclenche RG-12).
 *   RG-12 : à 100 %, passage automatique en COMPLETED dans la même transaction.
 *   RG-13 : modification interdite si COMPLETED.
 *   RG-14 : modification interdite si CANCELLED, valeur conservée en lecture seule.
 */
public interface ProgressService {

    /**
     * Retourne la progression d'une inscription, tous statuts confondus (lecture seule).
     * Utilisé par GET /api/enrollments/{id}/progress.
     *
     * @param enrollmentId identifiant de l'inscription
     * @return progression courante
     */
    ProgressResponse getProgress(UUID enrollmentId);

    /**
     * Met à jour la progression d'une inscription ACTIVE.
     * Si completionPercentage = 100, passe Enrollment en COMPLETED
     * et renseigne completedAt dans la même transaction (RG-12).
     * Utilisé par PUT /api/enrollments/{id}/progress.
     *
     * @param enrollmentId identifiant de l'inscription
     * @param request      nouveau pourcentage et éventuelle dernière leçon
     * @return progression mise à jour
     */
    ProgressResponse updateProgress(UUID enrollmentId, ProgressUpdateRequest request);
}
