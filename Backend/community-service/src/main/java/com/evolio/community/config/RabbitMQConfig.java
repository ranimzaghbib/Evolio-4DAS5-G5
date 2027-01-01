package com.evolio.community.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "community.exchange";
    public static final String QUEUE = "community.notifications.queue";

    // Routing keys (le "sujet" de chaque message)
    public static final String POST_CREATED    = "community.post.created";
    public static final String REPLY_CREATED   = "community.reply.created";
    public static final String REPORT_CREATED  = "community.report.created";
    public static final String REPORT_TREATED  = "community.report.treated";

    // Exchange = le "bureau de poste" qui reçoit les messages
    @Bean
    public TopicExchange communityExchange() {
        return new TopicExchange(EXCHANGE);
    }

    // Queue = la "boîte aux lettres" où les messages attendent d'être lus (durable = survit au redémarrage)
    @Bean
    public Queue notificationsQueue() {
        return new Queue(QUEUE, true);
    }

    // Binding = règle : tous les messages "community.xxx" vont dans la queue
    @Bean
    public Binding binding() {
        return BindingBuilder.bind(notificationsQueue()).to(communityExchange()).with("community.#");
    }

    // Les messages sont envoyés en JSON (lisible dans l'interface RabbitMQ)
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}