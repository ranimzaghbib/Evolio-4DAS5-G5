package com.evolio.quizservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Envoie les événements de quiz-service dans RabbitMQ (lus par course-service).
// Si RabbitMQ est arrêté, le quiz fonctionne quand même : on note seulement un avertissement.
@Slf4j
@Component
@RequiredArgsConstructor
public class QuizEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    // Envoie seulement APRÈS le commit de la base : on n'annonce jamais une donnée non enregistrée
    public void publishAfterCommit(String routingKey, Object event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(routingKey, event);
                }
            });
        } else {
            send(routingKey, event);
        }
    }

    private void send(String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.QUIZ_EXCHANGE, routingKey, event);
            log.info("Événement publié dans RabbitMQ [{}] : {}", routingKey, event);
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponible, événement [{}] non envoyé : {}", routingKey, e.getMessage());
        }
    }
}
