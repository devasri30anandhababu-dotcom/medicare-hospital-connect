# MediCare – Hospital Connect

A production-style **Hospital Staff Availability and Patient Information Management System** built for a single hospital using **Java 21, Spring Boot 3, Spring Security, Spring Data JPA, Hibernate, MySQL 8**, and **HTML5 / CSS3 / Vanilla JavaScript**.

---

## Key Features

- **Role-Based Portals**: Dedicated dashboards for **Admin**, **Doctor**, **Nurse**, and **Patient** protected by Spring Security server-side session authentication, CSRF protection (`XSRF-TOKEN`), and BCrypt password hashing.
- **Public & Patient Doctor Directory**: Search by doctor name, specialization, department, and live availability (`AVAILABLE`, `ON_LEAVE`, `NOT_AVAILABLE`, `NOT_ON_DUTY`) in **Asia/Kolkata (IST)**.
- **Smart Leave & Alternative Doctor Engine**: Only **approved** leaves affect patient-facing availability. When a doctor is on leave, leave dates and **alternative available doctors from the same department** are automatically displayed.
- **Complete Leave Workflow**: Staff submit leave → Admin approves or rejects with remarks → Staff receives notification → Availability refreshes immediately. Prevents invalid dates, overlapping approved leaves, and self-approval.
- **Admin Console**: Real-time KPIs, department staffing analytics, full CRUD for Doctors, Nurses, Departments, Weekly Schedules, Leave Approvals, Hospital Announcements, Patient Directory, and immutable Audit Logs.

---

## Project Structure

```text
medicare-hospital-connect/
├── frontend/
│   ├── index.html              # Public landing page & live directory
│   ├── login.html              # Secure role-based sign-in
│   ├── register.html           # Patient self-registration
│   ├── admin-dashboard.html    # Hospital administration console
│   ├── doctor-dashboard.html   # Doctor workspace & leave management
│   ├── nurse-dashboard.html    # Nurse shift schedule & leave portal
│   ├── patient-dashboard.html  # Patient directory & availability portal
│   ├── css/styles.css          # Deep navy + medical teal SaaS design system
│   └── js/
│       ├── api.js              # Fetch API wrapper with CSRF + session cookies
│       └── shell.js            # Shared sidebar, topbar, IST clock, notifications
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/medicare/hospital/
│       │   ├── config/         # SecurityConfig, AppProperties, DataInitializer
│       │   ├── controller/     # REST API controllers
│       │   ├── dto/            # Immutable request/response DTO records
│       │   ├── entity/         # JPA entities & enums
│       │   ├── exception/      # Custom exceptions & GlobalExceptionHandler
│       │   ├── repository/     # Spring Data JPA repositories
│       │   ├── security/       # CustomUserDetails, Auth entry points
│       │   └── service/        # Business logic & IST AvailabilityService
│       ├── main/resources/application.yml
│       └── test/               # Integration tests (H2 MySQL mode)
├── database/
│   ├── schema.sql              # Full relational MySQL 8 schema
│   └── sample-data.sql         # Reference department seed SQL
└── README.md
```

---

## 1. MySQL Database Setup

1. Ensure MySQL Server 8.0+ is running locally.
2. Create the database and tables using `database/schema.sql`:

```bash
mysql -u root -p < database/schema.sql
```

---

## 2. Backend Configuration & Startup

Update MySQL credentials via environment variables (recommended) or in `backend/src/main/resources/application.yml`:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/medicare_hospital_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"

# Initial Admin Account Setup
$env:MEDICARE_ADMIN_EMAIL="admin.medicenter@gmail.com"
$env:MEDICARE_ADMIN_PASSWORD="admin@12345"
$env:MEDICARE_SEED_DEMO_DATA="true"
```

Start the Spring Boot backend:

```bash
cd backend
mvn spring-boot:run
```

> On Windows if `mvn` is not in your `PATH`, use `C:\Maven\apache-maven-3.10.0\bin\mvn.cmd spring-boot:run`.

---

## 3. Running the Frontend

Spring Boot is preconfigured to serve `../frontend/` directly at:

**`http://localhost:8080/`**

This keeps session cookies and CSRF tokens same-origin with zero extra configuration. You can also serve `frontend/` via Live Server on port `5500` (allowed in CORS configuration).

---

## 4. Demo Accounts (Seeded Automatically)

When `MEDICARE_SEED_DEMO_DATA=true` on an empty database, `DataInitializer` securely BCrypt-hashes and creates:

| Role | Email | Password | Notes |
| --- | --- | --- | --- |
| **ADMIN** | `admin.medicenter@gmail.com` | `admin@12345` | Full hospital administration |
| **DOCTOR** | `arjun.mehta@medicarehospital.com` | `Doctor@12345` | Cardiology — On approved leave today |
| **DOCTOR** | `priya.nair@medicarehospital.com` | `Doctor@12345` | Cardiology — Available (alternative doctor) |
| **DOCTOR** | `vikram.rao@medicarehospital.com` | `Doctor@12345` | Neurology — Available |
| **NURSE** | `ananya.iyer@medicarehospital.com` | `Nurse@12345` | Cardiology ICU shifts |
| **PATIENT** | `kiran.patel@example.com` | `Patient@12345` | Registered patient |

> Public registration is strictly restricted to **PATIENT** accounts.

---

## 5. REST API Reference

### Authentication
| Method | Endpoint | Access |
| --- | --- | --- |
| `GET` | `/api/auth/csrf` | Public |
| `POST` | `/api/auth/register` | Public (PATIENT only) |
| `POST` | `/api/auth/login` | Public |
| `POST` | `/api/auth/logout` | Authenticated |
| `GET` | `/api/auth/me` | Authenticated |

### Admin (`ROLE_ADMIN`)
| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/admin/dashboard` | Live KPIs, department breakdown, audit trail |
| `GET / POST` | `/api/admin/doctors` | List / create doctors |
| `PUT / DELETE` | `/api/admin/doctors/{id}` | Edit / deactivate doctor |
| `POST` | `/api/admin/nurses` | Create nurse |
| `PUT / DELETE` | `/api/admin/nurses/{id}` | Edit / deactivate nurse |
| `GET` | `/api/admin/staff` | List all staff |
| `GET` | `/api/admin/patients` | List registered patients |
| `GET / POST / PUT` | `/api/admin/departments` | Manage departments |
| `GET / POST` | `/api/admin/doctors/{id}/schedules` | Manage doctor schedules |
| `GET / POST` | `/api/admin/nurses/{id}/schedules` | Manage nurse shifts |
| `GET` | `/api/admin/leave-requests` | List/filter leave requests |
| `PUT` | `/api/admin/leave-requests/{id}/approve` | Approve leave with remarks |
| `PUT` | `/api/admin/leave-requests/{id}/reject` | Reject leave with remarks |
| `POST` | `/api/admin/announcements` | Publish announcement |
| `GET` | `/api/admin/audit-logs` | View audit trail |

### Public & Role APIs
- `GET /api/departments` — Public active departments
- `GET /api/doctors` — Public search (`?q=&departmentId=&specialization=&availability=`)
- `GET /api/doctors/{id}` — Public doctor details, schedule & alternatives
- `GET /api/doctors/{id}/availability` — Real-time IST availability check
- `GET /api/doctors/me/dashboard`, `PUT /api/doctors/me/profile`, `PUT /api/doctors/me/availability`, `POST /api/doctors/leave-requests` (`ROLE_DOCTOR`)
- `GET /api/nurses/dashboard`, `GET /api/nurses/schedule`, `POST /api/nurses/leave-requests` (`ROLE_NURSE`)
- `GET /api/patients/dashboard`, `PUT /api/patients/profile`, `GET /api/patients/doctors`, `GET /api/patients/departments` (`ROLE_PATIENT`)
- `GET /api/announcements`, `GET /api/announcements/public`
- `GET /api/notifications`, `PUT /api/notifications/{id}/read`, `PUT /api/notifications/read-all`

---

## 6. Postman Testing Guide

1. Call `GET http://localhost:8080/api/auth/csrf` to receive the `XSRF-TOKEN` cookie.
2. Include header `X-XSRF-TOKEN: <token>` on all `POST`, `PUT`, and `DELETE` requests.
3. Call `POST http://localhost:8080/api/auth/login` with JSON `{ "email": "...", "password": "..." }`. Postman stores the `MEDICARE_SESSION` cookie automatically.
4. Test role boundaries (e.g., calling `GET /api/admin/dashboard` with a Patient session returns `403 Forbidden`).

---

## 7. Running Automated Tests

```bash
cd backend
mvn test
```

The integration suite verifies BCrypt hashing, unique email constraints, unauthorized/role-based access control, public field privacy, leave approval workflows, alternative doctor suggestions, and overlapping approved leave prevention.
