package com.evolio.communityservice.service;

import com.evolio.communityservice.dto.PageResponse;
import com.evolio.communityservice.dto.PostRequest;
import com.evolio.communityservice.dto.PostResponse;
import com.evolio.communityservice.dto.PostUpdateRequest;
import com.evolio.communityservice.entity.Post;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.exception.ResourceNotFoundException;
import com.evolio.communityservice.repository.PostRepository;
import com.evolio.communityservice.repository.ReplyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final ReplyRepository replyRepository;

    public PostService(PostRepository postRepository, ReplyRepository replyRepository) {
        this.postRepository = postRepository;
        this.replyRepository = replyRepository;
    }

    @Transactional
    public PostResponse create(Long userId, PostRequest request) {
        Post post = new Post();
        post.setCourseId(request.courseId());
        post.setUserId(userId);
        post.setTitle(request.title().trim());
        post.setContent(request.content().trim());
        return toResponse(postRepository.save(post));
    }

    @Transactional(readOnly = true)
    public PageResponse<PostResponse> getAll(Long courseId, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> result = (courseId == null)
                ? postRepository.findAll(pageable)
                : postRepository.findByCourseId(courseId, pageable);
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PostResponse getById(Long id) {
        return toResponse(findPost(id));
    }

    @Transactional
    public PostResponse update(Long id, Long userId, PostUpdateRequest request) {
        Post post = findPost(id);
        Permissions.requireAuthor(post.getUserId(), userId);
        post.setTitle(request.title().trim());
        post.setContent(request.content().trim());
        return toResponse(post);
    }

    @Transactional
    public void delete(Long id, Long userId, Role role) {
        Post post = findPost(id);
        Permissions.requireAuthorOrAdmin(post.getUserId(), userId, role);
        postRepository.delete(post);
    }

    /** Utilisé aussi par ReplyService et ReportService. */
    public Post findPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post introuvable : " + id));
    }

    private PostResponse toResponse(Post post) {
        return new PostResponse(
                post.getId(),
                post.getCourseId(),
                post.getUserId(),
                post.getTitle(),
                post.getContent(),
                post.getCreatedAt(),
                replyRepository.countByPostId(post.getId()));
    }
}
