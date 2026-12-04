package com.felippe.banking.transaction.application;

import com.felippe.banking.account.application.AccountNotFoundException;
import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.account.domain.AccountRepository;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.shared.domain.DomainException;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.domain.Transaction;
import com.felippe.banking.transaction.domain.TransactionRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionService {
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public TransactionService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = Objects.requireNonNull(accounts, "accounts must not be null");
        this.transactions = Objects.requireNonNull(transactions, "transactions must not be null");
    }

    @Transactional
    public Transaction deposit(AccountId accountId, Money amount, IdempotencyKey key) {
        Objects.requireNonNull(accountId);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(key);

        transactions.lock(key);
        var existing = transactions.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            if (!existing.get().matchesDeposit(accountId, amount)) {
                throw new IdempotencyConflictException();
            }
            return existing.get();
        }

        Account account = accounts.findByIdForUpdate(accountId)
                .orElseThrow(AccountNotFoundException::new);
        account.deposit(amount);
        Transaction transaction = Transaction.deposit(accountId, amount, key);
        accounts.save(account);
        transactions.save(transaction);
        return transaction;
    }

    @Transactional
    public Transaction withdraw(AccountId accountId, Money amount, IdempotencyKey key) {
        Objects.requireNonNull(accountId);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(key);

        transactions.lock(key);
        var existing = transactions.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            if (!existing.get().matchesWithdrawal(accountId, amount)) {
                throw new IdempotencyConflictException();
            }
            return existing.get();
        }

        Account account = accounts.findByIdForUpdate(accountId)
                .orElseThrow(AccountNotFoundException::new);
        account.withdraw(amount);
        Transaction transaction = Transaction.withdrawal(accountId, amount, key);
        accounts.save(account);
        transactions.save(transaction);
        return transaction;
    }

    @Transactional
    public Transaction transfer(AccountId sourceId, AccountId destinationId,
            Money amount, IdempotencyKey key) {
        Objects.requireNonNull(sourceId);
        Objects.requireNonNull(destinationId);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(key);
        if (sourceId.equals(destinationId)) {
            throw new DomainException("Source and destination accounts must be different");
        }

        transactions.lock(key);
        var existing = transactions.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            if (!existing.get().matchesTransfer(sourceId, destinationId, amount)) {
                throw new IdempotencyConflictException();
            }
            return existing.get();
        }

        Account first = accounts.findByIdForUpdate(
                Comparator.comparing(AccountId::value).compare(sourceId, destinationId) <= 0
                        ? sourceId : destinationId)
                .orElseThrow(AccountNotFoundException::new);
        Account second = accounts.findByIdForUpdate(
                first.id().equals(sourceId) ? destinationId : sourceId)
                .orElseThrow(AccountNotFoundException::new);

        Account source = first.id().equals(sourceId) ? first : second;
        Account destination = first.id().equals(destinationId) ? first : second;
        source.withdraw(amount);
        destination.deposit(amount);

        Transaction transaction = Transaction.transfer(sourceId, destinationId, amount, key);
        accounts.save(source);
        accounts.save(destination);
        transactions.save(transaction);
        return transaction;
    }

    @Transactional(readOnly = true)
    public List<Transaction> statement(AccountId accountId) {
        Objects.requireNonNull(accountId);
        if (accounts.findById(accountId).isEmpty()) {
            throw new AccountNotFoundException();
        }
        return transactions.findByAccountId(accountId);
    }
}
