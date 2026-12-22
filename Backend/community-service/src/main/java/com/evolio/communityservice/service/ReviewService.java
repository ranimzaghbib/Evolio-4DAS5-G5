package com.evolio.communityservice.service;

import com.evolio.communityservice.dto.ReviewRequest;
import com.evolio.communityservice.dto.ReviewResponse;
import com.evolio.communityservice.dto.ReviewSummaryResponse;
import com.evolio.communityservice.dto.ReviewUpdateRequest;
import com.evolio.communityservice.entity.Review;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.exception.ConflictException;
import com.evolio.communityservice.exception.ResourceNotFoundException;
import com.evolio.communityservice.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;

    public ReviewService(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public ReviewResponse create(Long userId, ReviewRequest request) {
        if (reviewRepository.existsByUserIdAndCourseId(userId, request.courseId())) {
            throw new ConflictException("Vous avez déjà publié un avis pour ce cours");
        }
        Review review = new Review();
        review.setCourseId(request.courseId());
        review.setUserId(userId);
        review.setRating(request.rating());
        review.setComment(clean(request.comment()));
        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getByCourse(Long courseId) {
        return reviewRepository.findByCourseIdOrderByIdDesc(courseId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReviewResponse getById(Long id) {
        return toResponse(findReview(id));
    }

    @Transactional(readOnly = true)
    public ReviewSummaryResponse getSummary(Long courseId) {
        Double average = reviewRepository.findAverageRatingByCourseId(courseId);
        double rounded = (average == null) ? 0.0 : Math.round(average * 100.0) / 100.0;
        return new ReviewSummaryResponse(courseId, rounded, reviewRepository.countByCourseId(courseId));
    }

    @Transactional
    public ReviewResponse update(Long id, Long userId, ReviewUpdateRequest request) {
        Review review = findReview(id);
        Permissions.requireAuthor(review.getUserId(), userId);
        review.setRating(request.rating());
        review.setComment(clean(request.comment()));
        return toResponse(review);
    }

    @Transactional
    public void delete(Long id, Long userId, Role role) {
        Review review = findReview(id);
        Permissions.requireAuthorOrAdmin(review.getUserId(), userId, role);
        reviewRepository.delete(review);
    }

    private Review findReview(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis introuvable : " + id));
    }

    private String clean(String comment) {
        if (comment == null || comment.isBlank()) {
            return null;
        }
        return comment.trim();
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getCourseId(),
                review.getUserId(),
                review.getRating(),
                review.getComment());
    }
}
