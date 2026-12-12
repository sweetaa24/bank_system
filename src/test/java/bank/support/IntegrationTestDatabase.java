package bank.support;

import bank.adapters.db.DatabaseConfig;
import bank.adapters.db.DataSourceProvider;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class IntegrationTestDatabase {

    private static final String URL =
            "jdbc:postgresql://localhost:5432/bank_test";

    private IntegrationTestDatabase() {
    }

    public static DataSourceProvider provider() {
        return new DataSourceProvider(
                new DatabaseConfig(URL, "bank", "bank"));
    }

    public static void resetSchema() {
        try (Connection connection = provider().openConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(
                    "TRUNCATE transactions, accounts RESTART IDENTITY CASCADE");
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Cannot reach bank_test. Did you create it? See README.",
                    e);
        }
    }
}