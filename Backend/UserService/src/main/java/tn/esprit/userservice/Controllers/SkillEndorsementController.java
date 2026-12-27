
package tn.esprit.userservice.Controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.userservice.Dto.SkillEndorsementRequestDTO;
import tn.esprit.userservice.Dto.SkillEndorsementResponseDTO;

import tn.esprit.userservice.Security.AccessGuard;
import tn.esprit.userservice.Service.SkillEndorsementService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SkillEndorsementController {

    private final SkillEndorsementService endorsementService;
    private final AccessGuard access;

    // Ajouter une recommandation : l'auteur est l'utilisateur du jeton
    @PostMapping("/skills/{skillId}/endorsements")
    @ResponseStatus(HttpStatus.CREATED)
    public SkillEndorsementResponseDTO createEndorsement(
            @PathVariable UUID skillId,
            @Valid @RequestBody SkillEndorsementRequestDTO dto) {

        return endorsementService.createEndorsement(
                skillId,
                access.currentUserId(),
                dto
        );
    }

    // Consulter les recommandations d'une compétence
    @GetMapping("/skills/{skillId}/endorsements")
    public List<SkillEndorsementResponseDTO> getEndorsementsBySkill(
            @PathVariable UUID skillId) {

        return endorsementService.getEndorsementsBySkill(skillId);
    }

    // Supprimer une recommandation : seul son auteur (utilisateur du jeton)
    @DeleteMapping("/endorsements/{endorsementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEndorsement(
            @PathVariable UUID endorsementId) {

        endorsementService.deleteEndorsement(
                endorsementId,
                access.currentUserId()
        );
    }
}
