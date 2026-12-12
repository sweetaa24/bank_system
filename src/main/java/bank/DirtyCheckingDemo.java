package bank;

import bank.adapters.jpa.AccountEntity;
import bank.adapters.jpa.EntityManagerFactoryProvider;
import bank.domain.DebitAccount;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.util.List;

public class DirtyCheckingDemo {

    private static final String NUMBER = "1212121212";

    public static void main(String[] args) {
        EntityManagerFactory factory =
                EntityManagerFactoryProvider.entityManagerFactory();

        ensureAccountExists(factory);

        EntityManager em = factory.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            AccountEntity account = findByNumber(em);

            System.out.println("Loaded balance: " + account.getBalance());

            // Меняем поле managed-сущности напрямую.
            // Ни em.merge(...), ни явного UPDATE здесь нет.
            account.setBalance(account.getBalance().add(BigDecimal.TEN));

            System.out.println(
                    "Changed in memory only, no explicit UPDATE issued yet");

            tx.commit();
            // В момент commit Hibernate сравнивает managed-сущность
            // со снимком, снятым при загрузке, находит разницу
            // (dirty checking) и сам шлёт UPDATE.
        } finally {
            em.close();
        }

        // Новый EntityManager = новое соединение = независимая проверка.
        EntityManager verify = factory.createEntityManager();

        try {
            AccountEntity reloaded = findByNumber(verify);

            System.out.println("Re-read with a fresh EntityManager: "
                    + reloaded.getBalance());
        } finally {
            verify.close();
        }

        EntityManagerFactoryProvider.close();
    }

    private static void ensureAccountExists(EntityManagerFactory factory) {
        EntityManager em = factory.createEntityManager();

        try {
            if (findByNumber(em) == null) {
                EntityTransaction tx = em.getTransaction();

                tx.begin();
                em.persist(AccountEntity.fromDomain(
                        new DebitAccount(NUMBER, "DirtyCheck", 1000)));
                tx.commit();

                System.out.println("Created " + NUMBER);
            }
        } finally {
            em.close();
        }
    }

    private static AccountEntity findByNumber(EntityManager em) {
        TypedQuery<AccountEntity> query = em.createQuery(
                "SELECT a FROM AccountEntity a"
                        + " WHERE a.accountNumber = :number",
                AccountEntity.class);

        query.setParameter("number", NUMBER);

        List<AccountEntity> results = query.getResultList();

        return results.isEmpty() ? null : results.get(0);
    }
}
