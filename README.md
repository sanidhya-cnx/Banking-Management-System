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

## Account management

Choose **Create an account** and enter a new customer's name and email. The application creates the customer and a zero-balance account together, then shows the account number.

Choose **Look up an account** and enter that number to view the customer's name and the current balance.
