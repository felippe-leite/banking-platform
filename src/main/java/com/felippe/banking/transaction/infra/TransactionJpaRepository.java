package com.felippe.banking.transaction.infra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {
    Optional<TransactionEntity> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            select distinct transaction
            from TransactionEntity transaction
            join transaction.ledgerEntries entry
            where entry.accountId = :accountId
            order by transaction.createdAt desc
            """)
    List<TransactionEntity> findByAccountId(@Param("accountId") UUID accountId);
}
