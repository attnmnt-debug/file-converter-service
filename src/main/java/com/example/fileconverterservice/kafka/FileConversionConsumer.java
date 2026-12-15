package com.example.fileconverterservice.kafka;

import com.example.fileconverterservice.dto.FileConversionRequestEvent;
import com.example.fileconverterservice.service.FileProcessingService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileConversionConsumer {

    private final FileProcessingService fileProcessingService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${app.kafka.topics.input}", groupId = "${spring.kafka.consumer.group-id}")
    public void onMessage(String rawMessage, Acknowledgment acknowledgment) {
        log.info("Получено сообщение из Kafka: {}", rawMessage);
        try {
            FileConversionRequestEvent event = objectMapper.readValue(rawMessage, FileConversionRequestEvent.class);
            fileProcessingService.processEvent(event);
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Критическая ошибка разбора/обработки сообщения: {}", rawMessage, e);
            throw new RuntimeException(e);
        }
    }
}
