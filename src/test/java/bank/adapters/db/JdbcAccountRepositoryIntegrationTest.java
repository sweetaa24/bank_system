package bank.adapters.db;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.support.IntegrationTestDatabase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class JdbcAccountRepositoryIntegrationTest {

    private final JdbcAccountRepository repository =
            new JdbcAccountRepository(IntegrationTestDatabase.provider());

    @BeforeEach
    void resetDatabase() {
        IntegrationTestDatabase.resetSchema();
    }

    @Test
    void savesAndRereadsAccountWithANewConnection() {
        repository.save(new DebitAccount("1111111111", "Ivan", 1000));

        JdbcAccountRepository anotherConnection =
                new JdbcAccountRepository(IntegrationTestDatabase.provider());

        BankAccount found = anotherConnection
                .findById(new AccountNumber("1111111111"))
                .orElseThrow();

        assertEquals(1000.0, found.getBalance());
    }

    @Test
    void closedAccountIsInvisibleAndRejectsFurtherSaves() {
        repository.save(new DebitAccount("1111111111", "Ivan", 1000));

        assertTrue(repository.close(new AccountNumber("1111111111")));
        assertTrue(repository.findById(new AccountNumber("1111111111")).isEmpty());

        assertThrows(IllegalStateException.class, () ->
                repository.save(new DebitAccount("1111111111", "Ivan", 1)));
    }

    @Test
    void databaseRejectsDuplicateAccountNumber() throws SQLException {
        insert("1111111111", "Ivan");

        assertThrows(SQLException.class, () -> insert("1111111111", "Petr"));
    }

    private void insert(String number, String owner) throws SQLException {
        try (Connection connection =
                     IntegrationTestDatabase.provider().openConnection();
             Statement statement = connection.createStatement()) {

            statement.execute("INSERT INTO accounts"
                    + "(account_number,owner,type,balance) VALUES ('"
                    + number + "','" + owner + "','DEBIT',10)");
        }
    }
}