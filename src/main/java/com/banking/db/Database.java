package com.banking.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {
    }

    public static Connection openConnection() throws SQLException {
        String url = requireEnvironment("BANK_DB_URL");
        String user = requireEnvironment("BANK_DB_USER");
        String password = System.getenv("BANK_DB_PASSWORD");
        if (password == null) {
            throw new IllegalStateException("Set the BANK_DB_PASSWORD environment variable.");
        }
        return DriverManager.getConnection(url, user, password);
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set the " + name + " environment variable.");
        }
        return value;
    }
}
