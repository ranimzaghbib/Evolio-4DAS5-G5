package tn.esprit.evolio.enrollment.client;

import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;

import java.util.UUID;

/**
 * Abstraction de l'accès aux informations d'un cours.
 *
 * EnrollmentService dépend de cette interface, jamais d'une implémentation
 * concrète, conformément au principe d'inversion de dépendance.
 *
 * Implémentations prévues :
 *   - StubCourseClient : implémentation en mémoire pour le développement
 *     et les tests isolés (D-04).
 *   - FeignCourseClient : implémentation HTTP branchée ultérieurement
 *     lors de l'intégration avec le Course Service réel.
 *
 * Le remplacement d'une implémentation par l'autre ne nécessite aucune
 * modification du code métier.
 */
public interface CourseClient {

    /**
     * Retourne les informations d'un cours identifié par son UUID.
     *
     * @param courseId identifiant externe du cours
     * @return CourseInfo contenant title, price et free
     * @throws CourseNotFoundException si aucun cours ne correspond à cet identifiant
     */
    CourseInfo getCourseInfo(UUID courseId);
}
