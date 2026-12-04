package com.felippe.banking.auth.domain;

import com.felippe.banking.customer.domain.Cpf;
import com.felippe.banking.customer.domain.CustomerId;
import java.util.Objects;

public record AuthUser(CustomerId customerId, Cpf cpf, String passwordHash) {
    public AuthUser {
        Objects.requireNonNull(customerId, "customerId must not be null");
        Objects.requireNonNull(cpf, "cpf must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
    }
}
