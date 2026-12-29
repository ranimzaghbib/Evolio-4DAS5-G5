package tn.esprit.evolio.enrollment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evolio.enrollment.domain.Progress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository Spring Data JPA pour l'entité Progress.
 *
 * Progress est une fonctionnalité interne à enrollment-service.
 * La relation avec Enrollment est 1-to-1 : un seul Progress
 * existe par inscription (contrainte UNIQUE sur enrollment_id en base).
 *
 * La couche service est responsable de la création du Progress
 * dans la même transaction que l'Enrollment (D-08), ainsi que
 * du respect des règles RG-09 à RG-14.
 */
public interface ProgressRepository extends JpaRepository<Progress, UUID> {

    /**
     * Retourne la progression associée à une inscription donnée.
     * Utilisé pour la lecture (UC-11) et la mise à jour de la progression (UC-09).
     *
     * La méthode opère sur enrollment_id (UUID) plutôt que sur l'objet
     * Enrollment, ce qui évite un chargement inutile de l'entité parente
     * quand seul l'identifiant est disponible dans la couche service.
     *
     * La relation 1-to-1 garantit qu'au plus un Progress est retourné.
     *
     * @param enrollmentId identifiant de l'inscription
     * @return progression trouvée, ou vide si l'inscription n'existe pas
     */
    Optional<Progress> findByEnrollmentId(UUID enrollmentId);

    /**
     * Retourne les progressions associées à une liste d'inscriptions en une seule requête.
     * Utilisé pour éviter le problème N+1 dans les méthodes de liste
     * de EnrollmentServiceImpl (C-04, C-05).
     *
     * Génère une seule requête SQL : SELECT ... WHERE enrollment_id IN (...)
     * Spring Data JPA dérive la requête depuis le nom de la méthode.
     *
     * Retourne une liste vide si enrollmentIds est vide,
     * sans émettre de requête SQL.
     *
     * @param enrollmentIds liste des identifiants d'inscriptions
     * @return liste des progressions correspondantes
     */
    List<Progress> findByEnrollmentIdIn(List<UUID> enrollmentIds);
}
