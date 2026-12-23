# Pocket · Personal Expense Tracker

A monthly spending dashboard built with Java 21, Spring Boot, Spring JDBC and MySQL. Spring Boot serves the responsive HTML, CSS and JavaScript frontend. No separate frontend build is required.

- Record, edit or delete INR expenses and set a different budget for each month.
- Filter by category or search by name without changing the monthly totals.
- Switch between light and dark mode. The browser remembers your preference.

The local Maven version has a single ledger and no authentication. Keep it on localhost or a private network. Use fictional data for demos.

## Run in VS Code

Open the folder containing `pom.xml`. Use Java 21 and Maven. For a quick demo, run this in PowerShell:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Open http://127.0.0.1:8080. The demo uses a local H2 file in the ignored data directory. Stop with Ctrl+C before switching profiles.

### MySQL

Run `setup.sql` once in MySQL Workbench. In PowerShell, enter your local MySQL username and password when prompted.

```powershell
$env:DB_USER = Read-Host "MySQL username"
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "MySQL password" -AsSecureString)).Password
mvn spring-boot:run
```

Spring initializes missing tables from `schema.sql`. Close the terminal to clear the session variables.

## Hosted app

[Sign in](https://pocket-yash-expenses.onrender.com/login) or [create an account](https://pocket-yash-expenses.onrender.com/register). Use a unique password. In H2 demo mode the database resets on restart, including accounts and budgets.

The Docker build uses the account-aware controller and schema in cloud/. Spring Security handles sign-in and CSRF protection. Each query uses the signed-in username. The reserved owner account uses POCKET_PASSWORD from the hosting environment. Keep the password out of Git. Use HTTPS through a proxy.

### Cloud MySQL

Use a new, empty MySQL 8 database dedicated to the multi-user app. Keep the existing local single-user schema separate. Back up any demo entries before switching. H2 in-memory data cannot be recovered after restart.

Set these variables in Render, keeping POCKET_PASSWORD unchanged.

- SPRING_DATASOURCE_URL = `jdbc:mysql://HOST:PORT/DATABASE?sslMode=VERIFY_IDENTITY` using the assigned host, port and database name. Use a server certificate trusted by the Java runtime.
- DB_USER and DB_PASSWORD = the cloud database credentials.
- SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE = `3` for a small database.

Deploy the latest commit. Spring initializes the account-aware tables. Check that /health responds, then sign in and verify /storage reports MySQL. Save a test entry, restart and confirm the entry remains. Never paste secrets into a commit or support message.

## Quick check

In demo mode, use an empty month. Set a ₹5,000 budget and add Lunch for ₹150. Check that ₹4,850 remains. Edit Lunch to ₹200 and confirm ₹4,800 remains. Search for Food, switch months and return. Delete Lunch to restore the full budget.
