package tn.esprit.evolio.enrollment.client.feign;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import tn.esprit.evolio.enrollment.client.CourseClient;
import tn.esprit.evolio.enrollment.client.dto.CourseInfo;
import tn.esprit.evolio.enrollment.client.feign.dto.CourseResponse;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;

import java.math.BigDecimal;

/**
 * Implémentation HTTP de CourseClient via OpenFeign + Eureka.
 *
 * Priorité (@Primary) sur StubCourseClient en environnement d'intégration.
 *
 * Résolution du service : lb://COURSE-SERVICE (load-balancer Eureka).
 * Endpoint appelé : GET /api/courses/{id}
 *
 * Course Service retourne des IDs MongoDB (String 24 hex) et un prix Double.
 * Cette classe convertit la réponse brute en CourseInfo sans altérer les IDs.
 *
 * isFree est déduit du prix : price == null || price <= 0.0 → true.
 */
@Primary
@Component
public class FeignCourseClient implements CourseClient {

    private static final Logger log = LoggerFactory.getLogger(FeignCourseClient.class);

    private final CourseServiceFeignClient feignClient;

    public FeignCourseClient(CourseServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public CourseInfo getCourseInfo(String courseId) {
        log.debug("Appel HTTP GET /api/courses/{} vers COURSE-SERVICE", courseId);
        try {
            CourseResponse response = feignClient.getCourseById(courseId);
            if (response == null) {
                throw new CourseNotFoundException(courseId);
            }
            BigDecimal price = response.getPrice() != null
                    ? BigDecimal.valueOf(response.getPrice())
                    : BigDecimal.ZERO;
            boolean free = price.compareTo(BigDecimal.ZERO) <= 0;
            String title = response.getTitle() != null ? response.getTitle() : "";
            log.debug("Cours récupéré : id={} title={} price={} free={}", courseId, title, price, free);
            return new CourseInfo(courseId, title, price, free);
        } catch (CourseNotFoundException e) {
            throw e;
        } catch (feign.FeignException.NotFound e) {
            log.warn("Cours {} introuvable dans Course Service (404)", courseId);
            throw new CourseNotFoundException(courseId);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération du cours {} : {}", courseId, e.getMessage());
            throw new CourseNotFoundException(courseId);
        }
    }
}
