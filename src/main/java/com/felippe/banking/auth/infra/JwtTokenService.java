package com.felippe.banking.auth.infra;

import com.felippe.banking.auth.application.IssuedToken;
import com.felippe.banking.auth.application.TokenIssuer;
import com.felippe.banking.customer.domain.CustomerId;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService implements TokenIssuer {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private final JwtEncoder encoder;

    public JwtTokenService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public IssuedToken issue(CustomerId customerId) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(TOKEN_LIFETIME);
        String subject = customerId.value().toString();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("banking-platform")
                .subject(subject)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("customer_id", subject)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, customerId.value(), expiresAt);
    }
}
