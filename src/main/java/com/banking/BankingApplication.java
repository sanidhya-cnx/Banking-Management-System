package com.banking;

import com.banking.db.AccountRepository;

import java.sql.SQLException;
import java.util.Scanner;

public final class BankingApplication {
    private final AccountRepository accounts = new AccountRepository();

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            new BankingApplication().run(input);
        }
    }

    private void run(Scanner input) {
        System.out.println("Banking Management System");
        while (true) {
            System.out.println("1. Create an account");
            System.out.println("2. Look up an account");
            System.out.println("0. Exit");
            String option = read(input, "Choose an option: ");
            if (option == null || option.equals("0")) {
                return;
            }

            try {
                switch (option) {
                    case "1" -> createAccount(input);
                    case "2" -> lookUpAccount(input);
                    default -> System.out.println("Invalid option.");
                }
            } catch (IllegalStateException configurationError) {
                System.out.println(configurationError.getMessage());
            } catch (SQLException databaseError) {
                if (databaseError.getErrorCode() == 1062) {
                    System.out.println("A customer with that email already exists.");
                } else {
                    System.out.println("The database operation failed. Check your database connection and setup.");
                }
            }
        }
    }

    private void createAccount(Scanner input) throws SQLException {
        String name = read(input, "Customer name: ");
        if (name == null) {
            return;
        }
        if (name.isEmpty() || name.length() > 120) {
            System.out.println("Enter a customer name between 1 and 120 characters.");
            return;
        }

        String email = read(input, "Customer email: ");
        if (email == null) {
            return;
        }
        if (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+")) {
            System.out.println("Enter a valid email address.");
            return;
        }

        var account = accounts.createAccount(name, email);
        System.out.printf("Account %d created for %s.%n", account.id(), account.customer().fullName());
    }

    private void lookUpAccount(Scanner input) throws SQLException {
        String value = read(input, "Account number: ");
        if (value == null) {
            return;
        }

        long accountId;
        try {
            accountId = Long.parseLong(value);
            if (accountId <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException invalidAccountNumber) {
            System.out.println("Enter a positive whole account number.");
            return;
        }

        accounts.findById(accountId).ifPresentOrElse(
                account -> System.out.printf("Account %d | Customer: %s | Balance: %s%n",
                        account.id(), account.customer().fullName(), account.balance().toPlainString()),
                () -> System.out.println("Account not found."));
    }

    private static String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().strip() : null;
    }
}
