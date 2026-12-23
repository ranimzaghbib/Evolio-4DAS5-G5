package com.evolio.community.repositories;

import com.evolio.community.entities.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByPostId(Long postId);
    void deleteByPostId(Long postId);
}
