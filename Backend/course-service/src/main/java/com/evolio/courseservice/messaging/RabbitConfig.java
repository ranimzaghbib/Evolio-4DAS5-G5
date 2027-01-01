package com.evolio.courseservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Communication ASYNCHRONE avec quiz-service, dans les deux sens :
//   ENVOI     : course-service publie dans "course.exchange" (clés "course.published",
//               "course.updated", "course.unpublished" et "course.deleted")
//   RÉCEPTION : course-service lit deux files reliées à "quiz.exchange"
//               "course.quiz-created.queue" (clé "quiz.created") et "course.quiz-deleted.queue" (clé "quiz.deleted")
@Configuration
public class RabbitConfig {

    public static final String COURSE_EXCHANGE = "course.exchange";
    public static final String COURSE_PUBLISHED_KEY = "course.published";
    public static final String COURSE_UNPUBLISHED_KEY = "course.unpublished";
    public static final String COURSE_UPDATED_KEY = "course.updated";
    public static final String COURSE_DELETED_KEY = "course.deleted";

    public static final String QUIZ_EXCHANGE = "quiz.exchange";
    public static final String QUIZ_CREATED_QUEUE = "course.quiz-created.queue";
    public static final String QUIZ_DELETED_QUEUE = "course.quiz-deleted.queue";

    @Bean
    public TopicExchange courseExchange() {
        return new TopicExchange(COURSE_EXCHANGE);
    }

    @Bean
    public TopicExchange quizExchange() {
        return new TopicExchange(QUIZ_EXCHANGE);
    }

    @Bean
    public Queue quizCreatedQueue() {
        return new Queue(QUIZ_CREATED_QUEUE, true); // durable
    }

    @Bean
    public Queue quizDeletedQueue() {
        return new Queue(QUIZ_DELETED_QUEUE, true);
    }

    @Bean
    public Binding quizCreatedBinding(Queue quizCreatedQueue, TopicExchange quizExchange) {
        return BindingBuilder.bind(quizCreatedQueue).to(quizExchange).with("quiz.created");
    }

    @Bean
    public Binding quizDeletedBinding(Queue quizDeletedQueue, TopicExchange quizExchange) {
        return BindingBuilder.bind(quizDeletedQueue).to(quizExchange).with("quiz.deleted");
    }

    // Messages en JSON ; à la réception, le JSON devient le type du paramètre du listener
    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
