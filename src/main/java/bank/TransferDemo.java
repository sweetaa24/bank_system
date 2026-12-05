package bank;

import bank.adapters.db.AccountRepositoryFactory;
import bank.application.TransferApplicationService;
import bank.application.TransferService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.AccountRepository;
import bank.ports.TransactionRunner;

public class TransferDemo {

    private static final AccountNumber FROM =
            new AccountNumber("6666666666");

    private static final AccountNumber TO =
            new AccountNumber("7777777777");

    public static void main(String[] args) {
        AccountRepository accounts =
                AccountRepositoryFactory.fromEnvironment();

        TransactionRunner runner =
                AccountRepositoryFactory.transactionRunner(accounts);

        TransferService transferService = new TransferService(
                new NoCommission(),
                message -> {},
                number -> false,
                transaction -> {}
        );

        TransferApplicationService transfers =
                new TransferApplicationService(runner, transferService);

        openIfAbsent(accounts, new DebitAccount(
                FROM.value(), "Ivan", 1000));
        openIfAbsent(accounts, new DebitAccount(
                TO.value(), "Anna", 500));

        printBalances(accounts, "before transfer");

        transfers.transfer(FROM, TO, 100);
        printBalances(accounts, "after transfer of 100");

        System.out.println();
        System.out.println("--- transfer that must be refused");

        try {
            transfers.transfer(FROM, TO, 1_000_000);
            System.out.println("PROBLEM: huge transfer was accepted");
        } catch (RuntimeException e) {
            System.out.println("refused: " + e.getMessage());
        }

        printBalances(accounts, "after refused transfer");

        System.out.println();
        System.out.println("--- transaction broken in the middle");

        try {
            runner.run(repository -> {
                BankAccount sender = repository.findById(FROM).orElseThrow();

                sender.withdraw(100);
                repository.save(sender);

                throw new IllegalStateException(
                        "failure after debit, before credit");
            });
        } catch (RuntimeException e) {
            System.out.println("rolled back: " + e.getMessage());
        }

        printBalances(accounts, "after rollback (must be unchanged)");
    }

    private static void openIfAbsent(
            AccountRepository accounts,
            BankAccount account) {

        if (accounts.findById(account.getId()).isEmpty()) {
            accounts.save(account);
            System.out.println("Created " + account.getId().value());
        }
    }

    private static void printBalances(
            AccountRepository accounts,
            String label) {

        double from = balanceOf(accounts, FROM);
        double to = balanceOf(accounts, TO);

        System.out.printf(
                "%-38s %s = %.2f   %s = %.2f   total = %.2f%n",
                label,
                FROM.value(), from,
                TO.value(), to,
                from + to);
    }

    private static double balanceOf(
            AccountRepository accounts,
            AccountNumber number) {

        return accounts.findById(number)
                .map(BankAccount::getBalance)
                .orElseThrow();
    }
}
