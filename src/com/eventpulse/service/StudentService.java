package com.eventpulse.service;

import com.eventpulse.exception.AccessDeniedException;
import com.eventpulse.exception.InvalidLoginException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Student;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.StudentSignup;
import com.eventpulse.util.PasswordUtil;
import com.eventpulse.util.Validation;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Student account registration, profile maintenance and password changes. */
public class StudentService {

    private final StudentRepository students;

    public StudentService(StudentRepository students) {
        this.students = students;
    }

    /**
     * Creates a portal account (or claims a seeded participant record that has
     * no password yet). USNs are unique and passwords are never stored in plain
     * text.
     */
    public Student signup(StudentSignup input) throws ValidationException, InvalidLoginException {
        String usn = Validation.requireUsn(input.usn());
        String name = Validation.requireText(input.name(), "Full name", 2, 80);
        String department = Validation.requireText(input.department(), "Department", 1, 40);
        int semester = Validation.requireSemester(input.semester());
        String email = Validation.requireEmail(input.email());
        String password = new String(input.password() == null ? new char[0] : input.password());
        String confirm = new String(input.confirmPassword() == null ? new char[0] : input.confirmPassword());

        if (password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (!password.equals(confirm)) {
            throw new ValidationException("Password and confirmation do not match.");
        }

        Optional<Student> existing = students.findByUsn(usn);
        if (existing.isPresent() && existing.get().hasPassword()) {
            throw new InvalidLoginException("An account already exists for " + usn + ". Please sign in instead.");
        }

        Student student = existing.orElseGet(() -> new Student(students.nextId(), usn, name,
                department, semester, email));
        student.setName(name);
        student.setDepartment(department);
        student.setSemester(semester);
        student.setEmail(email);

        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        student.setSalt(salt);
        student.setIterations(iterations);
        student.setPasswordHash(PasswordUtil.hash(password, salt, iterations));
        students.save(student);
        return student;
    }

    /** Updates the signed-in student's own profile details. */
    public Student updateProfile(String studentId, String name, String department, int semester, String email)
            throws ValidationException {
        AccessControl.requireSelf(studentId);
        Student student = requireById(studentId);
        student.setName(Validation.requireText(name, "Full name", 2, 80));
        student.setDepartment(Validation.requireText(department, "Department", 1, 40));
        student.setSemester(Validation.requireSemester(semester));
        student.setEmail(Validation.requireEmail(email));
        students.save(student);
        return student;
    }

    /** Changes the signed-in student's password after re-verifying the old one. */
    public void changePassword(String studentId, char[] currentPassword, char[] newPassword, char[] confirmPassword)
            throws ValidationException, InvalidLoginException {
        AccessControl.requireSelf(studentId);
        Student student = requireById(studentId);
        String current = new String(currentPassword == null ? new char[0] : currentPassword);
        String next = new String(newPassword == null ? new char[0] : newPassword);
        String confirm = new String(confirmPassword == null ? new char[0] : confirmPassword);

        if (!student.hasPassword() || !PasswordUtil.verify(current, student.getSalt(),
                student.getPasswordHash(), student.getIterations())) {
            throw new InvalidLoginException("Your current password is incorrect.");
        }
        validateNewPassword(next, confirm);

        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        student.setSalt(salt);
        student.setIterations(iterations);
        student.setPasswordHash(PasswordUtil.hash(next, salt, iterations));
        students.save(student);
    }

    /** Resets a student's password (administrator action). */
    public Student resetPassword(String studentId, char[] newPassword)
            throws ValidationException {
        AccessControl.requireAdmin();
        String next = new String(newPassword == null ? new char[0] : newPassword);
        validateNewPassword(next, next);
        Student student = requireById(studentId);
        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        student.setSalt(salt);
        student.setIterations(iterations);
        student.setPasswordHash(PasswordUtil.hash(next, salt, iterations));
        students.save(student);
        return student;
    }

    public List<Student> listStudents() {
        AccessControl.requireAdmin();
        return students.findAll().stream()
                .sorted(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Optional<Student> findByUsn(String usn) {
        if (usn == null || usn.isBlank()) {
            return Optional.empty();
        }
        return students.findByUsn(usn);
    }

    /** Administrator view of a single student record. */
    public java.util.Optional<Student> findById(String studentId) {
        AccessControl.requireAdmin();
        if (studentId == null || studentId.isBlank()) {
            return java.util.Optional.empty();
        }
        return students.findById(studentId);
    }

    /**
     * Self-service password recovery for the student portal. The USN and the
     * email already on the student record must both match before the password
     * can be replaced. No email is sent; this is a local desktop application.
     */
    public Student resetPasswordWithEmail(String usn, String email, char[] newPassword, char[] confirmPassword)
            throws ValidationException, InvalidLoginException {
        String normalisedUsn = Validation.requireUsn(usn);
        Student student = students.findByUsn(normalisedUsn)
                .orElseThrow(() -> new InvalidLoginException(
                        "The USN and registered email do not match our records."));
        String storedEmail = student.getEmail() == null ? "" : student.getEmail().trim();
        String suppliedEmail = email == null ? "" : email.trim();
        if (!student.hasPassword() || storedEmail.isEmpty()
                || !storedEmail.equalsIgnoreCase(suppliedEmail)) {
            throw new InvalidLoginException("The USN and registered email do not match our records.");
        }

        String next = new String(newPassword == null ? new char[0] : newPassword);
        String confirm = new String(confirmPassword == null ? new char[0] : confirmPassword);
        validateNewPassword(next, confirm);

        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        student.setSalt(salt);
        student.setIterations(iterations);
        student.setPasswordHash(PasswordUtil.hash(next, salt, iterations));
        students.save(student);
        return student;
    }

    public Student requireById(String studentId) {
        return students.findById(studentId)
                .orElseThrow(() -> new AccessDeniedException("The signed-in student record no longer exists."));
    }

    private static void validateNewPassword(String password, String confirm) throws ValidationException {
        if (password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (!password.equals(confirm)) {
            throw new ValidationException("Password and confirmation do not match.");
        }
    }
}
