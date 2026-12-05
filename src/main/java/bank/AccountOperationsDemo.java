package bank;

import bank.adapters.db.AccountRepositoryFactory;
import bank.application.AccountService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.ports.AccountRepository;

public class AccountOperationsDemo {

    private static final AccountNumber A =
            new AccountNumber("4444444444");

    private static final AccountNumber B =
            new AccountNumber("5555555555");

    public static void main(String[] args) {
        AccountRepository accounts =
                AccountRepositoryFactory.fromEnvironment();

        AccountService service = new AccountService(accounts);

        boolean firstRun = service.findAccount(A).isEmpty();

        if (firstRun) {
            service.openAccount(new DebitAccount(
                    A.value(), "Operations", 1000));
            service.openAccount(new DebitAccount(
                    B.value(), "ToClose", 500));

            System.out.println("Opened " + A.value() + " with 1000");
            System.out.println("deposit 200  -> " + service.deposit(A, 200));
            System.out.println("withdraw 300 -> " + service.withdraw(A, 300));
        } else {
            System.out.println("Account " + A.value()
                    + " already exists, reading from database");
        }

        System.out.println("balance of " + A.value() + " = "
                + balanceOf(service, A) + "  (expected 900.0)");

        try {
            service.withdraw(A, 1000);
            System.out.println("PROBLEM: withdrawal of 1000 was accepted");
        } catch (RuntimeException e) {
            System.out.println("withdraw 1000 refused: " + e.getMessage());
        }

        System.out.println("balance after refused withdrawal = "
                + balanceOf(service, A) + "  (must still be 900.0)");

        System.out.println();

        if (service.findAccount(B).isPresent()) {
            System.out.println("closing " + B.value() + " -> "
                    + service.closeAccount(B));
        } else {
            System.out.println("account " + B.value()
                    + " is already closed");
        }

        try {
            service.deposit(B, 100);
            System.out.println("PROBLEM: closed account accepted a deposit");
        } catch (RuntimeException e) {
            System.out.println("deposit to closed account refused: "
                    + e.getMessage());
        }
    }

    private static double balanceOf(
            AccountService service,
            AccountNumber number) {

        return service.findAccount(number)
                .map(BankAccount::getBalance)
                .orElseThrow();
    }
}
