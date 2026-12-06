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

    public static BigDecimal validateTransfer(long sourceId, long destinationId, BigDecimal amount) {
        if (sourceId <= 0 || destinationId <= 0) {
            throw new IllegalArgumentException("Enter two positive account numbers.");
        }
        if (sourceId == destinationId) {
            throw new IllegalArgumentException("Choose two different accounts.");
        }
        return validateAmount(amount);
    }

    public void transfer(long sourceId, long destinationId, BigDecimal amount) throws SQLException {
        BigDecimal validated = validateTransfer(sourceId, destinationId, amount);
        inTransaction(connection -> {
            // Lock accounts in the same order even for transfers in opposite directions.
            long firstId = Math.min(sourceId, destinationId);
            long secondId = Math.max(sourceId, destinationId);
            BigDecimal firstBalance = lockBalance(connection, firstId, firstId == sourceId ? "Source account" : "Destination account");
            BigDecimal secondBalance = lockBalance(connection, secondId, secondId == sourceId ? "Source account" : "Destination account");
            BigDecimal sourceBalance = firstId == sourceId ? firstBalance : secondBalance;
            BigDecimal destinationBalance = firstId == sourceId ? secondBalance : firstBalance;
            if (sourceBalance.compareTo(validated) < 0) {
                throw new IllegalArgumentException("Insufficient funds in the source account.");
            }
            if (destinationBalance.add(validated).compareTo(MAX_BALANCE) > 0) {
                throw new IllegalArgumentException("The transfer would exceed the destination account balance limit.");
            }
            writeBalance(connection, sourceId, sourceBalance.subtract(validated));
            writeBalance(connection, destinationId, destinationBalance.add(validated));
            recordTransaction(connection, sourceId, destinationId, "TRANSFER_OUT", validated);
            recordTransaction(connection, destinationId, sourceId, "TRANSFER_IN", validated);
        });
    }

    private static BigDecimal lockBalance(Connection connection, long accountId, String accountLabel)
            throws SQLException {
        try (var query = connection.prepareStatement("SELECT balance FROM accounts WHERE id = ? FOR UPDATE")) {
            query.setLong(1, accountId);
            try (var rows = query.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalArgumentException(accountLabel + " not found.");
                }
                return rows.getBigDecimal("balance");
            }
        }
    }

    private void changeBalance(long accountId, BigDecimal delta) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Enter a positive whole account number.");
        }
        inTransaction(connection -> {
            BigDecimal balance = lockBalance(connection, accountId, "Account");
            BigDecimal newBalance = balance.add(delta);
            if (newBalance.signum() < 0 || newBalance.compareTo(MAX_BALANCE) > 0) {
                throw new IllegalArgumentException("Insufficient funds or balance limit exceeded.");
            }
            writeBalance(connection, accountId, newBalance);
            String type = delta.signum() > 0 ? "DEPOSIT" : "WITHDRAWAL";
            recordTransaction(connection, accountId, null, type, delta.abs());
        });
    }

    private static void writeBalance(Connection connection, long accountId, BigDecimal balance) throws SQLException {
        try (var update = connection.prepareStatement("UPDATE accounts SET balance = ? WHERE id = ?")) {
            update.setBigDecimal(1, balance);
            update.setLong(2, accountId);
            if (update.executeUpdate() != 1) {
                throw new SQLException("Expected to update exactly one locked account.");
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
