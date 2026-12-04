package com.felippe.banking.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.felippe.banking.account.application.AccountService;
import com.felippe.banking.account.domain.Account;
import com.felippe.banking.account.domain.AccountNumber;
import com.felippe.banking.auth.application.AuthService;
import com.felippe.banking.customer.application.CustomerService;
import com.felippe.banking.customer.domain.Cpf;
import com.felippe.banking.shared.domain.Money;
import com.felippe.banking.transaction.application.IdempotencyConflictException;
import com.felippe.banking.transaction.application.TransactionService;
import com.felippe.banking.transaction.domain.IdempotencyKey;
import com.felippe.banking.transaction.infra.TransactionJpaRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@ActiveProfiles("postgres")
@Testcontainers
class TransferConcurrencyIT {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName("banking")
                    .withUsername("banking")
                    .withPassword("banking_local");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("banking.auth.jwt-secret",
                () -> "integration-test-secret-that-is-long-enough-1234567890");
    }

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private CustomerService customerService;
    @Autowired private AuthService authService;
    @Autowired private AccountService accountService;
    @Autowired private TransactionService transactionService;
    @Autowired private TransactionJpaRepository transactionRepository;

    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE ledger_entry, banking_transaction, account, customer "
                        + "RESTART IDENTITY CASCADE");
        var customer = customerService.register(
                "Concurrency test", Cpf.of("52998224725"), LocalDate.of(1990, 1, 1));
        source = accountService.open(
                customer.id(), new AccountNumber("0001", "123456", "1"));
        destination = accountService.open(
                customer.id(), new AccountNumber("0001", "654321", "2"));
    }

    @Test
    void concurrentTransfersPreserveBalancesAndLedger() throws Exception {
        transactionService.deposit(source.id(), Money.of("1000"), IdempotencyKey.of("seed-balance"));

        try (var executor = Executors.newFixedThreadPool(16)) {
            List<Callable<Void>> transfers = new ArrayList<>();
            for (int index = 0; index < 100; index++) {
                transfers.add(() -> {
                    transactionService.transfer(
                            source.id(),
                            destination.id(),
                            Money.of("1"),
                            IdempotencyKey.of("transfer-" + java.util.UUID.randomUUID()));
                    return null;
                });
            }
            for (var result : executor.invokeAll(transfers)) {
                result.get();
            }
        }

        assertThat(accountService.getBalance(source.id())).isEqualTo(Money.of("900"));
        assertThat(accountService.getBalance(destination.id())).isEqualTo(Money.of("100"));
        assertThat(transactionRepository.count()).isEqualTo(101);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ledger_entry", Long.class))
                .isEqualTo(202);
    }

    @Test
    void concurrentRequestsWithSameIdempotencyKeyOnlyApplyOnce() throws Exception {
        var key = IdempotencyKey.of("same-concurrent-request");

        try (var executor = Executors.newFixedThreadPool(12)) {
            List<Callable<java.util.UUID>> deposits = new ArrayList<>();
            for (int index = 0; index < 24; index++) {
                deposits.add(() -> transactionService.deposit(
                        source.id(), Money.of("25"), key).id().value());
            }

            var results = executor.invokeAll(deposits).stream()
                    .map(future -> {
                        try {
                            return future.get();
                        } catch (Exception exception) {
                            throw new RuntimeException(exception);
                        }
                    })
                    .toList();

            assertThat(new HashSet<>(results)).hasSize(1);
        }

        assertThat(accountService.getBalance(source.id())).isEqualTo(Money.of("25"));
        assertThat(transactionRepository.count()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ledger_entry", Long.class))
                .isEqualTo(2);
    }

    @Test
    void rejectsDifferentRequestUsingPreviouslyConsumedIdempotencyKey() {
        var key = IdempotencyKey.of("one-key-one-request");
        transactionService.deposit(source.id(), Money.of("10"), key);

        assertThatThrownBy(() ->
                transactionService.deposit(source.id(), Money.of("20"), key))
                .isInstanceOf(IdempotencyConflictException.class);
        assertThat(accountService.getBalance(source.id())).isEqualTo(Money.of("10"));
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    void persistsCredentialAndAuthenticatesAgainstPostgres() {
        var registered = authService.register(
                "Auth test",
                Cpf.of("11144477735"),
                LocalDate.of(1990, 1, 1),
                "correct-horse-battery-staple");
        var authenticated = authService.login(
                Cpf.of("11144477735"),
                "correct-horse-battery-staple");

        assertThat(authenticated.customerId()).isEqualTo(registered.customerId());
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_user", Long.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT password_hash FROM auth_user WHERE customer_id = ?",
                String.class,
                registered.customerId()))
                .startsWith("$2");
    }
}
