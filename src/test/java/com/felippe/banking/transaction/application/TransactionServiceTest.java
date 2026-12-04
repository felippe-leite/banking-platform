package com.felippe.banking.transaction.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountNumber;
import com.felippe.banking.account.domain.AccountRepository;
import com.felippe.banking.account.domain.InsufficientFundsException;
import com.felippe.banking.account.infra.InMemoryAccountRepository;
import com.felippe.banking.customer.domain.CustomerId;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.transaction.application.IdempotencyConflictException;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.infra.InMemoryTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionServiceTest {
    private InMemoryAccountRepository accounts;
    private InMemoryTransactionRepository transactions;
    private TransactionService service;

    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccountRepository();
        transactions = new InMemoryTransactionRepository();
        service = new TransactionService(accounts, transactions);
    }

    @Test
    void transferUpdatesBothAccountsAndIsIdempotent() {
        Account source = Account.open(
                new AccountNumber("0001", "123456", "7"),
                CustomerId.generate());
        Account destination = Account.open(
                new AccountNumber("0001", "654321", "8"),
                CustomerId.generate());
        source.deposit(Money.of("100"));
        accounts.save(source);
        accounts.save(destination);

        var first = service.transfer(
                source.id(), destination.id(), Money.of("40"),
                IdempotencyKey.of("transfer-idempotency"));
        var repeated = service.transfer(
                source.id(), destination.id(), Money.of("40"),
                IdempotencyKey.of("transfer-idempotency"));

        assertThat(repeated.id()).isEqualTo(first.id());
        assertThat(accounts.findById(source.id()).orElseThrow().balance())
                .isEqualTo(Money.of("60"));
        assertThat(accounts.findById(destination.id()).orElseThrow().balance())
                .isEqualTo(Money.of("40"));
    }

    @Test
    void insufficientFundsDoesNotCreateTransaction() {
        Account account = Account.open(
                new AccountNumber("0001", "123456", "7"),
                CustomerId.generate());
        accounts.save(account);

        assertThatThrownBy(() -> service.withdraw(
                account.id(), Money.of("1"), IdempotencyKey.of("withdraw-1")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(transactions.findByAccountId(account.id())).isEmpty();
    }

    @Test
    void rejectsReusingIdempotencyKeyForDifferentRequest() {
        Account account = Account.open(
                new AccountNumber("0001", "123456", "7"),
                CustomerId.generate());
        accounts.save(account);
        service.deposit(account.id(), Money.of("10"), IdempotencyKey.of("same-key"));

        assertThatThrownBy(() -> service.deposit(
                account.id(), Money.of("20"), IdempotencyKey.of("same-key")))
                .isInstanceOf(IdempotencyConflictException.class);
        assertThat(accounts.findById(account.id()).orElseThrow().balance())
                .isEqualTo(Money.of("10"));
    }
}
