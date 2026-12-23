
package tn.esprit.userservice.Controllers;

import org.springframework.security.access.prepost.PreAuthorize;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.userservice.Dto.LearningProfileResponseDTO;
import tn.esprit.userservice.Dto.LearningQuizRequestDTO;

import tn.esprit.userservice.Service.LearningProfileService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class LearningProfileController {

    private final LearningProfileService learningProfileService;

    // 1. Soumettre le quiz Learning DNA
    @PreAuthorize("@access.isUser(#userId)")
    @PostMapping("/{userId}/learning-profile")
    @ResponseStatus(HttpStatus.CREATED)
    public LearningProfileResponseDTO submitQuiz(
            @PathVariable UUID userId,
            @Valid @RequestBody LearningQuizRequestDTO quizDTO) {

        return learningProfileService.submitQuiz(userId, quizDTO);
    }

    // 2. Récupérer le dernier profil Learning DNA
    @PreAuthorize("@access.isUser(#userId)")
    @GetMapping("/{userId}/learning-profile")
    public LearningProfileResponseDTO getLatestProfile(
            @PathVariable UUID userId) {

        return learningProfileService.getLatestProfile(userId);
    }

    // 3. Récupérer l'historique des profils
    @PreAuthorize("@access.isUser(#userId)")
    @GetMapping("/{userId}/learning-profile/history")
    public List<LearningProfileResponseDTO> getProfileHistory(
            @PathVariable UUID userId) {

        return learningProfileService.getProfileHistory(userId);
    }
}
