package com.felippe.banking.auth.application;

import com.felippe.banking.auth.domain.AuthUser;
import com.felippe.banking.auth.domain.AuthUserRepository;
import com.felippe.banking.customer.application.CustomerService;
import com.felippe.banking.customer.domain.Cpf;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final CustomerService customers;
    private final AuthUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokens;
    private final String dummyPasswordHash;

    public AuthService(CustomerService customers, AuthUserRepository users,
            PasswordEncoder passwordEncoder, TokenIssuer tokens) {
        this.customers = Objects.requireNonNull(customers);
        this.users = Objects.requireNonNull(users);
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder);
        this.tokens = Objects.requireNonNull(tokens);
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public IssuedToken register(String name, Cpf cpf, LocalDate birthDate, String password) {
        requireBcryptPasswordLength(password);
        var customer = customers.register(name, cpf, birthDate);
        users.save(new AuthUser(customer.id(), cpf, passwordEncoder.encode(password)));
        return tokens.issue(customer.id());
    }

    @Transactional(readOnly = true)
    public IssuedToken login(Cpf cpf, String password) {
        var user = users.findByCpf(Objects.requireNonNull(cpf));
        boolean supportedLength = password.getBytes(StandardCharsets.UTF_8).length <= 72;
        String passwordHash = user.map(AuthUser::passwordHash).orElse(dummyPasswordHash);
        boolean matches = passwordEncoder.matches(supportedLength ? password : "", passwordHash);
        if (user.isEmpty() || !supportedLength || !matches) {
            throw new BadCredentialsException("Invalid CPF or password");
        }
        return tokens.issue(user.get().customerId());
    }

    private static void requireBcryptPasswordLength(String password) {
        Objects.requireNonNull(password, "password must not be null");
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes");
        }
    }
}
