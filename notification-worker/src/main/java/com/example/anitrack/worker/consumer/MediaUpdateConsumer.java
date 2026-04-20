package com.example.anitrack.worker.consumer;

import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.worker.service.NotificationCommandService;
import com.example.anitrack.worker.service.ProcessedEventService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MediaUpdateConsumer {

    private final ProcessedEventService processedEventService;
    private final NotificationCommandService notificationCommandService;
    private final MeterRegistry meterRegistry;

    @RabbitListener(queues = "anitrack.notification.worker.q")
    public void onEvent(MediaUpdateEvent event) {
        Timer.Sample sample = Timer.start(meterRegistry);
        meterRegistry.counter("anitrack.worker.events.consumed").increment();
        log.debug(
                "event=worker_event_received eventId={} externalMediaId={} mediaType={} notificationType={} progressNumber={}",
                event.eventId(),
                event.externalMediaId(),
                event.mediaType(),
                event.notificationType(),
                event.progressNumber()
        );
        try {
            if (!processedEventService.registerIfNew(event)) {
                meterRegistry.counter("anitrack.worker.events.duplicate").increment();
                log.info(
                        "event=worker_event_skipped_duplicate eventId={} externalMediaId={} mediaType={} progressNumber={}",
                        event.eventId(),
                        event.externalMediaId(),
                        event.mediaType(),
                        event.progressNumber()
                );
                return;
            }
            notificationCommandService.createNotificationsForEvent(event);
            meterRegistry.counter("anitrack.worker.events.processed").increment();
            log.info(
                    "event=worker_event_processed eventId={} externalMediaId={} mediaType={} notificationType={} progressNumber={}",
                    event.eventId(),
                    event.externalMediaId(),
                    event.mediaType(),
                    event.notificationType(),
                    event.progressNumber()
            );
        } catch (RuntimeException ex) {
            meterRegistry.counter("anitrack.worker.events.failed").increment();
            log.error(
                    "event=worker_event_failed eventId={} externalMediaId={} mediaType={} progressNumber={} message={}",
                    event.eventId(),
                    event.externalMediaId(),
                    event.mediaType(),
                    event.progressNumber(),
                    ex.getMessage(),
                    ex
            );
            throw ex;
        } finally {
            sample.stop(meterRegistry.timer("anitrack.worker.events.processing.duration"));
        }
    }
}
