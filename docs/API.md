# MediCare – Hospital Connect | REST API Reference

Base URL: `http://localhost:8080`
Timezone: `Asia/Kolkata` (IST)

## Authentication & CSRF
All mutating requests (`POST`, `PUT`, `DELETE`) require the `X-XSRF-TOKEN` header matching the `XSRF-TOKEN` cookie obtained from `GET /api/auth/csrf`.

| Method | Endpoint | Access | Notes |
| --- | --- | --- | --- |
| `GET` | `/api/auth/csrf` | Public | Returns CSRF token & sets cookie |
| `POST` | `/api/auth/register` | Public | Patient self-registration only |
| `POST` | `/api/auth/login` | Public | Creates `MEDICARE_SESSION` cookie |
| `POST` | `/api/auth/logout` | Authenticated | Invalidates server session |
| `GET` | `/api/auth/me` | Authenticated | Returns active user & role |

## Appointments
| Method | Endpoint | Access | Notes |
| --- | --- | --- | --- |
| `POST` | `/api/appointments` | `PATIENT` | Blocks past dates, leave dates, and double-booked slots |
| `GET` | `/api/appointments/patient` | `PATIENT` | Current patient's appointments |
| `GET` | `/api/appointments/doctor` | `DOCTOR` | Current doctor's queue |
| `PUT` | `/api/appointments/{id}/cancel` | `PATIENT` / `DOCTOR` | Cancels booked appointment |
| `PUT` | `/api/appointments/{id}/complete` | `DOCTOR` | Marks completed with optional notes |

## Public Directory
| Method | Endpoint | Notes |
| --- | --- | --- |
| `GET` | `/api/departments` | Active clinical departments |
| `GET` | `/api/doctors` | Filter by `q`, `departmentId`, `specialization`, `availability` |
| `GET` | `/api/doctors/{id}` | Public profile, weekly schedule & alternatives |
| `GET` | `/api/doctors/{id}/availability` | Real-time IST status evaluation |
| `GET` | `/api/announcements/public` | Public hospital notices |

## Admin (`ROLE_ADMIN`)
- `GET /api/admin/dashboard`
- `GET / POST / PUT / DELETE /api/admin/doctors`
- `POST / PUT / DELETE /api/admin/nurses`
- `GET /api/admin/staff`
- `GET /api/admin/patients`
- `GET / POST / PUT /api/admin/departments`
- `GET / POST / DELETE /api/admin/doctors/{id}/schedules` & `/api/admin/nurses/{id}/schedules`
- `GET /api/admin/leave-requests`, `PUT /api/admin/leave-requests/{id}/approve|reject`
- `POST / DELETE /api/admin/announcements`
- `GET /api/admin/audit-logs`
