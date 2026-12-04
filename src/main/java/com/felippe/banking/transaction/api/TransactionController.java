package com.felippe.banking.transaction.api;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.account.application.AccountAccessService;
import com.felippe.banking.customer.domain.CustomerId;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.transaction.application.TransactionService;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransactionController {
    private final TransactionService service;
    private final AccountAccessService accountAccess;

    public TransactionController(TransactionService service, AccountAccessService accountAccess) {
        this.service = service;
        this.accountAccess = accountAccess;
    }

    @PostMapping("/accounts/{id}/deposits")
    public ResponseEntity<TransactionResponse> deposit(
            @PathVariable UUID id, @Valid @RequestBody DepositRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        AccountId accountId = new AccountId(id);
        accountAccess.requireOwnedBy(accountId, customerId(jwt));
        var transaction = service.deposit(
                accountId,
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @PostMapping("/accounts/{id}/withdrawals")
    public ResponseEntity<TransactionResponse> withdraw(
            @PathVariable UUID id, @Valid @RequestBody WithdrawalRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        AccountId accountId = new AccountId(id);
        accountAccess.requireOwnedBy(accountId, customerId(jwt));
        var transaction = service.withdraw(
                accountId,
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @PostMapping("/transfers")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest request, @AuthenticationPrincipal Jwt jwt) {
        accountAccess.requireOwnedBy(new AccountId(request.sourceAccountId()), customerId(jwt));
        var transaction = service.transfer(
                new AccountId(request.sourceAccountId()),
                new AccountId(request.destinationAccountId()),
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @GetMapping("/accounts/{id}/statement")
    public List<TransactionResponse> statement(
            @PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        AccountId accountId = new AccountId(id);
        accountAccess.requireOwnedBy(accountId, customerId(jwt));
        return service.statement(accountId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    private static CustomerId customerId(Jwt jwt) {
        return new CustomerId(UUID.fromString(jwt.getClaimAsString("customer_id")));
    }
}
