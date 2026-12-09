package com.evolio.communityservice.service;

import com.evolio.communityservice.dto.ReplyRequest;
import com.evolio.communityservice.dto.ReplyResponse;
import com.evolio.communityservice.entity.Post;
import com.evolio.communityservice.entity.Reply;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.exception.ResourceNotFoundException;
import com.evolio.communityservice.repository.ReplyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReplyService {

    private final ReplyRepository replyRepository;
    private final PostService postService;

    public ReplyService(ReplyRepository replyRepository, PostService postService) {
        this.replyRepository = replyRepository;
        this.postService = postService;
    }

    @Transactional
    public ReplyResponse create(Long postId, Long userId, ReplyRequest request) {
        Post post = postService.findPost(postId);
        Reply reply = new Reply();
        reply.setPost(post);
        reply.setUserId(userId);
        reply.setContent(request.content().trim());
        return toResponse(replyRepository.save(reply));
    }

    @Transactional(readOnly = true)
    public List<ReplyResponse> getByPost(Long postId) {
        postService.findPost(postId);
        return replyRepository.findByPostIdOrderByCreatedAtAsc(postId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReplyResponse getById(Long id) {
        return toResponse(findReply(id));
    }

    @Transactional
    public ReplyResponse update(Long id, Long userId, ReplyRequest request) {
        Reply reply = findReply(id);
        Permissions.requireAuthor(reply.getUserId(), userId);
        reply.setContent(request.content().trim());
        return toResponse(reply);
    }

    @Transactional
    public void delete(Long id, Long userId, Role role) {
        Reply reply = findReply(id);
        Permissions.requireAuthorOrAdmin(reply.getUserId(), userId, role);
        replyRepository.delete(reply);
    }

    /** Utilisé aussi par ReportService. */
    public Reply findReply(Long id) {
        return replyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réponse introuvable : " + id));
    }

    private ReplyResponse toResponse(Reply reply) {
        return new ReplyResponse(
                reply.getId(),
                reply.getPost().getId(),
                reply.getUserId(),
                reply.getContent(),
                reply.getCreatedAt());
    }
}
