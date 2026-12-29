# Architecture Overview

## High-Level System Diagram

```mermaid
flowchart LR
    Browser["Frontend Portal (HTML/CSS/JS)"] -->|"HTTPS / Session + XSRF-TOKEN"| Security["Spring Security Filter Chain"]
    Security --> Controllers["REST Controllers (/api/**)"]
    Controllers --> Services["Business Services (IST Engine)"]
    Services --> Repos["Spring Data JPA Repositories"]
    Repos --> DB[("MySQL 8 (medicare_hospital_db)")]
```

## Availability Precedence (`Asia/Kolkata`)

`AvailabilityService.evaluateAt` resolves doctor availability in strict priority order:

1. **Account or Department Inactive** -> `NOT_AVAILABLE`
2. **Approved Leave Overlapping Today** -> `ON_LEAVE` (overrides manual status and schedules)
3. **Admin Manual Override** -> `AVAILABLE` or `NOT_AVAILABLE`
4. **AUTO Mode (Weekly Schedule)** -> `AVAILABLE` if current IST time falls within an active window (inclusive), otherwise `NOT_ON_DUTY`

## Role-Based Access Summary

| Role | Primary Capabilities |
| --- | --- |
| `ADMIN` | Manage departments, doctors, nurses, schedules, leave approvals, announcements, audit logs |
| `DOCTOR` | View schedule, manage profile/availability, submit leave requests, complete appointments |
| `NURSE` | View assigned shift schedule, submit leave requests, view announcements |
| `PATIENT` | Register account, search doctors, view live availability, manage appointments |

## Leave Approval Sequence

```mermaid
sequenceDiagram
    participant Staff as Doctor / Nurse
    participant API as LeaveService
    participant DB as MySQL
    participant Admin as Admin

    Staff->>API: Submit leave request
    API->>DB: Save PENDING leave
    API->>Admin: Create LEAVE notification
    Admin->>API: Approve leave with remarks
    API->>DB: Verify no self-approval & no overlap
    API->>DB: Mark APPROVED & bump profileUpdatedAt
    API->>Staff: Send approval notification
```

## Key Backend Modules

- `config/`: Security rules, properties, and initial demo data seeding
- `controller/`: Thin REST controllers delegating to services
- `service/`: Business rules, IST availability engine, notifications, and audit logging
- `repository/`: Spring Data JPA interfaces with custom availability/leave queries
- `dto/`: Immutable Java record contracts for API requests and responses
