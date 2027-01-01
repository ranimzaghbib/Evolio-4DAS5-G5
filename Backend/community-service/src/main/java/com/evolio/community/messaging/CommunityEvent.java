package com.evolio.community.messaging;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Message envoyé dans RabbitMQ.
 * type    : POST_CREATED, REPLY_CREATED, REPORT_CREATED, REPORT_REVIEWED, REPORT_REJECTED
 * userId  : l'utilisateur concerné (celui qui doit être notifié)
 */
public record CommunityEvent(
        String type,
        Long postId,
        Long replyId,
        Long reportId,
        UUID userId,
        String message,
        LocalDateTime date
) {
    public static CommunityEvent of(String type, Long postId, Long replyId, Long reportId,
                                    UUID userId, String message) {
        return new CommunityEvent(type, postId, replyId, reportId, userId, message, LocalDateTime.now());
    }
}