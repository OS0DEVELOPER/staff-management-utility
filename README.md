# Internal Staff Management Utility (Java + MySQL)

A modular **Java 17 + JDBC / MySQL** internal staff management utility built to verify **CRUD workflows**, **boundary input validation**, **relational data integrity**, and **automated functional & integration testing**.

## Architecture
* **`sql/schema.sql` & `sql/seed.sql`** — Normalized MySQL schema (`departments`, `staff`) with `FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT ON UPDATE CASCADE`, `UNIQUE` keys, and `CHECK` constraints.
* **`validation/StaffValidator.java`** — Enforces boundary rules before DB access (employee code `EMP-0001..EMP-999999`, salary `10,000.00..10,000,000.00` with max 2 decimals, email format, control-character blocking, valid status enum, and hire-date range).
* **`dao/DepartmentDao.java` & `dao/StaffDao.java`** — Parameterized `PreparedStatement` CRUD, `INNER JOIN` queries resolving department names, and case-insensitive uniqueness lookups.
* **`service/StaffService.java`** — Business rules, relational delete guards, partial update preservation, summary analytics, and CSV export.
* **`web/StaffWebServer.java` & `frontend/index.html`** — Local PC web dashboard + REST API (`http://127.0.0.1:8085`).
* **`src/test/java/com/staffmanager/`** — JUnit 5 functional (`StaffValidatorTest`) and integration (`StaffIntegrationTest`) test suites running in MySQL-compatibility mode.

## Prerequisites
* **Java 17+** (`java -version`)
* **Apache Maven 3.8+** (`mvn -version`)
* **MySQL 8.x** (optional if using `--demo` mode)

## Running Functional & Integration Tests
```bash
mvn test
```

## Running the Local PC Dashboard

### Option A: Zero-Setup Demo Mode (H2 in MySQL Compatibility Mode)
Runs immediately with pre-seeded departments and staff—no MySQL server setup required:
```bash
mvn exec:java -Dexec.args="--demo"
```
*(Or double-click `run_app_demo.bat` on Windows.)*

### Option B: Live MySQL Database
1. Run `sql/schema.sql` (and optionally `sql/seed.sql`) in MySQL Workbench or CLI:
   ```bash
   mysql -u root -p < sql/schema.sql
   mysql -u root -p < sql/seed.sql
   ```
2. Copy `config.properties.example` to `config.properties` and enter your MySQL credentials.
3. Launch the app:
   ```bash
   mvn exec:java
   ```
   *(Or double-click `run_app_mysql.bat` on Windows.)*

4. Open `http://127.0.0.1:8085` in your browser.
