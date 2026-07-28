package com.contoso.banking.service;

import com.contoso.banking.domain.AuditEvent;
import com.contoso.banking.repository.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(String actorEmail, String action, String resourceType,
                       String resourceId, String outcome, String details) {
        auditEventRepository.save(AuditEvent.builder()
            .id(UUID.randomUUID())
            .actorEmail(actorEmail)
            .action(action)
            .resourceType(resourceType)
            .resourceId(resourceId)
            .outcome(outcome)
            .details(details)
            .createdAt(Instant.now())
            .build());
    }
}
