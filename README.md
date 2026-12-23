# Pocket · Personal Expense Tracker

A monthly spending dashboard built with Java 21, Spring Boot, Spring JDBC and MySQL. Spring Boot serves the responsive HTML, CSS and JavaScript frontend. No separate frontend build is required.

- Record, edit or delete INR expenses and set a different budget for each month.
- Filter by category or search by name without changing the monthly totals.
- Switch between light and dark mode. The browser remembers your preference.

Pocket has a single shared ledger and no authentication. Keep it on localhost or a private network. Use fictional data for demos.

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

## Private deployment on Railway

Add a separate MySQL service named MySQL and a service built from this repository. Use the root Dockerfile. Set these variables on the application service through Railway's variable editor.

```text
SPRING_DATASOURCE_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}
DB_USER=${{MySQL.MYSQLUSER}}
DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}
```

Keep both services private. The container listens on the platform's PORT. Check the logs for Started TrackerApplication. A private service needs private network access to view it. Add access controls before exposing the app or API to the internet.

## Quick check

In demo mode, use an empty month. Set a ₹5,000 budget and add Lunch for ₹150. Check that ₹4,850 remains. Edit Lunch to ₹200 and confirm ₹4,800 remains. Search for Food, switch months and return. Delete Lunch to restore the full budget.
