package com.evolio.community.services;

import com.evolio.community.dto.UserDTO;
import com.evolio.community.entities.Post;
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

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final ReplyRepository replyRepository;
    private final ReviewRepository reviewRepository;
    private final ReportRepository reportRepository;
    private final UserVerifier userVerifier;
    private final CommunityEventPublisher eventPublisher;

    public Post create(Post post) {
    userVerifier.verifierConnecte(post.getUserId());   // appel synchrone Feign
    post.setPostId(null);
    Post saved = postRepository.save(post);

    // appel asynchrone RabbitMQ
    eventPublisher.publier(RabbitMQConfig.POST_CREATED,
            CommunityEvent.of("POST_CREATED", saved.getPostId(), null, null,
                    saved.getUserId(), "Nouveau post : " + saved.getTitle()));
    return saved;
}

    public List<Post> getAll() {
        List<Post> posts = postRepository.findAllByOrderByCreatedAtDesc();
        posts.forEach(this::ajouterStatutSignalement);
        return posts;
    }

    public Post getById(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post introuvable"));
        return ajouterStatutSignalement(post);
    }

    /** Remplit reportStatus avec le statut du dernier signalement du post (null si jamais signalé) */
    private Post ajouterStatutSignalement(Post post) {
        reportRepository.findFirstByPostIdAndReplyIdIsNullOrderByCreatedAtDesc(post.getPostId())
                .ifPresent(r -> post.setReportStatus(r.getStatus()));
        return post;
    }

    public Post update(Long id, Post data) {
        Post post = getById(id);
        userVerifier.verifierConnecte(data.getUserId());
        if (!post.getUserId().equals(data.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous n'etes pas l'auteur du post");
        }
        post.setTitle(data.getTitle());
        post.setContent(data.getContent());
        return ajouterStatutSignalement(postRepository.save(post));
    }

    @Transactional
    public void delete(Long id, UUID userId) {
        Post post = getById(id);
        UserDTO user = userVerifier.verifierConnecte(userId);
        boolean auteur = post.getUserId().equals(userId);
        if (!auteur && !userVerifier.isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Suppression non autorisee");
        }
        replyRepository.deleteByPostId(id);
        reviewRepository.deleteByPostId(id);
        reportRepository.deleteByPostId(id);
        postRepository.delete(post);
    }
}
