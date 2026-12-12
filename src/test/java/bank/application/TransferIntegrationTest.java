package bank.application;

import bank.adapters.db.JdbcAccountRepository;
import bank.adapters.db.JdbcTransactionJournal;
import bank.adapters.db.JdbcTransactionRunner;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;
import bank.domain.TransactionType;
import bank.ports.AccountRepository;
import bank.ports.TransactionRunner;
import bank.support.IntegrationTestDatabase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransferIntegrationTest {

    private static final AccountNumber A = new AccountNumber("1111111111");
    private static final AccountNumber B = new AccountNumber("2222222222");

    private AccountRepository accounts;
    private JdbcTransactionJournal journal;
    private TransferApplicationService transfers;

    @BeforeEach
    void setUp() {
        IntegrationTestDatabase.resetSchema();

        accounts = new JdbcAccountRepository(IntegrationTestDatabase.provider());
        TransactionRunner runner =
                new JdbcTransactionRunner(IntegrationTestDatabase.provider());
        journal = new JdbcTransactionJournal(IntegrationTestDatabase.provider());

        accounts.save(new DebitAccount(A.value(), "Ivan", 1000));
        accounts.save(new DebitAccount(B.value(), "Anna", 500));

        transfers = new TransferApplicationService(runner, new TransferService(
                new NoCommission(), message -> {}, number -> false, journal));
    }

    @Test
    void successfulTransferMovesMoneyAndIsJournaled() {
        transfers.transfer(A, B, 100);

        assertEquals(900.0, reread(A).getBalance());
        assertEquals(600.0, reread(B).getBalance());
        assertEquals(1, journal.findAll().size());
    }

    @Test
    void failureInsideTransferRollsBackBalancesAndJournal() {
        TransactionRunner brokenRunner =
                new JdbcTransactionRunner(IntegrationTestDatabase.provider());

        assertThrows(RuntimeException.class, () ->
                brokenRunner.run(repository -> {
                    BankAccount sender = repository.findById(A).orElseThrow();
                    sender.withdraw(100);
                    repository.save(sender);

                    journal.add(new Transaction(null, TransactionType.TRANSFER,
                            A, B, 100, TransactionStatus.SUCCESS));

                    throw new IllegalStateException("simulated crash");
                }));

        assertEquals(1000.0, reread(A).getBalance());
        assertEquals(500.0, reread(B).getBalance());
        assertTrue(journal.findAll().isEmpty());
    }

    private BankAccount reread(AccountNumber number) {
        return new JdbcAccountRepository(IntegrationTestDatabase.provider())
                .findById(number)
                .orElseThrow();
    }
}