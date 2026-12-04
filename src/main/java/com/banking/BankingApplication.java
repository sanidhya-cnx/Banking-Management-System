package com.banking;

import java.util.Scanner;

public final class BankingApplication {
    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            new BankingApplication().run(input);
        }
    }

    private void run(Scanner input) {
        System.out.println("Banking Management System");
        while (true) {
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");
            if (!input.hasNextLine() || input.nextLine().strip().equals("0")) {
                return;
            }
            System.out.println("Invalid option.");
        }
    }
}
