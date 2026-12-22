package com.evolio.communityservice.controller;

import com.evolio.communityservice.dto.ReviewRequest;
import com.evolio.communityservice.dto.ReviewResponse;
import com.evolio.communityservice.dto.ReviewSummaryResponse;
import com.evolio.communityservice.dto.ReviewUpdateRequest;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> create(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(userId, request));
    }

    @GetMapping
    public List<ReviewResponse> getByCourse(@RequestParam(name = "courseId") Long courseId) {
        return reviewService.getByCourse(courseId);
    }

    @GetMapping("/summary")
    public ReviewSummaryResponse getSummary(@RequestParam(name = "courseId") Long courseId) {
        return reviewService.getSummary(courseId);
    }

    @GetMapping("/{id}")
    public ReviewResponse getById(@PathVariable("id") Long id) {
        return reviewService.getById(id);
    }

    @PutMapping("/{id}")
    public ReviewResponse update(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReviewUpdateRequest request) {
        return reviewService.update(id, userId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") Role role) {
        reviewService.delete(id, userId, role);
        return ResponseEntity.noContent().build();
    }
}
