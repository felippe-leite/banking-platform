package com.felippe.banking.account.infra;

import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface AccountJpaRepository extends JpaRepository<AccountEntity, UUID> {

    boolean existsByBranchAndNumberAndDigit(String branch, String number, String digit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountEntity> findWithLockById(UUID id);
}
