package com.evolio.messagerieservice.dto;

import com.evolio.messagerieservice.entity.TypeMessage;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // N'inclut que les champs non-null
public class MessageDTO {

    private Long id;

    @NotNull(message = "L'ID de la conversation est obligatoire")
    private Long conversationId;

    @NotNull(message = "L'ID de l'auteur est obligatoire")
    private Long auteurId;

    @NotBlank(message = "Le contenu est obligatoire")
    private String contenu;

    private TypeMessage type; // TEXTE par défaut

    private String fichierUrl; // Seulement pour VOCAL, FICHIER, IMAGE

    private Integer duree; // Seulement pour VOCAL

    private LocalDateTime dateEnvoi;

    private boolean modifie;

    // supprime est volontairement caché (soft delete interne)
}
