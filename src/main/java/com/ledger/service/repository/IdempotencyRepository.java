package com.ledger.service.repository;

import com.ledger.service.model.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, String> {
    // La llave primaria es el idempotencyKey, findById() es suficiente.
}
