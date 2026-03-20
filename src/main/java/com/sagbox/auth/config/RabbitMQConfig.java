package com.sagbox.auth.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration.
 *
 * Key concepts:
 * - Exchange: a message router. Producers send to an exchange, not directly to a queue.
 * - Queue: stores messages until a consumer picks them up.
 * - Binding: a rule that links a queue to an exchange with a routing key pattern.
 * - Topic exchange: routes messages based on routing key patterns (e.g., "user.#" matches
 *   "user.registered", "user.password.reset", etc.)
 *
 * Flow:
 *   Auth Service publishes → sagbox.events exchange (routing key: "user.registered")
 *   Exchange checks bindings → matches "user.#" → delivers to auth.events queue
 *   Job Scheduler consumes from auth.events queue
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "sagbox.events";
    public static final String AUTH_EVENTS_QUEUE = "auth.events";

    // Topic exchange — routes by pattern matching on routing keys.
    // "durable: true" means the exchange survives RabbitMQ restarts.
    @Bean
    public TopicExchange sagboxExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    // Queue for auth events. Durable = survives restart.
    @Bean
    public Queue authEventsQueue() {
        return QueueBuilder.durable(AUTH_EVENTS_QUEUE).build();
    }

    // Bind: any message with routing key starting with "user." goes to auth.events queue.
    // "#" is a wildcard matching zero or more words (e.g., "user.registered", "user.password.reset").
    @Bean
    public Binding authEventsBinding(Queue authEventsQueue, TopicExchange sagboxExchange) {
        return BindingBuilder.bind(authEventsQueue).to(sagboxExchange).with("user.#");
    }

    // Use JSON for message serialization (for non-protobuf messages).
    // Protobuf messages will use a custom converter in the event publisher.
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
