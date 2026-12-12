package bank.application;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;
import bank.domain.TransactionType;
import bank.ports.AccountRepository;
import bank.ports.TransactionRecorder;
import bank.ports.TransactionRunner;

import java.util.List;
import java.util.Optional;

public class AccountService {

    private final AccountRepository accounts;
    private final TransactionRunner runner;
    private final TransactionRecorder journal;

    public AccountService(AccountRepository accounts) {
        this(accounts,
                new DirectTransactionRunner(accounts),
                transaction -> {
                });
    }

    public AccountService(
            AccountRepository accounts,
            TransactionRunner runner,
            TransactionRecorder journal) {

        this.accounts = accounts;
        this.runner = runner;
        this.journal = journal;
    }

    public void openAccount(BankAccount account) {
        if (account == null) {
            throw new IllegalArgumentException("Account must not be null");
        }

        accounts.save(account);
    }

    public Optional<BankAccount> findAccount(AccountNumber number) {
        return accounts.findById(number);
    }

    public double deposit(AccountNumber number, double amount) {
        return runner.run(repository -> {
            BankAccount account = require(repository, number);

            account.deposit(amount);
            repository.save(account);

            journal.add(entry(
                    TransactionType.DEPOSIT, number, amount));

            return account.getBalance();
        });
    }

    public List<BankAccount> findAll() {
        return accounts.findAll();
    }

    public double withdraw(AccountNumber number, double amount) {
        return runner.run(repository -> {
            BankAccount account = require(repository, number);

            account.withdraw(amount);
            repository.save(account);

            journal.add(entry(
                    TransactionType.WITHDRAWAL, number, amount));

            return account.getBalance();
        });
    }

    @RequiresRole("ADMIN")
    public boolean closeAccount(AccountNumber number) {
        return accounts.close(number);
    }

    private static Transaction entry(
            TransactionType type,
            AccountNumber number,
            double amount) {

        return new Transaction(
                null,
                type,
                number,
                null,
                amount,
                TransactionStatus.SUCCESS);
    }

    private static BankAccount require(
            AccountRepository repository,
            AccountNumber number) {

        return repository.findById(number).orElseThrow(
                () -> new IllegalArgumentException(
                        "Account not found or closed: " + number.value()));
    }
}
