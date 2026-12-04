package com.felippe.banking.transaction.infra;

import com.felippe.banking.account.domain.AccountId;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.domain.Transaction;
import com.felippe.banking.transaction.domain.TransactionRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
public class JpaTransactionRepository implements TransactionRepository {
    private final TransactionJpaRepository jpaRepository;
    private final EntityManager entityManager;

    public JpaTransactionRepository(TransactionJpaRepository jpaRepository, EntityManager entityManager) {
        this.jpaRepository = jpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    public void lock(IdempotencyKey key) {
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(hashtextextended(?1, 0))")
                .setParameter(1, key.value())
                .getSingleResult();
    }

    @Override
    public void save(Transaction transaction) {
        jpaRepository.saveAndFlush(TransactionEntity.fromDomain(transaction));
    }

    @Override
    public Optional<Transaction> findByIdempotencyKey(IdempotencyKey key) {
        return jpaRepository.findByIdempotencyKey(key.value()).map(TransactionEntity::toDomain);
    }

    @Override
    public List<Transaction> findByAccountId(AccountId accountId) {
        return jpaRepository.findByAccountId(accountId.value())
                .stream()
                .map(TransactionEntity::toDomain)
                .toList();
    }
}
