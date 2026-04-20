package com.example.anitrack.infrastructure.messaging;

import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.infrastructure.config.RabbitTopologyConfig;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MediaUpdatePublisher {

    private final RabbitTemplate rabbitTemplate;
    private final MeterRegistry meterRegistry;

    public void publish(MediaUpdateEvent event, String routingKey) {
        rabbitTemplate.convertAndSend(RabbitTopologyConfig.EXCHANGE, routingKey, event);
        meterRegistry.counter("anitrack.messaging.published", "routingKey", routingKey).increment();
    }
}
