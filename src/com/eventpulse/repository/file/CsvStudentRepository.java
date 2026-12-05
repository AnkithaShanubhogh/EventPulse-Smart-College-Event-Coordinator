package com.eventpulse.repository.file;

import com.eventpulse.model.Student;
import com.eventpulse.repository.StudentRepository;

import java.nio.file.Path;
import java.util.Optional;

public class CsvStudentRepository extends AbstractCsvRepository<Student> implements StudentRepository {

    public CsvStudentRepository(Path dataDir) {
        super(dataDir, "students.csv", "STU",
                "student_id", "usn", "name", "department", "semester", "email",
                "password_hash", "salt", "iterations");
    }

    @Override
    public Optional<Student> findById(String studentId) {
        return findAll().stream().filter(s -> s.getId().equals(studentId)).findFirst();
    }

    @Override
    public Optional<Student> findByUsn(String usn) {
        return findAll().stream().filter(s -> s.getUsn().equalsIgnoreCase(usn)).findFirst();
    }

    @Override
    protected Student fromRow(String[] row) {
        return new Student(
                cell(row, 0),
                cell(row, 1),
                cell(row, 2),
                cell(row, 3),
                intCell(row, 4),
                cell(row, 5),
                cell(row, 6),
                cell(row, 7),
                optionalIntCell(row, 8));
    }

    @Override
    protected String[] toRow(Student s) {
        return new String[]{
                s.getId(),
                s.getUsn(),
                s.getName(),
                s.getDepartment(),
                String.valueOf(s.getSemester()),
                s.getEmail(),
                s.getPasswordHash(),
                s.getSalt(),
                String.valueOf(s.getIterations())
        };
    }

    @Override
    protected String idOf(Student item) {
        return item.getId();
    }

    private static int optionalIntCell(String[] row, int index) {
        String value = index < row.length ? row[index].trim() : "";
        if (value.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
