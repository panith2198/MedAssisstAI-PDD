-- MedAssistAI Database Schema
-- Target: MySQL 8.0 (via XAMPP)
-- Engine: InnoDB
-- Charset: utf8mb4
-- Collation: utf8mb4_unicode_ci

CREATE DATABASE IF NOT EXISTS `medassist_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `medassist_db`;

-- Disable foreign key checks to allow safe dropping and creation of tables
SET FOREIGN_KEY_CHECKS = 0;

-- Drop existing tables in reverse dependency order
DROP TABLE IF EXISTS `messages`;
DROP TABLE IF EXISTS `conversations`;
DROP TABLE IF EXISTS `lab_biomarkers`;
DROP TABLE IF EXISTS `lab_reports`;
DROP TABLE IF EXISTS `symptom_checks`;
DROP TABLE IF EXISTS `user_health_profiles`;
DROP TABLE IF EXISTS `user_refresh_tokens`;
DROP TABLE IF EXISTS `notification_logs`;
DROP TABLE IF EXISTS `health_metric_logs`;
DROP TABLE IF EXISTS `diet_logs`;
DROP TABLE IF EXISTS `medication_reminders`;
DROP TABLE IF EXISTS `audit_logs`;
DROP TABLE IF EXISTS `users`;
DROP TABLE IF EXISTS `knowledge_documents`;

-- Enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;

-- =========================================================================
-- 1. Table: users
-- =========================================================================
CREATE TABLE `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Surrogate primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public-facing UUID (v4)',
    `email` VARCHAR(255) NOT NULL COMMENT 'Login email, lowercased',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT 'E.164 format, optional',
    `hashed_password` VARCHAR(128) NOT NULL COMMENT 'bcrypt hash',
    `full_name` VARCHAR(200) NOT NULL COMMENT 'Display name',
    `date_of_birth` DATE DEFAULT NULL COMMENT 'Used for age-aware analysis',
    `gender` ENUM('M', 'F', 'O', 'U') DEFAULT 'U' COMMENT 'Biological sex for clinical relevance',
    `preferred_lang` VARCHAR(10) DEFAULT 'en' COMMENT 'BCP-47 language code',
    `is_active` BOOLEAN DEFAULT TRUE COMMENT 'Soft disable account',
    `is_verified` BOOLEAN DEFAULT FALSE COMMENT 'Email verification flag',
    `role` ENUM('user', 'admin', 'doctor') DEFAULT 'user' COMMENT 'Access control role',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on insert',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_users_uuid` (`uuid`),
    UNIQUE KEY `uq_users_email` (`email`),
    UNIQUE KEY `uq_users_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 2. Table: user_health_profiles
-- =========================================================================
CREATE TABLE `user_health_profiles` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `user_id` BIGINT NOT NULL COMMENT 'One profile per user',
    `height_cm` DECIMAL(5,2) DEFAULT NULL COMMENT 'Height in centimetres',
    `weight_kg` DECIMAL(5,2) DEFAULT NULL COMMENT 'Weight in kilograms',
    `blood_group` VARCHAR(5) DEFAULT NULL COMMENT 'ABO+Rh e.g. O+',
    `allergies` JSON DEFAULT NULL COMMENT 'Array of allergy strings',
    `chronic_conditions` JSON DEFAULT NULL COMMENT 'Array of condition codes',
    `current_medications` JSON DEFAULT NULL COMMENT 'Array of medication names',
    `family_history` JSON DEFAULT NULL COMMENT 'Structured family medical history',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on insert',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_user_health_profiles_user_id` (`user_id`),
    CONSTRAINT `fk_user_health_profiles_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 3. Table: symptom_checks
-- =========================================================================
CREATE TABLE `symptom_checks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `input_text` TEXT NOT NULL COMMENT 'Raw symptom description from user',
    `input_language` VARCHAR(10) NOT NULL COMMENT 'Detected language code',
    `translated_text` TEXT DEFAULT NULL COMMENT 'English translation if input not EN',
    `ai_response_raw` LONGTEXT NOT NULL COMMENT 'Raw AI model output (JSON string)',
    `symptoms_extracted` JSON NOT NULL COMMENT 'Parsed array of symptom objects',
    `differential_diagnoses` JSON NOT NULL COMMENT 'Ranked differential diagnosis list',
    `urgency_level` ENUM('low', 'medium', 'high', 'emergency') NOT NULL COMMENT 'Triage urgency',
    `advice` TEXT NOT NULL COMMENT 'Plain-language advice',
    `rag_chunks_used` JSON DEFAULT NULL COMMENT 'IDs of retrieved RAG context chunks',
    `model_used` VARCHAR(50) NOT NULL COMMENT 'e.g. mistral-small-latest',
    `latency_ms` INT DEFAULT NULL COMMENT 'End-to-end inference latency',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_symptom_checks_uuid` (`uuid`),
    CONSTRAINT `fk_symptom_checks_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 4. Table: lab_reports
-- =========================================================================
CREATE TABLE `lab_reports` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `file_path` VARCHAR(512) NOT NULL COMMENT 'Server file path (not URL)',
    `file_name` VARCHAR(255) NOT NULL COMMENT 'Original uploaded filename',
    `file_type` ENUM('pdf', 'jpeg', 'png') NOT NULL COMMENT 'File format',
    `file_size_bytes` INT NOT NULL COMMENT 'For quota enforcement',
    `ocr_required` BOOLEAN DEFAULT FALSE COMMENT 'Was OCR used for extraction?',
    `extracted_text` LONGTEXT DEFAULT NULL COMMENT 'Full extracted text from report',
    `report_date` DATE DEFAULT NULL COMMENT 'Date of lab test',
    `lab_name` VARCHAR(255) DEFAULT NULL COMMENT 'Laboratory name if extractable',
    `ai_analysis` LONGTEXT DEFAULT NULL COMMENT 'Full AI analysis JSON string',
    `summary` TEXT DEFAULT NULL COMMENT 'Human-readable summary',
    `status` ENUM('processing', 'done', 'failed') NOT NULL DEFAULT 'processing' COMMENT 'Processing state',
    `is_deleted` BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Soft delete status',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Upload timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_lab_reports_uuid` (`uuid`),
    CONSTRAINT `fk_lab_reports_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 5. Table: lab_biomarkers
-- =========================================================================
CREATE TABLE `lab_biomarkers` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `lab_report_id` BIGINT NOT NULL COMMENT 'Parent report',
    `name` VARCHAR(100) NOT NULL COMMENT 'Biomarker name e.g. Hemoglobin',
    `value` DECIMAL(12,4) DEFAULT NULL COMMENT 'Numeric value if parseable',
    `unit` VARCHAR(30) DEFAULT NULL COMMENT 'Unit e.g. g/dL',
    `reference_low` DECIMAL(12,4) DEFAULT NULL COMMENT 'Normal range lower bound',
    `reference_high` DECIMAL(12,4) DEFAULT NULL COMMENT 'Normal range upper bound',
    `status` ENUM('normal', 'low', 'high', 'critical') DEFAULT NULL COMMENT 'Clinical status',
    `flag` VARCHAR(10) DEFAULT NULL COMMENT 'Lab flag: H, L, HH, LL, etc.',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on insert',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    CONSTRAINT `fk_lab_biomarkers_report_id` FOREIGN KEY (`lab_report_id`) REFERENCES `lab_reports` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 6. Table: conversations
-- =========================================================================
CREATE TABLE `conversations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Session reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner',
    `title` VARCHAR(255) DEFAULT NULL COMMENT 'Auto-generated or user-set title',
    `context_type` ENUM('symptom', 'lab', 'general') NOT NULL DEFAULT 'general' COMMENT 'Conversation context',
    `reference_id` BIGINT DEFAULT NULL COMMENT 'FK to symptom_check or lab_report if linked',
    `message_count` INT DEFAULT 0 COMMENT 'Denormalized message count',
    `is_archived` BOOLEAN DEFAULT FALSE COMMENT 'Soft archive',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Creation time',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_conversations_uuid` (`uuid`),
    CONSTRAINT `fk_conversations_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    INDEX `idx_conversations_reference` (`context_type`, `reference_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 7. Table: messages
-- =========================================================================
CREATE TABLE `messages` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `conversation_id` BIGINT NOT NULL COMMENT 'Parent conversation',
    `role` ENUM('user', 'assistant', 'system') NOT NULL COMMENT 'Message role',
    `content` LONGTEXT NOT NULL COMMENT 'Message content',
    `language` VARCHAR(10) DEFAULT 'en' COMMENT 'Language of this message',
    `rag_chunks_used` JSON DEFAULT NULL COMMENT 'Retrieved chunks used for this turn',
    `token_count` INT DEFAULT NULL COMMENT 'Token count for billing/limits',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Message timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_messages_uuid` (`uuid`),
    CONSTRAINT `fk_messages_conversation_id` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 8. Table: knowledge_documents
-- =========================================================================
CREATE TABLE `knowledge_documents` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `title` VARCHAR(500) NOT NULL COMMENT 'Document title',
    `source` VARCHAR(500) NOT NULL COMMENT 'Source URL or file path',
    `category` VARCHAR(100) NOT NULL COMMENT 'icd10/lab_reference/drug/guideline',
    `language` VARCHAR(10) DEFAULT 'en' COMMENT 'Document language',
    `chunk_count` INT DEFAULT 0 COMMENT 'Number of indexed chunks',
    `indexed_at` DATETIME DEFAULT NULL COMMENT 'When ingested into vector store',
    `checksum` CHAR(64) NOT NULL COMMENT 'SHA-256 for dedup',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on insert',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_knowledge_documents_checksum` (`checksum`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 9. Table: medication_reminders
-- =========================================================================
CREATE TABLE `medication_reminders` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `medication_name` VARCHAR(100) NOT NULL COMMENT 'Name of medication',
    `dosage` VARCHAR(50) NOT NULL COMMENT 'Dose size/amount',
    `frequency` VARCHAR(50) NOT NULL COMMENT 'How often taken',
    `reminder_time` VARCHAR(10) NOT NULL COMMENT 'HH:MM time format',
    `is_active` BOOLEAN NOT NULL DEFAULT TRUE COMMENT 'Is reminder active',
    `end_date` DATE DEFAULT NULL COMMENT 'Date this reminder ends',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_medication_reminders_uuid` (`uuid`),
    CONSTRAINT `fk_medication_reminders_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 10. Table: diet_logs
-- =========================================================================
CREATE TABLE `diet_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `meal_type` VARCHAR(20) NOT NULL COMMENT 'Breakfast/Lunch/Dinner/Snack/Water',
    `food_name` VARCHAR(100) NOT NULL COMMENT 'Name of food consumed',
    `calories` INT NOT NULL DEFAULT 0 COMMENT 'Calorie count',
    `water_ml` INT NOT NULL DEFAULT 0 COMMENT 'Water in ml',
    `log_date` DATE NOT NULL COMMENT 'Date logged',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_diet_logs_uuid` (`uuid`),
    CONSTRAINT `fk_diet_logs_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 11. Table: health_metric_logs
-- =========================================================================
CREATE TABLE `health_metric_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `metric_name` VARCHAR(50) NOT NULL COMMENT 'Weight/Blood Sugar/BP_Systolic/BP_Diastolic',
    `metric_value` DOUBLE NOT NULL COMMENT 'Logged float value',
    `log_date` DATE NOT NULL COMMENT 'Date logged',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_health_metric_logs_uuid` (`uuid`),
    CONSTRAINT `fk_health_metric_logs_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 12. Table: notification_logs
-- =========================================================================
CREATE TABLE `notification_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `uuid` CHAR(36) NOT NULL COMMENT 'Public reference ID',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `title` VARCHAR(100) NOT NULL COMMENT 'Notification title',
    `message` TEXT NOT NULL COMMENT 'Notification description',
    `is_read` BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Has patient seen this',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_notification_logs_uuid` (`uuid`),
    CONSTRAINT `fk_notification_logs_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 13. Table: user_refresh_tokens
-- =========================================================================
CREATE TABLE `user_refresh_tokens` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user',
    `token` VARCHAR(500) NOT NULL COMMENT 'Refresh token string',
    `jti` VARCHAR(255) NOT NULL COMMENT 'JWT identifier',
    `is_revoked` BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Soft revoke flag',
    `expires_at` DATETIME NOT NULL COMMENT 'Expiry timestamp',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update',
    UNIQUE KEY `uq_user_refresh_tokens_token` (`token`),
    UNIQUE KEY `uq_user_refresh_tokens_jti` (`jti`),
    CONSTRAINT `fk_user_refresh_tokens_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================================
-- 14. Table: audit_logs
-- =========================================================================
CREATE TABLE `audit_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary key',
    `action` VARCHAR(255) NOT NULL COMMENT 'Action description',
    `user_id` BIGINT DEFAULT NULL COMMENT 'Optional user id',
    `details` TEXT DEFAULT NULL COMMENT 'Audit detail details',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'Timestamp',
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT 'Auto-set on update'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
