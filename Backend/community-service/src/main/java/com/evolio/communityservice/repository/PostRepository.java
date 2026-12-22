package com.evolio.communityservice.repository;

import com.evolio.communityservice.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {

    Page<Post> findByCourseId(Long courseId, Pageable pageable);
}
