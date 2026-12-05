package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Student;
import com.eventpulse.repository.StudentRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** MySQL implementation of {@link StudentRepository}. */
public class MySqlStudentRepository extends AbstractJdbcRepository<Student> implements StudentRepository {

    public MySqlStudentRepository(MySqlConnectionFactory connections) {
        super(connections, "students", "STU",
                "student_id", "usn", "name", "department", "semester", "email",
                "password_hash", "salt", "iterations");
    }

    @Override
    public Optional<Student> findByUsn(String usn) {
        String sql = "SELECT student_id, usn, name, department, semester, email, "
                + "password_hash, salt, iterations FROM students WHERE usn = ? LIMIT 1";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, usn);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not find a student by USN: " + e.getMessage(), e);
        }
    }

    @Override
    protected Student map(ResultSet row) throws SQLException {
        return new Student(
                row.getString("student_id"),
                row.getString("usn"),
                row.getString("name"),
                row.getString("department"),
                row.getInt("semester"),
                row.getString("email"),
                row.getString("password_hash"),
                row.getString("salt"),
                row.getInt("iterations"));
    }

    @Override
    protected Object[] values(Student student) {
        return new Object[]{
                student.getId(),
                student.getUsn(),
                student.getName(),
                student.getDepartment(),
                student.getSemester(),
                student.getEmail(),
                student.getPasswordHash(),
                student.getSalt(),
                student.getIterations()
        };
    }
}
