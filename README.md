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

## Hosted Docker deployment

The Docker build adds Spring Security, verifies login and API access using a separate in-memory test database, and listens on PORT behind an HTTPS proxy. Running Maven locally without Docker still uses the original localhost app.

Configure these settings in the hosting provider's environment editor. Never commit credentials.

- POCKET_PASSWORD is a unique, randomly generated login password (at least 16 characters). The hosted username is `yash`.
- SPRING_DATASOURCE_URL is the JDBC URL. For MySQL use `jdbc:mysql://HOST:PORT/DATABASE?sslMode=VERIFY_IDENTITY` with the provider's actual host, port and database. Use a trusted CA for the server certificate.
- DB_USER and DB_PASSWORD belong to the hosted database.
- SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE can be set to 3 on small databases.

For temporary testing only, use `jdbc:h2:mem:pocket;MODE=MySQL;DB_CLOSE_DELAY=-1` and username `sa`. All in-memory data disappears when the service stops or restarts. Never store personal records in this mode.

The health endpoint is /health. Sign out using the link in the dashboard. The authentication test in cloud/ uses a test-only value and cannot set the deployed password.

## Quick check

In demo mode, use an empty month. Set a ₹5,000 budget and add Lunch for ₹150. Check that ₹4,850 remains. Edit Lunch to ₹200 and confirm ₹4,800 remains. Search for Food, switch months and return. Delete Lunch to restore the full budget.
