# Database Schema & ER Diagram

Target database: **MySQL 8.0+** (`medicare_hospital_db`, `utf8mb4_unicode_ci`).

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o| patient_profiles : "has profile"
    users ||--o| staff_profiles : "has profile"
    departments ||--o{ staff_profiles : "employs"
    staff_profiles ||--o{ doctor_schedules : "has"
    staff_profiles ||--o{ nurse_schedules : "has"
    staff_profiles ||--o{ leave_requests : "submits"
    users ||--o{ leave_requests : "reviews"
    departments ||--o{ hospital_announcements : "scoped to"
    users ||--o{ hospital_announcements : "creates"
    users ||--o{ notifications : "receives"
    users ||--o{ audit_logs : "performs"
    users ||--o{ appointments : "books as patient"
    staff_profiles ||--o{ appointments : "assigned as doctor"
```

## Table Reference

| Table | Source File | Purpose |
| --- | --- | --- |
| `users` | `database/schema.sql` | Credentials, role (`ADMIN`, `DOCTOR`, `NURSE`, `PATIENT`), active status |
| `departments` | `database/schema.sql` | Clinical departments with unique name/code and floor location |
| `patient_profiles` | `database/schema.sql` | Extended demographics, blood group, emergency contact |
| `staff_profiles` | `database/schema.sql` | Employee code, type (`DOCTOR`/`NURSE`), specialization, room, override status |
| `doctor_schedules` | `database/schema.sql` | Weekly consultation windows |
| `nurse_schedules` | `database/schema.sql` | Shift schedule assignments |
| `leave_requests` | `database/schema.sql` | Leave workflow with `CHECK (end_date >= start_date)` |
| `hospital_announcements` | `database/schema.sql` | Targeted hospital notices with optional expiry |
| `notifications` | `database/schema.sql` | Per-user alert feed (`LEAVE`, `SCHEDULE`, `ANNOUNCEMENT`, `SYSTEM`) |
| `audit_logs` | `database/schema.sql` | Immutable audit trail of actions and client IPs |
| `appointments` | `database/migrations/002_appointments.sql` | Patient consultation bookings (`BOOKED`, `COMPLETED`, `CANCELLED`) |

## Indexing & Timezone Notes

- Composite indexes optimize lookups by staff/date, leave status, unread notifications, and audit timestamps.
- Store timestamps consistently with `TZ=Asia/Kolkata` and `serverTimezone=Asia/Kolkata` in MySQL JDBC URLs.
