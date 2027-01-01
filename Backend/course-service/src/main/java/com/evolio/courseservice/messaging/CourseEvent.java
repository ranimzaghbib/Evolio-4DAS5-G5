package com.evolio.courseservice.messaging;

import com.evolio.courseservice.entity.Course;

// Le message envoyé dans RabbitMQ quand un cours change (converti en JSON)
// type = "PUBLISHED", "UPDATED", "UNPUBLISHED" ou "DELETED"
public record CourseEvent(String type, String courseId, String title, String description, String level) {

    // Le cours vient d'être publié : il devient visible
    public static CourseEvent published(Course c) {
        return new CourseEvent("PUBLISHED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }

    // Un cours publié vient d'être archivé : il n'est plus disponible
    public static CourseEvent unpublished(Course c) {
        return new CourseEvent("UNPUBLISHED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }

    public static CourseEvent updated(Course c) {
        return new CourseEvent("UPDATED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }

    public static CourseEvent deleted(Course c) {
        return new CourseEvent("DELETED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }
}
