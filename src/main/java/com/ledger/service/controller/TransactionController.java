package com.ledger.service.controller;

import com.ledger.service.business.TransactionService;
import com.ledger.service.constants.Constants;
import com.ledger.service.model.TransactionRequest;
import com.ledger.service.model.TransactionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.BASE_PATH)
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping(Constants.TRANSACTION_PATH )
    public ResponseEntity<TransactionResponse> processTransaction(
            @Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.authorizeTransaction(request);
        return ResponseEntity.ok(response);
    }
}
