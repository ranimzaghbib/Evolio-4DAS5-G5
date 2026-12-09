package com.evolio.communityservice.dto;

public record ReviewResponse(
        Long reviewId,
        Long courseId,
        Long userId,
        Integer rating,
        String comment) {
}
