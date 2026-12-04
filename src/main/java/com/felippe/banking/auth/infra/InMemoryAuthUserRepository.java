package com.felippe.banking.auth.infra;

import com.felippe.banking.auth.domain.AuthUser;
import com.felippe.banking.auth.domain.AuthUserRepository;
import com.felippe.banking.customer.application.DuplicateCpfException;
import com.felippe.banking.customer.domain.Cpf;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile({"in-memory", "default"})
public class InMemoryAuthUserRepository implements AuthUserRepository {
    private final Map<Cpf, AuthUser> users = new ConcurrentHashMap<>();

    @Override
    public void save(AuthUser user) {
        if (users.putIfAbsent(user.cpf(), user) != null) {
            throw new DuplicateCpfException();
        }
    }

    @Override
    public Optional<AuthUser> findByCpf(Cpf cpf) {
        return Optional.ofNullable(users.get(cpf));
    }
}
