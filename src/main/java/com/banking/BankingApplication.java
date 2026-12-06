package com.banking;

import com.banking.db.AccountRepository;
import com.banking.db.TransactionRepository;
import com.banking.service.BankingService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Scanner;
import java.util.regex.Pattern;

public final class BankingApplication {
    private static final Pattern DECIMAL_AMOUNT = Pattern.compile("[0-9]{1,17}(?:\\.[0-9]{1,2})?");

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
                    default -> System.out.println("Choose a menu option from 0 to 6.");
                }
            } catch (IllegalArgumentException | IllegalStateException applicationError) {
                System.out.println(applicationError.getMessage());
            } catch (SQLException databaseError) {
                if (option.equals("1") && databaseError.getErrorCode() == 1062) {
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
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 120) {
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

    private void changeBalance(Scanner input, boolean deposit) {
        Long accountId = readAccountId(input, "Account number: ");
        if (accountId == null) {
            return;
        }
        BigDecimal amount = readAmount(input);
        if (amount == null) {
            return;
        }

        String operation = deposit ? "Deposit" : "Withdrawal";
        try {
            BigDecimal balance = deposit ? banking.deposit(accountId, amount) : banking.withdraw(accountId, amount);
            System.out.printf("%s of %s completed for account %d. Balance after transaction: %s%n",
                    operation, amount.setScale(2).toPlainString(), accountId, balance.toPlainString());
        } catch (SQLException databaseError) {
            System.out.printf("Could not confirm the %s for account %d. Check transaction history before retrying.%n",
                    deposit ? "deposit" : "withdrawal", accountId);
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

        if (!confirmTransfer(input)) {
            System.out.println("Transfer cancelled.");
            return;
        }

        try {
            BigDecimal sourceBalance = banking.transfer(sourceId, destinationId, amount);
            System.out.printf("Transferred %s from account %d to account %d. Source balance after transfer: %s%n",
                    amount.toPlainString(), sourceId, destinationId, sourceBalance.toPlainString());
        } catch (SQLException databaseError) {
            System.out.printf("Could not confirm the transfer from account %d to account %d. "
                    + "Check transaction history before retrying.%n", sourceId, destinationId);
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
        if (!DECIMAL_AMOUNT.matcher(value).matches()) {
            throw new IllegalArgumentException("Enter an amount like 25 or 25.50, with up to 17 whole digits and two decimal places.");
        }
        BigDecimal amount = new BigDecimal(value);
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Enter an amount greater than zero.");
        }
        return amount;
    }

    private static boolean confirmTransfer(Scanner input) {
        while (true) {
            String answer = read(input, "Confirm transfer [y/N]: ");
            if (answer == null || answer.isEmpty() || answer.equalsIgnoreCase("n")) {
                return false;
            }
            if (answer.equalsIgnoreCase("y")) {
                return true;
            }
            System.out.println("Enter y to confirm or n to cancel.");
        }
    }

    private static String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().strip() : null;
    }
}
