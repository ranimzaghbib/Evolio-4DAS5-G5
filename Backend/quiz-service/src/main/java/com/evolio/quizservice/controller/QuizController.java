package com.evolio.quizservice.controller;

import com.evolio.quizservice.dto.QuizPlayResponse;
import com.evolio.quizservice.dto.SubmitAttemptRequest;
import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.service.AttemptService;
import com.evolio.quizservice.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final AttemptService attemptService;

    @GetMapping
    public List<Quiz> findAll(@RequestParam(required = false) String courseId) {
        return quizService.findAll(courseId);
    }

    @GetMapping("/{id}")
    public Quiz findById(@PathVariable Long id) {
        return quizService.findById(id);
    }

    // Vue "étudiant" : le quiz sans les bonnes réponses
    @GetMapping("/{id}/play")
    public QuizPlayResponse play(@PathVariable Long id) {
        return QuizPlayResponse.from(quizService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Quiz create(@RequestBody Quiz quiz) {
        return quizService.create(quiz);
    }

    @PutMapping("/{id}")
    public Quiz update(@PathVariable Long id, @RequestBody Quiz quiz) {
        return quizService.update(id, quiz);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        quizService.delete(id);
    }

    @PostMapping("/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Quiz addQuestion(@PathVariable Long id, @RequestBody Question question) {
        return quizService.addQuestion(id, question);
    }

    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public Attempt submitAttempt(@PathVariable Long id, @Valid @RequestBody SubmitAttemptRequest request) {
        return attemptService.submit(id, request);
    }
}
