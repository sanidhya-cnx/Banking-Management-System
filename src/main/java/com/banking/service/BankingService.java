package com.banking.service;

import com.banking.db.Database;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

public final class BankingService {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");

    public void deposit(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, validateAmount(amount));
    }

    public void withdraw(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, validateAmount(amount).negate());
    }

    public void transfer(long sourceId, long destinationId, BigDecimal amount) throws SQLException {
        BigDecimal validated = validateAmount(amount);
        inTransaction(connection -> {
            updateBalance(connection, sourceId, validated.negate());
            updateBalance(connection, destinationId, validated);
            recordTransaction(connection, sourceId, destinationId, "TRANSFER_OUT", validated);
            recordTransaction(connection, destinationId, sourceId, "TRANSFER_IN", validated);
        });
    }

    private void changeBalance(long accountId, BigDecimal delta) throws SQLException {
        inTransaction(connection -> {
            updateBalance(connection, accountId, delta);
            String type = delta.signum() > 0 ? "DEPOSIT" : "WITHDRAWAL";
            recordTransaction(connection, accountId, null, type, delta.abs());
        });
    }

    private static void updateBalance(Connection connection, long accountId, BigDecimal delta) throws SQLException {
        String sql = """
                UPDATE accounts SET balance = balance + ?
                WHERE id = ? AND balance + ? BETWEEN 0 AND ?
                """;
        try (var update = connection.prepareStatement(sql)) {
            update.setBigDecimal(1, delta);
            update.setLong(2, accountId);
            update.setBigDecimal(3, delta);
            update.setBigDecimal(4, MAX_BALANCE);
            if (update.executeUpdate() == 0) {
                throw new IllegalArgumentException("Account not found, insufficient funds, or balance limit exceeded.");
            }
        }
    }

    private static void recordTransaction(Connection connection, long accountId, Long relatedAccountId,
                                          String type, BigDecimal amount) throws SQLException {
        String sql = """
                INSERT INTO transactions (account_id, related_account_id, transaction_type, amount)
                VALUES (?, ?, ?, ?)
                """;
        try (var insert = connection.prepareStatement(sql)) {
            insert.setLong(1, accountId);
            insert.setObject(2, relatedAccountId, Types.BIGINT);
            insert.setString(3, type);
            insert.setBigDecimal(4, amount);
            insert.executeUpdate();
        }
    }

    private static void inTransaction(TransactionWork work) throws SQLException {
        try (var connection = Database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                work.execute(connection);
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    @FunctionalInterface
    private interface TransactionWork {
        void execute(Connection connection) throws SQLException;
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_BALANCE) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Enter a positive amount with at most two decimal places, within the balance limit.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
