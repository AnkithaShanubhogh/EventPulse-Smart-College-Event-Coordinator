package com.eventpulse;

import com.eventpulse.repository.AdminRepository;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.repository.file.CsvAttendanceRepository;
import com.eventpulse.repository.file.CsvEventRepository;
import com.eventpulse.repository.file.CsvRegistrationRepository;
import com.eventpulse.repository.file.CsvStudentRepository;
import com.eventpulse.repository.file.PropertiesAdminRepository;
import com.eventpulse.repository.file.StorageConfig;
import com.eventpulse.repository.mysql.DatabaseSettings;
import com.eventpulse.repository.mysql.MySqlAdminRepository;
import com.eventpulse.repository.mysql.MySqlAttendanceRepository;
import com.eventpulse.repository.mysql.MySqlConnectionFactory;
import com.eventpulse.repository.mysql.MySqlEventRepository;
import com.eventpulse.repository.mysql.MySqlRegistrationRepository;
import com.eventpulse.repository.mysql.MySqlSchema;
import com.eventpulse.repository.mysql.MySqlStudentRepository;
import com.eventpulse.service.AttendanceService;
import com.eventpulse.service.AuthService;
import com.eventpulse.service.EventService;
import com.eventpulse.service.ParticipantService;
import com.eventpulse.service.RegistrationService;
import com.eventpulse.service.ReportService;
import com.eventpulse.service.StudentService;

import java.nio.file.Path;

/**
 * Wires repositories to services once and shares the result with every screen.
 * The presentation layer never creates a repository or a service itself.
 *
 * <p>CSV files are used by default. If a {@code db.properties} file enables
 * MySQL, the same services run against the JDBC repositories instead; no UI or
 * service code changes.</p>
 */
public final class AppContext {

    public enum Storage {
        CSV("CSV files"),
        MYSQL("MySQL");

        private final String label;

        Storage(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public final Storage storage;
    /** Directory used by the CSV backend, or {@code null} when MySQL is active. */
    public final Path dataDir;

    public final AdminRepository adminRepository;
    public final EventRepository eventRepository;
    public final StudentRepository studentRepository;
    public final RegistrationRepository registrationRepository;
    public final AttendanceRepository attendanceRepository;

    public final AuthService authService;
    public final StudentService studentService;
    public final EventService eventService;
    public final RegistrationService registrationService;
    public final ParticipantService participantService;
    public final AttendanceService attendanceService;
    public final ReportService reportService;

    /** Always creates the CSV-backed context; used by tests and fresh installs. */
    public AppContext(Path dataDir) {
        this(Storage.CSV, dataDir, null);
    }

    private AppContext(DatabaseSettings settings) {
        this(Storage.MYSQL, null, settings);
    }

    private AppContext(Storage storage, Path dataDir, DatabaseSettings settings) {
        this.storage = storage;
        this.dataDir = dataDir;

        AdminRepository admins;
        EventRepository events;
        StudentRepository students;
        RegistrationRepository registrations;
        AttendanceRepository attendance;

        if (storage == Storage.MYSQL) {
            MySqlSchema.initialize(settings);
            MySqlConnectionFactory connections = new MySqlConnectionFactory(settings);
            admins = new MySqlAdminRepository(connections);
            events = new MySqlEventRepository(connections);
            students = new MySqlStudentRepository(connections);
            registrations = new MySqlRegistrationRepository(connections);
            attendance = new MySqlAttendanceRepository(connections);
        } else {
            StorageConfig.ensureDir(dataDir);
            admins = new PropertiesAdminRepository(dataDir);
            events = new CsvEventRepository(dataDir);
            students = new CsvStudentRepository(dataDir);
            registrations = new CsvRegistrationRepository(dataDir);
            attendance = new CsvAttendanceRepository(dataDir);
        }

        this.adminRepository = admins;
        this.eventRepository = events;
        this.studentRepository = students;
        this.registrationRepository = registrations;
        this.attendanceRepository = attendance;

        this.authService = new AuthService(adminRepository, studentRepository);
        this.studentService = new StudentService(studentRepository);
        this.eventService = new EventService(eventRepository, registrationRepository);
        this.registrationService = new RegistrationService(registrationRepository, studentRepository,
                eventRepository, attendanceRepository);
        this.participantService = new ParticipantService(registrationRepository, studentRepository,
                eventRepository, attendanceRepository);
        this.attendanceService = new AttendanceService(attendanceRepository, registrationRepository,
                studentRepository, eventRepository);
        this.reportService = new ReportService(eventRepository, registrationRepository,
                studentRepository, attendanceRepository);
    }

    public static AppContext bootstrap() {
        DatabaseSettings settings = DatabaseSettings.load();
        AppContext context = settings.isEnabled()
                ? new AppContext(settings)
                : new AppContext(StorageConfig.resolveDataDir());
        SeedData.ensureSeeded(context);
        return context;
    }
}
