# EventPulse - Design, UML and Data Model

This document describes the architecture of EventPulse using plain-text UML so it renders anywhere, including a printed report or a Word document. The diagrams match the code in `src/com/eventpulse`.

---

## 1. Layered architecture

```text
+----------------------------------------------------------------+
|                     Presentation (ui)                          |
|  LoginFrame                                                    |
|  MainFrame (admin)      StudentMainFrame (student)             |
|  admin panels: Dashboard | Calendar | Events | Register Student |
|                Participants | Attendance | Reports | Settings   |
|  student panels: Dashboard | Explore Events | Calendar |        |
|                  My Registrations | My Attendance | My Profile   |
|  components: GradientPanel, AuroraPanel, PageFade, LoginHeroPanel,|
|              RoundedPanel, CardPanel, StatCard, Chip, EventCard, |
|              GlowButton, NavButton, FormGrid, ThemeSwitcher,     |
|              ToastHost, Confetti, CommandPalette, Motion,         |
|              CertificateExporter, ActivityChart, DonutChart,     |
|              BarChart, MessageLabel, StatusRenderer, ...         |
+-------------------------------+--------------------------------+
                                | calls
                                v
+----------------------------------------------------------------+
|                    Application context                         |
|  AppContext   -> creates repositories + services once          |
|  SeedData     -> first-run admin, demo student and demo rows   |
+-------------------------------+--------------------------------+
                                |
                                v
+----------------------------------------------------------------+
|                Services + authorization                        |
|  AuthService        StudentService       EventService          |
|  RegistrationService ParticipantService  AttendanceService     |
|  ReportService      ReportExporter                             |
|  dto: EventInput, StudentInput, StudentSignup, ParticipantRow, |
|       DashboardStats, StudentOverview, EventSummary,           |
|       TimelineEntry                                            |
+-------------------------------+--------------------------------+
                                | AccessControl.requireAdmin()
                                | AccessControl.requireSelf(...)
                                v
+----------------------------------------------------------------+
|                       Repository layer                         |
|  Repository<T>  EventRepository  StudentRepository             |
|  RegistrationRepository  AttendanceRepository  AdminRepository |
|  file:  Csv*Repository, PropertiesAdminRepository,             |
|         AbstractCsvRepository, StorageConfig                   |
|  mysql: MySql*Repository, MySqlSchema,                         |
|         MySqlConnectionFactory, DatabaseSettings               |
+-------------------------------+--------------------------------+
                                | reads / writes
                                v
+----------------------------------------------------------------+
|                 Persistent storage (selectable)                |
|  CSV (default): events.csv, students.csv, registrations.csv,   |
|                 attendance.csv, admin.properties, .seeded      |
|  MySQL (optional): events, students, registrations,            |
|                    attendance, admins tables                   |
+----------------------------------------------------------------+
```

The UI never opens a file or creates a repository. It receives an `AppContext` and calls services only. Sensitive service methods check the signed-in `Session` before touching data, so hiding a screen is never the only protection.

---

## 2. Package diagram

```text
com.eventpulse
 |-- Main
 |-- AppContext
 |-- SeedData
 |-- ScreenshotRunner
 |
 |-- model
 |    |-- Person (abstract)
 |    |    |-- Student
 |    |    `-- Admin
 |    |-- Event
 |    |-- Registration
 |    |-- Attendance
 |    |-- Role
 |    |-- EventStatus
 |    |-- RegistrationStatus
 |    `-- AttendanceStatus
 |
 |-- security
 |    |-- Session
 |    `-- AccessControl
 |
 |-- exception
 |    |-- EventPulseException (checked base)
 |    |    |-- ValidationException
 |    |    |-- InvalidEventException
 |    |    |-- DuplicateRegistrationException
 |    |    |-- EventFullException
 |    |    `-- InvalidLoginException
 |    |-- AccessDeniedException (unchecked)
 |    `-- StorageException (unchecked)
 |
 |-- util
 |    |-- CsvUtil
 |    |-- PasswordUtil
 |    |-- IdGenerator
 |    |-- DateUtil
 |    `-- Validation
 |
 |-- repository
 |    |-- Repository<T>
 |    |-- EventRepository
 |    |-- StudentRepository
 |    |-- RegistrationRepository
 |    |-- AttendanceRepository
 |    |-- AdminRepository
 |    |-- file
 |    |    |-- StorageConfig
 |    |    |-- AbstractCsvRepository<T>
 |    |    |-- CsvEventRepository
 |    |    |-- CsvStudentRepository
 |    |    |-- CsvRegistrationRepository
 |    |    |-- CsvAttendanceRepository
 |    |    `-- PropertiesAdminRepository
 |    `-- mysql
 |         |-- DatabaseSettings
 |         |-- MySqlConnectionFactory
 |         |-- MySqlSchema
 |         |-- AbstractJdbcRepository<T>
 |         |-- MySqlEventRepository
 |         |-- MySqlStudentRepository
 |         |-- MySqlRegistrationRepository
 |         |-- MySqlAttendanceRepository
 |         `-- MySqlAdminRepository
 |
 |-- service
 |    |-- AuthService
 |    |-- StudentService
 |    |-- EventService
 |    |-- RegistrationService
 |    |-- ParticipantService
 |    |-- AttendanceService
 |    |-- ReportService
 |    |-- ReportExporter
 |    `-- dto
 |         |-- EventInput
 |         |-- StudentInput
 |         |-- StudentSignup
 |         |-- ParticipantRow
 |         |-- DashboardStats
 |         |-- StudentOverview
 |         |-- EventSummary
 |         `-- TimelineEntry
 |
 `-- ui
      |-- Theme, Ui, Refreshable
      |-- LoginFrame, MainFrame, StudentMainFrame
      |-- component (GradientPanel, AuroraPanel, PageFade, LoginHeroPanel,
      |              RoundedPanel, CardPanel, StatCard, Chip, EventCard,
      |              GlowButton, NavButton, FormGrid, ThemeSwitcher,
      |              ToastHost, Confetti, CommandPalette, Motion, AssetLoader,
      |              CertificateExporter, ActivityChart, DonutChart, BarChart,
      |              MessageLabel, SimpleTableModel, StatusRenderer, WrapLayout)
      `-- panel (DashboardPanel, EventCalendarPanel, EventPanel,
                 RegistrationPanel, ParticipantPanel, AttendancePanel,
                 ReportPanel, SettingsPanel, StudentDashboardPanel,
                 ExploreEventsPanel, MyRegistrationsPanel, MyAttendancePanel,
                 StudentProfilePanel)
```

---

## 3. Domain class diagram

```text
                        +----------------------+
                        |  <<abstract>> Person |
                        +----------------------+
                        | - id : String        |
                        | - name : String      |
                        +----------------------+
                        | + getId()            |
                        | + getName()          |
                        | + setName(String)    |
                        | + role() : Role {abs}|
                        | + getRole() : String |
                        +----------+-----------+
                                   ^
                    +--------------+--------------+
                    |                             |
          +---------+---------+         +---------+---------+
          |      Student      |         |       Admin       |
          +-------------------+         +-------------------+
          | - usn : String    |         | - username        |
          | - department      |         | - passwordHash    |
          | - semester : int  |         | - salt            |
          | - email : String  |         | - iterations      |
          | - passwordHash    |         +-------------------+
          | - salt            |
          | - iterations      |
          | + hasPassword()   |
          | + role() : Role   |
          +-------------------+
           Admin: + role() : Role -> ADMIN
           Student: + role() : Role -> STUDENT

+---------------------------+        +----------------------------+
|           Event           |        |        Registration        |
+---------------------------+        +----------------------------+
| - eventId : String        |<------+| - registrationId : String  |
| - eventName : String      |  1   * | - studentId : String       |
| - category : String       |        | - eventId : String  -------+
| - eventDate : LocalDate   |        | - registrationDate         |
| - venue : String          |        | - status : RegistrationStatus
| - description : String    |        +----------------------------+
| - capacity : int          |                   1 |
| - status : EventStatus    |                     | 0..1
| - createdCount : int {st} |                     v
+---------------------------+        +----------------------------+
| + create(...) : Event {st}|        |         Attendance         |
| + isOpenForRegistration() |        +----------------------------+
+---------------------------+        | - attendanceId : String    |
                                     | - registrationId : String  |
            Student 1 ---- * Registration * ---- 1 Event
                                     | - status : AttendanceStatus
                                     | - markedDate : LocalDate   |
                                     +----------------------------+

Enumerations
  Role               : ADMIN, STUDENT
  EventStatus        : UPCOMING, COMPLETED, CANCELLED
  RegistrationStatus : CONFIRMED, CANCELLED
  AttendanceStatus   : UNMARKED, PRESENT, ABSENT
```

Relationships:

- A **Student** has many **Registrations**; an **Event** has many **Registrations**.
- A **Registration** has at most one **Attendance** row.
- **Admin** and **Student** are separate `Person` subtypes that override `role()`. `Person.getRole()` is final and derives the display label from that polymorphic call; `Session.forPerson(...)`, `AuthService` and the sidebar role label all use it. The `Role` carried by the session determines what a signed-in user may do.

---

## 4. Security model

```text
+-------------------------+          +---------------------------+
|        Session          |          |       AccessControl       |
+-------------------------+          +---------------------------+
| - accountId : String    |          | - current : Session {st}  |
| - displayName : String  |<---------| + current() : Session     |
| - loginName : String    |  holds   | + set(Session)            |
| - role : Role           |          | + requireAdmin()          |
| + isAdmin()             |          | + requireSelf(String)     |
| + isStudent()           |          | + clear()                 |
| + forPerson(Person,...) |          +-------------+-------------+
                                                   |
                                     throws AccessDeniedException
                                                   v
                              +--------------------------------------+
                              |  Sensitive service methods            |
                              |  EventService / RegistrationService   |
                              |  ParticipantService / AttendanceService|
                              |  ReportService / StudentService       |
                              +--------------------------------------+
```

- `AuthService.loginAdmin` and `AuthService.loginStudent` verify PBKDF2 credentials and publish a `Session` through `Session.forPerson(...)`, which obtains the role from the `Person` object's overridden `role()` method.
- `logout()` clears the session and restores the non-interactive system administrator used by tests and seeding.
- `AccessControl.requireSelf(studentId)` allows only the signed-in student whose account id matches; administrators and other students are rejected. Tests in TC28 verify the complete matrix.
- `AccessDeniedException` is an unchecked domain exception, so a UI can display the message without special-casing checked exceptions.

---

## 5. Repository interfaces

```text
                      +-----------------------------+
                      |      <<interface>>          |
                      |        Repository<T>        |
                      +-----------------------------+
                      | + findAll() : List<T>       |
                      | + save(T) : void            |
                      | + nextId() : String         |
                      +--------------+--------------+
     Sub-interfaces add typed lookups such as findById, findByUsn,
     findByEventId, deleteById and findByRegistrationId.
                                     ^
     +---------------+--------------+-------------+----------------+
     |               |              |             |                |
EventRepository StudentRepository RegistrationRepository AttendanceRepository
     ^               ^              ^             ^                ^
     |               |              |             |                |
CsvEventRepo  CsvStudentRepo  CsvRegistrationRepo CsvAttendanceRepo
                                                     PropertiesAdminRepository
                                                              ^
                                                       AdminRepository
```

`AbstractCsvRepository<T>` implements the CSV mechanics (`read`, `writeAll`, RFC 4180 quoting, atomic move) and leaves only `fromRow`, `toRow` and `idOf` to subclasses. The parallel `AbstractJdbcRepository<T>` does the same for MySQL, so every `MySql*Repository` only maps a `ResultSet` row and an entity's column values. `AppContext` chooses one family based on `db.properties`.

---

## 6. Service responsibilities

| Service | Key methods | Responsibility |
| --- | --- | --- |
| `AuthService` | `loginAdmin`, `loginStudent`, `logout`, `isAdmin`, `isStudent`, `currentUser` | Verify PBKDF2 credentials, publish and clear a role-aware session. |
| `StudentService` | `signup`, `updateProfile`, `changePassword`, `resetPassword`, `resetPasswordWithEmail`, `listStudents`, `findById` | Student account creation, profile maintenance, password lifecycle and admin listing. |
| `EventService` | `createEvent`, `updateEvent`, `cancelEvent`, `deleteEvent`, `listEvents`, `searchEvents`, `upcomingEvents` | Event validation, duplicate names, status and capacity rules. |
| `RegistrationService` | `register`, `registerForStudent`, `cancelRegistration`, `cancelForStudent`, `registrationsForStudent`, `confirmedCount`, `availableSeats` | Student upsert, duplicate check, capacity, self-service ownership, cancellation and attendance cleanup. |
| `ParticipantService` | `all`, `forEvent`, `forStudent`, `search(String)`, `search(String, SearchField)`, `recursiveFindUsn` | Flattened participant views, filtering, overloading and recursion demo. |
| `AttendanceService` | `roster`, `mark`, `markAllPresent`, `forStudent`, `presentCount`, `absentCount` | Roster assembly and tri-state attendance persistence. |
| `ReportService` | `dashboard`, `eventSummaries`, `upcomingSummaries`, `participants`, `studentOverview`, `recentRegistrations`, `registrationActivity`, `recentActivity` | Aggregation for the admin dashboard, reports and the student overview. |
| `ReportExporter` | `exportParticipants`, `exportSummaries` | RFC 4180 CSV export. |

Every method that mutates data or exposes admin-wide data begins with an `AccessControl` check.

---

## 7. Use case diagram

```text
                         +---------------------------+
                         |   Smart College Event     |
                         |      Coordinator          |
                         +---------------------------+
                                     |
          +--------------------------+---------------------------+
          |                          |                           |
          v                          v                           v
  +----------------+        +----------------+          +----------------+
  | Administrator  |        |  Student       |          |  Shared        |
  +----------------+        +----------------+          +----------------+
  | Manage events  |        | Create account |          | Sign in        |
  | Register student|       | Explore events |          | Show password  |
  | View participants       | Reserve seat   |          | Remember name  |
  | Reset password |        | Cancel seat    |          | Forgot password|
  | Mark attendance|        | View my events |          | Log out        |
  | View reports   |        | View my attend.|          +----------------+
  | Export CSV     |        | Edit profile   |
  | Change password|        | Change password|
  +-------+--------+        +--------+-------+
          |                          |
          +------------+-------------+
                       v
              +-------------------+
              |  Authorization    |
              |  (Session role)   |
              +-------------------+
```

Administrators can reach every admin use case. Students can reach only their own dashboard, self-registration, their registrations, their attendance and their profile. The service layer enforces this even if a screen is reached indirectly.

---

## 8. Sequence: role-aware login

```text
User          LoginFrame          AuthService          AccessControl     Workspace
 |                |                    |                    |               |
 | choose portal  |                    |                    |               |
 |--------------->|                    |                    |               |
 | credentials    |                    |                    |               |
 |--------------->| loginAdmin /       |                    |               |
 |                | loginStudent       |                    |               |
 |                |------------------->| find + PBKDF2      |               |
 |                |                    | verify             |               |
 |                |                    |------------------->| set(Session)  |
 |                |<-------------------| Session            |               |
 |                | open MainFrame or StudentMainFrame     |               |
 |<---------------|                    |                    |               |
```

On failure the password field is cleared and an inline error is shown. The application does not reveal whether the login name or the password was wrong.

Student sign-in is followed by `AccessControl.set(Session.student(...))`; admin sign-in publishes the admin session. Refresh calls, page loads and every service action therefore see the real role.

---

## 9. Sequence: administrator registration

```text
Admin        RegistrationPanel      RegistrationService     Repositories
  |                  |                       |                   |
  | fill form, click |                       |                   |
  |----------------->| confirm dialog        |                   |
  |                  | register(StudentInput, eventId)           |
  |                  |---------------------->| requireAdmin()    |
  |                  |                       | validate fields   |
  |                  |                       |------------------>| findById(event)
  |                  |                       |<------------------|
  |                  |                       | check status/date |
  |                  |                       | findByUsn / save  |
  |                  |                       |------------------>| students
  |                  |                       | findByStudentAndEvent
  |                  |                       |------------------>| registrations
  |                  |                       | ensureCapacity    |
  |                  |                       | save Registration |
  |                  |                       |------------------>|
  |                  |<----------------------| Registration      |
  | show success msg |                       |                   |
  |<-----------------|                       |                   |
```

Failure paths throw `ValidationException`, `InvalidEventException`, `DuplicateRegistrationException` or `EventFullException`; the panel shows the message inline.

---

## 10. Sequence: student self-registration

```text
Student      ExploreEventsPanel    RegistrationService     AccessControl
  |                  |                       |                   |
  | click Reserve    |                       |                   |
  |----------------->| registerForStudent(studentId, eventId)    |
  |                  |---------------------->| requireSelf(studentId)
  |                  |                       |------------------>|
  |                  |                       | check event open  |
  |                  |                       | check duplicate   |
  |                  |                       | ensure capacity   |
  |                  |                       | save registration |
  |                  |<----------------------| Registration      |
  | success banner   |                       |                   |
  |<-----------------|                       |                   |
```

The student id comes from the active session, not from the screen. A student therefore cannot reserve or cancel a seat for anybody else. The same ownership check protects the "My Registrations", "My Attendance" and profile calls.

---

## 11. Sequence: attendance staging and save

```text
Admin        AttendancePanel        AttendanceService        AttendanceRepository
  |                |                       |                        |
  | choose event   |                       |                        |
  |--------------->| roster(eventId)       |                        |
  |                |---------------------->| requireAdmin()         |
  |                |                       | load event + students  |
  |                |                       | load registrations     |
  |                |                       | load attendance        |
  |                |<----------------------| List<ParticipantRow>   |
  | select rows    |                       |                        |
  | click Present  | draft.put(regId,PRESENT)  (local only)         |
  |--------------->| pending column + chips update                   |
  | click Save     | confirmation dialog   |                        |
  |--------------->| mark(regId, PRESENT) for each staged row       |
  |                |---------------------->| validate status        |
  |                |                       | findByRegistrationId   |
  |                |                       |------------------------>|
  |                |                       | update or insert       |
  |                |                       |------------------------>|
  |                |<----------------------|                        |
  | reload roster  |                       |                        |
  |<---------------|                       |                        |
```

A missing attendance row is displayed as **Unmarked**. Only `PRESENT` and `ABSENT` are written to `attendance.csv`. Because staging happens in the panel, closing or discarding the screen leaves persisted data untouched.

---

## 12. Data model (CSV)

```text
events.csv
  event_id | event_name | category | event_date | venue | description | capacity | status
     1          1            1          1           1          1            1        1

students.csv
  student_id | usn | name | department | semester | email | password_hash | salt | iterations
       1        1     1         1           1        1          1            1        1

registrations.csv
  registration_id | student_id | event_id | registration_date | status
          1              1           1             1              1
          |              |           |
          |              |           +--> events.event_id
          |              +---------------> students.student_id
          +------------------------------> unique per (student_id, event_id)

attendance.csv
  attendance_id | registration_id | status | marked_date
         1               1            1          1
                          |
                          +--> registrations.registration_id (0..1 per registration)

admin.properties
  admin.id=ADM-001
  admin.username=admin
  admin.hash=<base64 PBKDF2 hash>
  admin.salt=<base64 salt>
  admin.iterations=120000
```

Files are written with a header row, RFC 4180 quoting and a trailing newline. Writes go to a temporary file in the same folder, then replace the original with an atomic move. Older six-column `students.csv` rows load with empty credential fields and can be claimed at signup.

### Optional MySQL schema

```text
events(event_id PK, event_name, category, event_date, venue,
       description, capacity, status, UNIQUE(event_name, event_date))

students(student_id PK, usn UNIQUE, name, department, semester, email,
         password_hash, salt, iterations)

registrations(registration_id PK, student_id FK, event_id FK,
              registration_date, status, UNIQUE(student_id, event_id))

attendance(attendance_id PK, registration_id FK UNIQUE,
           status, marked_date)

admins(admin_id PK, username UNIQUE, password_hash, salt, iterations)
```

Foreign keys use `ON DELETE CASCADE` to keep registrations and attendance consistent. `MySqlSchema` creates these tables automatically on first connection and migrates older student tables by adding the credential columns. The CSV and MySQL stores are independent; `db.properties` selects one at startup.

---

## 13. Design decisions

| Decision | Reason |
| --- | --- |
| Repository interfaces + CSV implementations | The default storage needs no server, so the project runs on any lab PC. |
| Optional MySQL implementations behind the same interfaces | Demonstrates JDBC and a relational schema without touching services or UI; enabled with `db.properties`. |
| Real `ADMIN` / `STUDENT` roles plus service checks | Hiding a navigation item is cosmetic; authorization must survive direct service calls and alternate UIs. |
| PBKDF2 for both admin and student passwords | One credential policy for every account, with salted, slow hashes. |
| Session-owned student id | Student self-service derives the id from the session, so ownership checks cannot be bypassed from the screen. |
| Human-readable sequential IDs | Easy to quote in reports, demos and viva questions. |
| Presence of a registration row means the seat is reserved; status is a column | Reactivating a cancelled registration preserves history and keeps one row per student/event. |
| Attendance is not stored as UNMARKED | A missing row can always be interpreted as unmarked; no redundant data. |
| Attendance is staged in the panel before saving | Prevents accidental writes while a coordinator works through a roster. |
| Events with registrations cannot be deleted | Prevents orphaned registrations and lost attendance history. |
| Validation and authorization in services | Guarantees rules even if a different UI or test calls the service. |
| CSV + temp file + atomic move | Safer than rewriting the original file in place. |
| `AppContext` composition root | Single place to wire dependencies; screens are easy to test and reason about. |
| Custom-painted Swing visuals | Keeps the project dependency-light while still delivering gradients, animation and a 2.5D hero without JavaFX or OpenGL. |
| FlatLaf through `UIManager` + `Ui` factory | Consistent look without repeating style strings in every panel. |

---

## 14. Syllabus mapping

| Concept | Where it appears |
| --- | --- |
| Classes and objects | All model and service classes |
| Encapsulation | Private fields with getters/setters in model classes |
| Inheritance | `Person` -> `Student`, `Admin` |
| Abstraction | `Repository<T>` and its sub-interfaces; abstract classes `Person`, `AbstractCsvRepository<T>`, `AbstractJdbcRepository<T>` |
| Polymorphism | `Person.role()` overridden by `Admin`/`Student` and called through `Person` in `Session.forPerson` and the UI; `Repository<T>` implemented by CSV and MySQL repositories; `Refreshable` panels |
| Constructors / `this` | Every entity and service |
| Method overloading | `ParticipantService.search(...)` x2, `Ui.scroll(...)` x2 |
| Static members | `Event.createdCount`, `Event.create`, `PasswordUtil`, `CsvUtil`, `AccessControl` |
| Recursion | `ParticipantService.recursiveFindUsn` |
| Arrays | USN array in the binary search, CSV row arrays, activity counts |
| Collections | `ArrayList`, `HashMap`, `LinkedHashMap`, streams |
| Generics | `Repository<T>`, `AbstractCsvRepository<T>`, `JComboBox<T>` |
| Enums | `Role`, `EventStatus`, `RegistrationStatus`, `AttendanceStatus`, `BackgroundPreset` |
| Exception handling | Checked domain exceptions, `AccessDeniedException`, `StorageException`; friendly `IllegalArgumentException`/`IOException` handling for artwork import |
| File handling | `CsvUtil`, `AbstractCsvRepository`, `PropertiesAdminRepository`, `BackgroundSettings` (hash-named copies in `data/backgrounds/`), `GifAnimation` |
| GUI / event handling | Swing panels, listeners, `CardLayout`, `JTable`, custom `paintComponent`, Java2D glass-pane overlay (`FestivalIntro`), layered backdrop (`BackgroundLayer`), key bindings |
| Threading basics | Startup and dialogs on the Swing event dispatch thread; `javax.swing.Timer` for chart, backdrop and intro animation; daemon scene loader in the intro |
| Security | PBKDF2 hashing, role sessions, service-layer authorization and ownership checks; path-traversal guards and image validation on custom backgrounds |
| Multimedia APIs (JDK) | `javax.imageio` GIF writer/reader (`BackgroundGifGenerator`, `GifAnimation`), Java2D procedural art, `javax.sound.midi` sequence composition (`FestivalMusic`) |

---

## 15. Festival background, intro and soundtrack subsystem

### Class collaboration

```text
BackgroundPreset (enum: NONE, FESTIVAL_STAGE, CAMPUS_LIGHTS, CULTURAL_NIGHT)
        |
        v
BackgroundChoice (immutable value: NONE / PRESET / CUSTOM, normalised path + display name)
        ^                                  ^
        |                                  |
        |                                  +--> BackgroundSettings (load/store, custom import,
        |                                                 CRC32 naming, listener list, session override)
        |                                                            |
        |                                                            v
        |                                                Preferences node com/eventpulse/appearance
        |                                                + data/backgrounds/custom-<crc32>.<ext>
        |
GifAnimation (frames, delays, loop timeline) <--- BackgroundLayer (extends AuroraPanel)
        ^                                                 |
        |                                                 v
BackgroundGallery ---> BackgroundPickerDialog    MainFrame / StudentMainFrame header + backdrop
        |             \--> BackgroundCard (embedded in SettingsPanel / StudentProfilePanel)

FestivalIntro (glass-pane overlay, ~30 fps Java2D)
        |-- uses 3 x GifAnimation scenes (BackgroundPreset)
        |-- uses FestivalMusic (MIDI sequence + Gervill synthesizer)
        +-- checks IntroPreferences + Motion.isReduced()
LoginFrame.enterWorkspace -> FestivalIntro.maybeShow(workspace, celebrate)
```

### Sequence: sign-in with festival intro

```text
LoginFrame      AuthService      StudentMainFrame/     FestivalIntro        IntroPane          FestivalMusic     Toast/Confetti
   |                |              MainFrame                 |                   |                    |                  |
   |-- login ------>|                                          |                   |                    |                  |
   |<-- student ---|                                          |                   |                    |                  |
   |-- new workspace + setVisible(true) --------------------->|                   |                    |                  |
   |-- maybeShow(workspace, celebrate) ----------------------->|                   |                    |                  |
   |                |        (suppressed | disabled | Reduce motion) -> false     |                    |                  |
   |                |                                          |-- install pane -->|                    |                  |
   |                |                                          |                   |-- load 3 GIFs ---->|                  |
   |                |                                          |                   |-- start(timer) --->|                  |
   |                |                                          |                   |-- play if sound -->|-- MIDI sequence  |
   |                |                                          |                   |                    |<- Gervill synth  |
   |                |                                          |<-- click / Enter / Space / Esc / timer / M toggle       |
   |                |                                          |                   |-- beginExit() ---->|                  |
   |                |                                          |<-- restore bindings, stop music, clear glass pane        |
   |<----------------------------------- onFinished -------------------------------------------------------- toast + burst
```

### Sequence: choosing or importing a background

```text
User         BackgroundGallery   BackgroundPickerDialog     BackgroundSettings          Preferences        BackgroundLayer / frames
 |                  |                     |                       |                         |                      |
 |-- click tile --->|                     |                       |                         |                      |
 |                  |-- save(choice) -------------------------------------------------------->|-- store keys ------->|
 |                  |                     |                       |-- notifyListeners() --->|                      |
 |                  |                     |                       |                         |-- applyChoice() ---->|
 |                  |                     |                       |                         |   reload GifAnimation|
 |                  |                     |                       |                         |   applyHeaderChrome()|
 |-- Choose image/GIF... ----------------->|                       |                         |                      |
 |-- pick file --------------------------->|-- installCustom(path) ->| validate + copy to data/backgrounds/    |
 |                  |                     |<- custom choice -------|                         |                      |
 |                  |                     |-- save(choice) ------->|-- store + notify ----------------------------->|
```

### Preferences and data keys

| Key / location | Values | Meaning |
| --- | --- | --- |
| `com/eventpulse/appearance` -> `background.mode` | `none`, `preset`, `custom` | Which kind of background is active. Unknown values fall back to the stored preset, then default Festival stage. |
| `background.preset` | `festival-stage`, `campus-lights`, `cultural-night`, `none` | Selected preset id; tolerant lookup (`fromId`) also accepts enum-style names. |
| `background.customFile` | file name only | Base name under `data/backgrounds/`; resolved with `Path.getFileName()` and a `startsWith(folder)` check so traversal is rejected. |
| `background.customName` | original file name | Display label shown on the custom tile. |
| `festivalIntro.enabled` | `true` / `false` | Whether the intro plays automatically after sign-in. |
| `festivalIntro.sound` | `true` / `false` | Whether the synthesized soundtrack starts with the intro. |
| `data/backgrounds/custom-<crc32>.<ext>` | GIF / PNG / JPG | Validated imported artwork (max 60 MB; `.jpeg` normalised to `.jpg`), deduplicated by CRC32 content hash. |

### Constraints and safeguards

- **No codec dependency:** the JDK has no MP4/H.264/WebM decoder, so the festival sequence is painted live with Java2D and the bundled scenes are original animated GIFs. User footage is accepted as GIF frames or a PNG/JPG still.
- **GIF bounds:** `GifAnimation` caps decoding at 140 frames and 1440 px on the long edge, clamps delays to 20-2000 ms and treats zero delays as 100 ms. Static images decode as one still frame.
- **Audio resilience:** `FestivalMusic.start()` returns `false` if the synthesizer or output device is unavailable; the intro proceeds silently.
- **Accessibility:** Reduce motion freezes `BackgroundLayer` on frame 0, skips automatic intro playback after sign-in, and renders a still poster when the intro is replayed.
- **Session override:** `BackgroundSettings.setSessionOverride(...)` lets `ScreenshotRunner` force a deterministic scene without modifying saved user preferences.
