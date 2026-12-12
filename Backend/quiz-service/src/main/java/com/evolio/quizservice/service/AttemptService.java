package com.evolio.quizservice.service;

import com.evolio.quizservice.dto.AnswerRequest;
import com.evolio.quizservice.dto.SubmitAttemptRequest;
import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.entity.Option;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.entity.StudentAnswer;
import com.evolio.quizservice.client.UserClient;
import feign.FeignException;
import com.evolio.quizservice.repository.AttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AttemptService {

    private final AttemptRepository attemptRepository;
    private final QuizService quizService;
    private final UserClient userClient;

    /**
     * Corrige les réponses d'un étudiant : le score est la somme des points des questions
     * correctement répondues, et la tentative est réussie si score >= passingScore.
     */
    public Attempt submit(Long quizId, SubmitAttemptRequest request) {
        Quiz quiz = quizService.findById(quizId);
        checkStudentExists(request.userId());   // appel SYNCHRONE n°2 : UserService
        Map<Long, Question> questions = quiz.getQuestions().stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));

        Attempt attempt = new Attempt();
        attempt.setUserId(request.userId());
        attempt.setQuiz(quiz);
        attempt.setDate(LocalDateTime.now());

        int score = 0;
        Set<Long> answered = new HashSet<>();
        for (AnswerRequest answerRequest : request.answers()) {
            Question question = questions.get(answerRequest.questionId());
            if (question == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La question " + answerRequest.questionId() + " n'appartient pas au quiz " + quizId);
            }
            if (!answered.add(question.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Plusieurs réponses pour la question " + question.getId());
            }

            StudentAnswer answer = new StudentAnswer();
            answer.setQuestion(question);
            answer.setSelectedOptionId(answerRequest.selectedOptionId());
            answer.setAttempt(attempt);
            attempt.getAnswers().add(answer);

            if (isCorrect(question, answerRequest.selectedOptionId()) && question.getPoints() != null) {
                score += question.getPoints();
            }
        }

        attempt.setScore(score);
        attempt.setPassed(quiz.getPassingScore() == null || score >= quiz.getPassingScore());
        Attempt saved = attemptRepository.save(attempt);

        return saved;
    }

    // Communication SYNCHRONE n°2 : on demande à UserService (OpenFeign) si l'étudiant existe
    // avant d'enregistrer sa tentative.
    private void checkStudentExists(String userId) {
        try {
            UUID.fromString(userId);   // les id de UserService sont des UUID
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant d'étudiant invalide : " + userId);
        }
        try {
            userClient.getUserById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Étudiant introuvable dans UserService : " + userId);
        } catch (FeignException e) {
            // UserService a répondu avec une autre erreur (500, ...)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "UserService a renvoyé une erreur, réessayez plus tard", e);
        } catch (RuntimeException e) {
            // Cas de panne : UserService arrêté ou absent d'Eureka
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "UserService indisponible : impossible de vérifier l'étudiant " + userId, e);
        }
    }

    private boolean isCorrect(Question question, Long selectedOptionId) {
        if (selectedOptionId == null) {
            return false; // question sans réponse
        }
        Option selected = question.getOptions().stream()
                .filter(o -> o.getId().equals(selectedOptionId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "L'option " + selectedOptionId + " n'appartient pas à la question " + question.getId()));
        return Boolean.TRUE.equals(selected.getCorrect());
    }

    @Transactional(readOnly = true)
    public Attempt findById(Long id) {
        return attemptRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tentative introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Attempt> find(String userId, Long quizId) {
        if (userId != null && quizId != null) {
            return attemptRepository.findByUserIdAndQuizId(userId, quizId);
        }
        if (userId != null) {
            return attemptRepository.findByUserId(userId);
        }
        if (quizId != null) {
            return attemptRepository.findByQuizId(quizId);
        }
        return attemptRepository.findAll();
    }
}
