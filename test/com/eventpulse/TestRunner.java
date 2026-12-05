package com.eventpulse;

import com.eventpulse.exception.AccessDeniedException;
import com.eventpulse.exception.DuplicateRegistrationException;
import com.eventpulse.exception.EventFullException;
import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.InvalidLoginException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Role;
import com.eventpulse.model.Student;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.ParticipantService;
import com.eventpulse.service.ReportExporter;
import com.eventpulse.service.dto.DashboardStats;
import com.eventpulse.service.dto.EventInput;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentInput;
import com.eventpulse.service.dto.StudentSignup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Console regression suite. Runs every test case from docs/TEST_CASES.md
 * against a throw-away data directory, so no real data is touched.
 *
 * Run with: test.bat
 */
public final class TestRunner {

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    private TestRunner() {
    }

    public static void main(String[] args) {
        System.out.println("EventPulse automated test suite");
        System.out.println("================================");

        run("TC01", "Administrator login accepts correct credentials and rejects wrong ones", TestRunner::tc01Login);
        run("TC02", "Event form validation rejects blank names, past dates and bad capacity", TestRunner::tc02EventValidation);
        run("TC03", "Duplicate event name on the same date is rejected", TestRunner::tc03DuplicateEvent);
        run("TC04", "Registration stores the student and blocks a duplicate", TestRunner::tc04RegisterAndDuplicate);
        run("TC05", "Capacity limit is enforced and seats are reported correctly", TestRunner::tc05Capacity);
        run("TC06", "Registration is blocked for cancelled and completed events", TestRunner::tc06ClosedEvents);
        run("TC07", "Cancelling a registration frees the seat, removes attendance and can be reactivated", TestRunner::tc07Cancellation);
        run("TC08", "Attendance can be marked, changed and applied to everyone", TestRunner::tc08Attendance);
        run("TC09", "Participant search filters correctly and recursive USN search finds the index", TestRunner::tc09SearchAndRecursion);
        run("TC10", "Dashboard totals, CSV export and reload from disk are consistent", TestRunner::tc10ReportsAndPersistence);
        run("TC11", "Student signup and login publish a real STUDENT role", TestRunner::tc11StudentAccounts);
        run("TC12", "Student self-service registration and ownership are enforced", TestRunner::tc12StudentSelfService);
        run("TC13", "Password change and administrator reset follow the credential rules", TestRunner::tc13PasswordLifecycle);
        run("TC14", "Student overview and admin analytics reflect live activity", TestRunner::tc14Analytics);

        System.out.println();
        System.out.println("-----------------------------------------------");
        System.out.printf("Result: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.out.println();
            for (String failure : failures) {
                System.out.println("  FAILED " + failure);
            }
            System.exit(1);
        }
    }

    // ---------------------------------------------------------------- TC01

    private static void tc01Login(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);

        context.authService.login("admin", "admin123".toCharArray());
        check(context.authService.isAuthenticated(), "valid login should authenticate the admin");

        context.authService.logout();
        check(!context.authService.isAuthenticated(), "logout should clear the session");

        expectThrows(InvalidLoginException.class,
                () -> context.authService.login("admin", "wrong-password".toCharArray()),
                "wrong password should be rejected");
        expectThrows(InvalidLoginException.class,
                () -> context.authService.login("nobody", "admin123".toCharArray()),
                "unknown username should be rejected");
        expectThrows(InvalidLoginException.class,
                () -> context.authService.login("", "admin123".toCharArray()),
                "blank username should be rejected");
    }

    // ---------------------------------------------------------------- TC02

    private static void tc02EventValidation(Path dir) throws Exception {
        AppContext context = newContext(dir);

        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("", "Technical", LocalDate.now().plusDays(5),
                        "Hall A", 50, EventStatus.UPCOMING)),
                "blank event name should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.eventService.createEvent(event("Past Fest", "Technical", LocalDate.now().minusDays(1),
                        "Hall A", 50, EventStatus.UPCOMING)),
                "upcoming event in the past should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("Zero Capacity", "General", LocalDate.now().plusDays(5),
                        "Hall A", 0, EventStatus.UPCOMING)),
                "zero capacity should be rejected");

        Event created = context.eventService.createEvent(event("Hack Day", "Technical",
                LocalDate.now().plusDays(5), "Lab 1", 40, EventStatus.UPCOMING));
        check(created.getEventId().startsWith("EVT-"), "event should receive a readable EVT id");
        check("Hack Day".equals(created.getEventName()), "event name should be stored");
        check(context.eventService.listEvents().size() == 1, "only one valid event should exist");
    }

    // ---------------------------------------------------------------- TC03

    private static void tc03DuplicateEvent(Path dir) throws Exception {
        AppContext context = newContext(dir);
        LocalDate date = LocalDate.now().plusDays(10);

        context.eventService.createEvent(event("TechFusion", "Technical", date, "Main Hall", 100,
                EventStatus.UPCOMING));
        expectThrows(InvalidEventException.class,
                () -> context.eventService.createEvent(event("techfusion", "Cultural", date, "Open Air",
                        80, EventStatus.UPCOMING)),
                "same name on same date should be rejected regardless of case");

        Event another = context.eventService.createEvent(event("TechFusion", "Technical", date.plusDays(1),
                "Main Hall", 100, EventStatus.UPCOMING));
        check(another != null, "same name on a different date should be allowed");
    }

    // ---------------------------------------------------------------- TC04

    private static void tc04RegisterAndDuplicate(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Code Sprint", "Technical",
                LocalDate.now().plusDays(9), "CS Lab", 30, EventStatus.UPCOMING));

        StudentInput student = new StudentInput("1ab21cs001", "Ananya Rao", "CSE", 5, "ananya@college.edu");
        Registration first = context.registrationService.register(student, event.getEventId());

        check(first.isConfirmed(), "new registration should be confirmed");
        check(first.getStudentId().startsWith("STU-"), "student should be created with a STU id");
        check(first.getRegistrationId().startsWith("REG-"), "registration should have a REG id");
        check(context.studentRepository.findByUsn("1AB21CS001").isPresent(),
                "USN should be stored in upper case");
        check(context.registrationService.confirmedCount(event.getEventId()) == 1,
                "confirmed count should be one");
        check(context.registrationService.availableSeats(event.getEventId()) == 29,
                "one seat should be consumed");

        expectThrows(DuplicateRegistrationException.class,
                () -> context.registrationService.register(student, event.getEventId()),
                "the same student must not register twice for one event");
    }

    // ---------------------------------------------------------------- TC05

    private static void tc05Capacity(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Tiny Workshop", "Workshop",
                LocalDate.now().plusDays(7), "Room 12", 2, EventStatus.UPCOMING));

        context.registrationService.register(student("1AB21CS001", "Student One"), event.getEventId());
        context.registrationService.register(student("1AB21CS002", "Student Two"), event.getEventId());

        check(context.registrationService.availableSeats(event.getEventId()) == 0,
                "a full event should report zero seats left");

        expectThrows(EventFullException.class,
                () -> context.registrationService.register(student("1AB21CS003", "Student Three"),
                        event.getEventId()),
                "registration beyond capacity should fail");

        check(context.registrationService.confirmedCount(event.getEventId()) == 2,
                "the rejected student must not be stored as confirmed");
    }

    // ---------------------------------------------------------------- TC06

    private static void tc06ClosedEvents(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event cancelled = context.eventService.createEvent(event("Cancelled Fest", "Cultural",
                LocalDate.now().plusDays(8), "Open Air", 100, EventStatus.UPCOMING));
        context.eventService.cancelEvent(cancelled.getEventId());

        expectThrows(InvalidEventException.class,
                () -> context.registrationService.register(student("1AB21CS010", "Blocked Student"),
                        cancelled.getEventId()),
                "cancelled event must reject registrations");

        Event completed = context.eventService.createEvent(event("Finished Quiz", "Academic",
                LocalDate.now().minusDays(3), "Seminar Hall", 50, EventStatus.COMPLETED));

        expectThrows(InvalidEventException.class,
                () -> context.registrationService.register(student("1AB21CS011", "Late Student"),
                        completed.getEventId()),
                "completed event must reject registrations");

        check(context.registrationService.confirmedCount(cancelled.getEventId()) == 0
                        && context.registrationService.confirmedCount(completed.getEventId()) == 0,
                "no registration rows should have been created");
    }

    // ---------------------------------------------------------------- TC07

    private static void tc07Cancellation(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Quiz Night", "Academic",
                LocalDate.now().plusDays(2), "Hall 4", 20, EventStatus.UPCOMING));
        Registration registration = context.registrationService.register(
                student("1AB21CS020", "Kiran Rao"), event.getEventId());

        context.attendanceService.mark(registration.getRegistrationId(), AttendanceStatus.PRESENT);
        check(context.attendanceService.presentCount(event.getEventId()) == 1,
                "attendance should be recorded before cancelling");

        context.registrationService.cancelRegistration(registration.getRegistrationId());
        check(!context.registrationService.registrationsForEvent(event.getEventId()).get(0).isConfirmed(),
                "registration should now be cancelled");
        check(context.attendanceRepository.findByRegistrationId(registration.getRegistrationId()).isEmpty(),
                "attendance row should be removed with the registration");
        check(context.registrationService.availableSeats(event.getEventId()) == 20,
                "cancellation should free the seat");

        Registration reactivated = context.registrationService.register(
                student("1AB21CS020", "Kiran Rao"), event.getEventId());
        check(reactivated.getRegistrationId().equals(registration.getRegistrationId()),
                "re-registering should reuse the cancelled row instead of duplicating it");
        check(context.registrationService.confirmedCount(event.getEventId()) == 1,
                "reactivated registration should be confirmed");
    }

    // ---------------------------------------------------------------- TC08

    private static void tc08Attendance(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Sports Day", "Sports",
                LocalDate.now().plusDays(1), "Ground", 50, EventStatus.UPCOMING));

        Registration one = context.registrationService.register(
                student("1AB21CS030", "Meera Nair"), event.getEventId());
        Registration two = context.registrationService.register(
                student("1AB21CS031", "Sanjay Gowda"), event.getEventId());

        check(context.attendanceService.roster(event.getEventId()).size() == 2,
                "roster should list both confirmed participants");
        check(context.attendanceService.roster(event.getEventId()).stream()
                        .allMatch(r -> r.attendanceStatus() == AttendanceStatus.UNMARKED),
                "new participants should start unmarked");

        context.attendanceService.mark(one.getRegistrationId(), AttendanceStatus.PRESENT);
        context.attendanceService.mark(two.getRegistrationId(), AttendanceStatus.ABSENT);
        check(context.attendanceService.presentCount(event.getEventId()) == 1, "one participant is present");
        check(context.attendanceService.absentCount(event.getEventId()) == 1, "one participant is absent");

        context.attendanceService.mark(two.getRegistrationId(), AttendanceStatus.PRESENT);
        check(context.attendanceService.presentCount(event.getEventId()) == 2,
                "changing attendance should update the existing row");
        check(context.attendanceRepository.findAll().size() == 2,
                "changing attendance must not create duplicate rows");

        int changed = context.attendanceService.markAllPresent(event.getEventId());
        check(changed == 0, "mark all present should be a no-op once everyone is present");
    }

    // ---------------------------------------------------------------- TC09

    private static void tc09SearchAndRecursion(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Search Fest", "Technical",
                LocalDate.now().plusDays(6), "Hall 9", 100, EventStatus.UPCOMING));

        context.registrationService.register(new StudentInput("1AB21CS040", "Deepa Shetty", "CSE", 5, ""),
                event.getEventId());
        context.registrationService.register(new StudentInput("1AB21CS041", "Arjun Bhat", "ISE", 3, ""),
                event.getEventId());

        check(context.participantService.search("deepa").size() == 1, "name search should match one row");
        check(context.participantService.search("1AB21CS041", ParticipantService.SearchField.USN).size() == 1,
                "USN search should match one row");
        check(context.participantService.search("nobody").isEmpty(), "unknown query should match nothing");
        check(context.participantService.search("", ParticipantService.SearchField.ANY).size() == 2,
                "blank query should return every participant");

        String[] usns = context.participantService.all().stream()
                .map(ParticipantRow::usn)
                .sorted(Comparator.naturalOrder())
                .toArray(String[]::new);
        check(ParticipantService.recursiveFindUsn(usns, "1AB21CS041") == 1,
                "recursive binary search should find the second USN");
        check(ParticipantService.recursiveFindUsn(usns, "9ZZ99ZZ999") == -1,
                "recursive binary search should return -1 for a missing USN");
    }

    // ---------------------------------------------------------------- TC10

    private static void tc10ReportsAndPersistence(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event completed = context.eventService.createEvent(event("Orientation", "Academic",
                LocalDate.now().plusDays(1), "Seminar Hall", 60, EventStatus.UPCOMING));
        Event upcoming = context.eventService.createEvent(event("TechFusion", "Technical",
                LocalDate.now().plusDays(15), "Main Auditorium", 100, EventStatus.UPCOMING));

        Registration first = context.registrationService.register(
                student("1AB21CS050", "Riya Kamath"), completed.getEventId());
        context.registrationService.register(student("1AB21CS051", "Nikhil Pai"), completed.getEventId());
        context.registrationService.register(student("1AB21CS052", "Sneha Rao"), upcoming.getEventId());

        context.eventService.updateEvent(completed.getEventId(), event("Orientation", "Academic",
                LocalDate.now().minusDays(4), "Seminar Hall", 60, EventStatus.COMPLETED));

        context.attendanceService.mark(first.getRegistrationId(), AttendanceStatus.PRESENT);

        DashboardStats stats = context.reportService.dashboard();
        check(stats.totalEvents() == 2, "dashboard should count two events");
        check(stats.confirmedRegistrations() == 3, "dashboard should count three registrations");
        check(stats.totalCapacity() == 160, "dashboard should total capacity");
        check(stats.availableSeats() == 157, "dashboard should total available seats");
        check(stats.presentCount() == 1, "dashboard should count one present participant");

        List<EventSummary> summaries = context.reportService.eventSummaries();
        EventSummary completedSummary = summaries.stream()
                .filter(s -> s.event().getEventId().equals(completed.getEventId()))
                .findFirst().orElseThrow();
        check(completedSummary.registered() == 2, "completed event should have two registrations");
        check(completedSummary.present() == 1 && completedSummary.unmarked() == 1,
                "completed event attendance breakdown should be 1 present and 1 unmarked");

        Path exportFile = dir.resolve("participants-export.csv");
        ReportExporter.exportParticipants(exportFile, context.reportService.participants(null));
        check(Files.exists(exportFile), "participant CSV should be created");
        List<String> lines = Files.readAllLines(exportFile, StandardCharsets.UTF_8);
        check(lines.size() == 4, "CSV should contain a header plus three participant rows");
        check(lines.get(0).startsWith("Registration ID,Student Name,USN"),
                "CSV header should be readable");
        check(lines.stream().anyMatch(l -> l.contains("Riya Kamath")), "CSV should contain participant names");

        // A second context reads the same CSV files back from disk.
        AppContext reopened = newContext(dir);
        check(reopened.eventRepository.findAll().size() == 2, "events should reload from CSV");
        check(reopened.registrationRepository.findAll().size() == 3,
                "registrations should reload from CSV");
        check(reopened.attendanceRepository.findAll().size() == 1, "attendance should reload from CSV");
        check(reopened.reportService.dashboard().presentCount() == 1,
                "attendance totals should survive a reload");
        check(reopened.participantService.search("1AB21CS052").size() == 1,
                "participant search should work after a reload");
    }

    // ------------------------------------------------------------ utilities

    private static void tc11StudentAccounts(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event guarded = context.eventService.createEvent(event("Guarded Event", "Technical",
                LocalDate.now().plusDays(5), "Main Hall", 10, EventStatus.UPCOMING));

        Student student = context.studentService.signup(new StudentSignup(
                "1ab21cs100", "Aisha Khan", "CSE", 4, "aisha@college.edu",
                "student123".toCharArray(), "student123".toCharArray()));
        check(student.hasPassword(), "signup should create password credentials");
        check(!student.getPasswordHash().contains("student123"),
                "the plain password must never be stored");
        check(context.studentService.listStudents().size() == 1,
                "the new portal account should be listed for administrators");

        context.authService.loginStudent("1ab21cs100", "student123".toCharArray());
        check(context.authService.isStudent(), "student login should authenticate");
        check(AccessControl.current().role() == Role.STUDENT,
                "the published session must carry the STUDENT role");
        check(student.getId().equals(AccessControl.current().accountId()),
                "the session account id must be the student record id");

        expectThrows(AccessDeniedException.class, () -> context.reportService.dashboard(),
                "students must not read admin dashboards");
        expectThrows(AccessDeniedException.class, () -> context.studentService.listStudents(),
                "students must not list every account");
        expectThrows(AccessDeniedException.class,
                () -> context.eventService.createEvent(event("Student Event", "Technical",
                        LocalDate.now().plusDays(6), "Main Hall", 10, EventStatus.UPCOMING)),
                "students must not create events");
        expectThrows(AccessDeniedException.class, () -> context.participantService.all(),
                "students must not read the full participant list");
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.roster(guarded.getEventId()),
                "students must not open an attendance roster");
        expectThrows(InvalidLoginException.class,
                () -> context.authService.loginStudent("1AB21CS100", "wrong-password".toCharArray()),
                "a wrong student password should be rejected");
        expectThrows(InvalidLoginException.class, () -> context.studentService.signup(new StudentSignup(
                        "1AB21CS100", "Aisha Khan", "CSE", 4, "aisha@college.edu",
                        "another123".toCharArray(), "another123".toCharArray())),
                "an existing USN must not be registered twice");
    }

    private static void tc12StudentSelfService(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Robotics Meet", "Technical",
                LocalDate.now().plusDays(12), "Innovation Lab", 25, EventStatus.UPCOMING));

        Student aisha = signupStudent(context, "1AB21CS101", "Aisha Khan");
        Student rohan = signupStudent(context, "1AB21CS102", "Rohan Shetty");

        context.authService.loginStudent(aisha.getUsn(), "student123".toCharArray());
        Registration registration = context.registrationService.registerForStudent(
                aisha.getId(), event.getEventId());
        check(registration.isConfirmed(), "a student should register their own seat");
        check(context.registrationService.availableSeats(event.getEventId()) == 24,
                "the student registration should consume one seat");

        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.registrationsForStudent(rohan.getId()),
                "a student must not read another student's registrations");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.cancelForStudent(rohan.getId(), registration.getRegistrationId()),
                "a student must not cancel another student's seat");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.registerForStudent(rohan.getId(), event.getEventId()),
                "a student must not register a seat for somebody else");

        context.registrationService.cancelForStudent(aisha.getId(), registration.getRegistrationId());
        check(context.registrationService.availableSeats(event.getEventId()) == 25,
                "self-service cancellation should free the seat");
    }

    private static void tc13PasswordLifecycle(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        Student student = signupStudent(context, "1AB21CS103", "Meghana Rao");

        context.authService.loginStudent(student.getUsn(), "student123".toCharArray());
        expectThrows(InvalidLoginException.class,
                () -> context.studentService.changePassword(student.getId(),
                        "wrong-current".toCharArray(), "newpass123".toCharArray(), "newpass123".toCharArray()),
                "the current password must be verified before a change");
        context.studentService.changePassword(student.getId(), "student123".toCharArray(),
                "newpass123".toCharArray(), "newpass123".toCharArray());
        Student edited = context.studentService.updateProfile(student.getId(), "Meghana R Rao",
                "ISE", 5, "meghana.rao@college.edu");
        check("Meghana R Rao".equals(edited.getName()) && "ISE".equals(edited.getDepartment()),
                "a signed-in student should be able to edit their own profile");

        context.authService.logout();
        context.authService.loginStudent(student.getUsn(), "newpass123".toCharArray());
        check(context.authService.isStudent(), "the changed password should work");
        context.authService.logout();
        expectThrows(InvalidLoginException.class,
                () -> context.authService.loginStudent(student.getUsn(), "student123".toCharArray()),
                "the old password should no longer work");

        context.authService.loginAdmin("admin", "admin123".toCharArray());
        context.studentService.resetPassword(student.getId(), "resetpass1".toCharArray());
        context.authService.logout();
        context.authService.loginStudent(student.getUsn(), "resetpass1".toCharArray());
        check(context.authService.isStudent(), "an administrator reset password should work");

        context.authService.logout();
        expectThrows(InvalidLoginException.class,
                () -> context.studentService.resetPasswordWithEmail(student.getUsn(),
                        "wrong@college.edu", "emailpass1".toCharArray(), "emailpass1".toCharArray()),
                "forgot-password must verify the registered email");
        context.studentService.resetPasswordWithEmail(student.getUsn(),
                "meghana.rao@college.edu", "emailpass1".toCharArray(), "emailpass1".toCharArray());
        context.authService.loginStudent(student.getUsn(), "emailpass1".toCharArray());
        check(context.authService.isStudent(), "the email self-service reset should work");
    }

    private static void tc14Analytics(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        Event event = context.eventService.createEvent(event("Data Science Day", "Academic",
                LocalDate.now().plusDays(20), "Seminar Hall", 40, EventStatus.UPCOMING));
        Student student = signupStudent(context, "1AB21CS104", "Nikhil Pai");

        context.authService.loginStudent(student.getUsn(), "student123".toCharArray());
        Registration registration = context.registrationService.registerForStudent(
                student.getId(), event.getEventId());
        context.registrationService.cancelForStudent(student.getId(), registration.getRegistrationId());
        Registration active = context.registrationService.registerForStudent(
                student.getId(), event.getEventId());

        context.authService.loginAdmin("admin", "admin123".toCharArray());
        context.attendanceService.mark(active.getRegistrationId(), AttendanceStatus.PRESENT);

        DashboardStats stats = context.reportService.dashboard();
        check(stats.confirmedRegistrations() == 1, "dashboard should count the confirmed seat");
        check(stats.presentCount() == 1, "dashboard should count the present participant");
        check(context.reportService.recentRegistrations(5).size() == 1,
                "recent registrations should list the newest confirmed row");
        int[] activity = context.reportService.registrationActivity(7);
        check(java.util.Arrays.stream(activity).sum() == 1,
                "the 7-day activity chart should count one registration");
        check(!context.reportService.recentActivity(5).isEmpty(),
                "the activity timeline should contain events");

        context.authService.loginStudent(student.getUsn(), "student123".toCharArray());
        var overview = context.reportService.studentOverview(student.getId());
        check(overview.confirmedRegistrations() == 1, "student overview should count the confirmed seat");
        check(overview.upcomingRegistrations() == 1, "student overview should count the upcoming event");
        check(overview.present() == 1, "student overview should count the present mark");
        check(overview.attendanceRate() == 100.0, "student attendance rate should be 100%");
    }

    private static Student signupStudent(AppContext context, String usn, String name) throws Exception {
        return context.studentService.signup(new StudentSignup(
                usn, name, "CSE", 3, usn.toLowerCase() + "@college.edu",
                "student123".toCharArray(), "student123".toCharArray()));
    }

    private static AppContext newContext(Path dir) throws IOException {
        Files.createDirectories(dir);
        return new AppContext(dir);
    }

    private static EventInput event(String name, String category, LocalDate date, String venue,
                                    int capacity, EventStatus status) {
        return new EventInput(name, category, date, venue, capacity,
                "Automated test event", status);
    }

    private static StudentInput student(String usn, String name) {
        return new StudentInput(usn, name, "CSE", 3, "");
    }

    private static void run(String id, String name, TestBody body) {
        Path dir;
        try {
            dir = Files.createTempDirectory("eventpulse-test-" + id.toLowerCase() + "-");
        } catch (IOException e) {
            failed++;
            failures.add(id + " could not create a temp directory");
            System.out.println("[FAIL] " + id + " - " + name);
            return;
        }

        try {
            body.run(dir);
            passed++;
            System.out.println("[PASS] " + id + " - " + name);
        } catch (Throwable failure) {
            failed++;
            failures.add(id + " - " + name + " :: " + failure);
            System.out.println("[FAIL] " + id + " - " + name);
            System.out.println("       " + failure);
        } finally {
            AccessControl.clear();
            deleteQuietly(dir);
        }
    }

    private static void deleteQuietly(Path dir) {
        try (var paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // Temp files are best-effort cleanup only.
                }
            });
        } catch (IOException ignored) {
            // Temp files are best-effort cleanup only.
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Exception> type, ThrowingRunnable action, String message) {
        try {
            action.run();
        } catch (Exception ex) {
            if (type.isInstance(ex)) {
                return;
            }
            throw new AssertionError(message + " (expected " + type.getSimpleName()
                    + " but got " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + ")");
        }
        throw new AssertionError(message + " (expected " + type.getSimpleName() + " but nothing was thrown)");
    }

    @FunctionalInterface
    private interface TestBody {
        void run(Path dir) throws Exception;
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
