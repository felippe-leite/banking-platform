package com.felippe.banking.auth.infra;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthUserJpaRepository extends JpaRepository<AuthUserEntity, UUID> {
    Optional<AuthUserEntity> findByCpf(String cpf);
}
