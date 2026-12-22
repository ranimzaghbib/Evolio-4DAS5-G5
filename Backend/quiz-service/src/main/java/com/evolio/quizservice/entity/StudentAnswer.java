package com.evolio.quizservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StudentAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long selectedOptionId;

    @ManyToOne
    @JsonIgnoreProperties("options")
    private Question question;

    @ManyToOne
    @JsonIgnore
    private Attempt attempt;
}
