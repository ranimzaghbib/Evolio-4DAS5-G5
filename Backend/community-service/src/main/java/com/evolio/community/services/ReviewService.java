package com.evolio.community.services;

import com.evolio.community.entities.Review;
import com.evolio.community.repositories.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final PostService postService;
    private final UserVerifier userVerifier;

    public Review create(Long postId, Review review) {
        postService.getById(postId);
        userVerifier.verifierConnecte(review.getUserId());
        review.setReviewId(null);
        review.setPostId(postId);
        return reviewRepository.save(review);
    }

    public List<Review> getByPost(Long postId) {
        return reviewRepository.findByPostId(postId);
    }

    public double moyenne(Long postId) {
        return getByPost(postId).stream()
                .mapToInt(Review::getRating)
                .average().orElse(0);
    }
}
