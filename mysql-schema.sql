-- =============================================================================
-- ProjectRetent: Project-Based Skill Retention, Diagnosis & Recovery System
-- Core MySQL Database Schema (Compatible with MySQL 8.0+ and MySQL 9.x)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `projectretent` 
  DEFAULT CHARACTER SET utf8mb4 
  COLLATE utf8mb4_unicode_ci;

USE `projectretent`;

-- -----------------------------------------------------------------------------
-- 1. Table: users
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL,
  `email` VARCHAR(255) NOT NULL UNIQUE,
  `target_role` VARCHAR(255) DEFAULT 'Full Stack Software Engineer',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_users_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. Table: projects
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_projects_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  INDEX `idx_projects_user` (`user_id`),
  INDEX `idx_projects_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. Table: project_modules
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `project_modules` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `name` VARCHAR(255) NOT NULL,
  `module_layer` VARCHAR(50) NOT NULL,
  `description` TEXT,
  `key_files` TEXT,
  `code_evidence` TEXT,
  `detected_language` VARCHAR(50) DEFAULT 'Java/TypeScript',
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_modules_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  INDEX `idx_modules_project` (`project_id`),
  INDEX `idx_modules_layer` (`module_layer`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. Table: skills
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `skills` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL UNIQUE,
  `category` VARCHAR(100) NOT NULL,
  `difficulty` VARCHAR(50) DEFAULT 'INTERMEDIATE',
  `description` TEXT,
  PRIMARY KEY (`id`),
  INDEX `idx_skills_category` (`category`),
  INDEX `idx_skills_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. Junction Table: module_skills (Mapping decomposed modules to skills)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `module_skills` (
  `module_id` BIGINT NOT NULL,
  `skill_id` BIGINT NOT NULL,
  PRIMARY KEY (`module_id`, `skill_id`),
  CONSTRAINT `fk_module_skills_module` FOREIGN KEY (`module_id`) REFERENCES `project_modules` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_module_skills_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. Table: skill_gaps (Estimated decay and diagnosed retention gaps)
-- -----------------------------------------------------------------------------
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
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_skill_gaps_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_skill_gaps_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_skill_gaps_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE CASCADE,
  INDEX `idx_skill_gaps_user_skill` (`user_id`, `skill_id`),
  INDEX `idx_skill_gaps_severity` (`gap_severity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. Table: assessments
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_assessments_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_assessments_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  INDEX `idx_assessments_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 8. Table: assessment_questions
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_questions_assessment` FOREIGN KEY (`assessment_id`) REFERENCES `assessments` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_questions_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE SET NULL,
  INDEX `idx_questions_assessment` (`assessment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 9. Table: assessment_results
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_results_assessment` FOREIGN KEY (`assessment_id`) REFERENCES `assessments` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_results_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_results_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_results_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE CASCADE,
  INDEX `idx_results_assessment` (`assessment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 10. Table: recovery_plans
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_plans_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_plans_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  INDEX `idx_plans_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 11. Table: recovery_exercises
-- -----------------------------------------------------------------------------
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
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_exercises_plan` FOREIGN KEY (`recovery_plan_id`) REFERENCES `recovery_plans` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_exercises_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE SET NULL,
  INDEX `idx_exercises_plan` (`recovery_plan_id`),
  INDEX `idx_exercises_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- SEED DATA: Default Student Profile & Foundational Skills Taxonomy
-- =============================================================================

INSERT INTO `users` (`id`, `name`, `email`, `target_role`) VALUES
(1, 'Alex Morgan', 'alex.morgan@student.edu', 'Full Stack Software Engineer')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

INSERT INTO `skills` (`id`, `name`, `category`, `difficulty`, `description`) VALUES
(1, 'RESTful API Design', 'Backend Architecture', 'INTERMEDIATE', 'Designing resource-oriented REST endpoints, HTTP status codes, and request validation.'),
(2, 'Request Validation & Error Handling', 'Backend Architecture', 'BEGINNER', 'Validating request bodies, path variables, and crafting structured error responses.'),
(3, 'Spring Boot Dependency Injection', 'Frameworks', 'INTERMEDIATE', 'Inversion of Control (IoC), Spring Beans, and configuration annotations.'),
(4, 'Relational Schema Design & Indexing', 'Database', 'INTERMEDIATE', 'Designing normalized 3NF schemas, foreign keys, and B-Tree indexes.'),
(5, 'Business Logic Separation', 'Software Engineering', 'INTERMEDIATE', 'Decoupling business logic from presentation and database access layers.'),
(6, 'Transaction Management', 'Database & ORM', 'ADVANCED', 'Handling atomic database operations, ACID properties, and rollback policies.'),
(7, 'ORM Entity Relationships', 'Database & ORM', 'INTERMEDIATE', 'Modeling One-to-Many, Many-to-Many associations, lazy loading, and cascade rules.'),
(8, 'SQL & Query Optimization', 'Database & ORM', 'ADVANCED', 'Writing efficient indexes, avoiding N+1 query problems, and aggregate queries.'),
(9, 'JWT Authentication & Token Lifecycle', 'Security', 'ADVANCED', 'Token generation, signature verification, expiration handling, and refresh strategies.'),
(10, 'Role-Based Access Control (RBAC)', 'Security', 'INTERMEDIATE', 'Securing endpoints using roles, authorities, and interceptor filters.'),
(11, 'Component Architecture & State', 'Frontend', 'INTERMEDIATE', 'Managing reactive UI states, component communication, and re-rendering cycles.'),
(12, 'Asynchronous HTTP & Reactive Streams', 'Frontend', 'INTERMEDIATE', 'Consuming backend REST APIs, handling loading/error states, and RxJS / Promises.'),
(13, 'Angular Reactive Forms & Routing', 'Frontend', 'INTERMEDIATE', 'Client-side routing with guards and typed reactive form validation.')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);
