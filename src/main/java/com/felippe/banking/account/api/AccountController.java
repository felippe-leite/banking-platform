package com.felippe.banking.account.api;

import com.felippe.banking.account.application.AccountService;
import com.felippe.banking.account.application.AccountAccessService;
import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.account.domain.AccountNumber;
import com.felippe.banking.customer.domain.CustomerId;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController {
    private final AccountService service;
    private final AccountAccessService access;

    public AccountController(AccountService service, AccountAccessService access) {
        this.service = service;
        this.access = access;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> open(
            @Valid @RequestBody OpenAccountRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        AccountResponse response = AccountResponse.from(service.open(customerId(jwt),
                new AccountNumber(request.branch(), request.number(), request.digit())));
        return ResponseEntity.created(URI.create("/accounts/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    public AccountResponse find(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return AccountResponse.from(access.requireOwnedBy(new AccountId(id), customerId(jwt)));
    }

    @GetMapping("/{id}/balance")
    public BalanceResponse balance(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return new BalanceResponse(
                access.requireOwnedBy(new AccountId(id), customerId(jwt)).balance().amount());
    }

    private static CustomerId customerId(Jwt jwt) {
        return new CustomerId(UUID.fromString(jwt.getClaimAsString("customer_id")));
    }
}
