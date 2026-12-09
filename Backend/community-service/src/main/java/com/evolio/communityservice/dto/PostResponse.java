package com.evolio.communityservice.dto;

import java.time.LocalDateTime;

public record PostResponse(
        Long postId,
        Long courseId,
        Long userId,
        String title,
        String content,
        LocalDateTime createdAt,
        long repliesCount) {
}
