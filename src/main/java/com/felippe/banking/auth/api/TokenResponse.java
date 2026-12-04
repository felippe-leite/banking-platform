package com.felippe.banking.auth.api;

import java.time.Instant;
import java.util.UUID;
import com.felippe.banking.auth.application.IssuedToken;

public record TokenResponse(
        String accessToken,
        String tokenType,
        UUID customerId,
        Instant expiresAt) {
    public static TokenResponse from(IssuedToken token) {
        return new TokenResponse(token.value(), "Bearer", token.customerId(), token.expiresAt());
    }
}
