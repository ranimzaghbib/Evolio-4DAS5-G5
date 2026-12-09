package com.evolio.quizservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Copie locale des seuls champs utiles du cours (pas de dépendance au code de course-service)
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CourseDTO {
    private String id;
    private String title;
    private String description;
    private String level;
    private String status;
}
