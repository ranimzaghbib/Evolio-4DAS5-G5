package com.evolio.courseservice.messaging;

// Copie locale du message "quiz supprimé" publié par quiz-service
public record QuizDeletedEvent(Long quizId, String courseId) {
}
