package com.evolio.messagerieservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "conversations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeConversation type;

    @Column(length = 200)
    private String titre;

    // Liste des IDs des participants (stockée en JSON)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "participant_ids", columnDefinition = "json", nullable = false)
    @Builder.Default
    private List<Long> participantIds = new ArrayList<>();

    // Map: utilisateurId -> dernierMessageLuId (stockée en JSON)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "derniers_messages_lus", columnDefinition = "json")
    @Builder.Default
    private Map<Long, Long> derniersMessagesLus = new HashMap<>();

    // Référence optionnelle vers un cours (conversations de groupe)
    @Column(name = "cours_id")
    private Long coursId;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        if (participantIds == null) {
            participantIds = new ArrayList<>();
        }
        if (derniersMessagesLus == null) {
            derniersMessagesLus = new HashMap<>();
        }
    }
}
