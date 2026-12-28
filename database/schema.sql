-- ============================================================================
-- MediCare - Hospital Connect
-- Relational Database Schema (MySQL 8.0+)
-- Database: medicare_hospital_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS medicare_hospital_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE medicare_hospital_db;

-- Disable FK checks temporarily for clean schema recreation if needed
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS hospital_announcements;
DROP TABLE IF EXISTS leave_requests;
DROP TABLE IF EXISTS nurse_schedules;
DROP TABLE IF EXISTS doctor_schedules;
DROP TABLE IF EXISTS staff_profiles;
DROP TABLE IF EXISTS patient_profiles;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. USERS
-- Stores authentication credentials and base identity for all roles.
-- ----------------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'DOCTOR', 'NURSE', 'PATIENT') NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(25) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role),
    INDEX idx_users_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. DEPARTMENTS
-- Clinical departments managed by hospital administrators.
-- ----------------------------------------------------------------------------
CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20) NOT NULL,
    description VARCHAR(500) NULL,
    floor_location VARCHAR(80) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_departments_name UNIQUE (name),
    CONSTRAINT uk_departments_code UNIQUE (code),
    INDEX idx_departments_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. PATIENT PROFILES
-- Extended personal details for registered patients.
-- ----------------------------------------------------------------------------
CREATE TABLE patient_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    gender ENUM('MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY') NOT NULL,
    date_of_birth DATE NOT NULL,
    address VARCHAR(500) NOT NULL,
    blood_group VARCHAR(10) NULL,
    emergency_contact VARCHAR(30) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_patient_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_patient_profiles_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. STAFF PROFILES
-- Extended profile for doctors and nurses created by administrators.
-- ----------------------------------------------------------------------------
CREATE TABLE staff_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    employee_code VARCHAR(30) NOT NULL,
    staff_type ENUM('DOCTOR', 'NURSE') NOT NULL,
    department_id BIGINT NOT NULL,
    specialization VARCHAR(120) NULL,
    qualification VARCHAR(150) NULL,
    experience_years INT NOT NULL DEFAULT 0,
    license_number VARCHAR(60) NULL,
    consultation_room VARCHAR(40) NULL,
    bio VARCHAR(800) NULL,
    admin_availability_status ENUM('AUTO', 'AVAILABLE', 'NOT_AVAILABLE') NOT NULL DEFAULT 'AUTO',
    public_display BOOLEAN NOT NULL DEFAULT TRUE,
    profile_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_staff_profiles_user UNIQUE (user_id),
    CONSTRAINT uk_staff_profiles_emp_code UNIQUE (employee_code),
    CONSTRAINT fk_staff_profiles_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_staff_profiles_department FOREIGN KEY (department_id)
        REFERENCES departments(id) ON DELETE RESTRICT,
    INDEX idx_staff_type (staff_type),
    INDEX idx_staff_department (department_id),
    INDEX idx_staff_specialization (specialization)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. DOCTOR SCHEDULES
-- Weekly consultation and duty schedule for doctors.
-- ----------------------------------------------------------------------------
CREATE TABLE doctor_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_id BIGINT NOT NULL,
    day_of_week ENUM('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY') NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room_number VARCHAR(40) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_doctor_schedules_staff FOREIGN KEY (staff_id)
        REFERENCES staff_profiles(id) ON DELETE CASCADE,
    CONSTRAINT chk_doctor_schedule_time CHECK (end_time > start_time),
    INDEX idx_doc_sched_staff_day (staff_id, day_of_week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. NURSE SCHEDULES
-- Weekly ward shift schedule for nurses.
-- ----------------------------------------------------------------------------
CREATE TABLE nurse_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_id BIGINT NOT NULL,
    day_of_week ENUM('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY') NOT NULL,
    shift_name ENUM('MORNING', 'EVENING', 'NIGHT') NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    ward_name VARCHAR(80) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_nurse_schedules_staff FOREIGN KEY (staff_id)
        REFERENCES staff_profiles(id) ON DELETE CASCADE,
    INDEX idx_nurse_sched_staff_day (staff_id, day_of_week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. LEAVE REQUESTS
-- Leave workflow for doctors and nurses. Only APPROVED affects availability.
-- ----------------------------------------------------------------------------
CREATE TABLE leave_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_id BIGINT NOT NULL,
    leave_type ENUM('SICK', 'CASUAL', 'EMERGENCY', 'ANNUAL', 'CONFERENCE', 'MATERNITY', 'OTHER') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(600) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    admin_remarks VARCHAR(500) NULL,
    reviewed_by BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_leave_requests_staff FOREIGN KEY (staff_id)
        REFERENCES staff_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_leave_requests_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_leave_dates CHECK (end_date >= start_date),
    INDEX idx_leave_staff_status (staff_id, status),
    INDEX idx_leave_dates (start_date, end_date),
    INDEX idx_leave_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. HOSPITAL ANNOUNCEMENTS
-- Internal and public notices issued by hospital administration.
-- ----------------------------------------------------------------------------
CREATE TABLE hospital_announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(1500) NOT NULL,
    category ENUM('GENERAL', 'DEPARTMENT', 'EMERGENCY', 'SCHEDULE', 'HOLIDAY') NOT NULL DEFAULT 'GENERAL',
    target_role ENUM('ALL', 'DOCTOR', 'NURSE', 'PATIENT') NOT NULL DEFAULT 'ALL',
    department_id BIGINT NULL,
    created_by BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_announcements_department FOREIGN KEY (department_id)
        REFERENCES departments(id) ON DELETE SET NULL,
    CONSTRAINT fk_announcements_creator FOREIGN KEY (created_by)
        REFERENCES users(id) ON DELETE RESTRICT,
    INDEX idx_announcements_active_target (active, target_role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. NOTIFICATIONS
-- Per-user notification feed for leave status, schedules, and notices.
-- ----------------------------------------------------------------------------
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(600) NOT NULL,
    type ENUM('LEAVE', 'SCHEDULE', 'ANNOUNCEMENT', 'SYSTEM') NOT NULL DEFAULT 'SYSTEM',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    reference_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 10. AUDIT LOGS
-- Immutable audit trail of administrative and security-sensitive actions.
-- ----------------------------------------------------------------------------
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    actor_email VARCHAR(150) NULL,
    actor_role VARCHAR(30) NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60) NULL,
    details VARCHAR(1000) NULL,
    ip_address VARCHAR(64) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id)
        REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_action (action),
    INDEX idx_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
