package com.eventpulse.repository;

import com.eventpulse.model.Student;

import java.util.Optional;

public interface StudentRepository extends Repository<Student> {

    Optional<Student> findById(String studentId);

    Optional<Student> findByUsn(String usn);
}
