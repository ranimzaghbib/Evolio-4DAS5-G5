package com.evolio.quizservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Communication ASYNCHRONE avec course-service, dans les deux sens :
//   ENVOI     : quiz-service publie dans "quiz.exchange" (clés "quiz.created" et "quiz.deleted")
//   RÉCEPTION : quiz-service lit la file "quiz.course-events.queue",
//               reliée à "course.exchange" (clés "course.updated" et "course.deleted")
@Configuration
public class RabbitConfig {

    // --- ce que quiz-service envoie ---
    public static final String QUIZ_EXCHANGE = "quiz.exchange";
    public static final String QUIZ_CREATED_KEY = "quiz.created";
    public static final String QUIZ_DELETED_KEY = "quiz.deleted";

    // --- ce que quiz-service reçoit ---
    public static final String COURSE_EXCHANGE = "course.exchange";
    public static final String COURSE_EVENTS_QUEUE = "quiz.course-events.queue";

    @Bean
    public TopicExchange quizExchange() {
        return new TopicExchange(QUIZ_EXCHANGE);
    }

    @Bean
    public TopicExchange courseExchange() {
        return new TopicExchange(COURSE_EXCHANGE);
    }

    @Bean
    public Queue courseEventsQueue() {
        return new Queue(COURSE_EVENTS_QUEUE, true); // durable : la file survit à un redémarrage de RabbitMQ
    }

    // "course.*" = course.updated ET course.deleted
    @Bean
    public Binding courseEventsBinding(Queue courseEventsQueue, TopicExchange courseExchange) {
        return BindingBuilder.bind(courseEventsQueue).to(courseExchange).with("course.*");
    }

    // Messages en JSON ; à la réception, le JSON devient le type du paramètre du listener
    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
