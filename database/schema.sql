-- ArogyDesk AI - Alisha Clinic Management System
-- MySQL 8 Database Schema

CREATE DATABASE IF NOT EXISTS arogyadesk_ai_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE arogyadesk_ai_db;

-- 1. users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) UNIQUE,
    phone VARCHAR(25),
    role ENUM('DOCTOR', 'RECEPTIONIST', 'PATIENT') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. patients
CREATE TABLE IF NOT EXISTS patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    patient_code VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    age INT,
    gender VARCHAR(20),
    blood_group VARCHAR(10),
    phone VARCHAR(25),
    email VARCHAR(150),
    address VARCHAR(500),
    emergency_contact VARCHAR(150),
    medical_history TEXT,
    allergies VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 3. appointments
CREATE TABLE IF NOT EXISTS appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    appointment_time TIME NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status ENUM('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    notes TEXT,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointments_creator FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_appointment_slot (doctor_id, appointment_date, appointment_time, status)
) ENGINE=InnoDB;

-- 4. medical_reports
CREATE TABLE IF NOT EXISTS medical_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    file_path VARCHAR(600) NOT NULL,
    file_type VARCHAR(50) NOT NULL,
    file_size BIGINT NOT NULL,
    report_category VARCHAR(100),
    report_date DATE,
    extraction_method VARCHAR(30),
    extracted_text LONGTEXT,
    ocr_confidence_note VARCHAR(255),
    analysis_status ENUM('UPLOADED', 'EXTRACTED', 'ANALYZED', 'MANUAL_VERIFICATION_NEEDED', 'PENDING_AI_REVIEW', 'FAILED') NOT NULL DEFAULT 'UPLOADED',
    batch_id VARCHAR(64),
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_uploader FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_reports_patient (patient_id),
    INDEX idx_reports_batch (batch_id)
) ENGINE=InnoDB;

-- 5. extracted_report_data
CREATE TABLE IF NOT EXISTS extracted_report_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    test_name VARCHAR(150) NOT NULL,
    normalized_test_name VARCHAR(150),
    measured_value VARCHAR(100),
    numeric_value DOUBLE,
    unit VARCHAR(50),
    reference_range VARCHAR(150),
    ref_low DOUBLE,
    ref_high DOUBLE,
    status ENUM('NORMAL', 'HIGH', 'LOW', 'ABNORMAL', 'MANUAL_VERIFICATION') NOT NULL DEFAULT 'NORMAL',
    test_date DATE,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_extracted_report FOREIGN KEY (report_id) REFERENCES medical_reports(id) ON DELETE CASCADE,
    CONSTRAINT fk_extracted_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_extracted_patient_test (patient_id, normalized_test_name, test_date)
) ENGINE=InnoDB;

-- 6. ai_analyses
CREATE TABLE IF NOT EXISTS ai_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    analysis_code VARCHAR(40) NOT NULL UNIQUE,
    analysis_type ENUM('SINGLE', 'CONSOLIDATED') NOT NULL,
    report_ids_csv VARCHAR(500) NOT NULL,
    report_names_summary TEXT,
    patient_info_section TEXT,
    reports_analyzed_section TEXT,
    important_results_json LONGTEXT,
    normal_findings_section LONGTEXT,
    abnormal_findings_section LONGTEXT,
    simple_explanation_section LONGTEXT,
    health_suggestions_section LONGTEXT,
    doctor_questions_section LONGTEXT,
    attention_level VARCHAR(50),
    disclaimer_text TEXT NOT NULL,
    full_structured_json LONGTEXT,
    review_status ENUM('PENDING_REVIEW', 'REVIEWED', 'NEEDS_FURTHER_INVESTIGATION', 'FOLLOW_UP_REQUIRED') NOT NULL DEFAULT 'PENDING_REVIEW',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_analysis_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_analysis_patient (patient_id)
) ENGINE=InnoDB;

-- 7. chat_messages
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    sender ENUM('USER', 'ASSISTANT') NOT NULL,
    language VARCHAR(20) NOT NULL DEFAULT 'English',
    message_text LONGTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_chat_patient_session (patient_id, session_id, created_at)
) ENGINE=InnoDB;

-- 8. health_trends
CREATE TABLE IF NOT EXISTS health_trends (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    test_name VARCHAR(150) NOT NULL,
    previous_value DOUBLE,
    latest_value DOUBLE,
    unit VARCHAR(50),
    difference_value DOUBLE,
    change_direction VARCHAR(30),
    reference_range VARCHAR(150),
    previous_date DATE,
    latest_date DATE,
    explanation TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_trends_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_trends_patient (patient_id, test_name)
) ENGINE=InnoDB;

-- 9. generated_medical_pdfs
CREATE TABLE IF NOT EXISTS generated_medical_pdfs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    analysis_id BIGINT NOT NULL,
    pdf_report_id VARCHAR(50) NOT NULL UNIQUE,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(600) NOT NULL,
    generated_by BIGINT,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pdf_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_pdf_analysis FOREIGN KEY (analysis_id) REFERENCES ai_analyses(id) ON DELETE CASCADE,
    CONSTRAINT fk_pdf_user FOREIGN KEY (generated_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 10. doctor_reviews
CREATE TABLE IF NOT EXISTS doctor_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    review_status ENUM('REVIEWED', 'NEEDS_FURTHER_INVESTIGATION', 'FOLLOW_UP_REQUIRED') NOT NULL,
    doctor_remarks TEXT,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_analysis FOREIGN KEY (analysis_id) REFERENCES ai_analyses(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_doctor FOREIGN KEY (doctor_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
