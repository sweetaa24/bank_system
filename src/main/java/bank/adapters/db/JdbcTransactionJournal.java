package bank.adapters.db;

import bank.domain.AccountNumber;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;
import bank.domain.TransactionType;
import bank.ports.TransactionHistory;
import bank.ports.TransactionRecorder;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcTransactionJournal
        implements TransactionRecorder, TransactionHistory {

    private static final String INSERT =
            "INSERT INTO transactions"
                    + " (type, status, from_account_id,"
                    + " to_account_id, amount)"
                    + " VALUES (?, ?,"
                    + " (SELECT id FROM accounts WHERE account_number = ?),"
                    + " (SELECT id FROM accounts WHERE account_number = ?),"
                    + " ?)";

    private static final String SELECT =
            "SELECT t.id, t.type, t.status, t.amount,"
                    + " sender.account_number AS from_number,"
                    + " recipient.account_number AS to_number"
                    + " FROM transactions t"
                    + " JOIN accounts sender"
                    + " ON sender.id = t.from_account_id"
                    + " LEFT JOIN accounts recipient"
                    + " ON recipient.id = t.to_account_id";

    private static final String ORDER = " ORDER BY t.created_at, t.id";

    private static final String FIND_ALL = SELECT + ORDER;

    private static final String FIND_BY_ACCOUNT =
            SELECT
                    + " WHERE sender.account_number = ?"
                    + " OR recipient.account_number = ?"
                    + ORDER;

    private final DataSourceProvider provider;

    public JdbcTransactionJournal(DataSourceProvider provider) {
        this.provider = provider;
    }

    @Override
    public void add(Transaction transaction) {
        try (JdbcSession session = new JdbcSession(provider);
             PreparedStatement statement =
                     session.connection().prepareStatement(INSERT)) {

            statement.setString(1, transaction.type().name());
            statement.setString(2, transaction.status().name());
            statement.setString(3, transaction.account().value());
            statement.setString(4, transaction.to() == null
                    ? null
                    : transaction.to().value());
            statement.setBigDecimal(5,
                    BigDecimal.valueOf(transaction.amount()));

            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot save transaction: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> findAll() {
        try (JdbcSession session = new JdbcSession(provider);
             PreparedStatement statement =
                     session.connection().prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {

            return readAll(rows);
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot read transactions: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> findByAccount(AccountNumber number) {
        try (JdbcSession session = new JdbcSession(provider);
             PreparedStatement statement =
                     session.connection().prepareStatement(FIND_BY_ACCOUNT)) {

            statement.setString(1, number.value());
            statement.setString(2, number.value());

            try (ResultSet rows = statement.executeQuery()) {
                return readAll(rows);
            }
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot read transactions of account "
                            + number.value() + ": " + e.getMessage(), e);
        }
    }

    private static List<Transaction> readAll(ResultSet rows)
            throws SQLException {

        List<Transaction> transactions = new ArrayList<>();

        while (rows.next()) {
            transactions.add(toTransaction(rows));
        }

        return transactions;
    }

    private static Transaction toTransaction(ResultSet rows)
            throws SQLException {

        String recipient = rows.getString("to_number");

        return new Transaction(
                rows.getLong("id"),
                TransactionType.valueOf(rows.getString("type")),
                new AccountNumber(rows.getString("from_number")),
                recipient == null ? null : new AccountNumber(recipient),
                rows.getBigDecimal("amount").doubleValue(),
                TransactionStatus.valueOf(rows.getString("status")));
    }
}
