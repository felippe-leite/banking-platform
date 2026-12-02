package com.felippe.banking.account.infra;

import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.account.domain.AccountNumber;
import com.felippe.banking.account.domain.AccountStatus;
import com.felippe.banking.customer.domain.CustomerId;
import com.felippe.banking.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "account")
public class AccountEntity {

    @Id
    @Column(nullable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 4)
    private String branch;

    @Column(nullable = false, length = 6)
    private String number;

    @Column(nullable = false, length = 1)
    private String digit;

    @Column(nullable = false, precision = 38, scale = 2)
    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 7)
    private AccountStatus status;

    protected AccountEntity() {
    }

    public AccountEntity(UUID id, UUID customerId, String branch, String number, String digit,
            BigDecimal balance, AccountStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.branch = branch;
        this.number = number;
        this.digit = digit;
        this.balance = balance;
        this.status = status;
    }

    public static AccountEntity fromDomain(Account account) {
        return new AccountEntity(
                account.id().value(),
                account.customerId().value(),
                account.number().branch(),
                account.number().number(),
                account.number().digit(),
                account.balance().amount(),
                account.status());
    }

    public Account toDomain() {
        return Account.restore(
                new AccountId(id),
                new AccountNumber(branch, number, digit),
                new CustomerId(customerId),
                Money.of(balance),
                status);
    }
}
