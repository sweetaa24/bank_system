package bank.adapters.db;

import java.sql.Connection;

final class CurrentTransaction {

    private static final ThreadLocal<Connection> CURRENT =
            new ThreadLocal<>();

    private CurrentTransaction() {
    }

    static Connection connection() {
        return CURRENT.get();
    }

    static boolean active() {
        return CURRENT.get() != null;
    }

    static void bind(Connection connection) {
        if (CURRENT.get() != null) {
            throw new IllegalStateException(
                    "Nested transactions are not supported");
        }

        CURRENT.set(connection);
    }

    static void unbind() {
        CURRENT.remove();
    }
}
