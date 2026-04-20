package com.example.anitrack.infrastructure.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitTopologyConfig {

    public static final String EXCHANGE = "anitrack.media.events";
    public static final String DLX = "anitrack.media.events.dlx";
    public static final String QUEUE = "anitrack.notification.worker.q";
    public static final String DLQ = "anitrack.notification.worker.dlq";

    @Bean
    public TopicExchange mediaEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DLX, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding animeBinding() {
        return BindingBuilder.bind(notificationQueue()).to(mediaEventsExchange()).with("media.update.anime.episode");
    }

    @Bean
    public Binding mangaBinding() {
        return BindingBuilder.bind(notificationQueue()).to(mediaEventsExchange()).with("media.update.manga.chapter");
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with("#");
    }
}
