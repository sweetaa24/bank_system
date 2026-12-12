package bank.adapters.jpa;

import bank.adapters.db.DatabaseConfig;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.Map;

public final class EntityManagerFactoryProvider {

    private static volatile EntityManagerFactory factory;

    private EntityManagerFactoryProvider() {
    }

    public static synchronized EntityManagerFactory entityManagerFactory() {
        if (factory == null) {
            DatabaseConfig config = DatabaseConfig.fromEnvironment();

            factory = Persistence.createEntityManagerFactory("bank", Map.of(
                    "jakarta.persistence.jdbc.url", config.url(),
                    "jakarta.persistence.jdbc.user", config.user(),
                    "jakarta.persistence.jdbc.password", config.password()
            ));
        }

        return factory;
    }

    public static synchronized void close() {
        if (factory != null) {
            factory.close();
            factory = null;
        }
    }
}