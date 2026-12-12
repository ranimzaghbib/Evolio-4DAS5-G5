package com.evolio.quizservice.messaging;

// Le message envoyé dans RabbitMQ quand un quiz est supprimé (converti en JSON)
public record QuizDeletedEvent(Long quizId, String courseId) {
}
