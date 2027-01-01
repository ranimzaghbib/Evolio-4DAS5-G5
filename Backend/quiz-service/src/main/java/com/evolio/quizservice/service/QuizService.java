package com.evolio.quizservice.service;

import com.evolio.quizservice.client.CourseClient;
import com.evolio.quizservice.client.CourseDTO;
import com.evolio.quizservice.entity.Option;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.messaging.QuizCreatedEvent;
import com.evolio.quizservice.messaging.QuizDeletedEvent;
import com.evolio.quizservice.messaging.QuizEventPublisher;
import com.evolio.quizservice.messaging.RabbitConfig;
import com.evolio.quizservice.repository.AttemptRepository;
import com.evolio.quizservice.repository.QuizRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class QuizService {

    private final QuizRepository quizRepository;
    private final AttemptRepository attemptRepository;
    private final CourseClient courseClient;
    private final QuizEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<Quiz> findAll(String courseId) {
        return courseId == null ? quizRepository.findAll() : quizRepository.findByCourseId(courseId);
    }

    @Transactional(readOnly = true)
    public Quiz findById(Long id) {
        return quizRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable : " + id));
    }

    public Quiz create(Quiz quiz) {
        quiz.setId(null);
        copyCourse(quiz, checkCourseExists(quiz.getCourseId()));
        if (quiz.getQuestions() == null) {
            quiz.setQuestions(new java.util.ArrayList<>());
        }
        linkChildren(quiz, quiz.getQuestions());
        Quiz saved = quizRepository.save(quiz);

        // Communication ASYNCHRONE (quiz -> course) : on annonce le nouveau quiz dans RabbitMQ
        eventPublisher.publishAfterCommit(RabbitConfig.QUIZ_CREATED_KEY, new QuizCreatedEvent(saved.getId(), saved.getTitle(),
                saved.getCourseId(), saved.getCourseTitle(), saved.getQuestions().size(), LocalDateTime.now()));
        return saved;
    }

    public Quiz update(Long id, Quiz data) {
        Quiz quiz = findById(id);
        if (data.getCourseId() == null || !Objects.equals(quiz.getCourseId(), data.getCourseId())) {
            copyCourse(quiz, checkCourseExists(data.getCourseId()));
        } else {
            refreshCourse(quiz);
        }
        quiz.setTitle(data.getTitle());
        quiz.setCourseId(data.getCourseId());
        quiz.setDuration(data.getDuration());
        quiz.setPassingScore(data.getPassingScore());
        // Remplace les questions (orphanRemoval supprime les anciennes), sauf si des étudiants y ont déjà répondu.
        // Sans "questions" (ou liste vide) dans le JSON, seules les informations générales sont modifiées
        // (Jackson ne peut pas distinguer les deux : la liste est initialisée par défaut dans l'entité).
        if (data.getQuestions() != null && !data.getQuestions().isEmpty()) {
            ensureNoAttempts(id, "remplacer les questions");
            quiz.getQuestions().clear();
            quiz.getQuestions().addAll(data.getQuestions());
            linkChildren(quiz, data.getQuestions());
        }
        return quizRepository.saveAndFlush(quiz);
    }

    public void delete(Long id) {
        Quiz quiz = findById(id);
        ensureNoAttempts(id, "supprimer le quiz");
        quizRepository.delete(quiz);
        // Communication ASYNCHRONE (quiz -> course) : on annonce la suppression
        eventPublisher.publishAfterCommit(RabbitConfig.QUIZ_DELETED_KEY, new QuizDeletedEvent(quiz.getId(), quiz.getCourseId()));
    }

    private void copyCourse(Quiz quiz, CourseDTO course) {
        quiz.setCourseTitle(course.getTitle());
        quiz.setCourseDescription(course.getDescription());
        quiz.setCourseLevel(course.getLevel());
    }

    // Même cours : on met à jour la copie si le cours existe encore.
    // S'il a été supprimé ou si course-service est arrêté, on garde la copie actuelle.
    private void refreshCourse(Quiz quiz) {
        try {
            CourseDTO course = courseClient.getCourseById(quiz.getCourseId());
            if (course != null) {
                copyCourse(quiz, course);
            }
        } catch (RuntimeException e) {
            // pas bloquant : le quiz reste modifiable sans course-service
        }
    }

    // Chaque quiz est affecté à un cours : appel synchrone (OpenFeign) vers course-service
    // pour vérifier que le cours existe.
    private CourseDTO checkCourseExists(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le quiz doit être affecté à un cours (courseId obligatoire)");
        }
        try {
            CourseDTO course = courseClient.getCourseById(courseId);
            if (course == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cours introuvable : " + courseId);
            }
            return course;
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cours introuvable : " + courseId);
        } catch (FeignException e) {
            // course-service a répondu avec une autre erreur (500, ...)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "course-service a renvoyé une erreur, réessayez plus tard", e);
        } catch (RuntimeException e) {
            if (e instanceof ResponseStatusException rse) {
                throw rse;
            }
            // Cas de panne : course-service arrêté ou absent d'Eureka
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "course-service indisponible : impossible de vérifier le cours " + courseId, e);
        }
    }

    // Protège l'historique des tentatives : les réponses des étudiants référencent les questions
    private void ensureNoAttempts(Long quizId, String action) {
        if (attemptRepository.existsByQuizId(quizId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de " + action + " : des tentatives existent déjà pour le quiz " + quizId);
        }
    }

    public Quiz addQuestion(Long quizId, Question question) {
        Quiz quiz = findById(quizId);
        quiz.getQuestions().add(question);
        linkChildren(quiz, List.of(question));
        return quizRepository.saveAndFlush(quiz);
    }

    // Les références inverses (@JsonIgnore) ne viennent pas du JSON : on les rétablit ici,
    // et on ignore les ids envoyés pour toujours créer de nouvelles lignes.
    private void linkChildren(Quiz quiz, List<Question> questions) {
        for (Question question : questions) {
            question.setId(null);
            question.setQuiz(quiz);
            if (question.getOptions() == null) {
                question.setOptions(new java.util.ArrayList<>());
            }
            for (Option option : question.getOptions()) {
                option.setId(null);
                option.setQuestion(question);
            }
        }
    }
}
