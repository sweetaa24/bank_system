package bank.adapters.jpa;

import bank.domain.BankAccount;
import bank.domain.CreditAccount;
import bank.domain.DebitAccount;
import bank.domain.SavingsAccount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
public class AccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", length = 10, nullable = false, unique = true)
    private String accountNumber;

    @Column(name = "owner", length = 200, nullable = false)
    private String owner;

    @Column(name = "type", length = 20, nullable = false)
    private String type;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "credit_limit", precision = 19, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "minimum_balance", precision = 19, scale = 2)
    private BigDecimal minimumBalance;

    @Column(name = "closed", nullable = false)
    private boolean closed;

    protected AccountEntity() {
        // требуется спецификацией JPA
    }

    public static AccountEntity fromDomain(BankAccount account) {
        AccountEntity entity = new AccountEntity();

        entity.accountNumber = account.getId().value();
        entity.owner = account.getOwner();
        entity.balance = BigDecimal.valueOf(account.getBalance());
        entity.closed = false;

        if (account instanceof CreditAccount credit) {
            entity.type = "CREDIT";
            entity.creditLimit = BigDecimal.valueOf(credit.getCreditLimit());
        } else if (account instanceof SavingsAccount savings) {
            entity.type = "SAVINGS";
            entity.minimumBalance =
                    BigDecimal.valueOf(savings.getMinimumBalance());
        } else {
            entity.type = "DEBIT";
        }

        return entity;
    }

    public BankAccount toDomain() {
        return switch (type) {
            case "DEBIT" -> new DebitAccount(
                    accountNumber, owner, balance.doubleValue());
            case "CREDIT" -> new CreditAccount(
                    accountNumber, owner, balance.doubleValue(),
                    creditLimit.doubleValue());
            case "SAVINGS" -> new SavingsAccount(
                    accountNumber, owner, balance.doubleValue(),
                    minimumBalance.doubleValue());
            default -> throw new IllegalStateException(
                    "Unknown account type in database: " + type);
        };
    }

    public void applyBalance(BankAccount account) {
        this.balance = BigDecimal.valueOf(account.getBalance());
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public boolean isClosed() {
        return closed;
    }

    public void close() {
        this.closed = true;
    }
}
