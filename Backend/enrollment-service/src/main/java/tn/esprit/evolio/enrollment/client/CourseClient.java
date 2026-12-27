package tn.esprit.evolio.enrollment.client;

import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;

/**
 * Abstraction de l'accès aux informations d'un cours.
 *
 * courseId est un String pour accueillir les IDs MongoDB (24 hex)
 * aussi bien que les UUID stub utilisés dans les tests isolés.
 *
 * Implémentations :
 *   - FeignCourseClient (@Primary) : appel HTTP réel vers Course Service via Eureka.
 *   - StubCourseClient  : données en mémoire pour les tests unitaires isolés.
 */
public interface CourseClient {

    /**
     * Retourne les informations d'un cours identifié par son ID.
     *
     * @param courseId identifiant du cours (String MongoDB ObjectId ou UUID stub)
     * @return CourseInfo contenant id, title, price et free
     * @throws CourseNotFoundException si aucun cours ne correspond à cet identifiant
     */
    CourseInfo getCourseInfo(String courseId);
}
