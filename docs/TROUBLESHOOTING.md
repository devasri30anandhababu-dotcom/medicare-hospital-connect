# Troubleshooting Guide

## 1. `403 Forbidden` on POST / PUT / DELETE Requests

Spring Security enforces CSRF protection on all state-changing routes.

1. Call `GET /api/auth/csrf` first to receive the `XSRF-TOKEN` cookie.
2. Include `X-XSRF-TOKEN: <cookie-value>` in the request headers.
3. Ensure session cookies (`MEDICARE_SESSION`) are sent on subsequent calls.

## 2. `mvn` Command Not Found on Windows

Add Maven's `bin` folder to your `PATH`, or invoke it directly:

```powershell
C:\Maven\apache-maven-3.10.0\bin\mvn.cmd spring-boot:run
```

## 3. MySQL Connection or Timezone Mismatch

Verify that your JDBC URL includes `serverTimezone=Asia/Kolkata`:

```text
jdbc:mysql://localhost:3306/medicare_hospital_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata
```

If Docker MySQL fails to initialize cleanly after schema changes, recreate the volume:

```bash
docker compose down -v
docker compose up -d --build
```

## 4. CORS Errors When Using Live Server

The backend serves `frontend/` directly at `http://localhost:8080/`, which avoids cross-origin issues completely. If using VS Code Live Server, keep it on port `5500`.

## 5. Tests Failing Locally Due to Missing MySQL

Automated tests use H2 in MySQL compatibility mode (`src/test/resources/application-test.yml`) and do **not** require a running MySQL server:

```bash
cd backend
mvn test -B
```
