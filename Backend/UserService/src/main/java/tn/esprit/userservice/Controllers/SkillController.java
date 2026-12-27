
package tn.esprit.userservice.Controllers;

import org.springframework.security.access.prepost.PreAuthorize;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.userservice.Dto.SkillRequestDTO;
import tn.esprit.userservice.Dto.SkillResponseDTO;
import tn.esprit.userservice.Service.SkillService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillService skillService;

    // Ajouter une compétence à un utilisateur
    @PreAuthorize("@access.isUser(#userId)")
    @PostMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SkillResponseDTO addSkill(
            @PathVariable UUID userId,
            @Valid @RequestBody SkillRequestDTO skillDTO) {

        return skillService.addSkill(userId, skillDTO);
    }

    // Récupérer toutes les compétences d'un utilisateur
    @GetMapping("/user/{userId}")
    public List<SkillResponseDTO> getSkillsByUser(
            @PathVariable UUID userId) {

        return skillService.getSkillsByUser(userId);
    }

    // Modifier une compétence
    @PreAuthorize("@access.ownsSkill(#skillId)")
    @PutMapping("/{skillId}")
    public SkillResponseDTO updateSkill(
            @PathVariable UUID skillId,
            @Valid @RequestBody SkillRequestDTO skillDTO) {

        return skillService.updateSkill(skillId, skillDTO);
    }

    // Supprimer une compétence
    @PreAuthorize("@access.ownsSkill(#skillId)")
    @DeleteMapping("/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSkill(@PathVariable UUID skillId) {

        skillService.deleteSkill(skillId);
    }
}
