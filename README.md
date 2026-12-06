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

## Database

Create an empty MySQL database named `banking`, then load the schema with a MySQL user that has permission to create tables.

```sh
mysql -u your_mysql_user -p banking < src/main/resources/schema.sql
```

Set `BANK_DB_URL` to your JDBC URL (for example, `jdbc:mysql://localhost:3306/banking`). Set `BANK_DB_USER` and `BANK_DB_PASSWORD` to the credentials the application should use. Keep the credentials outside version control.

## Account management

Choose **Create an account** and enter a new customer's name and email. The application creates the customer and a zero-balance account together, then shows the account number.

Choose **Look up an account** and enter that number to view the customer's name and the current balance.
