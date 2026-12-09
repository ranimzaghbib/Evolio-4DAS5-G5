package com.evolio.messagerieservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConversationDTO {

    private Long id;

    // IDs des 2 participants (toujours 2 dans une conversation directe)
    private List<Long> participantIds;

    private LocalDateTime dateCreation;

    // Dernier message (pour l'aperçu dans la liste)
    private MessageDTO dernierMessage;

    // Nombre de messages non lus
    private Long messagesNonLus;
}
