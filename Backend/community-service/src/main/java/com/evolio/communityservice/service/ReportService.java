package com.evolio.communityservice.service;

import com.evolio.communityservice.dto.ReportRequest;
import com.evolio.communityservice.dto.ReportResponse;
import com.evolio.communityservice.dto.ReportStatusRequest;
import com.evolio.communityservice.entity.Post;
import com.evolio.communityservice.entity.Reply;
import com.evolio.communityservice.entity.Report;
import com.evolio.communityservice.entity.ReportStatus;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.exception.BadRequestException;
import com.evolio.communityservice.exception.ConflictException;
import com.evolio.communityservice.exception.ResourceNotFoundException;
import com.evolio.communityservice.repository.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final PostService postService;
    private final ReplyService replyService;

    public ReportService(ReportRepository reportRepository, PostService postService, ReplyService replyService) {
        this.reportRepository = reportRepository;
        this.postService = postService;
        this.replyService = replyService;
    }

    /** Seul l'administrateur peut signaler un contenu. */
    @Transactional
    public ReportResponse create(Long userId, Role role, ReportRequest request) {
        Permissions.requireAdmin(role);

        Post post = postService.findPost(request.postId());
        Reply reply = null;

        if (request.replyId() != null) {
            reply = replyService.findReply(request.replyId());
            if (!reply.getPost().getId().equals(post.getId())) {
                throw new BadRequestException("Cette réponse n'appartient pas au post indiqué");
            }
            if (reportRepository.existsByReplyIdAndStatus(reply.getId(), ReportStatus.PENDING)) {
                throw new ConflictException("Cette réponse a déjà un signalement en attente");
            }
        } else if (reportRepository.existsByPostIdAndReplyIsNullAndStatus(post.getId(), ReportStatus.PENDING)) {
            throw new ConflictException("Ce post a déjà un signalement en attente");
        }

        Report report = new Report();
        report.setUserId(userId);
        report.setPost(post);
        report.setReply(reply);
        report.setReason(request.reason().trim());
        return toResponse(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> getAll(Role role, ReportStatus status) {
        Permissions.requireAdmin(role);
        List<Report> reports = (status == null)
                ? reportRepository.findAllByOrderByCreatedAtDesc()
                : reportRepository.findByStatusOrderByCreatedAtDesc(status);
        return reports.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ReportResponse getById(Long id, Role role) {
        Permissions.requireAdmin(role);
        return toResponse(findReport(id));
    }

    @Transactional
    public ReportResponse updateStatus(Long id, Role role, ReportStatusRequest request) {
        Permissions.requireAdmin(role);
        Report report = findReport(id);
        report.setStatus(request.status());
        return toResponse(report);
    }

    @Transactional
    public void delete(Long id, Role role) {
        Permissions.requireAdmin(role);
        reportRepository.delete(findReport(id));
    }

    private Report findReport(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Signalement introuvable : " + id));
    }

    private ReportResponse toResponse(Report report) {
        return new ReportResponse(
                report.getId(),
                report.getUserId(),
                report.getPost().getId(),
                report.getReply() != null ? report.getReply().getId() : null,
                report.getReason(),
                report.getStatus(),
                report.getCreatedAt());
    }
}
