package com.evolio.community.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.UUID;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Post {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long postId;

    private UUID userId;

    @NotBlank(message = "Le titre est obligatoire")
    private String title;

    @NotBlank(message = "Le contenu est obligatoire")
    @Column(length = 5000)
    private String content;

    private LocalDateTime createdAt;

    // Statut du dernier signalement (non stocké en base, calculé à la lecture)
    @Transient
    private ReportStatus reportStatus;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
