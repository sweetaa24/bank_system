package bank.concurrency;

public class StatisticsMonitor implements Runnable {

    private final BankStatistics statistics;
    private final long intervalMillis;

    private volatile boolean running = true;

    private long previousNanos;
    private int previousTotal;

    public StatisticsMonitor(
            BankStatistics statistics,
            long intervalMillis) {

        this.statistics = statistics;
        this.intervalMillis = intervalMillis;
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        previousNanos = System.nanoTime();

        while (running) {
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            report();
        }

        System.out.println("[STATISTICS] stopped");
    }

    private void report() {
        int success = statistics.successfulTransfers();
        int failed = statistics.failedTransfers();
        int total = success + failed;

        long now = System.nanoTime();
        long elapsedNanos = now - previousNanos;

        long perSecond = elapsedNanos <= 0
                ? 0
                : Math.round((total - previousTotal)
                        * 1_000_000_000.0 / elapsedNanos);

        previousNanos = now;
        previousTotal = total;

        System.out.println("[STATISTICS]"
                + System.lineSeparator()
                + "success = " + success
                + System.lineSeparator()
                + "failed = " + failed
                + System.lineSeparator()
                + "operations/sec ~= " + perSecond);
    }
}
