package com.evolio.quizservice.messaging;

// Copie locale du message publié par course-service quand un cours est modifié ou supprimé
// type = "UPDATED" ou "DELETED"
public record CourseEvent(String type, String courseId, String title, String description, String level) {
}
