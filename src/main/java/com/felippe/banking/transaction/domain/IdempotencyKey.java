package com.felippe.banking.transaction.domain;

import java.util.Objects;

public record IdempotencyKey(String value) {
    public IdempotencyKey {
        Objects.requireNonNull(value, "value must not be null");
        value = value.strip();
        if (value.isBlank()) {
            throw new IllegalArgumentException("Idempotency key must not be blank");
        }
        if (value.length() > 128) {
            throw new IllegalArgumentException("Idempotency key must not exceed 128 characters");
        }
    }

    public static IdempotencyKey of(String value) {
        return new IdempotencyKey(value);
    }
}
