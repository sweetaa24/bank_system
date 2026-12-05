package bank.application;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.ports.AccountRepository;

import java.util.Optional;

public class AccountService {
    private final AccountRepository accounts;

    public AccountService(AccountRepository accounts) {
        this.accounts = accounts;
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
        BankAccount account = require(number);

        account.deposit(amount);
        accounts.save(account);

        return account.getBalance();
    }

    public double withdraw(AccountNumber number, double amount) {
        BankAccount account = require(number);

        account.withdraw(amount);
        accounts.save(account);

        return account.getBalance();
    }

    @RequiresRole("ADMIN")
    public boolean closeAccount(AccountNumber number) {
        return accounts.close(number);
    }

    private BankAccount require(AccountNumber number) {
        return accounts.findById(number).orElseThrow(
                () -> new IllegalArgumentException(
                        "Account not found or closed: " + number.value()));
    }
}
