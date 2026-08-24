package com.ledger.service.component.Exception;

import ch.qos.logback.core.net.SocketConnector;

public class InvalidTransactionException extends RuntimeException {
    public InvalidTransactionException(String message) {
        super(message);
    }
}
