package com.evolio.courseservice.messaging;

import com.evolio.courseservice.entity.Course;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

// Communication ASYNCHRONE (quiz-service -> course-service) :
// à chaque quiz créé ou supprimé, on met à jour le nombre de quiz du cours (quizCount).
@Slf4j
@Component
@RequiredArgsConstructor
public class QuizEventListener {

    private final MongoTemplate mongoTemplate;

    @RabbitListener(queues = RabbitConfig.QUIZ_CREATED_QUEUE)
    public void onQuizCreated(QuizCreatedEvent event) {
        // $inc : +1 directement dans MongoDB
        mongoTemplate.updateFirst(Query.query(Criteria.where("_id").is(event.courseId())),
                new Update().inc("quizCount", 1), Course.class);
        log.info("Reçu QuizCreated : quiz « {} » ajouté au cours {}", event.title(), event.courseId());
    }

    @RabbitListener(queues = RabbitConfig.QUIZ_DELETED_QUEUE)
    public void onQuizDeleted(QuizDeletedEvent event) {
        // -1, sans jamais descendre sous 0
        mongoTemplate.updateFirst(Query.query(Criteria.where("_id").is(event.courseId()).and("quizCount").gt(0)),
                new Update().inc("quizCount", -1), Course.class);
        log.info("Reçu QuizDeleted : quiz {} retiré du cours {}", event.quizId(), event.courseId());
    }
}
