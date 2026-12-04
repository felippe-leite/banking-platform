package com.felippe.banking.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record RegisterUserRequest(
        @NotBlank String name,
        @NotBlank String cpf,
        @NotNull @PastOrPresent LocalDate birthDate,
        @NotBlank @Size(min = 12, max = 72) String password) {}
