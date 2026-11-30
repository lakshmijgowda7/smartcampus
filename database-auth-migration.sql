USE smart_campus_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(80) NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_username (username),
    UNIQUE KEY uq_users_email (email),
    KEY idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @smart_campus_username_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'username'
);
SET @smart_campus_username_column_sql = IF(
    @smart_campus_username_column_exists = 0,
    'ALTER TABLE users ADD COLUMN username VARCHAR(80) NULL AFTER id',
    'SELECT 1'
);
PREPARE smart_campus_username_column_stmt
    FROM @smart_campus_username_column_sql;
EXECUTE smart_campus_username_column_stmt;
DEALLOCATE PREPARE smart_campus_username_column_stmt;

SET @smart_campus_username_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND index_name = 'uq_users_username'
);
SET @smart_campus_username_index_sql = IF(
    @smart_campus_username_index_exists = 0,
    'CREATE UNIQUE INDEX uq_users_username ON users (username)',
    'SELECT 1'
);
PREPARE smart_campus_username_index_stmt
    FROM @smart_campus_username_index_sql;
EXECUTE smart_campus_username_index_stmt;
DEALLOCATE PREPARE smart_campus_username_index_stmt;

SET @smart_campus_student_section_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'students'
      AND column_name = 'section'
);
SET @smart_campus_student_section_column_sql = IF(
    @smart_campus_student_section_column_exists = 0
    AND EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = DATABASE()
          AND table_name = 'students'
    ),
    'ALTER TABLE students ADD COLUMN section VARCHAR(10) NULL AFTER department',
    'SELECT 1'
);
PREPARE smart_campus_student_section_column_stmt
    FROM @smart_campus_student_section_column_sql;
EXECUTE smart_campus_student_section_column_stmt;
DEALLOCATE PREPARE smart_campus_student_section_column_stmt;

CREATE TABLE IF NOT EXISTS course_faculty_assignments (
    course_id VARCHAR(100) NOT NULL,
    faculty_id VARCHAR(100) NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (course_id, faculty_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS course_student_enrollments (
    course_id VARCHAR(100) NOT NULL,
    student_usn VARCHAR(100) NOT NULL,
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (course_id, student_usn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @smart_campus_legacy_faculty_courses_exists = (
    SELECT COUNT(*)
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name = 'faculty_courses'
);
SET @smart_campus_legacy_faculty_assignments_sql = IF(
    @smart_campus_legacy_faculty_courses_exists > 0,
    'INSERT IGNORE INTO course_faculty_assignments (course_id, faculty_id) '
        'SELECT c.course_code, f.employee_id '
        'FROM faculty_courses fc '
        'JOIN courses c ON c.id = fc.course_id '
        'JOIN faculty f ON f.id = fc.faculty_id',
    'SELECT 1'
);
PREPARE smart_campus_legacy_faculty_assignments_stmt
    FROM @smart_campus_legacy_faculty_assignments_sql;
EXECUTE smart_campus_legacy_faculty_assignments_stmt;
DEALLOCATE PREPARE smart_campus_legacy_faculty_assignments_stmt;
