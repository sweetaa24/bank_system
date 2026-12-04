package bank.concurrency;

import bank.application.TransferService;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;

import java.util.ArrayList;
import java.util.List;
public class BankSimulation {

    private static final int CLIENTS = 5;
    private static final int OPERATIONS_PER_CLIENT = 2000;
    private static final int MAX_AMOUNT = 20_000;
    private static final double INITIAL_BALANCE = 100_000;
    private static final long MONITOR_INTERVAL_MILLIS = 5;
    private static final long STATISTICS_INTERVAL_MILLIS = 10;

    public static void main(String[] args)
            throws InterruptedException {

        List<BankAccount> accounts = createAccounts();

        double initialTotal = total(accounts);

        TransferService transferService = new TransferService(
                new NoCommission(),
                message -> {},
                number -> false,
                transaction -> {}
        );

        BankMonitor monitor = new BankMonitor(
                accounts,
                initialTotal,
                MONITOR_INTERVAL_MILLIS
        );

        Thread monitorThread = new Thread(monitor, "monitor");
        monitorThread.start();

        BankStatistics statistics = new BankStatistics();

        StatisticsMonitor statisticsMonitor = new StatisticsMonitor(
                statistics,
                STATISTICS_INTERVAL_MILLIS
        );

        Thread statisticsThread =
                new Thread(statisticsMonitor, "statistics");
        statisticsThread.start();

        List<Thread> threads = new ArrayList<>();

        for (int i = 1; i <= CLIENTS; i++) {
            String name = "client-" + i;

            Thread thread = new Thread(
                    new TransferClient(
                            name,
                            accounts,
                            transferService,
                            OPERATIONS_PER_CLIENT,
                            MAX_AMOUNT,
                            statistics
                    ),
                    name
            );

            threads.add(thread);
            thread.start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        monitor.stop();
        monitorThread.interrupt();
        monitorThread.join();

        statisticsMonitor.stop();
        statisticsThread.interrupt();
        statisticsThread.join();

        List<Thread> workers = new ArrayList<>(threads);
        workers.add(monitorThread);
        workers.add(statisticsThread);

        printReport(accounts, initialTotal, statistics, workers);
    }

    private static List<BankAccount> createAccounts() {
        List<BankAccount> accounts = new ArrayList<>();

        accounts.add(new DebitAccount("1111111111", "A", INITIAL_BALANCE));
        accounts.add(new DebitAccount("2222222222", "B", INITIAL_BALANCE));
        accounts.add(new DebitAccount("3333333333", "C", INITIAL_BALANCE));
        accounts.add(new DebitAccount("4444444444", "D", INITIAL_BALANCE));
        accounts.add(new DebitAccount("5555555555", "E", INITIAL_BALANCE));

        return accounts;
    }

    private static double total(List<BankAccount> accounts) {
        double sum = 0;

        for (BankAccount account : accounts) {
            sum += account.getBalance();
        }

        return sum;
    }

    private static void printReport(
            List<BankAccount> accounts,
            double initialTotal,
            BankStatistics statistics,
            List<Thread> workers) {

        double finalTotal = total(accounts);
        int totalAttempts = CLIENTS * OPERATIONS_PER_CLIENT;

        System.out.println();
        System.out.println("=== FINAL REPORT ===");
        System.out.println("Initial total: " + initialTotal);
        System.out.println("Final total: " + finalTotal);
        System.out.println("Successful transfers: "
                + statistics.successfulTransfers());
        System.out.println("Failed transfers: "
                + statistics.failedTransfers());
        System.out.println("Total attempts: " + totalAttempts);

        System.out.println("Bank invariant: "
                + (Double.compare(initialTotal, finalTotal) == 0
                ? "OK"
                : "BROKEN"));

        System.out.println("Statistics invariant: "
                + (statistics.recordedTotal() == totalAttempts
                ? "OK"
                : "BROKEN"));

        System.out.println("Accounts:");

        for (BankAccount account : accounts) {
            System.out.println("  "
                    + account.getOwner() + " ("
                    + account.getId().value() + ") = "
                    + account.getBalance());
        }

        System.out.println(allStopped(workers)
                ? "All workers stopped."
                : "WARNING: some workers are still alive.");
    }

    private static boolean allStopped(List<Thread> workers) {
        for (Thread worker : workers) {
            if (worker.isAlive()) {
                return false;
            }
        }

        return true;
    }
}
