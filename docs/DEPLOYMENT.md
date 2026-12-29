# Deployment Guide

## Prerequisites

- Docker 24+ and Docker Compose v2
- Strong database and admin passwords configured via environment variables (see `.env.example`)

## Quick Start with Docker Compose

```bash
cp .env.example .env
# Edit .env with secure values before starting
docker compose up -d --build
```

Verify containers:

```bash
docker compose ps
docker compose logs -f backend
```

## MySQL Backup & Restore

### Backup
```bash
docker exec medicare-mysql mysqldump -u root -p"$DB_PASSWORD" medicare_hospital_db > backup_$(date +%F).sql
```

### Restore
```bash
docker exec -i medicare-mysql mysql -u root -p"$DB_PASSWORD" medicare_hospital_db < backup_YYYY-MM-DD.sql
```

## Production Checklist

- [ ] Set `MEDICARE_SEED_DEMO_DATA=false`
- [ ] Use unique, high-entropy values for `DB_PASSWORD` and `MEDICARE_ADMIN_PASSWORD`
- [ ] Restrict MySQL port `3306` to internal networks only
- [ ] Place a TLS-terminating reverse proxy in front of port `8080`
- [ ] Schedule automated daily database backups
- [ ] Keep timezone set to `Asia/Kolkata` for consistent availability evaluation

## Post-Deployment Verification

```bash
curl -i http://localhost:8080/api/departments
curl -i http://localhost:8080/api/auth/csrf
```

Confirm HTTP `200` responses and verify `XSRF-TOKEN` cookie is issued.
