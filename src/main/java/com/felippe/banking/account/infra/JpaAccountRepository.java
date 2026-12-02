package com.felippe.banking.account.infra;

import com.felippe.banking.account.application.DuplicateAccountNumberException;
import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.account.domain.AccountNumber;
import com.felippe.banking.account.domain.AccountRepository;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
public class JpaAccountRepository implements AccountRepository {

    private final AccountJpaRepository jpaRepository;

    public JpaAccountRepository(AccountJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Account account) {
        try {
            jpaRepository.saveAndFlush(AccountEntity.fromDomain(account));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateAccountNumberException();
        }
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return jpaRepository.findById(id.value()).map(AccountEntity::toDomain);
    }

    @Override
    public Optional<Account> findByIdForUpdate(AccountId id) {
        return jpaRepository.findWithLockById(id.value()).map(AccountEntity::toDomain);
    }

    @Override
    public boolean existsByNumber(AccountNumber number) {
        return jpaRepository.existsByBranchAndNumberAndDigit(
                number.branch(), number.number(), number.digit());
    }
}
