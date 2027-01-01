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
import com.evolio.community.config.RabbitMQConfig;
import com.evolio.community.entities.Post;
import com.evolio.community.messaging.CommunityEvent;
import com.evolio.community.messaging.CommunityEventPublisher;

@Service
@RequiredArgsConstructor
public class ReplyService {

    private final ReplyRepository replyRepository;
    private final ReportRepository reportRepository;
    private final PostService postService;
    private final UserVerifier userVerifier;
    private final CommunityEventPublisher eventPublisher;


    public Reply create(Long postId, Reply reply) {
    Post post = postService.getById(postId);            // le post doit exister
    userVerifier.verifierConnecte(reply.getUserId());   // appel synchrone Feign
    reply.setReplyId(null);
    reply.setPostId(postId);
    Reply saved = replyRepository.save(reply);

    // on notifie l'AUTEUR DU POST qu'il a reçu une réponse
    eventPublisher.publier(RabbitMQConfig.REPLY_CREATED,
            CommunityEvent.of("REPLY_CREATED", postId, saved.getReplyId(), null,
                    post.getUserId(), "Nouvelle reponse sur votre post : " + post.getTitle()));
    return saved;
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
