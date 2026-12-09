package com.evolio.quizservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Client OpenFeign : "course-service" est le nom enregistré dans Eureka
@FeignClient(name = "course-service", path = "/api/courses")
public interface CourseClient {

    @GetMapping("/{id}")
    CourseDTO getCourseById(@PathVariable("id") String id);
}
