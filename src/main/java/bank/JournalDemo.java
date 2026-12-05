package bank;

import bank.adapters.db.DatabaseConfig;
import bank.adapters.db.DataSourceProvider;
import bank.adapters.db.JdbcAccountRepository;
import bank.adapters.db.JdbcTransactionJournal;
import bank.adapters.db.JdbcTransactionRunner;
import bank.application.AccountService;
import bank.application.BankReports;
import bank.application.TransferApplicationService;
import bank.application.TransferService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.domain.Transaction;
import bank.ports.AccountRepository;
import bank.ports.TransactionHistory;
import bank.ports.TransactionRecorder;
import bank.ports.TransactionRunner;

import java.util.List;
import java.util.Map;

public class JournalDemo {

    private static final AccountNumber A =
            new AccountNumber("8888888888");

    private static final AccountNumber B =
            new AccountNumber("9999999999");

    private static final AccountNumber OTHER =
            new AccountNumber("1010101010");

    public static void main(String[] args) {
        DataSourceProvider provider =
                new DataSourceProvider(DatabaseConfig.fromEnvironment());

        AccountRepository accounts = new JdbcAccountRepository(provider);
        TransactionRunner runner = new JdbcTransactionRunner(provider);
        JdbcTransactionJournal journal =
                new JdbcTransactionJournal(provider);

        AccountService service =
                new AccountService(accounts, runner, journal);

        TransferApplicationService transfers =
                new TransferApplicationService(runner, new TransferService(
                        new NoCommission(),
                        message -> {},
                        number -> false,
                        journal));

        openIfAbsent(accounts, new DebitAccount(A.value(), "Ivan", 5000));
        openIfAbsent(accounts, new DebitAccount(B.value(), "Anna", 5000));
        openIfAbsent(accounts, new DebitAccount(OTHER.value(), "Petr", 5000));

        System.out.println("deposit  200 -> " + service.deposit(A, 200));
        System.out.println("withdraw 300 -> " + service.withdraw(A, 300));

        transfers.transfer(A, B, 100);
        System.out.println("transfer 100 from A to B done");

        service.deposit(OTHER, 777);

        System.out.println();
        System.out.println("--- history of " + A.value());
        print(journal.findByAccount(A));

        System.out.println("--- history of " + OTHER.value()
                + " (must not contain operations above)");
        print(journal.findByAccount(OTHER));

        System.out.println();
        report(journal);

        System.out.println();
        System.out.println("--- journal write failure inside a transfer");

        TransferApplicationService broken =
                new TransferApplicationService(runner, new TransferService(
                        new NoCommission(),
                        message -> {},
                        number -> false,
                        failingJournal()));

        double before = balanceOf(accounts, A) + balanceOf(accounts, B);

        try {
            broken.transfer(A, B, 50);
            System.out.println("PROBLEM: transfer survived a journal failure");
        } catch (RuntimeException e) {
            System.out.println("rolled back: " + e.getMessage());
        }

        double after = balanceOf(accounts, A) + balanceOf(accounts, B);

        System.out.printf("A + B before = %.2f, after = %.2f%n",
                before, after);
        System.out.println("operations in journal: "
                + journal.findAll().size());
    }

    private static TransactionRecorder failingJournal() {
        return transaction -> {
            throw new IllegalStateException("journal is unavailable");
        };
    }

    private static void report(TransactionHistory history) {
        List<Transaction> all = history.findAll();
        BankReports reports = new BankReports();

        System.out.println("--- reports over " + all.size() + " operations");

        Map<AccountNumber, Integer> counts = reports.countByAccount(all);
        Map<AccountNumber, Double> totals = reports.totalAmountByAccount(all);

        for (AccountNumber number : counts.keySet()) {
            System.out.printf("  %s  operations: %d  total amount: %.2f%n",
                    number.value(), counts.get(number), totals.get(number));
        }
    }

    private static void print(List<Transaction> transactions) {
        for (Transaction transaction : transactions) {
            System.out.printf("  #%d %-10s %-7s %8.2f  %s -> %s%n",
                    transaction.id(),
                    transaction.type(),
                    transaction.status(),
                    transaction.amount(),
                    transaction.account().value(),
                    transaction.to() == null
                            ? "-"
                            : transaction.to().value());
        }
    }

    private static void openIfAbsent(
            AccountRepository accounts,
            BankAccount account) {

        if (accounts.findById(account.getId()).isEmpty()) {
            accounts.save(account);
            System.out.println("Created " + account.getId().value());
        }
    }

    private static double balanceOf(
            AccountRepository accounts,
            AccountNumber number) {

        return accounts.findById(number)
                .map(BankAccount::getBalance)
                .orElseThrow();
    }
}
