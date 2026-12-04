package com.felippe.banking.auth.infra;

import com.felippe.banking.auth.domain.AuthUser;
import com.felippe.banking.customer.domain.Cpf;
import com.felippe.banking.customer.domain.CustomerId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "auth_user")
public class AuthUserEntity {
    @Id
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    protected AuthUserEntity() {
    }

    private AuthUserEntity(UUID customerId, String cpf, String passwordHash) {
        this.customerId = customerId;
        this.cpf = cpf;
        this.passwordHash = passwordHash;
    }

    static AuthUserEntity fromDomain(AuthUser user) {
        return new AuthUserEntity(user.customerId().value(), user.cpf().value(), user.passwordHash());
    }

    AuthUser toDomain() {
        return new AuthUser(new CustomerId(customerId), Cpf.of(cpf), passwordHash);
    }
}
