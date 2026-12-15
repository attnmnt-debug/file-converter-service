package com.example.fileconverterservice.service;


import com.example.fileconverterservice.entity.OutboxEvent;
import com.example.fileconverterservice.repository.InboxEventRepository;
import com.example.fileconverterservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InboxOutboxService {

    private final InboxEventRepository inboxEventRepository;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional(readOnly = true)
    public boolean isAlreadyProcessed(UUID eventId) {
        return inboxEventRepository.insertIfAbsent(eventId, Instant.now()) == 1;
    }

    @Transactional
    public void saveInboxAndOutboxAtomically(UUID eventId, OutboxEvent outboxEvent) {
        int inserted = inboxEventRepository.insertIfAbsent(eventId, Instant.now());
        if (inserted == 0) {
            log.warn("Событие {} уже было зафиксировано параллельным потоком (Inbox). Пропускаем сохранение Outbox.", eventId);
            return;
        }
        outboxEventRepository.save(outboxEvent);
    }
}
