package com.felippe.banking.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank String cpf,
        @NotBlank @Size(max = 72) String password) {}
