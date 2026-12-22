package com.evolio.communityservice.controller;

import com.evolio.communityservice.dto.PageResponse;
import com.evolio.communityservice.dto.PostRequest;
import com.evolio.communityservice.dto.PostResponse;
import com.evolio.communityservice.dto.ReplyRequest;
import com.evolio.communityservice.dto.ReplyResponse;
import com.evolio.communityservice.dto.PostUpdateRequest;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.service.PostService;
import com.evolio.communityservice.service.ReplyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;
    private final ReplyService replyService;

    public PostController(PostService postService, ReplyService replyService) {
        this.postService = postService;
        this.replyService = replyService;
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody PostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.create(userId, request));
    }

    @GetMapping
    public PageResponse<PostResponse> getAll(
            @RequestParam(name = "courseId", required = false) Long courseId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return postService.getAll(courseId, page, size);
    }

    @GetMapping("/{id}")
    public PostResponse getById(@PathVariable("id") Long id) {
        return postService.getById(id);
    }

    @PutMapping("/{id}")
    public PostResponse update(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody PostUpdateRequest request) {
        return postService.update(id, userId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") Role role) {
        postService.delete(id, userId, role);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{postId}/replies")
    public ResponseEntity<ReplyResponse> createReply(
            @PathVariable("postId") Long postId,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(replyService.create(postId, userId, request));
    }

    @GetMapping("/{postId}/replies")
    public List<ReplyResponse> getReplies(@PathVariable("postId") Long postId) {
        return replyService.getByPost(postId);
    }
}
