package com.ledger.service.business;

import com.ledger.service.constants.Constants;
import com.ledger.service.publisher.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitMQEventPublisher implements EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void publish(String eventType, String payload) {
        log.info(Constants.EVENT_PUBLISHER_IN_PROCESS, eventType);

        rabbitTemplate.convertAndSend(Constants.TRANSACTION_EXCHANGE, eventType, payload);

        log.info(Constants.EVENT_PUBLISHER_END, eventType);
    }
}