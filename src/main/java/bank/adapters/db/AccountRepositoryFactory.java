package bank.adapters.db;

import bank.adapters.InMemoryAccountRepository;
import bank.ports.AccountRepository;
import bank.ports.TransactionRunner;
import bank.ports.TransactionalWork;

public final class AccountRepositoryFactory {

    public static final String VARIABLE = "BANK_REPOSITORY";

    private AccountRepositoryFactory() {
    }

    public static AccountRepository fromEnvironment() {
        String kind = System.getenv(VARIABLE);

        if (kind == null || kind.isBlank()) {
            kind = "jdbc";
        }

        return switch (kind.toLowerCase()) {
            case "jdbc" -> jdbc();
            case "memory" -> new InMemoryAccountRepository();
            default -> throw new IllegalArgumentException(
                    VARIABLE + " must be jdbc or memory, but was: " + kind);
        };
    }

    public static AccountRepository jdbc() {
        return new JdbcAccountRepository(
                new DataSourceProvider(DatabaseConfig.fromEnvironment()));
    }

    public static TransactionRunner transactionRunner(
            AccountRepository accounts) {

        if (accounts instanceof JdbcAccountRepository jdbc) {
            return new JdbcTransactionRunner(jdbc.provider());
        }

        return new TransactionRunner() {
            @Override
            public <T> T run(TransactionalWork<T> work) {
                return work.execute(accounts);
            }
        };
    }
}
