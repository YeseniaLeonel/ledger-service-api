package com.ledger.service.controller.scheduler;

import com.ledger.service.constants.Constants;
import com.ledger.service.repository.OutboxRepository;
import com.ledger.service.model.OutboxEvent;
import com.ledger.service.publisher.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class TransactionAuditor {

    private static final int MAX_RETRIES = 5;

    private final OutboxRepository outboxRepo;
    private final EventPublisher eventPublisher;

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void processOutboxEvents() {
        List<OutboxEvent> pendingEvents = outboxRepo
                .findTop50ByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING);

        for (OutboxEvent event : pendingEvents) {
            try {
                eventPublisher.publish(event.getEventType(), event.getPayload());
                event.setStatus(OutboxEvent.EventStatus.PROCESSED);
                outboxRepo.save(event);
                log.debug(Constants.AUDITOR_PROCESS_PUBLISHER, event.getId());
            } catch (Exception e) {
                int retries = event.getRetryCount() + 1;
                event.setRetryCount(retries);

                if (retries >= MAX_RETRIES) {
                    event.setStatus(OutboxEvent.EventStatus.FAILED);
                    log.error(Constants.AUDITOR_FOUND_FILED_PROCESS,
                            event.getId(), retries, e.getMessage());
                } else {
                    log.warn(Constants.AUDITOR_ERROR_PROCESS,
                            event.getId(), retries, MAX_RETRIES, e.getMessage());
                }

                outboxRepo.save(event);
            }
        }

    }
}
