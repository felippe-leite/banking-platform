package com.felippe.banking.transaction.domain;

import com.felippe.banking.account.domain.AccountId;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository {
    default void lock(IdempotencyKey key) {
    }

    void save(Transaction transaction);
    Optional<Transaction> findByIdempotencyKey(IdempotencyKey key);
    List<Transaction> findByAccountId(AccountId accountId);
}
