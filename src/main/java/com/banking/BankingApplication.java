package com.banking;

import com.banking.db.AccountRepository;
import com.banking.db.TransactionRepository;
import com.banking.service.BankingService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Scanner;

public final class BankingApplication {
    private final AccountRepository accounts = new AccountRepository();

    private final TransactionRepository transactions = new TransactionRepository();
    private final BankingService banking = new BankingService();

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
            System.out.println("3. Deposit");
            System.out.println("4. Withdraw");
            System.out.println("5. Transfer funds");
            System.out.println("6. Transaction history");
            System.out.println("0. Exit");
            String option = read(input, "Choose an option: ");
            if (option == null || option.equals("0")) {
                return;
            }

            try {
                switch (option) {
                    case "1" -> createAccount(input);
                    case "2" -> lookUpAccount(input);
                    case "3" -> changeBalance(input, true);
                    case "4" -> changeBalance(input, false);
                    case "5" -> transfer(input);
                    case "6" -> showHistory(input);
                    default -> System.out.println("Invalid option.");
                }
            } catch (IllegalArgumentException | IllegalStateException applicationError) {
                System.out.println(applicationError.getMessage());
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
        Long accountId = readAccountId(input, "Account number: ");
        if (accountId == null) {
            return;
        }

        accounts.findById(accountId).ifPresentOrElse(
                account -> System.out.printf("Account %d | Customer: %s | Balance: %s%n",
                        account.id(), account.customer().fullName(), account.balance().toPlainString()),
                () -> System.out.println("Account not found."));
    }

    private void changeBalance(Scanner input, boolean deposit) throws SQLException {
        Long accountId = readAccountId(input, "Account number: ");
        if (accountId == null) {
            return;
        }
        BigDecimal amount = readAmount(input);
        if (amount == null) {
            return;
        }

        if (deposit) {
            banking.deposit(accountId, amount);
            System.out.println("Deposit completed.");
        } else {
            banking.withdraw(accountId, amount);
            System.out.println("Withdrawal completed.");
        }
    }

    private void transfer(Scanner input) throws SQLException {
        Long sourceId = readAccountId(input, "Source account number: ");
        if (sourceId == null) {
            return;
        }
        Long destinationId = readAccountId(input, "Destination account number: ");
        if (destinationId == null) {
            return;
        }
        BigDecimal amount = readAmount(input);
        if (amount == null) {
            return;
        }

        amount = BankingService.validateTransfer(sourceId, destinationId, amount);
        var source = accounts.findById(sourceId)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found."));
        var destination = accounts.findById(destinationId)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found."));
        System.out.printf("Transfer %s from account %d (%s) to account %d (%s).%n",
                amount, source.id(), source.customer().fullName(),
                destination.id(), destination.customer().fullName());

        if ("y".equalsIgnoreCase(read(input, "Confirm transfer [y/N]: "))) {
            try {
                banking.transfer(sourceId, destinationId, amount);
                System.out.println("Transfer completed.");
            } catch (SQLException databaseError) {
                System.out.println("Could not confirm the transfer. Check the account balances before retrying.");
            }
        }
    }

    private void showHistory(Scanner input) throws SQLException {
        Long accountId = readAccountId(input, "Account number: ");
        if (accountId == null) {
            return;
        }
        var account = accounts.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found."));
        var history = transactions.findByAccountId(account.id());
        System.out.printf("Transaction history for account %d (%s)%n",
                account.id(), account.customer().fullName());
        if (history.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        for (var transaction : history) {
            String relatedAccount = switch (transaction.type()) {
                case TRANSFER_IN -> " | From account " + transaction.relatedAccountId();
                case TRANSFER_OUT -> " | To account " + transaction.relatedAccountId();
                case DEPOSIT, WITHDRAWAL -> "";
            };
            System.out.printf("%s | #%d | %s | %s%s%n", transaction.createdAt(), transaction.id(),
                    transaction.type(), transaction.amount().toPlainString(), relatedAccount);
        }
    }

    private static Long readAccountId(Scanner input, String prompt) {
        String value = read(input, prompt);
        if (value == null) {
            return null;
        }

        try {
            long accountId = Long.parseLong(value);
            if (accountId > 0) {
                return accountId;
            }
        } catch (NumberFormatException invalidAccountNumber) {
            throw new IllegalArgumentException("Enter a positive whole account number.");
        }
        throw new IllegalArgumentException("Enter a positive whole account number.");
    }

    private static BigDecimal readAmount(Scanner input) {
        String value = read(input, "Amount: ");
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException invalidAmount) {
            throw new IllegalArgumentException("Enter a valid decimal amount.");
        }
    }

    private static String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().strip() : null;
    }
}
