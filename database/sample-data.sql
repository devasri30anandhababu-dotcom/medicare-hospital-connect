-- ============================================================================
-- MediCare - Hospital Connect
-- Sample Data for Testing (MySQL 8.0+)
-- NOTE: All passwords below are BCrypt-hashed.
-- Demo account credentials (for local development/testing ONLY):
--   Admin   : admin@medicarehospital.com       / Admin@12345
--   Doctor  : arjun.mehta@medicarehospital.com / Doctor@12345
--   Doctor  : priya.nair@medicarehospital.com  / Doctor@12345
--   Doctor  : vikram.rao@medicarehospital.com  / Doctor@12345
--   Nurse   : ananya.iyer@medicarehospital.com / Nurse@12345
--   Patient : kiran.patel@example.com          / Patient@12345
--
-- TIP: For the cleanest initial setup, run schema.sql and start the Spring
-- Boot backend with MEDICARE_SEED_DEMO_DATA=true (default). DataInitializer
-- automatically generates verified BCrypt hashes and seeds all sample data
-- safely on an empty database.
-- ============================================================================

USE medicare_hospital_db;

-- Departments (idempotent inserts)
INSERT INTO departments (name, code, description, floor_location, active) VALUES
('Cardiology', 'CARD', 'Comprehensive heart and vascular care including diagnostics and interventional procedures.', 'Block A - Floor 3', TRUE),
('Neurology', 'NEUR', 'Specialized care for brain, spine, and nervous system disorders.', 'Block A - Floor 4', TRUE),
('Orthopedics', 'ORTH', 'Bone, joint, sports injury, and spine surgical and rehabilitation services.', 'Block B - Floor 2', TRUE),
('Dermatology', 'DERM', 'Medical and clinical skin, hair, and nail care services.', 'Block C - Floor 1', TRUE),
('Pediatrics', 'PEDI', 'Dedicated healthcare for infants, children, and adolescents.', 'Block B - Floor 3', TRUE),
('General Medicine', 'GMED', 'Primary care, internal medicine, and chronic disease management.', 'Block A - Floor 1', TRUE),
('Gynecology', 'GYNE', 'Comprehensive women''s health, obstetric, and gynecological services.', 'Block B - Floor 4', TRUE),
('ENT', 'ENT', 'Ear, nose, throat, head, and neck medical and surgical care.', 'Block C - Floor 2', TRUE)
ON DUPLICATE KEY UPDATE description = VALUES(description);
