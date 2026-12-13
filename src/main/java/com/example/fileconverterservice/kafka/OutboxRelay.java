package com.example.fileconverterservice.kafka;

import com.example.fileconverterservice.entity.OutboxEvent;
import com.example.fileconverterservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelay {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findUnpublishedForUpdate(50);
        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getMessageKey(), event.getPayload()).get();
                event.setPublishedAt(Instant.now());
                log.info("Событие из Outbox {} отправлено в топик {}", event.getId(), event.getTopic());
            } catch (Exception e) {
                log.error("Не удалось отправить событие из Outbox {} в Kafka: {}", event.getId(), e.getMessage());
            }
        }
    }
}
