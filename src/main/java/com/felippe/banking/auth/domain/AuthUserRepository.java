package com.felippe.banking.auth.domain;

import com.felippe.banking.customer.domain.Cpf;
import java.util.Optional;

public interface AuthUserRepository {
    void save(AuthUser user);

    Optional<AuthUser> findByCpf(Cpf cpf);
}
