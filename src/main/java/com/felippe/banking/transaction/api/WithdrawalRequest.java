package com.felippe.banking.transaction.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record WithdrawalRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 36, fraction = 2) BigDecimal amount,
        @NotBlank String idempotencyKey) {}
