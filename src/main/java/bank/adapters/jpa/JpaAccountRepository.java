package bank.adapters.jpa;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.ports.AccountRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class JpaAccountRepository implements AccountRepository {

    private final EntityManagerFactory factory;

    public JpaAccountRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    @Override
    public Optional<BankAccount> findById(AccountNumber number) {
        EntityManager em = factory.createEntityManager();

        try {
            AccountEntity entity = findEntity(em, number);

            return entity == null || entity.isClosed()
                    ? Optional.empty()
                    : Optional.of(entity.toDomain());
        } finally {
            em.close();
        }
    }

    @Override
    public List<BankAccount> findAll() {
        EntityManager em = factory.createEntityManager();

        try {
            TypedQuery<AccountEntity> query = em.createQuery(
                    "SELECT a FROM AccountEntity a WHERE a.closed = false"
                            + " ORDER BY a.accountNumber",
                    AccountEntity.class);

            return query.getResultList().stream()
                    .map(AccountEntity::toDomain)
                    .collect(Collectors.toList());
        } finally {
            em.close();
        }
    }

    @Override
    public void save(BankAccount account) {
        EntityManager em = factory.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            AccountEntity entity = findEntity(em, account.getId());

            if (entity == null) {
                em.persist(AccountEntity.fromDomain(account));
            } else if (entity.isClosed()) {
                throw new IllegalStateException(
                        "Account is closed: " + account.getId().value());
            } else {
                entity.applyBalance(account);
                // Explicit UPDATE не нужен: entity managed, и Hibernate
                // сам пошлёт UPDATE при commit (dirty checking).
            }

            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }

            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public boolean close(AccountNumber number) {
        EntityManager em = factory.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            AccountEntity entity = findEntity(em, number);

            if (entity == null || entity.isClosed()) {
                tx.commit();
                return false;
            }

            entity.close();
            tx.commit();

            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }

            throw e;
        } finally {
            em.close();
        }
    }

    private static AccountEntity findEntity(
            EntityManager em, AccountNumber number) {

        TypedQuery<AccountEntity> query = em.createQuery(
                "SELECT a FROM AccountEntity a"
                        + " WHERE a.accountNumber = :number",
                AccountEntity.class);

        query.setParameter("number", number.value());

        List<AccountEntity> results = query.getResultList();

        return results.isEmpty() ? null : results.get(0);
    }
}