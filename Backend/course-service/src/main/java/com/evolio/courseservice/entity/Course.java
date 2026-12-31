package com.evolio.courseservice.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "courses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Course {

    @Id
    private String id;

    private String title;
    private String description;
    private Double price;
    private String level;
    private String language;

    @Indexed
    private CourseStatus status = CourseStatus.DRAFT;

    // Référence vers UserService : UUID de l'utilisateur (pas de jointure entre bases)
    @Indexed
    private String instructorId;

    // Référence vers la collection "categories"
    @Indexed
    private String categoryId;

    private List<Module> modules = new ArrayList<>();

    // Nombre de quiz du cours, tenu à jour par les événements RabbitMQ de quiz-service
    private Integer quizCount;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
