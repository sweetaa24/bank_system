package bank.adapters.db;

import bank.ports.TransactionRunner;
import bank.ports.TransactionalWork;

import java.sql.Connection;
import java.sql.SQLException;

public class JdbcTransactionRunner implements TransactionRunner {

    private final DataSourceProvider provider;

    public JdbcTransactionRunner(DataSourceProvider provider) {
        this.provider = provider;
    }

    @Override
    public void run(TransactionalWork work) {
        try (Connection connection = provider.openConnection()) {
            connection.setAutoCommit(false);

            try {
                work.execute(new JdbcAccountRepository(connection));

                connection.commit();
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Transaction failed: " + e.getMessage(), e);
        }
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Rollback failed: " + e.getMessage(), e);
        }
    }
}
