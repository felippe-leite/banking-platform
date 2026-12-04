package com.felippe.banking.auth.infra;

import com.felippe.banking.auth.domain.AuthUser;
import com.felippe.banking.auth.domain.AuthUserRepository;
import com.felippe.banking.customer.application.DuplicateCpfException;
import com.felippe.banking.customer.domain.Cpf;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
public class JpaAuthUserRepository implements AuthUserRepository {
    private final AuthUserJpaRepository repository;

    public JpaAuthUserRepository(AuthUserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(AuthUser user) {
        try {
            repository.saveAndFlush(AuthUserEntity.fromDomain(user));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCpfException();
        }
    }

    @Override
    public Optional<AuthUser> findByCpf(Cpf cpf) {
        return repository.findByCpf(cpf.value()).map(AuthUserEntity::toDomain);
    }
}
