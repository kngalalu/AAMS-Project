CREATE DATABASE IF NOT EXISTS aams_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aams_db;

CREATE TABLE Role (
 role_id INT AUTO_INCREMENT PRIMARY KEY,
 role_name VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB;
INSERT IGNORE INTO Role(role_name) VALUES ('STUDENT'),('LECTURER'),('ADMINISTRATOR');

CREATE TABLE `User` (
 user_id INT AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(80) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 role_id INT NOT NULL,
 CONSTRAINT fk_user_role FOREIGN KEY(role_id) REFERENCES Role(role_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE Student (
 student_id INT AUTO_INCREMENT PRIMARY KEY,
 student_number VARCHAR(20) NOT NULL UNIQUE,
 first_name VARCHAR(80) NOT NULL,
 last_name VARCHAR(80) NOT NULL,
 email VARCHAR(160) NOT NULL UNIQUE,
 user_id INT NOT NULL UNIQUE,
 CONSTRAINT fk_student_user FOREIGN KEY(user_id) REFERENCES `User`(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Lecturer (
 staff_id INT AUTO_INCREMENT PRIMARY KEY,
 staff_number VARCHAR(20) NOT NULL UNIQUE,
 first_name VARCHAR(80) NOT NULL,
 last_name VARCHAR(80) NOT NULL,
 email VARCHAR(160) NOT NULL UNIQUE,
 department VARCHAR(120) NOT NULL,
 user_id INT NOT NULL UNIQUE,
 CONSTRAINT fk_lecturer_user FOREIGN KEY(user_id) REFERENCES `User`(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Administrator (
 admin_id INT AUTO_INCREMENT PRIMARY KEY,
 user_id INT NOT NULL UNIQUE,
 CONSTRAINT fk_admin_user FOREIGN KEY(user_id) REFERENCES `User`(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Course (
 course_id INT AUTO_INCREMENT PRIMARY KEY,
 course_code VARCHAR(30) NOT NULL UNIQUE,
 course_name VARCHAR(160) NOT NULL,
 credits INT NOT NULL,
 staff_id INT NULL,
 CONSTRAINT ck_course_credits CHECK (credits > 0),
 CONSTRAINT fk_course_lecturer FOREIGN KEY(staff_id) REFERENCES Lecturer(staff_id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE Semester (
 semester_id INT AUTO_INCREMENT PRIMARY KEY,
 `year` INT NOT NULL,
 term VARCHAR(30) NOT NULL,
 status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
 CONSTRAINT uq_semester_year_term UNIQUE(`year`,term),
 CONSTRAINT ck_semester_status CHECK (status IN ('PLANNED','ACTIVE','CLOSED'))
) ENGINE=InnoDB;

CREATE TABLE Enrolment (
 enrolment_id INT AUTO_INCREMENT PRIMARY KEY,
 student_id INT NOT NULL,
 course_id INT NOT NULL,
 semester_id INT NOT NULL,
 status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
 grade DECIMAL(5,2) NULL,
 CONSTRAINT uq_enrolment UNIQUE(student_id,course_id,semester_id),
 CONSTRAINT ck_enrolment_grade CHECK (grade IS NULL OR grade BETWEEN 0 AND 100),
 CONSTRAINT ck_enrolment_status CHECK (status IN ('REGISTERED','COMPLETED','CANCELLED')),
 CONSTRAINT fk_enrolment_student FOREIGN KEY(student_id) REFERENCES Student(student_id),
 CONSTRAINT fk_enrolment_course FOREIGN KEY(course_id) REFERENCES Course(course_id),
 CONSTRAINT fk_enrolment_semester FOREIGN KEY(semester_id) REFERENCES Semester(semester_id)
) ENGINE=InnoDB;

CREATE TABLE AuditLog (
 audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id INT NULL,
 action VARCHAR(100) NOT NULL,
 table_name VARCHAR(100) NULL,
 record_id BIGINT NULL,
 old_value TEXT NULL,
 new_value TEXT NULL,
 event_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 success BOOLEAN NOT NULL,
 CONSTRAINT fk_audit_user FOREIGN KEY(user_id) REFERENCES `User`(user_id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX idx_user_username ON `User`(username);
CREATE INDEX idx_student_email ON Student(email);
CREATE INDEX idx_enrolment_lookup ON Enrolment(student_id, course_id, semester_id);
CREATE INDEX idx_audit_time ON AuditLog(event_time);