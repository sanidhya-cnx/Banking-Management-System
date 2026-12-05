package com.banking.service;

import com.banking.db.Database;

import java.math.BigDecimal;
import java.sql.SQLException;

public final class BankingService {
    public void deposit(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, amount);
    }

    public void withdraw(long accountId, BigDecimal amount) throws SQLException {
        changeBalance(accountId, amount.negate());
    }

    private void changeBalance(long accountId, BigDecimal delta) throws SQLException {
        try (var connection = Database.openConnection();
             var update = connection.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE id = ?")) {
            update.setBigDecimal(1, delta);
            update.setLong(2, accountId);
            if (update.executeUpdate() == 0) {
                throw new IllegalArgumentException("Account not found.");
            }
        }
    }
}
