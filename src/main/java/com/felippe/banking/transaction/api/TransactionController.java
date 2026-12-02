package com.felippe.banking.transaction.api;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.transaction.application.TransactionService;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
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

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping("/accounts/{id}/deposits")
    public ResponseEntity<TransactionResponse> deposit(
            @PathVariable UUID id, @Valid @RequestBody DepositRequest request) {
        var transaction = service.deposit(
                new AccountId(id),
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @PostMapping("/accounts/{id}/withdrawals")
    public ResponseEntity<TransactionResponse> withdraw(
            @PathVariable UUID id, @Valid @RequestBody WithdrawalRequest request) {
        var transaction = service.withdraw(
                new AccountId(id),
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @PostMapping("/transfers")
    public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        var transaction = service.transfer(
                new AccountId(request.sourceAccountId()),
                new AccountId(request.destinationAccountId()),
                Money.of(request.amount()),
                IdempotencyKey.of(request.idempotencyKey()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(transaction));
    }

    @GetMapping("/accounts/{id}/statement")
    public List<TransactionResponse> statement(@PathVariable UUID id) {
        return service.statement(new AccountId(id)).stream()
                .map(TransactionResponse::from)
                .toList();
    }
}
