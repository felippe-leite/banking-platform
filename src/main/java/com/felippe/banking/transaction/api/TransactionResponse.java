package com.felippe.banking.transaction.api;

import com.felippe.banking.transaction.domain.Transaction;
import com.felippe.banking.transaction.domain.TransactionType;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        String idempotencyKey,
        Instant createdAt) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.id().value(),
                transaction.type(),
                transaction.idempotencyKey().value(),
                transaction.createdAt());
    }
}
