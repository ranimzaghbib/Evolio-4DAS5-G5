package tn.esprit.userservice.ai.controller;

import tn.esprit.userservice.ai.dto.ChatRequest;
import tn.esprit.userservice.ai.dto.ChatResponse;
import tn.esprit.userservice.ai.Service.AiService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    // Injection du service
    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    // Endpoint pour discuter avec l'IA
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody ChatRequest request
    ) {

        ChatResponse response = aiService.askQuestion(
                request.question(),
                request.history()
        );

        return ResponseEntity.ok(response);
    }
}