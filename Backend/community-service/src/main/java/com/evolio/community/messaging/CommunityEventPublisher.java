package com.evolio.community.messaging;

import com.evolio.community.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommunityEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publier(String routingKey, CommunityEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, event);
            log.info("Evenement publie [{}] : {}", routingKey, event.message());
        } catch (AmqpException e) {
            // Cas de panne : RabbitMQ arrêté -> on log, mais l'action de l'utilisateur n'échoue pas
            log.warn("RabbitMQ indisponible, evenement non envoye [{}] : {}", routingKey, e.getMessage());
        }
    }
}