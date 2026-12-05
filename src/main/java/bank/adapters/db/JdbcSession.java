package bank.adapters.db;

import java.sql.Connection;
import java.sql.SQLException;

final class JdbcSession implements AutoCloseable {

    private final Connection connection;
    private final boolean owned;

    JdbcSession(DataSourceProvider provider) {
        Connection current = CurrentTransaction.connection();

        this.owned = current == null;
        this.connection = owned
                ? provider.openConnection()
                : current;
    }

    Connection connection() {
        return connection;
    }

    @Override
    public void close() throws SQLException {
        if (owned) {
            connection.close();
        }
    }
}
