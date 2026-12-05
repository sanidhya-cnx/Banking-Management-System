package com.banking.service;

import com.banking.db.Database;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;

public final class BankingService {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");

    public void deposit(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, validateAmount(amount));
    }

    public void withdraw(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, validateAmount(amount).negate());
    }

    private void changeBalance(long accountId, BigDecimal delta) throws SQLException {
        String sql = """
                UPDATE accounts SET balance = balance + ?
                WHERE id = ? AND balance + ? BETWEEN 0 AND ?
                """;
        try (var connection = Database.openConnection();
             var update = connection.prepareStatement(sql)) {
            update.setBigDecimal(1, delta);
            update.setLong(2, accountId);
            update.setBigDecimal(3, delta);
            update.setBigDecimal(4, MAX_BALANCE);
            if (update.executeUpdate() == 0) {
                throw new IllegalArgumentException("Account not found, insufficient funds, or balance limit exceeded.");
            }
        }
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_BALANCE) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Enter a positive amount with at most two decimal places, within the balance limit.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
