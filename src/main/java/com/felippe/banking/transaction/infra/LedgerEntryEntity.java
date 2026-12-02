package com.felippe.banking.transaction.infra;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.transaction.domain.EntryDirection;
import com.felippe.banking.transaction.domain.LedgerEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ledger_entry")
public class LedgerEntryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private TransactionEntity transaction;

    @Column(name = "account_id")
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 6)
    private EntryDirection direction;

    @Column(nullable = false, precision = 38, scale = 2)
    private BigDecimal amount;

    protected LedgerEntryEntity() {
    }

    public static LedgerEntryEntity fromDomain(LedgerEntry entry, TransactionEntity transaction) {
        LedgerEntryEntity entity = new LedgerEntryEntity();
        entity.transaction = transaction;
        entity.accountId = entry.accountId() == null ? null : entry.accountId().value();
        entity.direction = entry.direction();
        entity.amount = entry.amount().amount();
        return entity;
    }

    public LedgerEntry toDomain() {
        return new LedgerEntry(
                accountId == null ? null : new AccountId(accountId),
                direction,
                Money.of(amount));
    }
}
