package com.evolio.community.services;

import com.evolio.community.dto.UserDTO;
import com.evolio.community.entities.Reply;
import com.evolio.community.repositories.ReplyRepository;
import com.evolio.community.repositories.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReplyService {

    private final ReplyRepository replyRepository;
    private final ReportRepository reportRepository;
    private final PostService postService;
    private final UserVerifier userVerifier;

    public Reply create(Long postId, Reply reply) {
        postService.getById(postId);                        // le post doit exister
        userVerifier.verifierConnecte(reply.getUserId());   // appel synchrone Feign
        reply.setReplyId(null);
        reply.setPostId(postId);
        return replyRepository.save(reply);
    }

    public List<Reply> getByPost(Long postId) {
        List<Reply> replies = replyRepository.findByPostIdOrderByCreatedAtAsc(postId);
        // Statut du dernier signalement de chaque réponse (null si jamais signalée)
        replies.forEach(r -> reportRepository.findFirstByReplyIdOrderByCreatedAtDesc(r.getReplyId())
                .ifPresent(rep -> r.setReportStatus(rep.getStatus())));
        return replies;
    }

    public void delete(Long replyId, UUID userId) {
        Reply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reponse introuvable"));
        UserDTO user = userVerifier.verifierConnecte(userId);
        if (!reply.getUserId().equals(userId) && !userVerifier.isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Suppression non autorisee");
        }
        replyRepository.delete(reply);
    }
}
