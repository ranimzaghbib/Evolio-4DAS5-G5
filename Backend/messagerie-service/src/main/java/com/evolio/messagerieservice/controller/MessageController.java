package com.evolio.messagerieservice.controller;

import com.evolio.messagerieservice.dto.MessageDTO;
import com.evolio.messagerieservice.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
@Tag(name = "Messages", description = "Envoi et gestion des messages (texte, vocal, fichier, image)")
@CrossOrigin(origins = "*")
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    @Operation(summary = "Envoyer un message",
               description = "Envoie un message texte, vocal, fichier ou image dans une conversation")
    public ResponseEntity<MessageDTO> envoyerMessage(@Valid @RequestBody MessageDTO dto) {
        MessageDTO sent = messageService.envoyerMessage(dto);
        return new ResponseEntity<>(sent, HttpStatus.CREATED);
    }

    @GetMapping("/conversation/{conversationId}")
    @Operation(summary = "Historique des messages",
               description = "Retourne tous les messages d'une conversation triés par date")
    public ResponseEntity<List<MessageDTO>> getMessages(
            @PathVariable Long conversationId,
            @RequestParam Long utilisateurId) {
        return ResponseEntity.ok(messageService.getMessagesConversation(conversationId, utilisateurId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un message",
               description = "Modifie le contenu d'un message texte (auteur uniquement)")
    public ResponseEntity<MessageDTO> modifierMessage(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @RequestParam Long auteurId) {
        MessageDTO updated = messageService.modifierMessage(id, body.get("contenu"), auteurId);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un message",
               description = "Suppression logique (contenu remplacé par '[Message supprimé]')")
    public ResponseEntity<Void> supprimerMessage(
            @PathVariable Long id,
            @RequestParam Long auteurId) {
        messageService.supprimerMessage(id, auteurId);
        return ResponseEntity.noContent().build();
    }
}
