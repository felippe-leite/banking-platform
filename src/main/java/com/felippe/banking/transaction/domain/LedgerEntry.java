package com.felippe.banking.transaction.domain;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.shared.domain.Money;
import java.util.Objects;

public record LedgerEntry(AccountId accountId, EntryDirection direction, Money amount) {
    public LedgerEntry {
        Objects.requireNonNull(direction, "direction must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.amount().signum() <= 0) {
            throw new IllegalArgumentException("Ledger entry amount must be positive");
        }
    }

    public java.math.BigDecimal signedAmount() {
        java.math.BigDecimal value = amount.amount();
        return direction == EntryDirection.DEBIT ? value.negate() : value;
    }
}
