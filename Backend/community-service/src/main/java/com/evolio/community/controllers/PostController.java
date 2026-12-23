package com.evolio.community.controllers;

import com.evolio.community.entities.*;
import com.evolio.community.services.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/community/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final ReplyService replyService;
    private final ReviewService reviewService;

    // ---------- Posts ----------
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Post create(@Valid @RequestBody Post post) {
        return postService.create(post);
    }

    @GetMapping
    public List<Post> getAll() {
        return postService.getAll();
    }

    @GetMapping("/{id}")
    public Post getById(@PathVariable Long id) {
        return postService.getById(id);
    }

    @PutMapping("/{id}")
    public Post update(@PathVariable Long id, @Valid @RequestBody Post post) {
        return postService.update(id, post);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @RequestParam UUID userId) {
        postService.delete(id, userId);
    }

    // ---------- Replies ----------
    @PostMapping("/{postId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public Reply addReply(@PathVariable Long postId, @Valid @RequestBody Reply reply) {
        return replyService.create(postId, reply);
    }

    @GetMapping("/{postId}/replies")
    public List<Reply> getReplies(@PathVariable Long postId) {
        return replyService.getByPost(postId);
    }

    @DeleteMapping("/replies/{replyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReply(@PathVariable Long replyId, @RequestParam UUID userId) {
        replyService.delete(replyId, userId);
    }

    // ---------- Reviews ----------
    @PostMapping("/{postId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review addReview(@PathVariable Long postId, @Valid @RequestBody Review review) {
        return reviewService.create(postId, review);
    }

    @GetMapping("/{postId}/reviews")
    public List<Review> getReviews(@PathVariable Long postId) {
        return reviewService.getByPost(postId);
    }

    @GetMapping("/{postId}/reviews/average")
    public double getAverage(@PathVariable Long postId) {
        return reviewService.moyenne(postId);
    }
}
