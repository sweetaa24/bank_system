package bank.adapters.db;

import bank.adapters.InMemoryAccountRepository;
import bank.adapters.jpa.EntityManagerFactoryProvider;
import bank.adapters.jpa.JpaAccountRepository;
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
            case "jpa" -> jpa();
            case "memory" -> new InMemoryAccountRepository();
            default -> throw new IllegalArgumentException(
                    VARIABLE + " must be jdbc, jpa or memory, but was: "
                            + kind);
        };
    }

    public static AccountRepository jdbc() {
        return new JdbcAccountRepository(
                new DataSourceProvider(DatabaseConfig.fromEnvironment()));
    }

    public static AccountRepository jpa() {
        return new JpaAccountRepository(
                EntityManagerFactoryProvider.entityManagerFactory());
    }

    public static TransactionRunner transactionRunner(
            AccountRepository accounts) {

        if (accounts instanceof JdbcAccountRepository jdbc) {
            return new JdbcTransactionRunner(jdbc.provider());
        }

        if (accounts instanceof JpaAccountRepository) {
            throw new UnsupportedOperationException(
                    "Transfers are not supported for JpaAccountRepository:"
                            + " each save() commits in its own"
                            + " EntityManager transaction, so a transfer"
                            + " would not be atomic. Use BANK_REPOSITORY=jdbc"
                            + " for transfers; JPA mode supports account"
                            + " creation, lookup, deposit, withdraw and"
                            + " close.");
        }

        return new TransactionRunner() {
            @Override
            public <T> T run(TransactionalWork<T> work) {
                return work.execute(accounts);
            }
        };
    }
}