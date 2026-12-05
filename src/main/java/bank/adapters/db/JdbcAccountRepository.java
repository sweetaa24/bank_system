package bank.adapters.db;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.CreditAccount;
import bank.domain.DebitAccount;
import bank.domain.SavingsAccount;
import bank.ports.AccountRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAccountRepository implements AccountRepository {

    private static final String COLUMNS =
            "account_number, owner, type, balance,"
                    + " credit_limit, minimum_balance";

    private static final String FIND_BY_NUMBER =
            "SELECT " + COLUMNS
                    + " FROM accounts"
                    + " WHERE account_number = ? AND closed = FALSE";

    private static final String FIND_ALL =
            "SELECT " + COLUMNS
                    + " FROM accounts"
                    + " WHERE closed = FALSE"
                    + " ORDER BY account_number";

    private static final String SAVE =
            "INSERT INTO accounts"
                    + " (account_number, owner, type, balance,"
                    + " credit_limit, minimum_balance)"
                    + " VALUES (?, ?, ?, ?, ?, ?)"
                    + " ON CONFLICT (account_number) DO UPDATE SET"
                    + " owner = EXCLUDED.owner,"
                    + " type = EXCLUDED.type,"
                    + " balance = EXCLUDED.balance,"
                    + " credit_limit = EXCLUDED.credit_limit,"
                    + " minimum_balance = EXCLUDED.minimum_balance"
                    + " WHERE accounts.closed = FALSE";

    private static final String FIND_BY_NUMBER_FOR_UPDATE =
            FIND_BY_NUMBER + " FOR UPDATE";

    private static final String CLOSE =
            "UPDATE accounts SET closed = TRUE"
                    + " WHERE account_number = ? AND closed = FALSE";

    private final DataSourceProvider provider;
    private final Connection bound;

    public JdbcAccountRepository(DataSourceProvider provider) {
        this.provider = provider;
        this.bound = null;
    }

    JdbcAccountRepository(Connection bound) {
        this.provider = null;
        this.bound = bound;
    }

    DataSourceProvider provider() {
        return provider;
    }

    private final class Session implements AutoCloseable {

        private final boolean owned = bound == null;

        private final Connection connection =
                owned ? provider.openConnection() : bound;

        private Connection connection() {
            return connection;
        }

        @Override
        public void close() throws SQLException {
            if (owned) {
                connection.close();
            }
        }
    }

    @Override
    public Optional<BankAccount> findById(AccountNumber number) {
        String sql = bound == null
                ? FIND_BY_NUMBER
                : FIND_BY_NUMBER_FOR_UPDATE;

        try (Session session = new Session();
             PreparedStatement statement =
                     session.connection().prepareStatement(sql)) {

            statement.setString(1, number.value());

            try (ResultSet rows = statement.executeQuery()) {
                return rows.next()
                        ? Optional.of(toAccount(rows))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot read account " + number.value()
                            + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<BankAccount> findAll() {
        try (Session session = new Session();
             PreparedStatement statement =
                     session.connection().prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {

            List<BankAccount> accounts = new ArrayList<>();

            while (rows.next()) {
                accounts.add(toAccount(rows));
            }

            return accounts;
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot read accounts: " + e.getMessage(), e);
        }
    }

    @Override
    public void save(BankAccount account) {
        try (Session session = new Session();
             PreparedStatement statement =
                     session.connection().prepareStatement(SAVE)) {

            statement.setString(1, account.getId().value());
            statement.setString(2, account.getOwner());
            statement.setString(3, typeOf(account));
            statement.setBigDecimal(4, amount(account.getBalance()));

            setNullableAmount(statement, 5, creditLimitOf(account));
            setNullableAmount(statement, 6, minimumBalanceOf(account));

            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException(
                        "Account is closed: " + account.getId().value());
            }
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot save account " + account.getId().value()
                            + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean close(AccountNumber number) {
        try (Session session = new Session();
             PreparedStatement statement =
                     session.connection().prepareStatement(CLOSE)) {

            statement.setString(1, number.value());

            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot close account " + number.value()
                            + ": " + e.getMessage(), e);
        }
    }

    private BankAccount toAccount(ResultSet rows) throws SQLException {
        String number = rows.getString("account_number");
        String owner = rows.getString("owner");
        String type = rows.getString("type");
        double balance = rows.getBigDecimal("balance").doubleValue();

        return switch (type) {
            case "DEBIT" -> new DebitAccount(number, owner, balance);
            case "CREDIT" -> new CreditAccount(number, owner, balance,
                    required(rows, "credit_limit", number));
            case "SAVINGS" -> new SavingsAccount(number, owner, balance,
                    required(rows, "minimum_balance", number));
            default -> throw new DatabaseException(
                    "Unknown account type in database: " + type);
        };
    }

    private double required(ResultSet rows, String column, String number)
            throws SQLException {

        BigDecimal value = rows.getBigDecimal(column);

        if (value == null) {
            throw new DatabaseException(
                    "Column " + column + " is empty for account " + number);
        }

        return value.doubleValue();
    }

    private static String typeOf(BankAccount account) {
        return switch (account) {
            case CreditAccount credit -> "CREDIT";
            case SavingsAccount savings -> "SAVINGS";
            case DebitAccount debit -> "DEBIT";
            default -> throw new DatabaseException(
                    "Unsupported account class: "
                            + account.getClass().getName());
        };
    }

    private static Double creditLimitOf(BankAccount account) {
        return account instanceof CreditAccount credit
                ? credit.getCreditLimit()
                : null;
    }

    private static Double minimumBalanceOf(BankAccount account) {
        return account instanceof SavingsAccount savings
                ? savings.getMinimumBalance()
                : null;
    }

    private static void setNullableAmount(
            PreparedStatement statement,
            int index,
            Double value) throws SQLException {

        if (value == null) {
            statement.setNull(index, Types.NUMERIC);
        } else {
            statement.setBigDecimal(index, amount(value));
        }
    }

    private static BigDecimal amount(double value) {
        return BigDecimal.valueOf(value);
    }
}
