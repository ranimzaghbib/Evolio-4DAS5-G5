package com.evolio.quizservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifiant de l'étudiant dans UserService (UUID), vérifié par OpenFeign à la soumission
    @Column(name = "user_uuid")
    private String userId;

    private Integer score;

    private Boolean passed;

    private LocalDateTime date;

    // Pas de questions (ni de bonnes réponses) dans le résultat d'une tentative
    @ManyToOne
    @JsonIgnoreProperties("questions")
    private Quiz quiz;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentAnswer> answers = new ArrayList<>();
}
