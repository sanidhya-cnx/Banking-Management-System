# Banking Management System

A Java console application for managing bank customers and accounts. The project uses Maven for builds and MySQL for persistence.

## Build and run

Use JDK 21 or newer and Maven.

```sh
mvn package
java -cp target/classes com.banking.BankingApplication
```

## Database

Create an empty MySQL database named `banking`, then load the schema with a MySQL user that has permission to create tables.

```sh
mysql -u your_mysql_user -p banking < src/main/resources/schema.sql
```

Set `BANK_DB_URL` to your JDBC URL (for example, `jdbc:mysql://localhost:3306/banking`). Set `BANK_DB_USER` and `BANK_DB_PASSWORD` to the credentials the application should use. Keep the credentials outside version control.

Include the JDBC driver on the runtime classpath when running database features.

```sh
mvn package dependency:copy-dependencies
java -cp 'target/classes:target/dependency/*' com.banking.BankingApplication
```

On Windows, use a semicolon as the classpath separator.

## Account management

Choose **Create an account** and enter a new customer's name and email. The application creates the customer and a zero-balance account together, then shows the account number.

Choose **Look up an account** and enter that number to view the customer's name and the current balance.
