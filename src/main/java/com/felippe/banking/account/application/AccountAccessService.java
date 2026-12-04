package com.felippe.banking.account.application;

import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.customer.domain.CustomerId;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AccountAccessService {
    private final AccountService accounts;

    public AccountAccessService(AccountService accounts) {
        this.accounts = accounts;
    }

    public Account requireOwnedBy(AccountId accountId, CustomerId customerId) {
        Objects.requireNonNull(accountId, "accountId must not be null");
        Objects.requireNonNull(customerId, "customerId must not be null");
        Account account = accounts.findById(accountId).orElseThrow(AccountNotFoundException::new);
        if (!account.customerId().equals(customerId)) {
            throw new AccountNotFoundException();
        }
        return account;
    }
}
