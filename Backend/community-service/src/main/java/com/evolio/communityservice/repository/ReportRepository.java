package com.evolio.communityservice.repository;

import com.evolio.communityservice.entity.Report;
import com.evolio.communityservice.entity.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findAllByOrderByCreatedAtDesc();

    List<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status);

    boolean existsByReplyIdAndStatus(Long replyId, ReportStatus status);

    boolean existsByPostIdAndReplyIsNullAndStatus(Long postId, ReportStatus status);
}
