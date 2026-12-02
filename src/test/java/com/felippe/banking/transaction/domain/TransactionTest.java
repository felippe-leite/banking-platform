package com.felippe.banking.transaction.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.shared.domain.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TransactionTest {

    @Test
    void transferEntriesBalanceToZero() {
        AccountId source = new AccountId(java.util.UUID.randomUUID());
        AccountId destination = new AccountId(java.util.UUID.randomUUID());

        Transaction transaction = Transaction.transfer(
                source, destination, Money.of("25.50"), IdempotencyKey.of("transfer-1"));

        BigDecimal balance = transaction.entries().stream()
                .map(LedgerEntry::signedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(balance).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(transaction.type()).isEqualTo(TransactionType.TRANSFER);
    }

    @Test
    void rejectsUnbalancedLedgerEntries() {
        AccountId account = new AccountId(java.util.UUID.randomUUID());

        assertThatThrownBy(() -> new Transaction(
                TransactionId.generate(),
                TransactionType.DEPOSIT,
                IdempotencyKey.of("deposit-1"),
                java.time.Instant.now(),
                java.util.List.of(new LedgerEntry(
                        account, EntryDirection.CREDIT, Money.of("10")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ledger entries must sum to zero");
    }
}
