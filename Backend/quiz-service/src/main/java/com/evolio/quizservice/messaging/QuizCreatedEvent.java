package com.evolio.quizservice.messaging;

import java.time.LocalDateTime;

// Le message envoyé dans RabbitMQ quand un formateur crée un nouveau quiz (converti en JSON)
public record QuizCreatedEvent(Long quizId, String title, String courseId, String courseTitle,
                               Integer questionCount, LocalDateTime date) {
}
