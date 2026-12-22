package com.evolio.communityservice.repository;

import com.evolio.communityservice.entity.Reply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReplyRepository extends JpaRepository<Reply, Long> {

    List<Reply> findByPostIdOrderByCreatedAtAsc(Long postId);

    long countByPostId(Long postId);
}
