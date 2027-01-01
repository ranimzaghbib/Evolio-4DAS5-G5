package com.evolio.quizservice.controller;

import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.service.AttemptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attempts")
@Tag(name = "Tentatives", description = "Résultats des quiz passés par les étudiants")
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    @Operation(summary = "Lister les tentatives", description = "Filtrer avec ?userId= et/ou ?quizId=")
    @ApiResponse(responseCode = "200", description = "Liste des tentatives")
    @GetMapping
    public List<Attempt> find(@RequestParam(required = false) Long userId,
                              @RequestParam(required = false) Long quizId) {
        return attemptService.find(userId, quizId);
    }

    @Operation(summary = "Détail d'une tentative")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tentative trouvée"),
            @ApiResponse(responseCode = "404", description = "Tentative introuvable")})
    @GetMapping("/{id}")
    public Attempt findById(@PathVariable Long id) {
        return attemptService.findById(id);
    }
}
