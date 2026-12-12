package com.evolio.courseservice.messaging;

import com.evolio.courseservice.entity.Course;

// Le message envoyé dans RabbitMQ quand un cours est modifié ou supprimé (converti en JSON)
// type = "UPDATED" ou "DELETED"
public record CourseEvent(String type, String courseId, String title, String description, String level) {

    public static CourseEvent updated(Course c) {
        return new CourseEvent("UPDATED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }

    public static CourseEvent deleted(Course c) {
        return new CourseEvent("DELETED", c.getId(), c.getTitle(), c.getDescription(), c.getLevel());
    }
}
