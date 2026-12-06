# Banking Management System

A Java console application for managing bank customers and accounts. The project uses Maven for builds and MySQL for persistence.

## Prerequisites

- Install [JDK 21](https://adoptium.net/temurin/releases/?version=21) or newer. Add its `bin` directory to your `PATH` and set `JAVA_HOME` to the JDK installation if Maven picks up a different Java version.
- Install [Apache Maven](https://maven.apache.org/install.html) and add its `bin` directory to your `PATH`.
- Install and start [MySQL 8.4](https://dev.mysql.com/doc/refman/8.4/en/installing.html). Include the `mysql` command-line client so you can load the schema.

Check your tools in a new terminal.

```sh
java -version
mvn -version
mysql --version
```

Maven should report Java 21 or newer.

## Build and run

From the project root, run the following commands.

```sh
mvn verify dependency:copy-dependencies
java -cp 'target/classes:target/dependency/*' com.banking.BankingApplication
```

On Windows PowerShell, use a semicolon between the classpath entries.

```powershell
java -cp 'target/classes;target/dependency/*' com.banking.BankingApplication
```

The console can open before you configure MySQL. Set up the database before using account or transaction options.

## Database configuration

1. Open the MySQL client as an administrator with `mysql -u root -p`. Create the database and a dedicated application user. Replace `REPLACE_WITH_A_LOCAL_PASSWORD` with a password you choose.

   ```sql
   CREATE DATABASE banking CHARACTER SET utf8mb4;
   CREATE USER 'banking_app'@'localhost' IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_PASSWORD';
   ```

2. Exit the MySQL client and load the schema from the project root as the administrator. The script creates the customers, accounts, and transactions tables.

   ```sh
   mysql -u root -p banking -e "source src/main/resources/schema.sql"
   ```

3. Reopen the MySQL client as the administrator and grant the application user access to those tables.

   ```sql
   GRANT SELECT, INSERT ON banking.customers TO 'banking_app'@'localhost';
   GRANT SELECT, INSERT, UPDATE ON banking.accounts TO 'banking_app'@'localhost';
   GRANT SELECT, INSERT ON banking.transactions TO 'banking_app'@'localhost';
   ```

4. Set the environment variables in the same shell you use to launch the application.

   | Variable | Value |
   | --- | --- |
   | `BANK_DB_URL` | JDBC URL, for example `jdbc:mysql://localhost:3306/banking` |
   | `BANK_DB_USER` | The MySQL application user, for example `banking_app` |
   | `BANK_DB_PASSWORD` | The password for that user |

   In Bash or Zsh, enter the database password when prompted.

   ```sh
   export BANK_DB_URL='jdbc:mysql://localhost:3306/banking'
   export BANK_DB_USER='banking_app'
   printf 'Database password: '
   read -rs BANK_DB_PASSWORD
   printf '\n'
   export BANK_DB_PASSWORD
   ```

   In Windows PowerShell, use the following commands.

   ```powershell
   $env:BANK_DB_URL = 'jdbc:mysql://localhost:3306/banking'
   $env:BANK_DB_USER = 'banking_app'
   $env:BANK_DB_PASSWORD = (Get-Credential -UserName 'banking_app' -Message 'MySQL password').GetNetworkCredential().Password
   ```

Keep the database password outside version control. If you use a different database name, host, or port, update the JDBC URL and apply the schema and grants to that database.

## Console menu

| Option | Action |
| --- | --- |
| 1 | Create a customer and a zero-balance account. Use a different email address for each customer. |
| 2 | Look up an account by number to see the holder and current balance. |
| 3 | Deposit funds into an account. |
| 4 | Withdraw funds from an account with enough available balance. |
| 5 | Preview a transfer between two accounts. Enter **y** to confirm or **n** to cancel. |
| 6 | View an account's transactions, newest first, with UTC timestamps and counterparty account numbers for transfers. |
| 0 | Exit the application. |

Enter amounts as positive decimals with up to two fractional digits, such as **25** or **25.50**.

## Example workflow

1. Choose **1** twice to create accounts for Asha and Ravi. Record both account numbers.
2. Choose **3** and deposit **100.00** into Asha's account.
3. Choose **4** and withdraw **20.00** from Asha's account.
4. Choose **5** and enter Asha's account as the source, Ravi's as the destination, and **30.00** as the amount. Review the preview and enter **y**.
5. Choose **2** to check each balance. Asha should have **50.00** and Ravi should have **30.00**.
6. Choose **6** for Asha's account. It should show a transfer out, a withdrawal, and a deposit. Ravi's history should show one transfer in.

If the console cannot confirm a money movement, check the relevant transaction history before retrying.
