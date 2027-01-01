package com.evolio.community.messaging;

import com.evolio.community.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consommateur simple : simule un service de notifications.
 * Dans une architecture complète, cette classe serait dans un MS "notification".
 */
@Slf4j
@Component
public class CommunityEventListener {

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void recevoir(CommunityEvent event) {
        log.info("NOTIFICATION recue [{}] pour l'utilisateur {} : {}",
                event.type(), event.userId(), event.message());
    }
}