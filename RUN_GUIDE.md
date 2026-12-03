# How to Run ExamSphere (Windows PowerShell)

Whenever you want to run ExamSphere on a fresh session or after restarting your PC, follow these steps.

---

## Quick One-Command Start (Recommended)

1. Open **Docker Desktop** from the Start Menu and wait until it says **Engine running**.
2. Open PowerShell in `C:\Users\student\Desktop\JAVA - OEE` and run:

```powershell
.\run-examsphere.ps1
```

Then open **`http://localhost:8085/login`** in your browser.

---

## Step-by-Step Manual Commands

### 1. Open Project Directory
```powershell
cd "C:\Users\student\Desktop\JAVA - OEE"
```

### 2. Start PostgreSQL Database Container
*(Make sure Docker Desktop is running first.)*
```powershell
docker compose up -d postgres
docker compose ps
```

### 3. Run the Application (`dev` profile on port `8085`)
```powershell
$env:EXAMSPHERE_DB_URL = "jdbc:postgresql://localhost:5432/examsphere"
$env:EXAMSPHERE_DB_USER = "examsphere_user"
$env:EXAMSPHERE_DB_PASSWORD = "examsphere_dev_pass"

.\mvnw.cmd spring-boot:run
```

> **Note:** Port `8085` is configured in `src/main/resources/application.yml` so it does not conflict with Jenkins on port `8080`.

### 4. Sign In
Open **`http://localhost:8085/login`**:

| Role | Username | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin` | `Admin@ExamSphere2026` |
| **Faculty** | `faculty1` | `Faculty@2026` |
| **Student 1** | `student1` | `Student@2026` |
| **Student 2** | `student2` | `Student@2026` |

---

## Running Automated Tests

```powershell
cd "C:\Users\student\Desktop\JAVA - OEE"
.\mvnw.cmd test
```

*(With Docker Desktop running, all 31 tests run including `PostgresIntegrationTest` against a PostgreSQL 16 Testcontainer.)*

---

## Stopping the Application & Database

- Stop the Spring Boot app: press `Ctrl + C` in the PowerShell window running `spring-boot:run`.
- Stop PostgreSQL container (data is preserved in Docker volume `examsphere_pgdata`):
```powershell
docker compose stop postgres
```

---

## Production Mode Launch (`prod` profile)

```powershell
$env:EXAMSPHERE_DB_URL = "jdbc:postgresql://localhost:5432/examsphere"
$env:EXAMSPHERE_DB_USER = "examsphere_user"
$env:EXAMSPHERE_DB_PASSWORD = "<strong-db-password>"
$env:EXAMSPHERE_ADMIN_USERNAME = "admin"
$env:EXAMSPHERE_ADMIN_EMAIL = "admin@yourinstitution.edu"
$env:EXAMSPHERE_ADMIN_PASSWORD = "<strong-admin-password>"

.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=prod"
```
