package com.evolio.quizservice.controller;

import com.evolio.quizservice.dto.QuizPlayResponse;
import com.evolio.quizservice.dto.SubmitAttemptRequest;
import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.service.AttemptService;
import com.evolio.quizservice.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
@Tag(name = "Quiz", description = "Gestion des quiz d'un cours et passage d'un quiz par un étudiant")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final AttemptService attemptService;

    @Operation(summary = "Lister les quiz", description = "Tous les quiz, ou ceux d'un cours avec ?courseId=")
    @ApiResponse(responseCode = "200", description = "Liste des quiz")
    @GetMapping
    public List<Quiz> findAll(@RequestParam(required = false) String courseId) {
        return quizService.findAll(courseId);
    }

    @Operation(summary = "Détail d'un quiz (avec les bonnes réponses, vue formateur)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Quiz trouvé"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")})
    @GetMapping("/{id}")
    public Quiz findById(@PathVariable Long id) {
        return quizService.findById(id);
    }

    // Vue "étudiant" : le quiz sans les bonnes réponses
    @Operation(summary = "Quiz à jouer (vue étudiant, sans les bonnes réponses)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Quiz à jouer"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")})
    @GetMapping("/{id}/play")
    public QuizPlayResponse play(@PathVariable Long id) {
        return QuizPlayResponse.from(quizService.findById(id));
    }

    @Operation(summary = "Créer un quiz",
            description = "Vérifie en synchrone (OpenFeign) que le cours existe dans course-service, "
                    + "puis publie l'événement RabbitMQ quiz.created")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Quiz créé"),
            @ApiResponse(responseCode = "400", description = "courseId manquant ou cours introuvable"),
            @ApiResponse(responseCode = "503", description = "course-service indisponible")})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Quiz create(@RequestBody Quiz quiz) {
        return quizService.create(quiz);
    }

    @Operation(summary = "Modifier un quiz")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Quiz modifié"),
            @ApiResponse(responseCode = "400", description = "Cours introuvable"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable"),
            @ApiResponse(responseCode = "503", description = "course-service indisponible")})
    @PutMapping("/{id}")
    public Quiz update(@PathVariable Long id, @RequestBody Quiz quiz) {
        return quizService.update(id, quiz);
    }

    @Operation(summary = "Supprimer un quiz", description = "Publie l'événement RabbitMQ quiz.deleted")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Quiz supprimé"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable"),
            @ApiResponse(responseCode = "409", description = "Le quiz a déjà des tentatives")})
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        quizService.delete(id);
    }

    @Operation(summary = "Ajouter une question à un quiz")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Question ajoutée"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")})
    @PostMapping("/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Quiz addQuestion(@PathVariable Long id, @RequestBody Question question) {
        return quizService.addQuestion(id, question);
    }

    @Operation(summary = "Envoyer les réponses d'un étudiant (tentative)",
            description = "Vérifie en synchrone (OpenFeign) que le cours est PUBLISHED dans course-service, "
                    + "puis corrige les réponses et calcule le score")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tentative corrigée et enregistrée"),
            @ApiResponse(responseCode = "400", description = "Réponses invalides (question ou option hors du quiz)"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable"),
            @ApiResponse(responseCode = "409", description = "Cours non publié ou supprimé"),
            @ApiResponse(responseCode = "503", description = "course-service indisponible")})
    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public Attempt submitAttempt(@PathVariable Long id, @Valid @RequestBody SubmitAttemptRequest request) {
        return attemptService.submit(id, request);
    }
}
