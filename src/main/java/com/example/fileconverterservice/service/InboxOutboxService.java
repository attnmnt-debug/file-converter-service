package com.example.fileconverterservice.service;


import com.example.fileconverterservice.entity.OutboxEvent;
import com.example.fileconverterservice.repository.InboxEventRepository;
import com.example.fileconverterservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InboxOutboxService {

    private final InboxEventRepository inboxEventRepository;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public boolean tryClaimEvent(UUID eventId) {
        return inboxEventRepository.insertIfAbsent(eventId, Instant.now()) == 1;
    }

    @Transactional
    public void saveOutboxEvent(OutboxEvent outboxEvent) {
        outboxEventRepository.save(outboxEvent);
    }

    @Transactional
    public void releaseClaim(UUID eventId) {
        inboxEventRepository.deleteById(eventId);
    }
}
