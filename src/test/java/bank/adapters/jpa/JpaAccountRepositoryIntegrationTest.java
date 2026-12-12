package bank.adapters.jpa;

import bank.adapters.db.JdbcAccountRepository;
import bank.domain.AccountNumber;
import bank.domain.DebitAccount;
import bank.support.IntegrationTestDatabase;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JpaAccountRepositoryIntegrationTest {

    private EntityManagerFactory factory;
    private JpaAccountRepository repository;

    @BeforeEach
    void setUp() {
        IntegrationTestDatabase.resetSchema();

        factory = Persistence.createEntityManagerFactory("bank", Map.of(
                "jakarta.persistence.jdbc.url",
                "jdbc:postgresql://localhost:5432/bank_test",
                "jakarta.persistence.jdbc.user", "bank",
                "jakarta.persistence.jdbc.password", "bank"
        ));

        repository = new JpaAccountRepository(factory);
    }

    @AfterEach
    void tearDown() {
        factory.close();
    }

    @Test
    void savesAndFindsAccount() {
        repository.save(new DebitAccount("1111111111", "Ivan", 1000));

        assertEquals(1000.0, repository.findById(new AccountNumber("1111111111"))
                .orElseThrow().getBalance());
    }

    @Test
    void dataIsSharedWithJdbcRepository() {
        repository.save(new DebitAccount("1111111111", "Ivan", 1000));

        JdbcAccountRepository jdbc =
                new JdbcAccountRepository(IntegrationTestDatabase.provider());

        assertEquals(1000.0, jdbc.findById(new AccountNumber("1111111111"))
                .orElseThrow().getBalance());
    }
}