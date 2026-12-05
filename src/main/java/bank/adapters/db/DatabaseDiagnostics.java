package bank.adapters.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseDiagnostics {

    private final DataSourceProvider provider;

    public DatabaseDiagnostics(DataSourceProvider provider) {
        this.provider = provider;
    }

    public void verifyAvailable() {
        try (Connection connection = provider.openConnection();
             PreparedStatement statement =
                     connection.prepareStatement("SELECT 1");
             ResultSet result = statement.executeQuery()) {

            if (!result.next() || result.getInt(1) != 1) {
                throw new DatabaseException(
                        "Database answered unexpectedly to SELECT 1");
            }
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Database check failed: " + e.getMessage(), e);
        }
    }

    public String serverVersion() {
        try (Connection connection = provider.openConnection()) {
            return connection.getMetaData().getDatabaseProductVersion();
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot read server version: " + e.getMessage(), e);
        }
    }

    public static void main(String[] args) {
        DatabaseConfig config = DatabaseConfig.fromEnvironment();

        System.out.println("URL:  " + config.url());
        System.out.println("User: " + config.user());

        DatabaseDiagnostics diagnostics =
                new DatabaseDiagnostics(new DataSourceProvider(config));

        try {
            diagnostics.verifyAvailable();

            System.out.println("Database check: OK");
            System.out.println("Server: " + diagnostics.serverVersion());
        } catch (DatabaseException e) {
            System.out.println("Database check: FAILED");
            System.out.println("Reason: " + e.getMessage());
        }
    }
}
