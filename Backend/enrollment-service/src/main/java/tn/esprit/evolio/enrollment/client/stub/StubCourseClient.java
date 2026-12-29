package tn.esprit.evolio.enrollment.client.stub;

import org.springframework.stereotype.Component;
import tn.esprit.evolio.enrollment.client.CourseClient;
import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Implémentation simulée de CourseClient pour les tests unitaires isolés.
 * Aucun appel réseau. Données fixes en mémoire.
 *
 * Actif uniquement quand FeignCourseClient n'est pas disponible (profil de test,
 * ou contexte sans OpenFeign initialisé). En production, FeignCourseClient
 * est @Primary et prend la priorité.
 *
 * courseId est un String : les clés correspondent aux valeurs retournées par
 * le vrai Course Service (MongoDB ObjectIds) ou aux UUID stub documentés
 * pour les tests isolés.
 *
 * UUIDs stub disponibles pour les tests unitaires :
 *   COURSE_FREE_ID = "00000000-0000-0000-0000-000000000001"  → gratuit,  0.00 DT
 *   COURSE_PAID_ID = "00000000-0000-0000-0000-000000000002"  → payant,  99.99 DT
 *   COURSE_WEB_ID  = "a1b2c3d4-e5f6-4789-8abc-def012345678"  → payant, 150.00 DT
 */
@Component
public class StubCourseClient implements CourseClient {

    public static final String COURSE_FREE_ID = "00000000-0000-0000-0000-000000000001";
    public static final String COURSE_PAID_ID = "00000000-0000-0000-0000-000000000002";
    public static final String COURSE_WEB_ID  = "a1b2c3d4-e5f6-4789-8abc-def012345678";

    private final Map<String, CourseInfo> courses;

    public StubCourseClient() {
        this.courses = Map.of(
                COURSE_FREE_ID, new CourseInfo(
                        COURSE_FREE_ID,
                        "Introduction à la programmation",
                        BigDecimal.ZERO,
                        true
                ),
                COURSE_PAID_ID, new CourseInfo(
                        COURSE_PAID_ID,
                        "Spring Boot avancé",
                        new BigDecimal("99.99"),
                        false
                ),
                COURSE_WEB_ID, new CourseInfo(
                        COURSE_WEB_ID,
                        "Développement Web avec Spring Boot",
                        new BigDecimal("150.00"),
                        false
                )
        );
    }

    @Override
    public CourseInfo getCourseInfo(String courseId) {
        CourseInfo info = courses.get(courseId);
        if (info == null) {
            throw new CourseNotFoundException(courseId);
        }
        return info;
    }
}
