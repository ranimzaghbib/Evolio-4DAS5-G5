package com.evolio.quizservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    // Référence vers course-service (id MongoDB, pas de clé étrangère) : obligatoire
    private String courseId;

    // Copie des infos du cours (titre, description, niveau) : le quiz reste affiché
    // avec son cours même si le cours est supprimé ensuite dans course-service
    private String courseTitle;

    @Column(length = 5000)
    private String courseDescription;

    private String courseLevel;

    // Durée en minutes
    private Integer duration;

    private Integer passingScore;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Question> questions = new ArrayList<>();
}
