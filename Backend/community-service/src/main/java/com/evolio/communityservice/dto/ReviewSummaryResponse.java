package com.evolio.communityservice.dto;

public record ReviewSummaryResponse(
        Long courseId,
        double averageRating,
        long reviewCount) {
}
