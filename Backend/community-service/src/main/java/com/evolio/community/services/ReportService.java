package com.evolio.community.services;

import com.evolio.community.entities.*;
import com.evolio.community.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;
import com.evolio.community.config.RabbitMQConfig;
import com.evolio.community.messaging.CommunityEvent;
import com.evolio.community.messaging.CommunityEventPublisher;

/**
 * Signalements :
 *  - tout utilisateur connecté peut signaler un post ou une réponse (statut PENDING)
 *  - l'admin ACCEPTE (REVIEWED) -> le post / la réponse est supprimé(e)
 *  - l'admin REJETTE (REJECTED) -> le contenu reste
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final PostRepository postRepository;
    private final ReplyRepository replyRepository;
    private final ReviewRepository reviewRepository;
    private final PostService postService;
    private final UserVerifier userVerifier;
    private final CommunityEventPublisher eventPublisher;

    // ---------- Un utilisateur signale ----------
    public Report create(Report report) {
        userVerifier.verifierConnecte(report.getUserId());
        Post post = postService.getById(report.getPostId());

        if (report.getReplyId() == null) {
            // Signalement du post
            if (post.getUserId().equals(report.getUserId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas signaler votre propre post");
            }
            if (reportRepository.existsByUserIdAndPostIdAndReplyIdIsNullAndStatus(
                    report.getUserId(), report.getPostId(), ReportStatus.PENDING)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà signalé ce post");
            }
        } else {
            // Signalement d'une réponse
            Reply reply = replyRepository.findById(report.getReplyId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réponse introuvable"));
            if (!reply.getPostId().equals(report.getPostId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La réponse n'appartient pas à ce post");
            }
            if (reply.getUserId().equals(report.getUserId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas signaler votre propre réponse");
            }
            if (reportRepository.existsByUserIdAndReplyIdAndStatus(
                    report.getUserId(), report.getReplyId(), ReportStatus.PENDING)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà signalé cette réponse");
            }
        }

        report.setReportId(null);
        report.setStatus(ReportStatus.PENDING);
        Report saved = reportRepository.save(report);

        // on prévient l'admin qu'un nouveau signalement attend
        eventPublisher.publier(RabbitMQConfig.REPORT_CREATED,
                CommunityEvent.of("REPORT_CREATED", saved.getPostId(), saved.getReplyId(),
                        saved.getReportId(), null, "Nouveau signalement : " + saved.getReason()));
        return saved;
    }

    public List<Report> getAll(ReportStatus status) {
        return status == null ? reportRepository.findAll() : reportRepository.findByStatus(status);
    }

        // ---------- L'admin décide ----------
    @Transactional
    public Report updateStatus(Long reportId, ReportStatus status, UUID adminId) {
        userVerifier.verifierAdmin(adminId);
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Signalement introuvable"));

        if (report.getStatus() != ReportStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce signalement a déjà été traité");
        }
        if (status == ReportStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez REVIEWED (accepter) ou REJECTED (rejeter)");
        }

        if (status == ReportStatus.REJECTED) {
            // Rejet : le contenu reste
            report.setStatus(ReportStatus.REJECTED);
            Report saved = reportRepository.save(report);
            // RabbitMQ : on prévient celui qui a signalé
            eventPublisher.publier(RabbitMQConfig.REPORT_TREATED,
                    CommunityEvent.of("REPORT_REJECTED", saved.getPostId(), saved.getReplyId(),
                            saved.getReportId(), saved.getUserId(), "Votre signalement a ete rejete"));
            return saved;
        }

        // Acceptation : on supprime le contenu signalé
        if (report.getReplyId() != null) {
            supprimerReponse(report.getReplyId());
        } else {
            supprimerPost(report.getPostId());
        }
        report.setStatus(ReportStatus.REVIEWED);
        Report saved = reportRepository.save(report);
        // RabbitMQ : on prévient celui qui a signalé
        eventPublisher.publier(RabbitMQConfig.REPORT_TREATED,
                CommunityEvent.of("REPORT_REVIEWED", saved.getPostId(), saved.getReplyId(),
                        saved.getReportId(), saved.getUserId(), "Votre signalement a ete accepte, contenu supprime"));
        return saved;
    }

    /** Supprime la réponse et clôture tous les signalements en attente sur elle */
    private void supprimerReponse(Long replyId) {
        replyRepository.findById(replyId).ifPresent(replyRepository::delete);
        reportRepository.findByReplyIdAndStatus(replyId, ReportStatus.PENDING)
                .forEach(r -> r.setStatus(ReportStatus.REVIEWED));
    }

    /** Supprime le post (avec ses réponses et avis) et clôture les signalements en attente */
    private void supprimerPost(Long postId) {
        replyRepository.deleteByPostId(postId);
        reviewRepository.deleteByPostId(postId);
        postRepository.findById(postId).ifPresent(postRepository::delete);
        reportRepository.findByPostIdAndStatus(postId, ReportStatus.PENDING)
                .forEach(r -> r.setStatus(ReportStatus.REVIEWED));
    }
}
