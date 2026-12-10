package tn.esprit.evolio.enrollment.client.stub;

import org.springframework.stereotype.Component;
import tn.esprit.evolio.enrollment.client.CourseClient;
import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Implémentation simulée de CourseClient pour le développement isolé et les tests.
 * Aucun appel réseau. Données fixes en mémoire (D-04, P-05).
 *
 * Trois scénarios disponibles via des UUID documentés :
 *
 *   COURSE_FREE_ID    = 00000000-0000-0000-0000-000000000001
 *     → Cours gratuit  : price = 0.00, free = true
 *     → Inscription directement ACTIVE sans paiement (RG-02)
 *
 *   COURSE_PAID_ID    = 00000000-0000-0000-0000-000000000002
 *     → Cours payant   : price = 99.99, free = false
 *     → Simulation de paiement requise (RG-03)
 *
 *   Tout autre UUID   → CourseNotFoundException (D-04)
 *     → Simule un cours inexistant dans le Course Service
 *
 * Pour brancher l'implémentation Feign réelle, déclarer FeignCourseClient
 * comme @Primary ou retirer @Component de cette classe.
 */
@Component
public class StubCourseClient implements CourseClient {

    public static final UUID COURSE_FREE_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    public static final UUID COURSE_PAID_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000002");

    private final Map<UUID, CourseInfo> courses;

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
                )
        );
    }

    /**
     * Retourne le CourseInfo correspondant à courseId,
     * ou lève CourseNotFoundException pour tout UUID non reconnu.
     */
    @Override
    public CourseInfo getCourseInfo(UUID courseId) {
        CourseInfo info = courses.get(courseId);
        if (info == null) {
            throw new CourseNotFoundException(courseId);
        }
        return info;
    }
}
