package com.evolio.messagerieservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false)
    private Long conversationId;

    // ID de l'auteur (référence vers user-service)
    @Column(name = "auteur_id", nullable = false)
    private Long auteurId;

    @Column(nullable = false, length = 2000)
    private String contenu;

    // Type de message : TEXTE, VOCAL, FICHIER, IMAGE
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private TypeMessage type = TypeMessage.TEXTE;

    // URL du fichier (pour VOCAL, FICHIER, IMAGE)
    @Column(name = "fichier_url", length = 500)
    private String fichierUrl;

    // Durée en secondes (pour VOCAL)
    @Column(name = "duree")
    private Integer duree;

    @Column(name = "date_envoi", nullable = false, updatable = false)
    private LocalDateTime dateEnvoi;

    @Column(nullable = false)
    @Builder.Default
    private boolean modifie = false;

    // Soft delete : le message reste en base mais son contenu est masqué
    @Column(nullable = false)
    @Builder.Default
    private boolean supprime = false;

    @PrePersist
    protected void onCreate() {
        dateEnvoi = LocalDateTime.now();
        if (type == null) {
            type = TypeMessage.TEXTE;
        }
        modifie = false;
        supprime = false;
    }
}
