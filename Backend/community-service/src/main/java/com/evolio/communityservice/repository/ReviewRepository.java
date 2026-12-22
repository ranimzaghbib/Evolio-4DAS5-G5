package com.evolio.communityservice.repository;

import com.evolio.communityservice.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByCourseIdOrderByIdDesc(Long courseId);

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    long countByCourseId(Long courseId);

    @Query("select avg(r.rating) from Review r where r.courseId = :courseId")
    Double findAverageRatingByCourseId(@Param("courseId") Long courseId);
}
