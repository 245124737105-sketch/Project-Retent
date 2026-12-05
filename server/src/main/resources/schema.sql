-- =============================================================================
-- ProjectRetent: Project-Based Skill Retention, Diagnosis & Recovery System
-- Core MySQL Database Schema (Compatible with MySQL 8.0+ and MySQL 9.x)
-- =============================================================================

CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL,
  `email` VARCHAR(255) NOT NULL UNIQUE,
  `target_role` VARCHAR(255) DEFAULT 'Full Stack Software Engineer',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `projects` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description` TEXT,
  `original_filename` VARCHAR(255),
  `storage_path` VARCHAR(512),
  `repo_url` VARCHAR(512),
  `completion_date` DATE,
  `detected_technologies` TEXT,
  `architecture_type` VARCHAR(100) DEFAULT 'Layered MVC Architecture',
  `status` VARCHAR(50) DEFAULT 'UPLOADED',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `project_modules` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `name` VARCHAR(255) NOT NULL,
  `module_layer` VARCHAR(50) NOT NULL,
  `description` TEXT,
  `key_files` TEXT,
  `code_evidence` TEXT,
  `detected_language` VARCHAR(50) DEFAULT 'Java/TypeScript',
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `skills` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL UNIQUE,
  `category` VARCHAR(100) NOT NULL,
  `difficulty` VARCHAR(50) DEFAULT 'INTERMEDIATE',
  `description` TEXT,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `module_skills` (
  `module_id` BIGINT NOT NULL,
  `skill_id` BIGINT NOT NULL,
  PRIMARY KEY (`module_id`, `skill_id`)
);

CREATE TABLE IF NOT EXISTS `skill_gaps` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NULL,
  `project_id` BIGINT NULL,
  `skill_id` BIGINT NOT NULL,
  `gap_severity` VARCHAR(20) DEFAULT 'MEDIUM',
  `retention_score` DOUBLE DEFAULT 50.0,
  `diagnosis_notes` TEXT,
  `verified_recovered` BOOLEAN DEFAULT FALSE,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `assessments` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NULL,
  `project_id` BIGINT NULL,
  `assessment_type` VARCHAR(50) DEFAULT 'DIAGNOSTIC',
  `score_percentage` DOUBLE DEFAULT 0.0,
  `total_questions` INT DEFAULT 0,
  `correct_answers` INT DEFAULT 0,
  `status` VARCHAR(50) DEFAULT 'PENDING',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `completed_at` TIMESTAMP NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `assessment_questions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `assessment_id` BIGINT NOT NULL,
  `skill_id` BIGINT NULL,
  `question_type` VARCHAR(50) DEFAULT 'CONCEPTUAL_MCQ',
  `title` VARCHAR(255),
  `prompt` TEXT NOT NULL,
  `code_snippet` TEXT,
  `options_json` TEXT NOT NULL,
  `correct_option_index` INT NOT NULL,
  `user_selected_option_index` INT NULL,
  `is_correct` BOOLEAN NULL,
  `explanation` TEXT,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `assessment_results` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `assessment_id` BIGINT NOT NULL,
  `user_id` BIGINT NULL,
  `project_id` BIGINT NULL,
  `skill_id` BIGINT NOT NULL,
  `score` DOUBLE NOT NULL DEFAULT 0.0,
  `gap_detected` BOOLEAN DEFAULT FALSE,
  `feedback` TEXT,
  `tested_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `recovery_plans` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NULL,
  `project_id` BIGINT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description` TEXT,
  `status` VARCHAR(50) DEFAULT 'ACTIVE',
  `total_exercises` INT DEFAULT 0,
  `completed_exercises` INT DEFAULT 0,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `completed_at` TIMESTAMP NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `recovery_exercises` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `recovery_plan_id` BIGINT NOT NULL,
  `skill_id` BIGINT NULL,
  `title` VARCHAR(255) NOT NULL,
  `exercise_type` VARCHAR(50) DEFAULT 'CODE_DRILL',
  `instructions` TEXT NOT NULL,
  `starter_code` TEXT,
  `solution_code` TEXT,
  `user_submission` TEXT,
  `status` VARCHAR(50) DEFAULT 'PENDING',
  `feedback` TEXT,
  PRIMARY KEY (`id`)
);
