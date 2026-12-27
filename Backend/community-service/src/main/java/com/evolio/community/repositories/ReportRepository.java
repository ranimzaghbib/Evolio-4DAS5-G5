package com.evolio.community.repositories;

import com.evolio.community.entities.Report;
import com.evolio.community.entities.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByStatus(ReportStatus status);

    void deleteByPostId(Long postId);

    // Dernier signalement du post lui-même (replyId null) -> badge sur le post
    Optional<Report> findFirstByPostIdAndReplyIdIsNullOrderByCreatedAtDesc(Long postId);

    // Dernier signalement d'une réponse -> badge sur la réponse
    Optional<Report> findFirstByReplyIdOrderByCreatedAtDesc(Long replyId);

    // Signalements en attente d'un post (post + ses réponses) / d'une réponse
    List<Report> findByPostIdAndStatus(Long postId, ReportStatus status);
    List<Report> findByReplyIdAndStatus(Long replyId, ReportStatus status);

    // Empêcher un utilisateur de signaler deux fois le même contenu
    boolean existsByUserIdAndPostIdAndReplyIdIsNullAndStatus(UUID userId, Long postId, ReportStatus status);
    boolean existsByUserIdAndReplyIdAndStatus(UUID userId, Long replyId, ReportStatus status);
}
