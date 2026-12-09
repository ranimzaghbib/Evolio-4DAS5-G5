package com.evolio.communityservice.dto;

import com.evolio.communityservice.entity.ReportStatus;

import java.time.LocalDateTime;

public record ReportResponse(
        Long reportId,
        Long userId,
        Long postId,
        Long replyId,
        String reason,
        ReportStatus status,
        LocalDateTime createdAt) {
}
