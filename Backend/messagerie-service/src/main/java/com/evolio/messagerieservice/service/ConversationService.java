package com.evolio.messagerieservice.service;

import com.evolio.messagerieservice.dto.ConversationDTO;
import com.evolio.messagerieservice.dto.MessageDTO;
import com.evolio.messagerieservice.entity.Conversation;
import com.evolio.messagerieservice.entity.TypeConversation;
import com.evolio.messagerieservice.exception.BusinessException;
import com.evolio.messagerieservice.exception.ResourceNotFoundException;
import com.evolio.messagerieservice.repository.ConversationRepository;
import com.evolio.messagerieservice.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageService messageService;

    /**
     * Créer une conversation directe entre 2 utilisateurs.
     * Si une conversation directe existe déjà, la retourner.
     */
    public ConversationDTO creerConversationDirecte(Long utilisateur1Id, Long utilisateur2Id) {
        log.info("Création conversation directe entre {} et {}", utilisateur1Id, utilisateur2Id);

        if (utilisateur1Id.equals(utilisateur2Id)) {
            throw new BusinessException("Impossible de créer une conversation avec soi-même");
        }

        // Vérifier si une conversation directe existe déjà
        return conversationRepository
                .findDirecteEntreUtilisateurs("[" + utilisateur1Id + "]", "[" + utilisateur2Id + "]")
                .map(existing -> {
                    log.info("Conversation directe existante trouvée, ID: {}", existing.getId());
                    return toDTO(existing, utilisateur1Id);
                })
                .orElseGet(() -> {
                    List<Long> participants = new ArrayList<>();
                    participants.add(utilisateur1Id);
                    participants.add(utilisateur2Id);

                    Conversation conv = Conversation.builder()
                            .type(TypeConversation.DIRECTE)
                            .participantIds(participants)
                            .build();
                    conv = conversationRepository.save(conv);

                    log.info("Conversation directe créée, ID: {}", conv.getId());
                    return toDTO(conv, utilisateur1Id);
                });
    }

    /**
     * Créer une conversation de groupe.
     */
    public ConversationDTO creerConversationGroupe(ConversationDTO dto) {
        log.info("Création conversation groupe");

        if (dto.getParticipantIds() == null || dto.getParticipantIds().size() < 2) {
            throw new BusinessException("Un groupe nécessite au moins 2 participants");
        }

        Conversation conv = Conversation.builder()
                .type(TypeConversation.GROUPE)
                .participantIds(new ArrayList<>(dto.getParticipantIds()))
                .build();
        conv = conversationRepository.save(conv);

        log.info("Conversation groupe créée, ID: {}", conv.getId());
        return toDTO(conv, dto.getParticipantIds().get(0));
    }

    /**
     * Lister toutes les conversations d'un utilisateur.
     */
    @Transactional(readOnly = true)
    public List<ConversationDTO> getConversationsUtilisateur(Long utilisateurId) {
        log.info("Récupération conversations de l'utilisateur ID: {}", utilisateurId);

        return conversationRepository.findByUtilisateurId("[" + utilisateurId + "]").stream()
                .map(c -> toDTO(c, utilisateurId))
                .collect(Collectors.toList());
    }

    /**
     * Récupérer une conversation par ID.
     */
    @Transactional(readOnly = true)
    public ConversationDTO getConversationById(Long id, Long utilisateurId) {
        log.info("Récupération conversation ID: {}", id);

        Conversation conv = conversationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", id));

        // Vérifier que l'utilisateur est participant
        if (!conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }

        return toDTO(conv, utilisateurId);
    }

    /**
     * Ajouter un participant à un groupe.
     */
    public ConversationDTO ajouterParticipant(Long conversationId, Long utilisateurId) {
        log.info("Ajout participant {} à conversation ID: {}", utilisateurId, conversationId);

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", conversationId));

        if (conv.getType() == TypeConversation.DIRECTE) {
            throw new BusinessException("Impossible d'ajouter un participant à une conversation directe");
        }
        if (conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Cet utilisateur est déjà participant");
        }

        conv.getParticipantIds().add(utilisateurId);
        conv = conversationRepository.save(conv);

        log.info("Participant ajouté");
        return toDTO(conv, utilisateurId);
    }

    /**
     * Quitter un groupe (retirer soi-même).
     */
    public void quitterConversation(Long conversationId, Long utilisateurId) {
        log.info("Utilisateur {} quitte conversation ID: {}", utilisateurId, conversationId);

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", conversationId));

        if (conv.getType() == TypeConversation.DIRECTE) {
            throw new BusinessException("Impossible de quitter une conversation directe");
        }
        if (!conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }
        if (conv.getParticipantIds().size() <= 2) {
            throw new BusinessException("Un groupe doit avoir au moins 2 participants");
        }

        conv.getParticipantIds().remove(utilisateurId);
        conv.getDerniersMessagesLus().remove(utilisateurId);
        conversationRepository.save(conv);

        log.info("Utilisateur a quitté la conversation");
    }

    /**
     * Marquer les messages comme lus.
     */
    public void marquerCommeLu(Long conversationId, Long utilisateurId, Long messageId) {
        log.info("Marquage messages lus jusqu'à ID: {} pour utilisateur ID: {}", messageId, utilisateurId);

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", conversationId));

        if (!conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }

        conv.getDerniersMessagesLus().put(utilisateurId, messageId);
        conversationRepository.save(conv);

        log.info("Messages marqués comme lus");
    }

    /**
     * Supprimer une conversation (groupe uniquement).
     */
    public void supprimerConversation(Long id, Long utilisateurId) {
        log.info("Suppression conversation ID: {}", id);

        Conversation conv = conversationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", "id", id));

        if (!conv.getParticipantIds().contains(utilisateurId)) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }

        conversationRepository.delete(conv);
        log.info("Conversation supprimée");
    }

    // ---- Méthodes internes ----

    private ConversationDTO toDTO(Conversation conv, Long utilisateurId) {
        // Dernier message
        MessageDTO dernierMessage = messageRepository
                .findTopByConversationIdOrderByDateEnvoiDesc(conv.getId())
                .map(messageService::toDTO)
                .orElse(null);

        // Messages non lus
        Long dernierLuId = conv.getDerniersMessagesLus().getOrDefault(utilisateurId, 0L);
        long nonLus = messageRepository.countMessagesNonLus(conv.getId(), dernierLuId, utilisateurId);

        return ConversationDTO.builder()
                .id(conv.getId())
                .participantIds(new ArrayList<>(conv.getParticipantIds()))
                .dateCreation(conv.getDateCreation())
                .dernierMessage(dernierMessage)
                .messagesNonLus(nonLus)
                .build();
    }
}
