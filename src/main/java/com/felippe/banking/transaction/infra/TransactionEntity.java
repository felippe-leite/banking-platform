package com.felippe.banking.transaction.infra;

import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.domain.Transaction;
import com.felippe.banking.transaction.domain.TransactionId;
import com.felippe.banking.transaction.domain.TransactionType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "banking_transaction")
public class TransactionEntity {
    @Id
    @Column(nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionType type;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LedgerEntryEntity> ledgerEntries = new ArrayList<>();

    protected TransactionEntity() {
    }

    public static TransactionEntity fromDomain(Transaction transaction) {
        TransactionEntity entity = new TransactionEntity();
        entity.id = transaction.id().value();
        entity.type = transaction.type();
        entity.idempotencyKey = transaction.idempotencyKey().value();
        entity.createdAt = transaction.createdAt();
        for (var entry : transaction.entries()) {
            entity.ledgerEntries.add(LedgerEntryEntity.fromDomain(entry, entity));
        }
        return entity;
    }

    public Transaction toDomain() {
        return Transaction.restore(
                new TransactionId(id),
                type,
                IdempotencyKey.of(idempotencyKey),
                createdAt,
                ledgerEntries.stream().map(LedgerEntryEntity::toDomain).toList());
    }
}
