package com.ledger.service.business;

import com.ledger.service.controller.scheduler.TransactionAuditor;
import com.ledger.service.model.OutboxEvent;
import com.ledger.service.publisher.EventPublisher;
import com.ledger.service.repository.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxProcessorTest {

    @Mock private OutboxRepository outboxRepo;
    @Mock private EventPublisher eventPublisher;

    @InjectMocks
    private TransactionAuditor outboxProcessor;

    private OutboxEvent buildEvent(int retryCount) {
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setEventType("transaction.authorized");
        event.setPayload("{\"test\":true}");
        event.setStatus(OutboxEvent.EventStatus.PENDING);
        event.setCreatedAt(Instant.now());
        event.setRetryCount(retryCount);
        return event;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Publicación exitosa
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenPendingEvent_whenPublishSucceeds_shouldMarkAsProcessed() {
        OutboxEvent event = buildEvent(0);
        when(outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING))
                .thenReturn(List.of(event));

        outboxProcessor.processOutboxEvents();

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(OutboxEvent.EventStatus.PROCESSED);
    }

    @Test
    void givenNoPendingEvents_shouldNotInteractWithPublisher() {
        when(outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING))
                .thenReturn(List.of());

        outboxProcessor.processOutboxEvents();

        verifyNoInteractions(eventPublisher);
        verify(outboxRepo, never()).save(any());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reintentos y estado FAILED
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenPublishFails_shouldIncrementRetryCount() {
        OutboxEvent event = buildEvent(0);
        when(outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING))
                .thenReturn(List.of(event));
        doThrow(new RuntimeException("RabbitMQ no disponible"))
                .when(eventPublisher).publish(anyString(), anyString());

        outboxProcessor.processOutboxEvents();

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getRetryCount()).isEqualTo(1);
        // Aún no debe ser FAILED (solo 1 de 5 intentos)
        assertThat(captor.getValue().getStatus()).isEqualTo(OutboxEvent.EventStatus.PENDING);
    }

    @Test
    void givenPublishFailsOnMaxRetries_shouldMarkAsFailed() {
        // Ya tiene 4 intentos → el siguiente lo debe marcar FAILED
        OutboxEvent event = buildEvent(4);
        when(outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING))
                .thenReturn(List.of(event));
        doThrow(new RuntimeException("Connection refused"))
                .when(eventPublisher).publish(anyString(), anyString());

        outboxProcessor.processOutboxEvents();

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(OutboxEvent.EventStatus.FAILED);
        assertThat(captor.getValue().getRetryCount()).isEqualTo(5);
    }


}
