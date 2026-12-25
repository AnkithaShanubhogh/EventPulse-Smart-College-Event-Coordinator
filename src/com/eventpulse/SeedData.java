package com.eventpulse;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Admin;
import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.model.RegistrationStatus;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AdminRepository;
import com.eventpulse.repository.file.StorageConfig;
import com.eventpulse.util.PasswordUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * First-run setup: creates the default administrator and a small, realistic
 * demo data set so the dashboard and reports are not empty during a demo.
 */
public final class SeedData {

    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "admin123";
    /** Seeded student portal account. Shown in the README, never on the login screen. */
    public static final String DEFAULT_STUDENT_USN = "1AB21CS001";
    public static final String DEFAULT_STUDENT_PASSWORD = "student123";

    private SeedData() {
    }

    public static void ensureSeeded(AppContext context) {
        ensureAdmin(context.adminRepository);

        if (context.storage == AppContext.Storage.MYSQL) {
            if (context.eventRepository.findAll().isEmpty()) {
                seedDemo(context);
            }
            ensureDemoStudentAccount(context);
            return;
        }

        Path dataDir = context.dataDir == null ? StorageConfig.resolveDataDir() : context.dataDir;
        Path marker = dataDir.resolve(".seeded");
        if (!Files.exists(marker) && context.eventRepository.findAll().isEmpty()) {
            seedDemo(context);
        }
        if (!Files.exists(marker)) {
            try {
                Files.writeString(marker, "EventPulse demo data created on " + LocalDate.now());
            } catch (IOException e) {
                throw new StorageException("Could not write the data marker file.", e);
            }
        }
        ensureDemoStudentAccount(context);
    }

    /** Gives one seeded participant a portal password so the student role can be demonstrated. */
    private static void ensureDemoStudentAccount(AppContext context) {
        context.studentRepository.findByUsn(DEFAULT_STUDENT_USN).ifPresent(student -> {
            if (student.hasPassword()) {
                return;
            }
            String salt = PasswordUtil.newSalt();
            int iterations = PasswordUtil.defaultIterations();
            student.setSalt(salt);
            student.setIterations(iterations);
            student.setPasswordHash(PasswordUtil.hash(DEFAULT_STUDENT_PASSWORD, salt, iterations));
            context.studentRepository.save(student);
        });
    }

    public static void ensureAdmin(AdminRepository admins) {
        if (admins.findByUsername(DEFAULT_USERNAME).isPresent()) {
            return;
        }
        String salt = PasswordUtil.newSalt();
        int iterations = PasswordUtil.defaultIterations();
        String hash = PasswordUtil.hash(DEFAULT_PASSWORD, salt, iterations);
        admins.save(new Admin(admins.nextId(), DEFAULT_USERNAME, hash, salt, iterations));
    }

    private static void seedDemo(AppContext ctx) {
        LocalDate today = LocalDate.now();

        Event techFusion = new Event("EVT-001", "TechFusion 2026", "Technical", today.plusDays(12),
                "Main Auditorium", "Annual technology fest with a hackathon, robotics showcase and paper presentations.",
                120, EventStatus.UPCOMING);
        Event rhythmNights = new Event("EVT-002", "Rhythm Nights", "Cultural", today.plusDays(25),
                "Open Air Theatre", "Music and dance extravaganza featuring student performers from every department.",
                200, EventStatus.UPCOMING);
        Event codeSprint = new Event("EVT-003", "Code Sprint", "Technical", today.plusDays(40),
                "CS Lab Block B", "A 24-hour competitive programming marathon for budding problem solvers.",
                40, EventStatus.UPCOMING);
        Event quiz = new Event("EVT-004", "Orientation Quiz", "Academic", today.minusDays(5),
                "Seminar Hall 2", "Fresher welcome quiz covering campus life, clubs and academic resources.",
                60, EventStatus.COMPLETED);

        ctx.eventRepository.save(techFusion);
        ctx.eventRepository.save(rhythmNights);
        ctx.eventRepository.save(codeSprint);
        ctx.eventRepository.save(quiz);

        Student ananya = new Student("STU-001", "1AB21CS001", "Ananya Rao", "CSE", 5, "ananya.rao@college.edu");
        Student rahul = new Student("STU-002", "1AB21CS014", "Rahul Menon", "CSE", 5, "rahul.menon@college.edu");
        Student priya = new Student("STU-003", "1AB21EC007", "Priya Sharma", "ECE", 3, "priya.sharma@college.edu");
        Student aditya = new Student("STU-004", "1AB22IS032", "Aditya Kulkarni", "ISE", 3, "aditya.k@college.edu");
        Student fatima = new Student("STU-005", "1AB21ME021", "Fatima Sheikh", "Mechanical", 7, "");

        ctx.studentRepository.save(ananya);
        ctx.studentRepository.save(rahul);
        ctx.studentRepository.save(priya);
        ctx.studentRepository.save(aditya);
        ctx.studentRepository.save(fatima);

        saveRegistration(ctx, "REG-001", ananya, techFusion, today.minusDays(2), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-002", rahul, techFusion, today.minusDays(2), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-003", priya, techFusion, today.minusDays(1), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-004", ananya, rhythmNights, today.minusDays(1), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-005", aditya, rhythmNights, today, RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-006", rahul, quiz, today.minusDays(7), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-007", priya, quiz, today.minusDays(7), RegistrationStatus.CONFIRMED);
        saveRegistration(ctx, "REG-008", fatima, quiz, today.minusDays(6), RegistrationStatus.CONFIRMED);

        ctx.attendanceRepository.save(new Attendance("ATT-001", "REG-006",
                AttendanceStatus.PRESENT, today.minusDays(5)));
        ctx.attendanceRepository.save(new Attendance("ATT-002", "REG-007",
                AttendanceStatus.ABSENT, today.minusDays(5)));
        ctx.attendanceRepository.save(new Attendance("ATT-003", "REG-008",
                AttendanceStatus.PRESENT, today.minusDays(5)));
    }

    private static void saveRegistration(AppContext ctx, String id, Student student, Event event,
                                         LocalDate date, RegistrationStatus status) {
        ctx.registrationRepository.save(new Registration(id, student.getId(), event.getEventId(), date, status));
    }
}
