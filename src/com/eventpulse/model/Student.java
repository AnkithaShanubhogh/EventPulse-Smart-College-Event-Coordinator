package com.eventpulse.model;

/**
 * A student participant. A student is stored once per USN and can be
 * registered for many events. Students may also own a password-protected
 * portal account; the credentials are stored as a salted PBKDF2 hash.
 */
public class Student extends Person {

    private final String usn;
    private String department;
    private int semester;
    private String email;
    private String passwordHash;
    private String salt;
    private int iterations;

    /** Creates a student record that is not yet allowed to sign in. */
    public Student(String id, String usn, String name, String department, int semester, String email) {
        this(id, usn, name, department, semester, email, "", "", 0);
    }

    public Student(String id, String usn, String name, String department, int semester, String email,
                   String passwordHash, String salt, int iterations) {
        super(id, name);
        this.usn = usn;
        this.department = department;
        this.semester = semester;
        this.email = email == null ? "" : email;
        this.passwordHash = passwordHash == null ? "" : passwordHash;
        this.salt = salt == null ? "" : salt;
        this.iterations = Math.max(0, iterations);
    }

    public String getUsn() {
        return usn;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash == null ? "" : passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt == null ? "" : salt;
    }

    public int getIterations() {
        return iterations;
    }

    public void setIterations(int iterations) {
        this.iterations = Math.max(0, iterations);
    }

    /** True when this student has a password and can use the student portal. */
    public boolean hasPassword() {
        return !passwordHash.isBlank() && !salt.isBlank() && iterations > 0;
    }

    @Override
    public String getRole() {
        return "Student";
    }
}
