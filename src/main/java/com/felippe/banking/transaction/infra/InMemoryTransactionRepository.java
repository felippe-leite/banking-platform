package com.felippe.banking.transaction.infra;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.domain.Transaction;
import com.felippe.banking.transaction.domain.TransactionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile({"in-memory", "default"})
public class InMemoryTransactionRepository implements TransactionRepository {
    private final List<Transaction> transactions = new ArrayList<>();

    @Override
    public synchronized void save(Transaction transaction) {
        transactions.removeIf(existing -> existing.idempotencyKey().equals(transaction.idempotencyKey()));
        transactions.add(transaction);
    }

    @Override
    public synchronized Optional<Transaction> findByIdempotencyKey(IdempotencyKey key) {
        return transactions.stream()
                .filter(transaction -> transaction.idempotencyKey().equals(key))
                .findFirst();
    }

    @Override
    public synchronized List<Transaction> findByAccountId(AccountId accountId) {
        return transactions.stream()
                .filter(transaction -> transaction.entries().stream()
                        .anyMatch(entry -> accountId.equals(entry.accountId())))
                .toList();
    }
}
