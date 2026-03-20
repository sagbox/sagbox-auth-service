package com.sagbox.auth.service;

import com.sagbox.auth.config.RabbitMQConfig;
import com.sagbox.auth.entity.User;
import com.sagbox.proto.events.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes domain events to RabbitMQ as Protobuf-serialized messages.
 *
 * Why Protobuf here (not JSON)?
 * - Smaller payload → faster message throughput
 * - Schema-enforced → consumer knows the exact shape at compile time
 * - This is how the Job Scheduler Service expects to receive events
 *
 * Flow:
 *   User registers → AuthService calls eventPublisher.publishUserRegistered(user)
 *   → builds UserRegisteredEvent protobuf → serializes to bytes
 *   → sends to RabbitMQ exchange "sagbox.events" with routing key "user.registered"
 *   → Job Scheduler picks it up from the queue and sends a welcome email
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishUserRegistered(User user) {
        // Build the Protobuf message (auto-generated class from events.proto)
        UserRegisteredEvent event = UserRegisteredEvent.newBuilder()
                .setUserId(user.getId())
                .setEmail(user.getEmail())
                .setName(user.getName() != null ? user.getName() : "")
                .setRegisteredAt(System.currentTimeMillis())
                .build();

        // Serialize to bytes and send to RabbitMQ
        MessageProperties props = new MessageProperties();
        props.setContentType("application/x-protobuf");
        props.setHeader("proto-type", "UserRegisteredEvent");
        Message message = new Message(event.toByteArray(), props);

        rabbitTemplate.send(RabbitMQConfig.EXCHANGE_NAME, "user.registered", message);
        log.info("Published user.registered event for userId={}", user.getId());
    }
}
