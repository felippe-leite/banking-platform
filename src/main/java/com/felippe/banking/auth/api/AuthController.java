package com.felippe.banking.auth.api;

import com.felippe.banking.auth.application.AuthService;
import com.felippe.banking.customer.domain.Cpf;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    public ResponseEntity<TokenResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        TokenResponse token = TokenResponse.from(service.register(
                request.name(),
                Cpf.of(request.cpf()),
                request.birthDate(),
                request.password()));
        return ResponseEntity.created(URI.create("/customers/" + token.customerId())).body(token);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return TokenResponse.from(service.login(Cpf.of(request.cpf()), request.password()));
    }
}
