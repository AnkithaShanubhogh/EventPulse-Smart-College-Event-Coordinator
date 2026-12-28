package com.eventpulse.service;

import com.eventpulse.exception.InvalidLoginException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Admin;
import com.eventpulse.model.Person;
import com.eventpulse.model.Role;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AdminRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.security.Session;
import com.eventpulse.util.PasswordUtil;

import java.util.Optional;

/**
 * Authentication for both real roles. Successful sign-in publishes a
 * {@link Session} to the service layer, which then authorizes every sensitive
 * operation. Passwords are verified against salted PBKDF2 hashes.
 */
public class AuthService {

    private final AdminRepository admins;
    private final StudentRepository students;
    private Admin currentAdmin;
    private Student currentStudent;

    public AuthService(AdminRepository admins) {
        this(admins, null);
    }

    public AuthService(AdminRepository admins, StudentRepository students) {
        this.admins = admins;
        this.students = students;
    }

    /** Administrator sign-in. Kept as the original API for existing callers. */
    public Admin login(String username, char[] password) throws InvalidLoginException {
        return loginAdmin(username, password);
    }

    public Admin loginAdmin(String username, char[] password) throws InvalidLoginException {
        if (username == null || username.isBlank()) {
            throw new InvalidLoginException("Username is required.");
        }
        if (password == null || password.length == 0) {
            throw new InvalidLoginException("Password is required.");
        }

        Admin admin = admins.findByUsername(username)
                .orElseThrow(() -> new InvalidLoginException("Invalid username or password."));

        boolean valid = PasswordUtil.verify(new String(password), admin.getSalt(),
                admin.getPasswordHash(), admin.getIterations());
        if (!valid) {
            awaitConstantDelay();
            throw new InvalidLoginException("Invalid username or password.");
        }

        currentAdmin = admin;
        currentStudent = null;
        AccessControl.set(Session.forPerson(admin, admin.getId(), admin.getUsername(), admin.getUsername()));
        return admin;
    }

    public Student loginStudent(String usn, char[] password) throws InvalidLoginException {
        if (students == null) {
            throw new InvalidLoginException("Student sign-in is not available.");
        }
        if (usn == null || usn.isBlank()) {
            throw new InvalidLoginException("USN is required.");
        }
        if (password == null || password.length == 0) {
            throw new InvalidLoginException("Password is required.");
        }

        Student student = students.findByUsn(usn.trim())
                .orElseThrow(() -> new InvalidLoginException("Invalid USN or password."));
        if (!student.hasPassword()) {
            throw new InvalidLoginException("This student has not created a portal password yet. "
                    + "Use Create student account first.");
        }

        boolean valid = PasswordUtil.verify(new String(password), student.getSalt(),
                student.getPasswordHash(), student.getIterations());
        if (!valid) {
            awaitConstantDelay();
            throw new InvalidLoginException("Invalid USN or password.");
        }

        currentStudent = student;
        currentAdmin = null;
        AccessControl.set(Session.forPerson(student, student.getId(), student.getName(), student.getUsn()));
        return student;
    }

    /** Administrator password change, verified against the current password. */
    public void changeAdminPassword(char[] currentPassword, char[] newPassword, char[] confirmPassword)
            throws ValidationException, InvalidLoginException {
        AccessControl.requireAdmin();
        Admin admin = currentAdmin != null ? currentAdmin
                : admins.findByUsername(AccessControl.current().loginName()).orElse(null);
        if (admin == null) {
            throw new InvalidLoginException("The administrator account could not be found.");
        }
        String current = new String(currentPassword == null ? new char[0] : currentPassword);
        if (!PasswordUtil.verify(current, admin.getSalt(), admin.getPasswordHash(), admin.getIterations())) {
            throw new InvalidLoginException("Your current password is incorrect.");
        }
        String next = new String(newPassword == null ? new char[0] : newPassword);
        String confirm = new String(confirmPassword == null ? new char[0] : confirmPassword);
        if (next.length() < 8) {
            throw new ValidationException("New password must be at least 8 characters long.");
        }
        if (!next.equals(confirm)) {
            throw new ValidationException("New password and confirmation do not match.");
        }

        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        Admin updated = new Admin(admin.getId(), admin.getUsername(),
                PasswordUtil.hash(next, salt, iterations), salt, iterations);
        admins.save(updated);
        currentAdmin = updated;
    }

    /** Refreshes the session after a student edits their profile. */
    public void refreshStudentSession(Student student) {
        if (student == null) {
            return;
        }
        currentStudent = student;
        if (AccessControl.current().role() == Role.STUDENT) {
            AccessControl.set(Session.forPerson(student, student.getId(), student.getName(), student.getUsn()));
        }
    }

    public void logout() {
        currentAdmin = null;
        currentStudent = null;
        AccessControl.clear();
    }

    public Optional<Admin> currentAdmin() {
        return Optional.ofNullable(currentAdmin);
    }

    public Optional<Student> currentStudent() {
        return Optional.ofNullable(currentStudent);
    }

    public Optional<Person> currentUser() {
        if (currentAdmin != null) {
            return Optional.of(currentAdmin);
        }
        return Optional.ofNullable(currentStudent);
    }

    public Session session() {
        return AccessControl.current();
    }

    public boolean isAuthenticated() {
        return currentAdmin != null || currentStudent != null;
    }

    public boolean isStudent() {
        return currentStudent != null;
    }

    public boolean isAdmin() {
        return currentAdmin != null;
    }

    /**
     * Adds a tiny fixed cost to rejected password checks so timing cannot be
     * used to enumerate valid accounts.
     */
    private static void awaitConstantDelay() {
        try {
            Thread.sleep(60);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
