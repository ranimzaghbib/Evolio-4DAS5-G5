package com.evolio.quizservice.service;

import com.evolio.quizservice.client.CourseClient;
import com.evolio.quizservice.client.CourseDTO;
import com.evolio.quizservice.dto.AnswerRequest;
import com.evolio.quizservice.dto.SubmitAttemptRequest;
import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.entity.Option;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.entity.StudentAnswer;
import com.evolio.quizservice.repository.AttemptRepository;
import feign.FeignException;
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
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AttemptService {

    private final AttemptRepository attemptRepository;
    private final QuizService quizService;
    private final CourseClient courseClient;

    /**
     * Corrige les réponses d'un étudiant : le score est la somme des points des questions
     * correctement répondues, et la tentative est réussie si score >= passingScore.
     */
    public Attempt submit(Long quizId, SubmitAttemptRequest request) {
        Quiz quiz = quizService.findById(quizId);
        checkCoursePublished(quiz.getCourseId());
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
        return attemptRepository.save(attempt);
    }

    /**
     * Communication synchrone (OpenFeign) : avant d'enregistrer une tentative, on demande
     * à course-service si le cours du quiz est publié. Un cours en brouillon (DRAFT),
     * archivé (ARCHIVED) ou supprimé ne peut pas être joué.
     */
    private void checkCoursePublished(String courseId) {
        CourseDTO course;
        try {
            course = courseClient.getCourseById(courseId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le cours de ce quiz n'existe plus : la tentative ne peut pas être enregistrée");
        } catch (FeignException | IllegalStateException e) {
            // course-service arrêté ou absent d'Eureka
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier le cours : course-service ne répond pas");
        }
        if (!"PUBLISHED".equals(course.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le cours n'est pas publié : le quiz ne peut pas être passé");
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
    public List<Attempt> find(Long userId, Long quizId) {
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
