package com.evolio.messagerieservice.service;

import com.evolio.messagerieservice.dto.MessageDTO;
import com.evolio.messagerieservice.entity.Message;
import com.evolio.messagerieservice.entity.TypeMessage;
import com.evolio.messagerieservice.exception.BusinessException;
import com.evolio.messagerieservice.exception.ResourceNotFoundException;
import com.evolio.messagerieservice.repository.ConversationRepository;
import com.evolio.messagerieservice.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;

    /**
     * Envoyer un message dans une conversation.
     */
    public MessageDTO envoyerMessage(MessageDTO dto) {
        log.info("Envoi message {} dans conversation ID: {}", dto.getType(), dto.getConversationId());

        // Vérifier que la conversation existe
        var conv = conversationRepository.findById(dto.getConversationId())
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", dto.getConversationId()));

        // Vérifier que l'auteur est participant
        if (!conv.getParticipantIds().contains(dto.getAuteurId())) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }

        // Valider selon le type
        TypeMessage type = dto.getType() != null ? dto.getType() : TypeMessage.TEXTE;
        if (type != TypeMessage.TEXTE && (dto.getFichierUrl() == null || dto.getFichierUrl().isBlank())) {
            throw new BusinessException("Un message de type " + type + " nécessite un fichierUrl");
        }

        Message message = Message.builder()
                .conversationId(dto.getConversationId())
                .auteurId(dto.getAuteurId())
                .contenu(dto.getContenu())
                .type(type)
                .fichierUrl(dto.getFichierUrl())
                .duree(dto.getDuree())
                .build();

        Message saved = messageRepository.save(message);
        log.info("Message envoyé, ID: {}, type: {}", saved.getId(), saved.getType());
        return toDTO(saved);
    }

    /**
     * Lister tous les messages d'une conversation.
     */
    @Transactional(readOnly = true)
    public List<MessageDTO> getMessagesConversation(Long conversationId, Long utilisateurId) {
        log.info("Récupération messages conversation ID: {}", conversationId);

        var conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", conversationId));

        if (!conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }

        return messageRepository.findByConversationIdOrderByDateEnvoiAsc(conversationId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Modifier le contenu d'un message (auteur uniquement).
     */
    public MessageDTO modifierMessage(Long messageId, String nouveauContenu, Long auteurId) {
        log.info("Modification message ID: {}", messageId);

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        if (!message.getAuteurId().equals(auteurId)) {
            throw new BusinessException("Vous ne pouvez modifier que vos propres messages");
        }
        if (message.isSupprime()) {
            throw new BusinessException("Impossible de modifier un message supprimé");
        }
        if (message.getType() != TypeMessage.TEXTE) {
            throw new BusinessException("Seuls les messages texte peuvent être modifiés");
        }

        message.setContenu(nouveauContenu);
        message.setModifie(true);

        Message updated = messageRepository.save(message);
        log.info("Message modifié");
        return toDTO(updated);
    }

    /**
     * Supprimer un message (soft delete — l'auteur uniquement).
     */
    public MessageDTO supprimerMessage(Long messageId, Long auteurId) {
        log.info("Suppression message ID: {}", messageId);

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        if (!message.getAuteurId().equals(auteurId)) {
            throw new BusinessException("Vous ne pouvez supprimer que vos propres messages");
        }

        message.setSupprime(true);
        message.setContenu("[Message supprimé]");

        Message updated = messageRepository.save(message);
        log.info("Message supprimé (soft delete)");
        return toDTO(updated);
    }

    /**
     * Convertir une entité Message en DTO.
     * Méthode publique pour être utilisée par ConversationService.
     */
    public MessageDTO toDTO(Message message) {
        // Ne pas inclure les messages supprimés dans les DTOs
        if (message.isSupprime()) {
            return MessageDTO.builder()
                    .id(message.getId())
                    .conversationId(message.getConversationId())
                    .auteurId(message.getAuteurId())
                    .contenu("[Message supprimé]")
                    .type(message.getType())
                    .dateEnvoi(message.getDateEnvoi())
                    .build();
        }

        return MessageDTO.builder()
                .id(message.getId())
                .conversationId(message.getConversationId())
                .auteurId(message.getAuteurId())
                .contenu(message.getContenu())
                .type(message.getType())
                .fichierUrl(message.getFichierUrl())
                .duree(message.getDuree())
                .dateEnvoi(message.getDateEnvoi())
                .modifie(message.isModifie())
                .build();
    }
}
