package com.evolio.courseservice.repository;

import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.CourseStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CourseRepository extends MongoRepository<Course, String> {

    List<Course> findByStatus(CourseStatus status);

    List<Course> findByCategoryId(String categoryId);

    List<Course> findByInstructorId(String instructorId);

    boolean existsByCategoryId(String categoryId);

    // Cours qui contiennent une ressource avec cette adresse
    List<Course> findByModulesResourcesUrl(String url);
}
