package com.ledger.service.publisher;

public interface EventPublisher {
    /**
     * Publica un evento en el broker de mensajería.
     *
     * @param eventType Tipo de evento (ej. "transaction.authorized") que servirá como Routing Key.
     * @param payload El JSON con los detalles de la transacción.
     */
    void publish(String eventType, String payload);
}