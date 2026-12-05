package bank.adapters.db;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class DataSourceProvider {

    private final DataSource dataSource;
    private final String url;

    public DataSourceProvider(DatabaseConfig config) {
        PGSimpleDataSource source = new PGSimpleDataSource();

        source.setURL(config.url());
        source.setUser(config.user());
        source.setPassword(config.password());

        this.dataSource = source;
        this.url = config.url();
    }

    public DataSource dataSource() {
        return dataSource;
    }

    public Connection openConnection() {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot connect to " + url + ": " + e.getMessage(), e);
        }
    }
}
