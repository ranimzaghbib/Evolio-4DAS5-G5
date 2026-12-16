package com.evolio.courseservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Envoie les événements des cours dans RabbitMQ (lus par quiz-service).
// Si RabbitMQ est arrêté, course-service fonctionne quand même : on note seulement un avertissement.
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(CourseEvent event) {
        String key = "DELETED".equals(event.type()) ? RabbitConfig.COURSE_DELETED_KEY : RabbitConfig.COURSE_UPDATED_KEY;
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.COURSE_EXCHANGE, key, event);
            log.info("Événement publié dans RabbitMQ [{}] : cours {}", key, event.courseId());
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponible, événement [{}] non envoyé : {}", key, e.getMessage());
        }
    }
}
