package com.banking.db;

import com.banking.model.Account;
import com.banking.model.Customer;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class AccountRepository {
    public Account createAccount(String fullName, String email) throws SQLException {
        try (var connection = Database.openConnection()) {
            connection.setAutoCommit(false);
            try (var insertCustomer = connection.prepareStatement(
                    "INSERT INTO customers (full_name, email) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
                 var insertAccount = connection.prepareStatement(
                    "INSERT INTO accounts (customer_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                insertCustomer.setString(1, fullName);
                insertCustomer.setString(2, email);
                insertCustomer.executeUpdate();
                long customerId = generatedId(insertCustomer);

                insertAccount.setLong(1, customerId);
                insertAccount.executeUpdate();
                long accountId = generatedId(insertAccount);

                connection.commit();
                return new Account(accountId, new Customer(customerId, fullName, email), new BigDecimal("0.00"));
            } catch (SQLException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    public Optional<Account> findById(long accountId) throws SQLException {
        String sql = """
                SELECT a.id AS account_id, a.balance, c.id AS customer_id, c.full_name, c.email
                FROM accounts a
                JOIN customers c ON c.id = a.customer_id
                WHERE a.id = ?
                """;
        try (var connection = Database.openConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }

                Customer customer = new Customer(rows.getLong("customer_id"),
                        rows.getString("full_name"), rows.getString("email"));
                return Optional.of(new Account(rows.getLong("account_id"), customer, rows.getBigDecimal("balance")));
            }
        }
    }

    private static long generatedId(PreparedStatement statement) throws SQLException {
        try (var keys = statement.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No generated ID was returned.");
            }
            return keys.getLong(1);
        }
    }
}
