package com.eventpulse;

import com.eventpulse.exception.AccessDeniedException;
import com.eventpulse.exception.DuplicateRegistrationException;
import com.eventpulse.exception.EventFullException;
import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.InvalidLoginException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Admin;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Person;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Role;
import com.eventpulse.model.Student;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.Repository;
import com.eventpulse.repository.file.AbstractCsvRepository;
import com.eventpulse.repository.file.CsvEventRepository;
import com.eventpulse.repository.file.CsvStudentRepository;
import com.eventpulse.repository.mysql.AbstractJdbcRepository;
import com.eventpulse.repository.mysql.MySqlEventRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.security.Session;
import com.eventpulse.service.ParticipantService;
import com.eventpulse.service.ReportExporter;
import com.eventpulse.service.dto.DashboardStats;
import com.eventpulse.service.dto.EventInput;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentInput;
import com.eventpulse.service.dto.StudentSignup;
import com.eventpulse.util.CsvUtil;
import com.eventpulse.util.Validation;

import java.io.IOException;
import java.lang.reflect.Modifier;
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
        run("TC15", "Person references dispatch role() polymorphically and sessions use it", TestRunner::tc15Polymorphism);
        run("TC16", "Generics and the Repository interface allow interchangeable storage", TestRunner::tc16RepositoryAbstraction);
        run("TC17", "Capacity boundaries accept 1 and 10000 and reject 0, -1 and 10001", TestRunner::tc17CapacityBoundaries);
        run("TC18", "Event text fields enforce minimum, maximum and whitespace rules", TestRunner::tc18EventFieldBoundaries);
        run("TC19", "Student signup validates USN, email, semester and password boundaries", TestRunner::tc19StudentValidation);
        run("TC20", "Rejected registration leaves new and existing student records unchanged", TestRunner::tc20RegistrationAtomicity);
        run("TC21", "Attendance and cancellation reject invalid states without corrupting data", TestRunner::tc21AttendanceCancellationGuards);
        run("TC22", "Event update, cancel and delete rules protect registration history", TestRunner::tc22EventLifecycleRules);
        run("TC23", "Date boundaries and event search behave correctly", TestRunner::tc23DateAndEventSearch);
        run("TC24", "Recursive search and participant search handle boundary inputs", TestRunner::tc24SearchBoundaries);
        run("TC25", "CSV round-trip preserves commas, quotes, newlines and Unicode", TestRunner::tc25CsvRoundTrip);
        run("TC26", "USN normalisation blocks duplicate accounts in any letter case", TestRunner::tc26UsnNormalisation);
        run("TC27", "Administrator password change validates current, length and confirmation", TestRunner::tc27AdminPasswordChange);
        run("TC28", "Students are denied every administrator operation and foreign lookups", TestRunner::tc28AuthorizationMatrix);
        run("TC29", "Student profile and password edits enforce boundaries and persistence", TestRunner::tc29ProfileBoundaries);
        run("TC30", "Mixed operations persist across reload and leave no temporary files", TestRunner::tc30PersistenceAndCleanup);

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

    // --------------------------------------------------------------- TC15

    private static void tc15Polymorphism(Path dir) throws Exception {
        check(Modifier.isAbstract(Person.class.getModifiers()), "Person should be an abstract class");
        check(Modifier.isAbstract(Person.class.getMethod("role").getModifiers()),
                "Person.role() should be abstract so every subclass supplies its own role");
        check(Modifier.isFinal(Person.class.getMethod("getRole").getModifiers()),
                "getRole() should be final and derive its label from role()");

        Admin admin = new Admin("ADM-101", "registrar", "hash", "salt", 1000);
        Student student = new Student("STU-101", "1AB21CS901", "Asha Rao", "CSE", 4, "asha@college.edu");

        Person first = admin;
        Person second = student;
        check(first.role() == Role.ADMIN, "Admin should supply Role.ADMIN through a Person reference");
        check(first.getRole().equals("Administrator"), "Admin label should come from Role.ADMIN");
        check(second.role() == Role.STUDENT, "Student should supply Role.STUDENT through a Person reference");
        check(second.getRole().equals("Student"), "Student label should come from Role.STUDENT");

        Person guest = new Person("GST-101", "Guest") {
            @Override
            public Role role() {
                return Role.STUDENT;
            }
        };
        check(guest.getRole().equals("Student"),
                "a brand new Person subclass should inherit the same getRole() behaviour via dispatch");

        Session adminSession = Session.forPerson(first, first.getId(), first.getName(), admin.getUsername());
        Session studentSession = Session.forPerson(second, second.getId(), second.getName(), student.getUsn());
        check(adminSession.isAdmin() && adminSession.role() == Role.ADMIN,
                "Session.forPerson should take the role from the Admin object");
        check(studentSession.isStudent() && studentSession.role() == Role.STUDENT,
                "Session.forPerson should take the role from the Student object");

        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        context.authService.loginAdmin("admin", "admin123".toCharArray());
        check(context.authService.currentAdmin().isPresent(), "currentAdmin() should expose the signed-in Admin");
        check(context.authService.currentUser().map(Person::role).orElse(null) == Role.ADMIN,
                "currentUser() should return the Admin as a Person");
        check(context.authService.currentUser().map(Person::getRole).orElse("").equals("Administrator"),
                "the polymorphic role label should be available from currentUser()");
        check(AccessControl.current().role() == Role.ADMIN, "admin login should publish an ADMIN session");

        Student signup = signupStudent(context, "1AB21CS902", "Bhavya Shetty");
        context.authService.loginStudent(signup.getUsn(), "student123".toCharArray());
        check(context.authService.currentUser().map(Person::role).orElse(null) == Role.STUDENT,
                "currentUser() should return the Student as a Person");
        check(context.authService.currentUser().map(Person::getRole).orElse("").equals("Student"),
                "the role label for a signed-in student should be Student");
        check(AccessControl.current().isStudent(), "student login should publish a STUDENT session");
        check(AccessControl.current().accountId().equals(signup.getId()),
                "the session account id should match the student record");

        signup.setName("Bhavya S Shetty");
        context.authService.refreshStudentSession(signup);
        check(AccessControl.current().displayName().equals("Bhavya S Shetty"),
                "refreshing the student session should keep the STUDENT role and update the display name");
        check(context.authService.currentStudent().isPresent(),
                "currentStudent() should expose the signed-in Student");
        context.authService.logout();
        check(context.authService.currentUser().isEmpty(), "logout should clear currentUser()");
    }

    // --------------------------------------------------------------- TC16

    private static void tc16RepositoryAbstraction(Path dir) throws Exception {
        check(Repository.class.isInterface(), "Repository should be an interface");
        check(Modifier.isAbstract(AbstractCsvRepository.class.getModifiers()),
                "AbstractCsvRepository should be an abstract template class");
        check(Modifier.isAbstract(AbstractJdbcRepository.class.getModifiers()),
                "AbstractJdbcRepository should be an abstract template class");
        check(Repository.class.isAssignableFrom(AbstractCsvRepository.class),
                "the CSV template should implement Repository");
        check(Repository.class.isAssignableFrom(AbstractJdbcRepository.class),
                "the JDBC template should implement Repository");
        check(AbstractCsvRepository.class.isAssignableFrom(CsvEventRepository.class),
                "CsvEventRepository should extend the CSV template");
        check(AbstractJdbcRepository.class.isAssignableFrom(MySqlEventRepository.class),
                "MySqlEventRepository should extend the JDBC template");

        Repository<Event> eventStore = new CsvEventRepository(dir.resolve("repo"));
        check(eventStore.nextId().equals("EVT-001"), "an empty generic repository should start at EVT-001");

        Event first = Event.create("EVT-001", "Interface Day", "Technical", LocalDate.now().plusDays(4),
                "Hall 1", "Saved through Repository<Event>", 30, EventStatus.UPCOMING);
        check(saveAndCount(eventStore, first) == 1, "saving through Repository<Event> should store one row");
        check(eventStore.findAll().get(0).getEventName().equals("Interface Day"),
                "the concrete CSV repository should return the saved Event");

        Event updated = new Event("EVT-001", "Interface Day v2", "Technical", LocalDate.now().plusDays(4),
                "Hall 2", "Replaced", 35, EventStatus.UPCOMING);
        check(saveAndCount(eventStore, updated) == 1, "saving the same id should replace instead of duplicating");
        check(eventStore.findAll().get(0).getEventName().equals("Interface Day v2"),
                "the replacement fields should be visible through the interface");

        Repository<Student> studentStore = new CsvStudentRepository(dir.resolve("repo"));
        Student student = new Student("STU-001", "1AB21CS950", "Generic Student", "CSE", 2, "");
        check(saveAndCount(studentStore, student) == 1,
                "the same generic helper should work for Repository<Student>");
        check(studentStore.findAll().get(0).getUsn().equals("1AB21CS950"), "student rows should round-trip");

        AppContext context = newContext(dir.resolve("context"));
        EventRepository concrete = context.eventRepository;
        Repository<Event> widened = concrete;
        Event viaService = context.eventService.createEvent(event("Repository Wiring", "Technical",
                LocalDate.now().plusDays(6), "Seminar Hall", 20, EventStatus.UPCOMING));
        check(widened.findAll().size() == 1
                        && widened.findAll().get(0).getEventId().equals(viaService.getEventId()),
                "services should persist through the same interface exposed by AppContext");
        check(widened instanceof EventRepository,
                "the widened Repository reference should still be an EventRepository at runtime");
    }

    // --------------------------------------------------------------- TC17

    private static void tc17CapacityBoundaries(Path dir) throws Exception {
        check(Validation.requireCapacity(1) == 1, "capacity 1 should be accepted");
        check(Validation.requireCapacity(10_000) == 10_000, "capacity 10,000 should be accepted");
        expectThrows(ValidationException.class, () -> Validation.requireCapacity(0),
                "capacity 0 should be rejected");
        expectThrows(ValidationException.class, () -> Validation.requireCapacity(-1),
                "a negative capacity should be rejected");
        expectThrows(ValidationException.class, () -> Validation.requireCapacity(10_001),
                "capacity above 10,000 should be rejected");

        AppContext context = newContext(dir);
        LocalDate date = LocalDate.now().plusDays(3);
        Event single = context.eventService.createEvent(event("Single Seat", "Workshop", date, "Room 1", 1,
                EventStatus.UPCOMING));
        check(single.getCapacity() == 1, "a one-seat event should be stored");
        context.registrationService.register(student("1AB21CS170", "First Seat"), single.getEventId());
        expectThrows(EventFullException.class,
                () -> context.registrationService.register(student("1AB21CS171", "Second Seat"),
                        single.getEventId()),
                "the second student should not fit into a one-seat event");
        check(context.registrationService.availableSeats(single.getEventId()) == 0, "no seats should remain");
        check(context.studentRepository.findByUsn("1AB21CS171").isEmpty(),
                "the rejected second student should not be created");

        Event max = context.eventService.createEvent(event("Mega Fest", "Cultural", date.plusDays(1), "Ground",
                10_000, EventStatus.UPCOMING));
        check(max.getCapacity() == 10_000, "a 10,000-seat event should be stored");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("Over Max", "Cultural", date.plusDays(2), "Ground",
                        10_001, EventStatus.UPCOMING)),
                "a 10,001-seat event should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("Negative", "Cultural", date.plusDays(2), "Ground",
                        -5, EventStatus.UPCOMING)),
                "a negative capacity should be rejected");
    }

    // --------------------------------------------------------------- TC18

    private static void tc18EventFieldBoundaries(Path dir) throws Exception {
        AppContext context = newContext(dir);
        LocalDate today = LocalDate.now();

        Event minimal = context.eventService.createEvent(new EventInput("AB", "", today, "A", 1, null, null));
        check(minimal.getEventName().equals("AB"), "a 2-character name should be accepted");
        check(minimal.getCategory().equals("General"), "a blank category should fall back to General");
        check(minimal.getVenue().equals("A"), "a 1-character venue should be accepted");
        check(minimal.getDescription().isEmpty(), "a null description should be stored as empty text");
        check(minimal.getStatus() == EventStatus.UPCOMING, "a null status should default to UPCOMING");
        check(minimal.getEventDate().equals(today), "an upcoming event scheduled today should be accepted");

        String maxName = "N".repeat(80);
        Event full = context.eventService.createEvent(new EventInput("  " + maxName + "  ", "C".repeat(40),
                today.plusDays(1), "V".repeat(80), 10_000, "D".repeat(500), EventStatus.UPCOMING));
        check(full.getEventName().equals(maxName) && full.getEventName().length() == 80,
                "an 80-character name should be accepted after trimming");
        check(full.getVenue().length() == 80, "an 80-character venue should be accepted");
        check(full.getCategory().length() == 40, "a 40-character category should be accepted");
        check(full.getDescription().length() == 500, "a 500-character description should be accepted");

        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("X", "Technical", today.plusDays(2), "Hall", 10,
                        EventStatus.UPCOMING)),
                "a 1-character event name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("X".repeat(81), "Technical", today.plusDays(2),
                        "Hall", 10, EventStatus.UPCOMING)),
                "an 81-character event name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("   ", "Technical", today.plusDays(2), "Hall", 10,
                        EventStatus.UPCOMING)),
                "a whitespace-only event name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("No Venue", "Technical", today.plusDays(2), "   ",
                        10, EventStatus.UPCOMING)),
                "a blank venue should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("Long Venue", "Technical", today.plusDays(2),
                        "V".repeat(81), 10, EventStatus.UPCOMING)),
                "an 81-character venue should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(event("Long Category", "C".repeat(41),
                        today.plusDays(2), "Hall", 10, EventStatus.UPCOMING)),
                "a 41-character category should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(new EventInput("Long Description", "Technical",
                        today.plusDays(2), "Hall", 10, "D".repeat(501), EventStatus.UPCOMING)),
                "a 501-character description should be rejected");
        expectThrows(ValidationException.class,
                () -> context.eventService.createEvent(new EventInput("No Date", "Technical", null,
                        "Hall", 10, "", EventStatus.UPCOMING)),
                "a missing date should be rejected");
        check(context.eventService.listEvents().size() == 2, "invalid event forms must not be stored");
    }

    // --------------------------------------------------------------- TC19

    private static void tc19StudentValidation(Path dir) throws Exception {
        AppContext context = newContext(dir);

        check(Validation.requireUsn("  ab12  ").equals("AB12"), "USN should be trimmed and upper-cased");
        expectThrows(ValidationException.class, () -> Validation.requireUsn("ABC"),
                "a 3-character USN should be rejected");
        expectThrows(ValidationException.class, () -> Validation.requireUsn("A".repeat(21)),
                "a 21-character USN should be rejected");
        expectThrows(ValidationException.class, () -> Validation.requireUsn("1AB21-CS001"),
                "a USN with a hyphen should be rejected");
        expectThrows(ValidationException.class, () -> Validation.requireUsn(null),
                "a null USN should be rejected");
        check(Validation.requireUsn("ABCD").equals("ABCD"), "a 4-character USN should be accepted");
        check(Validation.requireUsn("a".repeat(20)).equals("A".repeat(20)),
                "a 20-character USN should be accepted");

        char[] pass = "student123".toCharArray();
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "A", "CSE", 3,
                        "a@college.edu", pass, pass)),
                "a 1-character name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "A".repeat(81), "CSE", 3,
                        "a@college.edu", pass, pass)),
                "an 81-character name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "  ", 3,
                        "a@college.edu", pass, pass)),
                "a blank department should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name",
                        "D".repeat(41), 3, "a@college.edu", pass, pass)),
                "a 41-character department should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 0,
                        "a@college.edu", pass, pass)),
                "semester 0 should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 9,
                        "a@college.edu", pass, pass)),
                "semester 9 should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 3,
                        "not-an-email", pass, pass)),
                "an email without @ and domain should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 3,
                        "a@b", pass, pass)),
                "an email without a dot in the domain should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 3,
                        "a@college.edu", "short12".toCharArray(), "short12".toCharArray())),
                "a 7-character password should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 3,
                        "a@college.edu", "student123".toCharArray(), "student124".toCharArray())),
                "a mismatched confirmation should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS190", "Valid Name", "CSE", 3,
                        "a@college.edu", null, null)),
                "a missing password should be rejected");
        check(context.studentRepository.findAll().isEmpty(), "no invalid signup should be saved");

        Student four = context.studentService.signup(new StudentSignup("ab12", "Jo", "C", 1,
                "", "12345678".toCharArray(), "12345678".toCharArray()));
        check(four.getUsn().equals("AB12") && four.getEmail().isEmpty(),
                "minimum lengths, semester 1, blank email and an 8-character password should be accepted");
        Student twenty = context.studentService.signup(new StudentSignup("a".repeat(20), "N".repeat(80),
                "D".repeat(40), 8, "long@college.edu", "12345678".toCharArray(), "12345678".toCharArray()));
        check(twenty.getUsn().equals("A".repeat(20)) && twenty.getSemester() == 8
                        && twenty.getName().length() == 80 && twenty.getDepartment().length() == 40,
                "maximum boundaries should be accepted");
        check(context.studentRepository.findAll().size() == 2, "only the two valid signups should be stored");
    }

    // --------------------------------------------------------------- TC20

    private static void tc20RegistrationAtomicity(Path dir) throws Exception {
        AppContext context = newContext(dir);
        LocalDate date = LocalDate.now().plusDays(5);
        Event open = context.eventService.createEvent(event("Open Event", "Technical", date, "Hall 1", 1,
                EventStatus.UPCOMING));
        Event full = context.eventService.createEvent(event("Full Event", "Technical", date.plusDays(1),
                "Hall 2", 1, EventStatus.UPCOMING));

        StudentInput original = new StudentInput("1ab21cs200", "Original Name", "CSE", 3,
                "original@college.edu");
        Registration first = context.registrationService.register(original, open.getEventId());
        Student stored = context.studentRepository.findByUsn("1AB21CS200").orElseThrow();
        check(stored.getName().equals("Original Name"), "the first registration should create the student");

        StudentInput changed = new StudentInput("1AB21CS200", "Changed Name", "ECE", 7, "changed@college.edu");
        expectThrows(DuplicateRegistrationException.class,
                () -> context.registrationService.register(changed, open.getEventId()),
                "a duplicate on the same event should be rejected");
        Student afterDuplicate = context.studentRepository.findByUsn("1AB21CS200").orElseThrow();
        check(afterDuplicate.getId().equals(stored.getId()),
                "the rejected duplicate must not create a new student");
        check(afterDuplicate.getName().equals("Original Name")
                        && afterDuplicate.getDepartment().equals("CSE")
                        && afterDuplicate.getSemester() == 3
                        && afterDuplicate.getEmail().equals("original@college.edu"),
                "a rejected duplicate must not overwrite the existing student's details");

        context.registrationService.register(student("1AB21CS201", "Seat Holder"), full.getEventId());
        expectThrows(EventFullException.class,
                () -> context.registrationService.register(student("1AB21CS202", "Turned Away"),
                        full.getEventId()),
                "a new student should be rejected when the event is full");
        check(context.studentRepository.findByUsn("1AB21CS202").isEmpty(),
                "a student created only for a rejected full-event registration must not be stored");

        expectThrows(EventFullException.class,
                () -> context.registrationService.register(changed, full.getEventId()),
                "an existing student must also be rejected when the event is full");
        Student afterFull = context.studentRepository.findByUsn("1AB21CS200").orElseThrow();
        check(afterFull.getName().equals("Original Name") && afterFull.getDepartment().equals("CSE")
                        && afterFull.getSemester() == 3
                        && afterFull.getEmail().equals("original@college.edu"),
                "a full-event rejection must not overwrite the existing student's details");
        check(context.studentRepository.findAll().size() == 2,
                "only the two successfully registered students should exist");
        check(context.registrationService.registrationsForEvent(open.getEventId()).size() == 1
                        && first.isConfirmed(),
                "the open event should still have exactly one confirmed registration");
    }

    // --------------------------------------------------------------- TC21

    private static void tc21AttendanceCancellationGuards(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Guard Event", "Technical",
                LocalDate.now().plusDays(7), "Hall 3", 20, EventStatus.UPCOMING));
        Registration first = context.registrationService.register(student("1AB21CS210", "Asha"),
                event.getEventId());
        Registration second = context.registrationService.register(student("1AB21CS211", "Bharat"),
                event.getEventId());
        Registration third = context.registrationService.register(student("1AB21CS212", "Chetan"),
                event.getEventId());

        expectThrows(ValidationException.class,
                () -> context.attendanceService.mark(first.getRegistrationId(), AttendanceStatus.UNMARKED),
                "UNMARKED cannot be persisted as attendance");
        expectThrows(ValidationException.class,
                () -> context.attendanceService.mark(first.getRegistrationId(), null),
                "a null attendance status should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.attendanceService.mark("REG-999", AttendanceStatus.PRESENT),
                "attendance for an unknown registration should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.attendanceService.roster("EVT-999"),
                "a roster for an unknown event should be rejected");
        check(context.attendanceRepository.findAll().isEmpty(), "no invalid attendance mark should be saved");

        context.attendanceService.mark(first.getRegistrationId(), AttendanceStatus.PRESENT);
        context.attendanceService.mark(second.getRegistrationId(), AttendanceStatus.ABSENT);
        check(context.attendanceService.presentCount(event.getEventId()) == 1
                        && context.attendanceService.absentCount(event.getEventId()) == 1,
                "one present and one absent mark should be counted");
        int changed = context.attendanceService.markAllPresent(event.getEventId());
        check(changed == 2, "mark-all should change the absent and unmarked participants only");
        check(context.attendanceService.presentCount(event.getEventId()) == 3
                        && context.attendanceService.absentCount(event.getEventId()) == 0,
                "all three participants should be present after mark-all");

        context.registrationService.cancelRegistration(third.getRegistrationId());
        expectThrows(InvalidEventException.class,
                () -> context.registrationService.cancelRegistration(third.getRegistrationId()),
                "cancelling an already-cancelled registration should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.registrationService.cancelRegistration("REG-999"),
                "cancelling an unknown registration should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.attendanceService.mark(third.getRegistrationId(), AttendanceStatus.PRESENT),
                "attendance cannot be marked for a cancelled registration");
        check(context.attendanceRepository.findByRegistrationId(third.getRegistrationId()).isEmpty(),
                "cancelling should remove the attendance row");
        check(context.attendanceRepository.findAll().size() == 2, "only the two active rows should remain");
    }

    // --------------------------------------------------------------- TC22

    private static void tc22EventLifecycleRules(Path dir) throws Exception {
        AppContext context = newContext(dir);
        LocalDate date = LocalDate.now().plusDays(10);
        Event event = context.eventService.createEvent(event("Lifecycle Fest", "Technical", date, "Hall 5", 5,
                EventStatus.UPCOMING));
        Event other = context.eventService.createEvent(event("Other Fest", "Cultural", date.plusDays(1),
                "Open Air", 50, EventStatus.UPCOMING));
        context.registrationService.register(student("1AB21CS220", "Asha"), event.getEventId());
        context.registrationService.register(student("1AB21CS221", "Bharat"), event.getEventId());

        expectThrows(InvalidEventException.class,
                () -> context.eventService.updateEvent(event.getEventId(),
                        event("Lifecycle Fest", "Technical", date, "Hall 5", 1, EventStatus.UPCOMING)),
                "capacity below the confirmed count should be rejected");
        Event shrunk = context.eventService.updateEvent(event.getEventId(),
                event("Lifecycle Fest", "Technical", date, "Hall 5", 2, EventStatus.UPCOMING));
        check(shrunk.getCapacity() == 2, "capacity equal to the confirmed count should be allowed");
        check(context.eventRepository.findById(event.getEventId()).orElseThrow().getCapacity() == 2,
                "the reduced capacity should be persisted");
        expectThrows(InvalidEventException.class,
                () -> context.eventService.updateEvent(event.getEventId(),
                        event("Other Fest", "Technical", date.plusDays(1), "Hall 5", 2, EventStatus.UPCOMING)),
                "updating to another event's name and date should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.eventService.updateEvent(event.getEventId(),
                        event("Lifecycle Fest", "Technical", LocalDate.now().minusDays(2), "Hall 5", 2,
                                EventStatus.UPCOMING)),
                "an upcoming event cannot be moved into the past");
        Event keptStatus = context.eventService.updateEvent(event.getEventId(),
                new EventInput("Lifecycle Fest", "Technical", date, "Hall 6", 2, "Venue changed", null));
        check(keptStatus.getStatus() == EventStatus.UPCOMING && keptStatus.getVenue().equals("Hall 6"),
                "a null status on update should keep the existing status");
        check(context.eventService.updateEvent(event.getEventId(),
                event("Lifecycle Fest", "Technical", date, "Hall 6", 2, null)).getStatus()
                        == EventStatus.UPCOMING,
                "updating an event with no explicit status must not change its lifecycle state");

        Event cancelled = context.eventService.cancelEvent(event.getEventId());
        check(cancelled.getStatus() == EventStatus.CANCELLED, "cancel should move the event to CANCELLED");
        Event cancelledAgain = context.eventService.cancelEvent(event.getEventId());
        check(cancelledAgain.getStatus() == EventStatus.CANCELLED, "cancelling twice should stay CANCELLED");

        expectThrows(InvalidEventException.class,
                () -> context.eventService.deleteEvent(event.getEventId()),
                "an event with registration history must not be deleted");
        check(context.eventRepository.findById(event.getEventId()).isPresent(),
                "the protected event should still exist");

        Event empty = context.eventService.createEvent(event("Disposable Fest", "General", date.plusDays(2),
                "Room 8", 10, EventStatus.UPCOMING));
        context.eventService.deleteEvent(empty.getEventId());
        check(context.eventRepository.findById(empty.getEventId()).isEmpty(),
                "an event without registrations should be deleted");
        expectThrows(InvalidEventException.class,
                () -> context.eventService.updateEvent("EVT-999",
                        event("Ghost", "Technical", date, "Hall", 10, EventStatus.UPCOMING)),
                "updating a missing event should be rejected");
        expectThrows(InvalidEventException.class,
                () -> context.eventService.deleteEvent("EVT-999"),
                "deleting a missing event should be rejected");
        check(context.eventService.listEvents().size() == 2 && other.getStatus() == EventStatus.UPCOMING,
                "unrelated events should not be affected");
    }

    // --------------------------------------------------------------- TC23

    private static void tc23DateAndEventSearch(Path dir) throws Exception {
        AppContext context = newContext(dir);
        LocalDate today = LocalDate.now();
        Event todayEvent = context.eventService.createEvent(event("Today Fest", "Technical", today, "Main Hall",
                30, EventStatus.UPCOMING));
        Event futureEvent = context.eventService.createEvent(new EventInput("Future Talk", "Academic",
                today.plusDays(3), "Seminar Hall", 40, "A xylophone demonstration for freshers",
                EventStatus.UPCOMING));
        Event pastCompleted = context.eventService.createEvent(new EventInput("Past Workshop", "Workshop",
                today.minusDays(5), "Lab 2", 25, "Already finished", EventStatus.COMPLETED));
        Event cancelled = context.eventService.createEvent(event("Cancelled Show", "Cultural", today.plusDays(1),
                "Open Air", 100, EventStatus.UPCOMING));
        context.eventService.cancelEvent(cancelled.getEventId());

        List<Event> upcoming = context.eventService.upcomingEvents();
        check(upcoming.size() == 2, "upcoming events should include today and future UPCOMING events only");
        check(upcoming.get(0).getEventId().equals(todayEvent.getEventId())
                        && upcoming.get(1).getEventId().equals(futureEvent.getEventId()),
                "upcoming events should be ordered by date");
        check(upcoming.stream().noneMatch(e -> e.getEventId().equals(pastCompleted.getEventId())
                        || e.getEventId().equals(cancelled.getEventId())),
                "completed and cancelled events must not be listed as upcoming");

        List<Event> all = context.eventService.listEvents();
        check(all.size() == 4, "all events should be listed");
        check(all.get(0).getStatus() == EventStatus.UPCOMING
                        && all.get(2).getStatus() == EventStatus.COMPLETED
                        && all.get(3).getStatus() == EventStatus.CANCELLED,
                "event ordering should rank UPCOMING before COMPLETED before CANCELLED");
        check(context.eventService.searchEvents(null).size() == 4, "a null search should return every event");
        check(context.eventService.searchEvents("   ").size() == 4, "a blank search should return every event");
        check(context.eventService.searchEvents("today").size() == 1,
                "search should match names case-insensitively");
        check(context.eventService.searchEvents("seminar").size() == 1, "search should match venues");
        check(context.eventService.searchEvents("XYLOPHONE").size() == 1, "search should match descriptions");
        check(context.eventService.searchEvents("academic").size() == 1, "search should match categories");
        check(context.eventService.searchEvents("  future  ").get(0).getEventId()
                        .equals(futureEvent.getEventId()),
                "search should trim the query");
        check(context.eventService.searchEvents("no-such-term").isEmpty(),
                "an unknown search term should match nothing");
    }

    // --------------------------------------------------------------- TC24

    private static void tc24SearchBoundaries(Path dir) throws Exception {
        check(ParticipantService.recursiveFindUsn(null, "X") == -1, "a null array should return -1");
        check(ParticipantService.recursiveFindUsn(new String[0], "X") == -1, "an empty array should return -1");
        check(ParticipantService.recursiveFindUsn(new String[]{"1AB21CS001"}, null) == -1,
                "a null target should return -1");
        String[] one = {"1AB21CS001"};
        String[] five = {"1AB21CS001", "1AB21CS002", "1AB21CS003", "1AB21CS004", "1AB21CS005"};
        check(ParticipantService.recursiveFindUsn(one, "1AB21CS001") == 0, "a single element should be found");
        check(ParticipantService.recursiveFindUsn(one, "1AB21CS002") == -1,
                "a missing element in a single-element array should return -1");
        check(ParticipantService.recursiveFindUsn(five, "1AB21CS001") == 0, "the first element should be found");
        check(ParticipantService.recursiveFindUsn(five, "1AB21CS003") == 2, "the middle element should be found");
        check(ParticipantService.recursiveFindUsn(five, "1AB21CS005") == 4, "the last element should be found");
        check(ParticipantService.recursiveFindUsn(five, "1AB21CS006") == -1,
                "a value above the range should return -1");
        check(ParticipantService.recursiveFindUsn(five, "0AB21CS000") == -1,
                "a value below the range should return -1");
        check(ParticipantService.recursiveFindUsn(five, "1ab21cs004") == 3,
                "recursive search should compare USNs case-insensitively");

        AppContext context = newContext(dir);
        Event event = context.eventService.createEvent(event("Search Boundary Fest", "Technical",
                LocalDate.now().plusDays(4), "Hall 7", 50, EventStatus.UPCOMING));
        context.registrationService.register(new StudentInput("1AB21CS240", "Deepa Shetty", "CSE", 3, ""),
                event.getEventId());
        context.registrationService.register(new StudentInput("1AB21CS241", "Arjun Bhat", "ISE", 5, ""),
                event.getEventId());

        check(context.participantService.search(null).size() == 2, "a null query should return everyone");
        check(context.participantService.search("   ").size() == 2, "a blank query should return everyone");
        check(context.participantService.search("  DEEPA  ", ParticipantService.SearchField.NAME).size() == 1,
                "name search should trim and ignore case");
        check(context.participantService.search("deepa", null).size() == 1,
                "a null search field should default to ANY");
        check(context.participantService.search("1AB21CS241", ParticipantService.SearchField.USN).size() == 1,
                "USN search should match exactly one participant");
        check(context.participantService.search("1AB21CS241", ParticipantService.SearchField.NAME).isEmpty(),
                "name search must not match USNs");
        check(context.participantService.search("deepa", ParticipantService.SearchField.USN).isEmpty(),
                "USN search must not match names");
        check(context.participantService.search("boundary", ParticipantService.SearchField.ANY).size() == 2,
                "ANY search should match the event name for every participant");
        check(context.participantService.search("boundary", ParticipantService.SearchField.NAME).isEmpty(),
                "NAME search must not match event names");
        check(context.participantService.forEvent(event.getEventId()).size() == 2,
                "forEvent should list every confirmed participant");
        check(context.participantService.forEvent("EVT-999").isEmpty(),
                "an unknown event should have no participants");
    }

    // --------------------------------------------------------------- TC25

    private static void tc25CsvRoundTrip(Path dir) throws Exception {
        check(CsvUtil.escape("plain").equals("plain"), "plain text should not be quoted");
        check(CsvUtil.escape("a,b").equals("\"a,b\""), "commas should trigger quoting");
        check(CsvUtil.escape("say \"hi\"").equals("\"say \"\"hi\"\"\""),
                "quotes should be doubled inside quoted text");
        check(CsvUtil.escape("line1\nline2").equals("\"line1\nline2\""),
                "newlines should trigger quoting");
        check(CsvUtil.escape(null).isEmpty(), "null should be written as an empty field");

        Path file = dir.resolve("roundtrip.csv");
        check(CsvUtil.read(file).isEmpty(), "reading a missing CSV should return an empty list");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"id", "name", "notes", "empty"});
        rows.add(new String[]{"1", "Rao, Ananya", "She said \"hello\"", ""});
        rows.add(new String[]{"2", "Line\nBreak", "Tab\tand\r\nCRLF", "ಕನ್ನಡ — Ünïcode"});
        rows.add(new String[]{"3", "", "trailing", ""});
        CsvUtil.write(file, rows);

        List<String[]> readBack = CsvUtil.read(file);
        check(readBack.size() == 4, "all four rows should be read back");
        for (int r = 0; r < rows.size(); r++) {
            String[] expected = rows.get(r);
            String[] actual = readBack.get(r);
            check(actual.length == expected.length, "row " + r + " should keep its column count");
            for (int c = 0; c < expected.length; c++) {
                check(expected[c].equals(actual[c]), "row " + r + " column " + c + " should round-trip exactly");
            }
        }
        try (var listing = Files.list(dir)) {
            check(listing.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")),
                    "an atomic CSV write should leave no temporary files behind");
        }

        AppContext context = newContext(dir.resolve("data"));
        String specialName = "Tech, \"Fusion\"\nNight";
        String specialVenue = "Hall A, Block \"B\"";
        String specialDescription = "Line one, with a comma\nLine two — ಕನ್ನಡ";
        Event created = context.eventService.createEvent(new EventInput(specialName, "Cultural",
                LocalDate.now().plusDays(9), specialVenue, 75, specialDescription, EventStatus.UPCOMING));
        AppContext reopened = newContext(dir.resolve("data"));
        Event loaded = reopened.eventRepository.findById(created.getEventId()).orElseThrow();
        check(loaded.getEventName().equals(specialName),
                "commas, quotes and newlines in the name should persist");
        check(loaded.getVenue().equals(specialVenue), "quotes and commas in the venue should persist");
        check(loaded.getDescription().equals(specialDescription),
                "Unicode, commas and newlines in the description should persist");
        check(loaded.getCapacity() == 75 && loaded.getStatus() == EventStatus.UPCOMING,
                "the remaining event fields should persist");
    }

    // --------------------------------------------------------------- TC26

    private static void tc26UsnNormalisation(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        check(Validation.requireUsn("  1ab21cs260  ").equals("1AB21CS260"),
                "USN validation should trim and upper-case");

        Student signedUp = context.studentService.signup(new StudentSignup("  1ab21cs260  ", "Nisha Rao",
                "CSE", 3, "nisha@college.edu", "student123".toCharArray(), "student123".toCharArray()));
        check(signedUp.getUsn().equals("1AB21CS260"), "signup should store the normalised USN");
        check(context.studentRepository.findByUsn("1ab21cs260").isPresent(),
                "USN lookup should be case-insensitive");
        check(context.studentService.findByUsn(null).isEmpty()
                        && context.studentService.findByUsn("   ").isEmpty(),
                "blank USN lookups should return empty");

        expectThrows(InvalidLoginException.class,
                () -> context.studentService.signup(new StudentSignup("1AB21CS260", "Nisha Rao", "CSE", 3,
                        "nisha@college.edu", "another123".toCharArray(), "another123".toCharArray())),
                "a lower-case duplicate USN should be rejected after normalisation");
        expectThrows(InvalidLoginException.class,
                () -> context.studentService.signup(new StudentSignup("  1Ab21Cs260  ", "Nisha Rao", "CSE", 3,
                        "nisha@college.edu", "another123".toCharArray(), "another123".toCharArray())),
                "a mixed-case duplicate USN with whitespace should be rejected");

        context.authService.loginStudent("  1ab21cs260  ", "student123".toCharArray());
        check(context.authService.isStudent(), "student login should accept a lower-case USN");
        context.authService.logout();
        context.authService.loginAdmin("admin", "admin123".toCharArray());

        Event first = context.eventService.createEvent(event("USN Event One", "Technical",
                LocalDate.now().plusDays(4), "Hall 1", 20, EventStatus.UPCOMING));
        Event second = context.eventService.createEvent(event("USN Event Two", "Technical",
                LocalDate.now().plusDays(5), "Hall 2", 20, EventStatus.UPCOMING));
        Registration one = context.registrationService.register(
                new StudentInput("1ab21cs260", "Nisha Rao", "CSE", 3, "nisha@college.edu"), first.getEventId());
        Registration two = context.registrationService.register(
                new StudentInput("  1AB21CS260 ", "Nisha Rao", "CSE", 3, "nisha@college.edu"), second.getEventId());
        check(one.getStudentId().equals(two.getStudentId()) && one.getStudentId().equals(signedUp.getId()),
                "admin registration should reuse the same student row for any USN casing");
        check(context.studentRepository.findAll().size() == 1,
                "USN casing must not create duplicate students");
    }

    // --------------------------------------------------------------- TC27

    private static void tc27AdminPasswordChange(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        Admin before = context.adminRepository.findByUsername("admin").orElseThrow();
        context.authService.loginAdmin("admin", "admin123".toCharArray());

        expectThrows(InvalidLoginException.class,
                () -> context.authService.changeAdminPassword("wrong-current".toCharArray(),
                        "newpass123".toCharArray(), "newpass123".toCharArray()),
                "the current administrator password must be verified");
        expectThrows(ValidationException.class,
                () -> context.authService.changeAdminPassword("admin123".toCharArray(),
                        "short12".toCharArray(), "short12".toCharArray()),
                "a 7-character new password should be rejected");
        expectThrows(ValidationException.class,
                () -> context.authService.changeAdminPassword("admin123".toCharArray(),
                        "newpass123".toCharArray(), "newpass124".toCharArray()),
                "a mismatched confirmation should be rejected");
        expectThrows(InvalidLoginException.class,
                () -> context.authService.changeAdminPassword(null,
                        "newpass123".toCharArray(), "newpass123".toCharArray()),
                "a missing current password should be rejected");

        Admin unchanged = context.adminRepository.findByUsername("admin").orElseThrow();
        check(unchanged.getSalt().equals(before.getSalt())
                        && unchanged.getPasswordHash().equals(before.getPasswordHash()),
                "failed password changes must not modify the stored credentials");

        context.authService.changeAdminPassword("admin123".toCharArray(),
                "newpass123".toCharArray(), "newpass123".toCharArray());
        Admin changed = context.adminRepository.findByUsername("admin").orElseThrow();
        check(!changed.getSalt().equals(before.getSalt()),
                "a successful change should generate a new salt");
        check(!changed.getPasswordHash().equals(before.getPasswordHash())
                        && !changed.getPasswordHash().contains("newpass123"),
                "the new password should be stored only as a fresh hash");
        check(changed.getIterations() == before.getIterations() && changed.getIterations() >= 1000,
                "the iteration count should be retained");

        context.authService.logout();
        expectThrows(InvalidLoginException.class,
                () -> context.authService.loginAdmin("admin", "admin123".toCharArray()),
                "the old administrator password should stop working");
        context.authService.loginAdmin("admin", "newpass123".toCharArray());
        check(context.authService.isAdmin(), "the new administrator password should work");

        context.authService.logout();
        Student student = signupStudent(context, "1AB21CS270", "Student Guard");
        context.authService.loginStudent(student.getUsn(), "student123".toCharArray());
        expectThrows(AccessDeniedException.class,
                () -> context.authService.changeAdminPassword("newpass123".toCharArray(),
                        "another123".toCharArray(), "another123".toCharArray()),
                "a student must not change the administrator password");
    }

    // --------------------------------------------------------------- TC28

    private static void tc28AuthorizationMatrix(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        Event event = context.eventService.createEvent(event("Authorization Event", "Technical",
                LocalDate.now().plusDays(5), "Hall 8", 20, EventStatus.UPCOMING));
        Student own = signupStudent(context, "1AB21CS280", "Asha Rao");
        Student other = signupStudent(context, "1AB21CS281", "Bharat Rao");
        context.authService.loginStudent(own.getUsn(), "student123".toCharArray());
        String eventId = event.getEventId();

        expectThrows(AccessDeniedException.class,
                () -> context.eventService.createEvent(event("Blocked", "Technical",
                        LocalDate.now().plusDays(6), "Hall", 10, EventStatus.UPCOMING)),
                "students must not create events");
        expectThrows(AccessDeniedException.class,
                () -> context.eventService.updateEvent(eventId, event("Blocked", "Technical",
                        LocalDate.now().plusDays(6), "Hall", 10, EventStatus.UPCOMING)),
                "students must not update events");
        expectThrows(AccessDeniedException.class,
                () -> context.eventService.cancelEvent(eventId),
                "students must not cancel events");
        expectThrows(AccessDeniedException.class,
                () -> context.eventService.deleteEvent(eventId),
                "students must not delete events");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.register(student("1AB21CS282", "Blocked"),
                        eventId),
                "students must not register other students");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.cancelRegistration("REG-001"),
                "students must not cancel arbitrary registrations");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.registrationsForEvent(eventId),
                "students must not list every registration for an event");

        expectThrows(AccessDeniedException.class,
                () -> context.participantService.all(),
                "students must not list every participant");
        expectThrows(AccessDeniedException.class,
                () -> context.participantService.search("asha"),
                "students must not search the global participant list");
        expectThrows(AccessDeniedException.class,
                () -> context.participantService.forEvent(eventId),
                "students must not list an event roster");
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.roster(eventId),
                "students must not open an attendance roster");
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.mark("REG-001", AttendanceStatus.PRESENT),
                "students must not mark attendance");
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.markAllPresent(eventId),
                "students must not mark everyone present");

        expectThrows(AccessDeniedException.class, () -> context.reportService.dashboard(),
                "students must not read the admin dashboard");
        expectThrows(AccessDeniedException.class, () -> context.reportService.eventSummaries(),
                "students must not read event summaries");
        expectThrows(AccessDeniedException.class, () -> context.reportService.upcomingSummaries(5),
                "students must not read upcoming summaries");
        expectThrows(AccessDeniedException.class, () -> context.reportService.participants(null),
                "students must not export all participants");
        expectThrows(AccessDeniedException.class, () -> context.reportService.recentRegistrations(5),
                "students must not read recent registrations");
        expectThrows(AccessDeniedException.class, () -> context.reportService.registrationActivity(7),
                "students must not read the registration activity chart");
        expectThrows(AccessDeniedException.class, () -> context.reportService.recentActivity(5),
                "students must not read the admin activity timeline");

        expectThrows(AccessDeniedException.class, () -> context.studentService.listStudents(),
                "students must not list student accounts");
        expectThrows(AccessDeniedException.class, () -> context.studentService.findById(own.getId()),
                "students must not use the admin student lookup");
        expectThrows(AccessDeniedException.class,
                () -> context.studentService.resetPassword(other.getId(), "resetpass1".toCharArray()),
                "students must not reset another student's password");
        expectThrows(AccessDeniedException.class,
                () -> context.authService.changeAdminPassword("admin123".toCharArray(),
                        "newpass123".toCharArray(), "newpass123".toCharArray()),
                "students must not change the administrator password");

        expectThrows(AccessDeniedException.class,
                () -> context.studentService.updateProfile(other.getId(), "Hacked Name", "CSE", 3, ""),
                "a student must not edit another student's profile");
        expectThrows(AccessDeniedException.class,
                () -> context.studentService.changePassword(other.getId(), "student123".toCharArray(),
                        "newpass123".toCharArray(), "newpass123".toCharArray()),
                "a student must not change another student's password");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.registerForStudent(other.getId(), eventId),
                "a student must not register a seat for another student");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.registrationsForStudent(other.getId()),
                "a student must not read another student's registrations");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.cancelForStudent(other.getId(), "REG-001"),
                "a student must not cancel another student's registration");
        expectThrows(AccessDeniedException.class,
                () -> context.registrationService.isRegistered(other.getId(), eventId),
                "a student must not query another student's registration state");
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.forStudent(other.getId()),
                "a student must not read another student's attendance");
        expectThrows(AccessDeniedException.class,
                () -> context.reportService.studentOverview(other.getId()),
                "a student must not read another student's overview");
        expectThrows(AccessDeniedException.class,
                () -> context.participantService.forStudent(other.getId()),
                "a student must not read another student's participation history");

        check(!context.registrationService.isRegistered(own.getId(), eventId),
                "a student should be able to check their own registration state");
        Registration mine = context.registrationService.registerForStudent(own.getId(), eventId);
        check(mine.isConfirmed() && context.registrationService.isRegistered(own.getId(), eventId),
                "self-registration should confirm the seat and update the state");
        check(context.registrationService.registrationsForStudent(own.getId()).size() == 1,
                "a student should be able to list their own registrations");
        check(context.reportService.studentOverview(own.getId()).confirmedRegistrations() == 1,
                "a student should be able to read their own overview");
        check(context.participantService.forStudent(own.getId()).size() == 1,
                "a student should be able to read their own participation history");
        check(context.attendanceService.forStudent(own.getId()).size() == 1,
                "a student should be able to read their own attendance history");
        Student edited = context.studentService.updateProfile(own.getId(), "Asha S Rao", "CSE", 4,
                "asha.rao@college.edu");
        check(edited.getName().equals("Asha S Rao"), "a student should be able to edit their own profile");

        context.authService.logout();
        context.authService.loginAdmin("admin", "admin123".toCharArray());
        expectThrows(AccessDeniedException.class,
                () -> context.attendanceService.forStudent(own.getId()),
                "an administrator cannot use a student-only self-service view");
        expectThrows(AccessDeniedException.class,
                () -> context.reportService.studentOverview(own.getId()),
                "an administrator cannot open another user's student overview");
        expectThrows(AccessDeniedException.class,
                () -> context.studentService.updateProfile(own.getId(), "Admin Edit", "CSE", 4, ""),
                "an administrator cannot edit a profile through the student self-service method");
    }

    // --------------------------------------------------------------- TC29

    private static void tc29ProfileBoundaries(Path dir) throws Exception {
        AppContext context = newContext(dir);
        Student student = signupStudent(context, "1AB21CS290", "Profile Student");
        context.authService.loginStudent(student.getUsn(), "student123".toCharArray());

        Student edited = context.studentService.updateProfile(student.getId(), "  Pr  ", "X", 8, "");
        check(edited.getName().equals("Pr") && edited.getDepartment().equals("X") && edited.getSemester() == 8
                        && edited.getEmail().isEmpty(),
                "minimum lengths, semester 8 and a blank email should be accepted on profile update");
        context.authService.refreshStudentSession(edited);
        check(AccessControl.current().displayName().equals("Pr")
                        && AccessControl.current().role() == Role.STUDENT,
                "refreshing the session should publish the edited name with the STUDENT role");

        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "A", "CSE", 3, "a@college.edu"),
                "a 1-character profile name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "A".repeat(81), "CSE", 3,
                        "a@college.edu"),
                "an 81-character profile name should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "Valid Name", "   ", 3,
                        "a@college.edu"),
                "a blank profile department should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "Valid Name", "D".repeat(41), 3,
                        "a@college.edu"),
                "a 41-character profile department should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "Valid Name", "CSE", 0,
                        "a@college.edu"),
                "semester 0 should be rejected on profile update");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "Valid Name", "CSE", 9,
                        "a@college.edu"),
                "semester 9 should be rejected on profile update");
        expectThrows(ValidationException.class,
                () -> context.studentService.updateProfile(student.getId(), "Valid Name", "CSE", 3, "bad-email"),
                "an invalid profile email should be rejected");

        Student afterFailures = context.studentService.findByUsn(student.getUsn()).orElseThrow();
        check(afterFailures.getName().equals("Pr") && afterFailures.getDepartment().equals("X")
                        && afterFailures.getSemester() == 8 && afterFailures.getEmail().isEmpty(),
                "failed profile edits must not partially persist");
        Student max = context.studentService.updateProfile(student.getId(), "N".repeat(80), "D".repeat(40), 1,
                "max@college.edu");
        check(max.getName().length() == 80 && max.getDepartment().length() == 40 && max.getSemester() == 1,
                "maximum profile lengths should be accepted");

        expectThrows(InvalidLoginException.class,
                () -> context.studentService.changePassword(student.getId(), null,
                        "abcdefgh".toCharArray(), "abcdefgh".toCharArray()),
                "a missing current password should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.changePassword(student.getId(), "student123".toCharArray(),
                        "short12".toCharArray(), "short12".toCharArray()),
                "a 7-character new password should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.changePassword(student.getId(), "student123".toCharArray(),
                        "abcdefgh".toCharArray(), "abcdefgi".toCharArray()),
                "a mismatched password confirmation should be rejected");
        expectThrows(ValidationException.class,
                () -> context.studentService.changePassword(student.getId(), "student123".toCharArray(),
                        "abcdefgh".toCharArray(), null),
                "a null confirmation should be rejected");
        context.studentService.changePassword(student.getId(), "student123".toCharArray(),
                "abcdefgh".toCharArray(), "abcdefgh".toCharArray());
        context.authService.logout();
        expectThrows(InvalidLoginException.class,
                () -> context.authService.loginStudent(student.getUsn(), "student123".toCharArray()),
                "the old student password should stop working");
        context.authService.loginStudent(student.getUsn(), "abcdefgh".toCharArray());
        check(context.authService.isStudent(), "the 8-character student password should work");
        context.authService.logout();

        context.studentService.resetPasswordWithEmail(" 1ab21cs290 ", "MAX@COLLEGE.EDU",
                "resetpass".toCharArray(), "resetpass".toCharArray());
        context.authService.loginStudent(student.getUsn(), "resetpass".toCharArray());
        check(context.authService.isStudent(),
                "email recovery should match USN and email case-insensitively");
        context.authService.logout();
        expectThrows(InvalidLoginException.class,
                () -> context.studentService.resetPasswordWithEmail(student.getUsn(), "",
                        "resetpass2".toCharArray(), "resetpass2".toCharArray()),
                "email recovery must reject a blank email");
        expectThrows(ValidationException.class,
                () -> context.studentService.resetPasswordWithEmail(student.getUsn(), "max@college.edu",
                        "short".toCharArray(), "short".toCharArray()),
                "email recovery should still enforce the password length rule");
    }

    // --------------------------------------------------------------- TC30

    private static void tc30PersistenceAndCleanup(Path dir) throws Exception {
        AppContext context = newContext(dir);
        SeedData.ensureAdmin(context.adminRepository);
        int createdBefore = Event.getCreatedCount();
        Event upcoming = context.eventService.createEvent(event("Persist Fest", "Technical",
                LocalDate.now().plusDays(8), "Main Hall", 30, EventStatus.UPCOMING));
        Event completed = context.eventService.createEvent(event("Past Fest", "Academic",
                LocalDate.now().plusDays(9), "Seminar Hall", 40, EventStatus.UPCOMING));
        check(Event.getCreatedCount() == createdBefore + 2,
                "the static factory should count newly created events");

        context.authService.loginAdmin("admin", "admin123".toCharArray());
        Registration first = context.registrationService.register(
                new StudentInput("1AB21CS300", "Persist One", "CSE", 3, "one@college.edu"),
                upcoming.getEventId());
        Registration second = context.registrationService.register(
                new StudentInput("1AB21CS301", "Persist Two", "ISE", 5, "two@college.edu"),
                upcoming.getEventId());
        Registration third = context.registrationService.register(
                new StudentInput("1AB21CS302", "Persist Three", "ECE", 4, "three@college.edu"),
                completed.getEventId());
        context.eventService.updateEvent(completed.getEventId(), new EventInput("Past Fest", "Academic",
                LocalDate.now().minusDays(2), "Seminar Hall", 40, "Automated test event",
                EventStatus.COMPLETED));
        context.registrationService.cancelRegistration(second.getRegistrationId());
        context.attendanceService.mark(first.getRegistrationId(), AttendanceStatus.PRESENT);
        context.attendanceService.mark(third.getRegistrationId(), AttendanceStatus.ABSENT);

        Student account = context.studentService.signup(new StudentSignup("1ab21cs303", "Portal Persist",
                "CSE", 6, "portal@college.edu", "student123".toCharArray(), "student123".toCharArray()));
        context.authService.loginStudent(account.getUsn(), "student123".toCharArray());
        context.studentService.updateProfile(account.getId(), "Portal Persist Updated", "ISE", 7,
                "updated@college.edu");
        context.studentService.changePassword(account.getId(), "student123".toCharArray(),
                "changed123".toCharArray(), "changed123".toCharArray());
        context.authService.logout();
        context.authService.loginAdmin("admin", "admin123".toCharArray());
        context.authService.changeAdminPassword("admin123".toCharArray(), "newadmin123".toCharArray(),
                "newadmin123".toCharArray());
        context.authService.logout();

        AppContext reopened = newContext(dir);
        check(reopened.eventRepository.findAll().size() == 2, "events should reload from disk");
        check(Event.getCreatedCount() == createdBefore + 2,
                "reading events back from storage must not increment the created counter");
        Registration reloadedFirst = reopened.registrationRepository.findById(first.getRegistrationId())
                .orElseThrow();
        Registration reloadedSecond = reopened.registrationRepository.findById(second.getRegistrationId())
                .orElseThrow();
        Registration reloadedThird = reopened.registrationRepository.findById(third.getRegistrationId())
                .orElseThrow();
        check(reloadedFirst.isConfirmed() && !reloadedSecond.isConfirmed() && reloadedThird.isConfirmed(),
                "confirmed and cancelled states should survive a reload");
        check(reopened.attendanceRepository.findByRegistrationId(first.getRegistrationId()).orElseThrow()
                        .getStatus() == AttendanceStatus.PRESENT,
                "present attendance should survive a reload");
        check(reopened.attendanceRepository.findByRegistrationId(third.getRegistrationId()).orElseThrow()
                        .getStatus() == AttendanceStatus.ABSENT,
                "absent attendance should survive a reload");
        check(reopened.attendanceRepository.findByRegistrationId(second.getRegistrationId()).isEmpty(),
                "the cancelled registration should not regain attendance after reload");

        expectThrows(InvalidLoginException.class,
                () -> reopened.authService.loginAdmin("admin", "admin123".toCharArray()),
                "the old admin password must not work after reload");
        reopened.authService.loginAdmin("admin", "newadmin123".toCharArray());
        check(reopened.authService.isAdmin(), "the changed admin password should persist across reload");
        DashboardStats stats = reopened.reportService.dashboard();
        check(stats.totalEvents() == 2 && stats.confirmedRegistrations() == 2,
                "dashboard totals should match the persisted confirmed seats");
        check(stats.presentCount() == 1 && stats.absentCount() == 1 && stats.unmarkedCount() == 0,
                "dashboard attendance totals should match the persisted marks");
        check(reopened.participantService.search("Persist One").size() == 1,
                "participants should be searchable after reload");

        reopened.authService.logout();
        reopened.authService.loginStudent("1ab21cs303", "changed123".toCharArray());
        check(reopened.authService.isStudent(),
                "the student's changed password should persist and login should be case-insensitive");
        Student persisted = reopened.studentService.findByUsn("1AB21CS303").orElseThrow();
        check(persisted.getName().equals("Portal Persist Updated") && persisted.getDepartment().equals("ISE")
                        && persisted.getSemester() == 7
                        && persisted.getEmail().equals("updated@college.edu"),
                "profile edits should persist across reload");

        try (var listing = Files.list(dir)) {
            List<String> names = listing.map(p -> p.getFileName().toString()).sorted().toList();
            check(names.stream().noneMatch(n -> n.endsWith(".tmp")), "no temporary CSV files should remain");
            check(names.contains("events.csv") && names.contains("students.csv")
                            && names.contains("registrations.csv") && names.contains("attendance.csv")
                            && names.contains("admin.properties"),
                    "all five data files should exist: " + names);
        }
    }

    private static <T> int saveAndCount(Repository<T> repository, T item) {
        repository.save(item);
        return repository.findAll().size();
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
