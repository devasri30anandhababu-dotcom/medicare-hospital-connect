# Security Policy

## Built-In Security Controls

- **Password Storage**: Passwords are hashed using BCrypt via Spring Security.
- **Session & CSRF Protection**: Uses server-side sessions (`MEDICARE_SESSION`) paired with `XSRF-TOKEN` cookie and `X-XSRF-TOKEN` request header validation for state-changing endpoints.
- **Role-Based Access Control (RBAC)**: Strict enforcement across `ADMIN`, `DOCTOR`, `NURSE`, and `PATIENT` routes. Public registration is restricted to `PATIENT`.
- **Self-Approval Guard**: Administrators cannot approve or reject their own leave requests.
- **Audit Logging**: Sensitive administrative and workflow actions are recorded in `audit_logs` with actor identity, entity ID, and client IP.
- **Privacy Filtering**: Public doctor directory endpoints omit internal staff credentials and private patient records.

## Reporting a Vulnerability

If you discover a security vulnerability, please **do not** open a public issue.

1. Contact the repository maintainer directly with:
   - Affected endpoint, file, or component
   - Steps to reproduce or proof of concept
   - Expected vs. actual behavior
   - Suggested remediation (if known)
2. Avoid including real credentials or sensitive personal information in reports.

## Hardening Reminders for Deployment

- Replace default demo credentials (`MEDICARE_ADMIN_PASSWORD`, `DB_PASSWORD`).
- Set `MEDICARE_SEED_DEMO_DATA=false` in production environments.
- Terminate TLS at a reverse proxy (Nginx, Caddy, or cloud load balancer) and enable secure cookies.

## Supported Versions

| Branch | Security Updates |
| --- | --- |
| `main` | Supported |
