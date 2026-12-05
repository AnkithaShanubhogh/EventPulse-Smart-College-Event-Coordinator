package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the MySQL tables on first use. The schema mirrors the CSV columns
 * and also enforces the important rules (unique USN, one registration per
 * student/event, one attendance row per registration).
 */
public final class MySqlSchema {

    private static final String[] STATEMENTS = {
            """
            CREATE TABLE IF NOT EXISTS events (
                event_id     VARCHAR(20)  NOT NULL,
                event_name   VARCHAR(80)  NOT NULL,
                category     VARCHAR(40)  NOT NULL,
                event_date   DATE         NOT NULL,
                venue        VARCHAR(80)  NOT NULL,
                description  VARCHAR(500) NOT NULL,
                capacity     INT          NOT NULL,
                status       VARCHAR(20)  NOT NULL,
                PRIMARY KEY (event_id),
                CONSTRAINT uq_events_name_date UNIQUE (event_name, event_date)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """,
            """
            CREATE TABLE IF NOT EXISTS students (
                student_id  VARCHAR(20)  NOT NULL,
                usn         VARCHAR(20)  NOT NULL,
                name        VARCHAR(80)  NOT NULL,
                department    VARCHAR(40)  NOT NULL,
                semester      INT          NOT NULL,
                email         VARCHAR(120) NOT NULL,
                password_hash VARCHAR(255) NULL,
                salt          VARCHAR(255) NULL,
                iterations    INT          NULL,
                PRIMARY KEY (student_id),
                CONSTRAINT uq_students_usn UNIQUE (usn)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """,
            """
            CREATE TABLE IF NOT EXISTS registrations (
                registration_id   VARCHAR(20) NOT NULL,
                student_id        VARCHAR(20) NOT NULL,
                event_id          VARCHAR(20) NOT NULL,
                registration_date DATE        NOT NULL,
                status            VARCHAR(20) NOT NULL,
                PRIMARY KEY (registration_id),
                CONSTRAINT uq_registrations_student_event UNIQUE (student_id, event_id),
                CONSTRAINT fk_registrations_student FOREIGN KEY (student_id)
                    REFERENCES students (student_id) ON DELETE CASCADE,
                CONSTRAINT fk_registrations_event FOREIGN KEY (event_id)
                    REFERENCES events (event_id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """,
            """
            CREATE TABLE IF NOT EXISTS attendance (
                attendance_id   VARCHAR(20) NOT NULL,
                registration_id VARCHAR(20) NOT NULL,
                status          VARCHAR(20) NOT NULL,
                marked_date     DATE        NOT NULL,
                PRIMARY KEY (attendance_id),
                CONSTRAINT uq_attendance_registration UNIQUE (registration_id),
                CONSTRAINT fk_attendance_registration FOREIGN KEY (registration_id)
                    REFERENCES registrations (registration_id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """,
            """
            CREATE TABLE IF NOT EXISTS admins (
                admin_id      VARCHAR(20)  NOT NULL,
                username      VARCHAR(60)  NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                salt          VARCHAR(255) NOT NULL,
                iterations    INT          NOT NULL,
                PRIMARY KEY (admin_id),
                CONSTRAINT uq_admins_username UNIQUE (username)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """
    };

    /** Adds the student-portal credential columns to databases created earlier. */
    private static final String[] MIGRATIONS = {
            "ALTER TABLE students ADD COLUMN password_hash VARCHAR(255) NULL",
            "ALTER TABLE students ADD COLUMN salt VARCHAR(255) NULL",
            "ALTER TABLE students ADD COLUMN iterations INT NULL"
    };

    private MySqlSchema() {
    }

    public static void initialize(DatabaseSettings settings) {
        MySqlConnectionFactory connections = new MySqlConnectionFactory(settings);
        try (Connection connection = connections.open();
             Statement statement = connection.createStatement()) {
            for (String sql : STATEMENTS) {
                statement.executeUpdate(sql);
            }
            for (String sql : MIGRATIONS) {
                try {
                    statement.executeUpdate(sql);
                } catch (SQLException ignored) {
                    // The column already exists; keep the schema backward compatible.
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not create the MySQL schema: " + e.getMessage(), e);
        }
    }
}
