package com.banking.db;

import com.banking.model.Transaction;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class TransactionRepository {
    public List<Transaction> findByAccountId(long accountId) throws SQLException {
        String sql = """
                SELECT id, account_id, related_account_id, transaction_type, amount, created_at
                FROM transactions
                WHERE account_id = ?
                ORDER BY created_at DESC, id DESC
                """;
        try (var connection = Database.openConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            try (var rows = statement.executeQuery()) {
                List<Transaction> transactions = new ArrayList<>();
                while (rows.next()) {
                    transactions.add(new Transaction(
                            rows.getLong("id"),
                            rows.getLong("account_id"),
                            rows.getObject("related_account_id", Long.class),
                            Transaction.Type.valueOf(rows.getString("transaction_type")),
                            rows.getBigDecimal("amount"),
                            rows.getTimestamp("created_at").toInstant()));
                }
                return transactions;
            }
        }
    }
}
