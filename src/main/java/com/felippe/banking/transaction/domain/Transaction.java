package com.felippe.banking.transaction.domain;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class Transaction {
    private final TransactionId id;
    private final TransactionType type;
    private final IdempotencyKey idempotencyKey;
    private final Instant createdAt;
    private final List<LedgerEntry> entries;

    public Transaction(TransactionId id, TransactionType type, IdempotencyKey idempotencyKey,
            Instant createdAt, List<LedgerEntry> entries) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(entries, "entries must not be null");
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Transaction must contain ledger entries");
        }
        this.entries = List.copyOf(entries);
        BigDecimal balance = BigDecimal.ZERO;
        for (LedgerEntry entry : this.entries) {
            balance = balance.add(entry.signedAmount());
        }
        if (balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("Ledger entries must sum to zero");
        }
    }

    public static Transaction deposit(AccountId accountId, Money amount, IdempotencyKey key) {
        return new Transaction(TransactionId.generate(), TransactionType.DEPOSIT, key, Instant.now(),
                List.of(
                        new LedgerEntry(null, EntryDirection.DEBIT, amount),
                        new LedgerEntry(accountId, EntryDirection.CREDIT, amount)));
    }

    public static Transaction withdrawal(AccountId accountId, Money amount, IdempotencyKey key) {
        return new Transaction(TransactionId.generate(), TransactionType.WITHDRAWAL, key, Instant.now(),
                List.of(
                        new LedgerEntry(accountId, EntryDirection.DEBIT, amount),
                        new LedgerEntry(null, EntryDirection.CREDIT, amount)));
    }

    public static Transaction transfer(AccountId sourceId, AccountId destinationId,
            Money amount, IdempotencyKey key) {
        return new Transaction(TransactionId.generate(), TransactionType.TRANSFER, key, Instant.now(),
                List.of(
                        new LedgerEntry(sourceId, EntryDirection.DEBIT, amount),
                        new LedgerEntry(destinationId, EntryDirection.CREDIT, amount)));
    }

    public static Transaction restore(TransactionId id, TransactionType type,
            IdempotencyKey idempotencyKey, Instant createdAt, List<LedgerEntry> entries) {
        return new Transaction(id, type, idempotencyKey, createdAt, entries);
    }

    public boolean matchesDeposit(AccountId accountId, Money amount) {
        return type == TransactionType.DEPOSIT && entries.size() == 2
                && hasEntry(accountId, EntryDirection.CREDIT, amount)
                && hasEntry(null, EntryDirection.DEBIT, amount);
    }

    public boolean matchesWithdrawal(AccountId accountId, Money amount) {
        return type == TransactionType.WITHDRAWAL && entries.size() == 2
                && hasEntry(accountId, EntryDirection.DEBIT, amount)
                && hasEntry(null, EntryDirection.CREDIT, amount);
    }

    public boolean matchesTransfer(AccountId sourceId, AccountId destinationId, Money amount) {
        return type == TransactionType.TRANSFER && entries.size() == 2
                && hasEntry(sourceId, EntryDirection.DEBIT, amount)
                && hasEntry(destinationId, EntryDirection.CREDIT, amount);
    }

    private boolean hasEntry(AccountId accountId, EntryDirection direction, Money amount) {
        return entries.stream().anyMatch(entry ->
                Objects.equals(entry.accountId(), accountId)
                        && entry.direction() == direction
                        && entry.amount().equals(amount));
    }

    public TransactionId id() { return id; }
    public TransactionType type() { return type; }
    public IdempotencyKey idempotencyKey() { return idempotencyKey; }
    public Instant createdAt() { return createdAt; }
    public List<LedgerEntry> entries() { return entries; }
}
