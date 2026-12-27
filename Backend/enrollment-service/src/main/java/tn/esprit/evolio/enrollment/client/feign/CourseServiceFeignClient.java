package tn.esprit.evolio.enrollment.client.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.evolio.enrollment.client.feign.dto.CourseResponse;

/**
 * Interface Feign pour l'accès à Course Service.
 *
 * name = "COURSE-SERVICE" : nom du service tel qu'il est enregistré dans Eureka.
 * La résolution lb://COURSE-SERVICE est gérée automatiquement par Spring Cloud LoadBalancer.
 *
 * Un seul endpoint est consommé : GET /api/courses/{id}.
 */
@FeignClient(name = "COURSE-SERVICE")
public interface CourseServiceFeignClient {

    @GetMapping("/api/courses/{id}")
    CourseResponse getCourseById(@PathVariable("id") String id);
}
