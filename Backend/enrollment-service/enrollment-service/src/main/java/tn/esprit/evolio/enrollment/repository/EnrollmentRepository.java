package tn.esprit.evolio.enrollment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository Spring Data JPA pour l'entité Enrollment.
 *
 * Les méthodes déclarées ici couvrent les accès aux données
 * nécessaires aux règles métier RG-01, RG-15 et aux cas
 * d'utilisation UC-05, UC-07, UC-08.
 *
 * Toute logique métier (transitions de statut, vérifications)
 * reste dans la couche service.
 */
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {

    /**
     * Retourne toutes les inscriptions d'un apprenant, tous statuts confondus.
     * Utilisé pour la vue « Mes abonnements » (UC-05).
     *
     * @param learnerId identifiant de l'apprenant
     * @return liste de toutes les inscriptions de l'apprenant
     */
    List<Enrollment> findByLearnerId(UUID learnerId);

    /**
     * Retourne les inscriptions d'un apprenant filtrées par statut.
     * Utilisé pour les vues filtrées (en cours, terminées, annulées).
     *
     * @param learnerId identifiant de l'apprenant
     * @param status    statut cible
     * @return liste des inscriptions correspondantes
     */
    List<Enrollment> findByLearnerIdAndStatus(UUID learnerId, EnrollmentStatus status);

    /**
     * Recherche une inscription pour un couple (learnerId, courseId)
     * dont le statut est dans la liste fournie.
     *
     * Utilisé pour la vérification RG-01 (doublon ACTIVE/COMPLETED)
     * et pour le contrôle d'accès (UC-08).
     *
     * Exemple d'appel pour RG-01 :
     *   findByLearnerIdAndCourseIdAndStatusIn(
     *       learnerId, courseId,
     *       List.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED)
     *   )
     *
     * @param learnerId identifiant de l'apprenant
     * @param courseId  identifiant du cours
     * @param statuses  liste des statuts à inclure dans la recherche
     * @return inscription trouvée, ou vide
     */
    Optional<Enrollment> findByLearnerIdAndCourseIdAndStatusIn(
            UUID learnerId,
            UUID courseId,
            List<EnrollmentStatus> statuses
    );

    /**
     * Vérifie l'existence d'une inscription pour un couple (learnerId, courseId)
     * dont le statut est dans la liste fournie.
     *
     * Variante booléenne, plus légère que la méthode précédente
     * lorsque l'objet Enrollment n'est pas nécessaire.
     * Utilisé pour la vérification rapide de RG-01.
     *
     * @param learnerId identifiant de l'apprenant
     * @param courseId  identifiant du cours
     * @param statuses  liste des statuts à inclure dans la vérification
     * @return true si une inscription correspondante existe
     */
    boolean existsByLearnerIdAndCourseIdAndStatusIn(
            UUID learnerId,
            UUID courseId,
            List<EnrollmentStatus> statuses
    );
}
