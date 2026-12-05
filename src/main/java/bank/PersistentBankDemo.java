package bank;

import bank.adapters.db.AccountRepositoryFactory;
import bank.application.AccountService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.CreditAccount;
import bank.domain.DebitAccount;
import bank.domain.SavingsAccount;
import bank.ports.AccountRepository;

import java.util.List;
import java.util.Optional;

public class PersistentBankDemo {

    public static void main(String[] args) {
        AccountRepository accounts =
                AccountRepositoryFactory.fromEnvironment();

        AccountService service = new AccountService(accounts);

        openIfAbsent(service, new DebitAccount(
                "1111111111", "Ivan", 1000));
        openIfAbsent(service, new CreditAccount(
                "2222222222", "Anna", 2000, 50_000));
        openIfAbsent(service, new SavingsAccount(
                "3333333333", "Maria", 3000, 1000));

        System.out.println();
        System.out.println("Accounts in storage:");

        List<BankAccount> stored = accounts.findAll();

        for (BankAccount account : stored) {
            System.out.println("  "
                    + account.getId().value() + "  "
                    + account.getClass().getSimpleName() + "  "
                    + account.getOwner() + "  "
                    + account.getBalance());
        }

        System.out.println("Total accounts: " + stored.size());
    }

    private static void openIfAbsent(
            AccountService service,
            BankAccount account) {

        AccountNumber number = account.getId();

        Optional<BankAccount> existing = service.findAccount(number);

        if (existing.isPresent()) {
            System.out.println("Already in database: " + number.value());
            return;
        }

        service.openAccount(account);
        System.out.println("Created: " + number.value());
    }
}
