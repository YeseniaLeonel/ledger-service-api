package com.ledger.service.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.ledger.service.component.Exception.AccountNotFoundException;
import com.ledger.service.component.Exception.InvalidTransactionException;
import com.ledger.service.constants.Constants;
import com.ledger.service.repository.AccountRepository;
import com.ledger.service.repository.IdempotencyRepository;
import com.ledger.service.repository.LedgerRepository;
import com.ledger.service.repository.OutboxRepository;
import com.ledger.service.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final AccountRepository accountRepo;
    private final LedgerRepository ledgerRepo;
    private final IdempotencyRepository idempotencyRepo;
    private final OutboxRepository outboxRepo;
    private final ObjectMapper mapper;

    @Transactional
    public TransactionResponse authorizeTransaction(TransactionRequest request) {
        log.info(Constants.TRANSACTION_INITIATE);
        try {
            log.debug(Constants.TRANSACTION_EXIST_VALIDATE);
            Optional<IdempotencyRecord> existingRecord = idempotencyRepo.findById(request.idempotency_key());
            if (existingRecord.isPresent()) {
                throw new InvalidTransactionException(Constants.TRANSACTION_ALREADY_EXIST +  mapper.readValue(existingRecord.get().getResponsePayload(), TransactionResponse.class));

            }

            log.debug(Constants.ACCOUNT_EXIST_VALIDATE);
            Account account = accountRepo.findById(request.account_id())
                    .orElseThrow(() -> new AccountNotFoundException(Constants.ACCOUNT_DOESNT_EXIST + request.account_id()));

            TransactionResponse response;
            String eventType;

            log.debug(Constants.TRANSACTION_PROCESSING);
            if (account.getBalance().compareTo(request.amount()) >= 0) {
                eventType = Constants.EVENT_TYPE_AUTHORIZED;

                outboxRepo.save(OutboxEvent.builder()
                        .eventType(eventType)
                        .payload(mapper.writeValueAsString(request))
                        .status(OutboxEvent.EventStatus.PENDING)
                        .createdAt(Instant.now())
                        .build());

                account.setBalance(account.getBalance().subtract(request.amount()));
                accountRepo.save(account);

                ledgerRepo.save(LedgerEntry.builder()
                        .accountId(account.getId()).amount(request.amount())
                        .type(LedgerEntry.EntryType.DEBIT).idempotencyKey(request.idempotency_key())
                        .createdAt(Instant.now()).build());

                ledgerRepo.save(LedgerEntry.builder()
                        .accountId(Constants.CLEARING_ACCOUNT).amount(request.amount())
                        .type(LedgerEntry.EntryType.CREDIT).idempotencyKey(request.idempotency_key())
                        .createdAt(Instant.now()).build());

                response = new TransactionResponse(Constants.APPROVED, account.getBalance());

            } else {
                response = new TransactionResponse(Constants.DECLINED, account.getBalance());
                eventType = Constants.EVENT_TYPE_DECLINE;
                outboxRepo.save(OutboxEvent.builder()
                        .eventType(eventType)
                        .payload(mapper.writeValueAsString(request))
                        .status(OutboxEvent.EventStatus.PENDING)
                        .createdAt(Instant.now())
                        .build());
            }

            idempotencyRepo.save(IdempotencyRecord.builder()
                    .idempotencyKey(request.idempotency_key())
                    .responsePayload(mapper.writeValueAsString(response))
                    .httpStatus(HttpStatus.OK.value())
                    .createdAt(Instant.now())
                    .build());


            log.info(Constants.TRANSACTION_END);
            return response;

        } catch (JsonProcessingException e) {
            throw new IllegalStateException();
        }
    }
}
