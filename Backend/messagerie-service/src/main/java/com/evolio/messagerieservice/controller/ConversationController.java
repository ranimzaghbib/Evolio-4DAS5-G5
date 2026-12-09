package com.evolio.messagerieservice.controller;

import com.evolio.messagerieservice.dto.ConversationDTO;
import com.evolio.messagerieservice.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
@Tag(name = "Conversations", description = "Messagerie directe 1-à-1 entre apprenants et enseignants")
@CrossOrigin(origins = "*")
public class ConversationController {

    private final ConversationService conversationService;

    @PostMapping("/creer")
    @Operation(summary = "Créer ou récupérer une conversation",
               description = "Crée une conversation entre 2 utilisateurs. Si elle existe déjà, retourne la conversation existante.")
    public ResponseEntity<ConversationDTO> creerConversation(
            @RequestParam Long utilisateur1Id,
            @RequestParam Long utilisateur2Id) {
        ConversationDTO conv = conversationService.creerConversationDirecte(utilisateur1Id, utilisateur2Id);
        return new ResponseEntity<>(conv, HttpStatus.OK);
    }

    @GetMapping("/mes-conversations")
    @Operation(summary = "Mes conversations",
               description = "Liste toutes les conversations de l'utilisateur avec dernier message et nombre de non-lus")
    public ResponseEntity<List<ConversationDTO>> mesConversations(
            @Parameter(description = "ID de l'utilisateur") @RequestParam Long utilisateurId) {
        return ResponseEntity.ok(conversationService.getConversationsUtilisateur(utilisateurId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une conversation")
    public ResponseEntity<ConversationDTO> getConversation(
            @PathVariable Long id,
            @RequestParam Long utilisateurId) {
        return ResponseEntity.ok(conversationService.getConversationById(id, utilisateurId));
    }

    @PatchMapping("/{id}/marquer-lu")
    @Operation(summary = "Marquer les messages comme lus")
    public ResponseEntity<Void> marquerCommeLu(
            @PathVariable Long id,
            @RequestParam Long utilisateurId,
            @RequestBody Map<String, Long> body) {
        conversationService.marquerCommeLu(id, utilisateurId, body.get("messageId"));
        return ResponseEntity.ok().build();
    }
}
