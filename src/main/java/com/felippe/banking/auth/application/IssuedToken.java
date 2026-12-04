package com.felippe.banking.auth.application;

import java.time.Instant;
import java.util.UUID;

public record IssuedToken(String value, UUID customerId, Instant expiresAt) {}
