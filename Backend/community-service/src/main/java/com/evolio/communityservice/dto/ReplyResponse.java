package com.evolio.communityservice.dto;

import java.time.LocalDateTime;

public record ReplyResponse(
        Long replyId,
        Long postId,
        Long userId,
        String content,
        LocalDateTime createdAt) {
}
