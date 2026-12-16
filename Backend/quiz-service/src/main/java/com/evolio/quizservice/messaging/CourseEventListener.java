package com.evolio.quizservice.messaging;

import com.evolio.quizservice.entity.Quiz;
import com.evolio.quizservice.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Communication ASYNCHRONE (course-service -> quiz-service) :
// appelé automatiquement quand course-service annonce qu'un cours a été modifié ou supprimé.
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseEventListener {

    private final QuizRepository quizRepository;

    @RabbitListener(queues = RabbitConfig.COURSE_EVENTS_QUEUE)
    @Transactional
    public void onCourseEvent(CourseEvent event) {
        List<Quiz> quizzes = quizRepository.findByCourseId(event.courseId());

        if ("UPDATED".equals(event.type())) {
            // Le cours a changé : on met à jour la copie (titre, description, niveau) dans ses quiz
            for (Quiz quiz : quizzes) {
                quiz.setCourseTitle(event.title());
                quiz.setCourseDescription(event.description());
                quiz.setCourseLevel(event.level());
            }
            quizRepository.saveAll(quizzes);
            log.info("Reçu CourseUpdated : cours « {} » -> {} quiz mis à jour", event.title(), quizzes.size());
        } else if ("DELETED".equals(event.type())) {
            // Le cours est supprimé : les quiz restent disponibles avec leur copie du cours
            log.info("Reçu CourseDeleted : cours {} supprimé -> {} quiz conservés", event.courseId(), quizzes.size());
        }
    }
}
