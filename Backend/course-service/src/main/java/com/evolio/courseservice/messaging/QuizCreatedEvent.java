package com.evolio.courseservice.messaging;

import java.time.LocalDateTime;

// Copie locale du message "quiz créé" publié par quiz-service
public record QuizCreatedEvent(Long quizId, String title, String courseId, String courseTitle,
                               Integer questionCount, LocalDateTime date) {
}
