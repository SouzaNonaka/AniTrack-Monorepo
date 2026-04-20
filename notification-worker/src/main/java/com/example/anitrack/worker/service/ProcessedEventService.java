package com.example.anitrack.worker.service;

import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.worker.entity.ProcessedEvent;
import com.example.anitrack.worker.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProcessedEventService {

    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public boolean registerIfNew(MediaUpdateEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            log.debug("event=worker_processed_event_exists eventId={}", event.eventId());
            return false;
        }
        ProcessedEvent entity = new ProcessedEvent();
        entity.setEventId(event.eventId());
        entity.setProcessedAt(Instant.now());
        processedEventRepository.save(entity);
        log.debug("event=worker_processed_event_registered eventId={}", event.eventId());
        return true;
    }
}
