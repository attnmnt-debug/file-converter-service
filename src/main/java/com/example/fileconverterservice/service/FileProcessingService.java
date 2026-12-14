package com.example.fileconverterservice.service;



import com.example.fileconverterservice.converter.FileConversionService;
import com.example.fileconverterservice.dto.FileConversionRequestEvent;
import com.example.fileconverterservice.dto.FileConversionResultEvent;
import com.example.fileconverterservice.entity.InboxEvent;
import com.example.fileconverterservice.entity.OutboxEvent;
import com.example.fileconverterservice.repository.InboxEventRepository;
import com.example.fileconverterservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileProcessingService {

    private final InboxOutboxService inboxOutboxService;
    private final MinioStorageService minioStorageService;
    private final FileConversionService fileConversionService;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topics.output}")
    private String outputTopic;

    public void processEvent(FileConversionRequestEvent request) {
        if (!inboxOutboxService.tryClaimEvent(request.eventId())) {
            log.warn("Событие {} уже было обработано ранее (Inbox). Пропускаем дубль.", request.eventId());
            return;
        }

        try {
            FileConversionResultEvent resultEvent = convertSafely(request);

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .id(UUID.randomUUID())
                    .topic(outputTopic)
                    .messageKey(request.eventId().toString())
                    .payload(toJson(resultEvent))
                    .createdAt(Instant.now())
                    .build();

            inboxOutboxService.saveOutboxEvent(outboxEvent);
        } catch (Exception fatalException) {
            inboxOutboxService.releaseClaim(request.eventId());
            throw fatalException;
        }
    }
        private FileConversionResultEvent convertSafely(FileConversionRequestEvent request) {
            try {
                byte[] sourceBytes = minioStorageService.downloadFile(request.sourceBucket(), request.sourceObjectKey());
                byte[] pdfBytes = fileConversionService.convertToPdf(sourceBytes, request.sourceObjectKey());

                String targetObjectKey = buildTargetPdfKey(request.sourceObjectKey());
                minioStorageService.uploadPfd(targetObjectKey, pdfBytes);

                log.info("Файл {}/{} успешно сконвертирован в {}/{}",
                        request.sourceBucket(), request.sourceObjectKey(),
                        minioStorageService.getOutputBucket(), targetObjectKey);

                return new FileConversionResultEvent(
                        request.eventId(),
                        request.sourceBucket(),
                        request.sourceObjectKey(),
                        "SUCCESS",
                        minioStorageService.getOutputBucket(),
                        targetObjectKey,
                        null
                );

            } catch (Exception e) {
                log.error("Ошибка при конвертации файла: {}/{}: {}", request.sourceBucket(), request.sourceObjectKey(), e.getMessage());

                return new FileConversionResultEvent(
                        request.eventId(),
                        request.sourceBucket(),
                        request.sourceObjectKey(),
                        "FAILED",
                        null,
                        null,
                        e.getMessage()
                );
            }
        }

        private String buildTargetPdfKey(String sourceObjectKey) {
         int dotIndex = sourceObjectKey.lastIndexOf('.');
         String baseName = (dotIndex > 0) ? sourceObjectKey.substring(0, dotIndex) : sourceObjectKey;
         return baseName + ".pdf";
        }

        private String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
        }
}
