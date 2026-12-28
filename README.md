# EventPulse - Smart College Event Coordinator

EventPulse is a premium desktop application for college event administration, written entirely in **Java 17** with **Java Swing** and the **FlatLaf** modern look-and-feel. It covers the full lifecycle of a campus event - creating events, registering students, managing participants, marking attendance and exporting reports - across two separate experiences:

- an **Administrator portal** for running the whole event programme;
- a **Student portal** where students sign up, discover events, reserve their own seat, review participation and manage their profile.

The interface uses a midnight-navy / electric-violet / neon-cyan identity with gradient panels, rounded cards, soft shadows, animated charts and a living, artwork-driven login hero. After sign-in, a cinematic pure-Java festival experience adds three original animated school-event backgrounds, a glass-pane intro overlay and a live-synthesised MIDI soundtrack - no browser, no video codec and no bundled third-party media. It ships with two interchangeable storage backends: **CSV files** (default, zero setup) and **MySQL 8** (optional, enabled by a config file). The same services and screens run on either backend.

**Download for Windows:** [EventPulse 1.0.0 portable ZIP](https://github.com/AnkithaShanubhogh/EventPulse-Smart-College-Event-Coordinator/releases/latest/download/EventPulse-1.0.0-windows-x64.zip) - a self-contained desktop build with a bundled Java 17 runtime. Extract it and run `Start EventPulse.bat`; no Java installation is needed.

![Administrator login](docs/screenshots/01-login-admin.png)

---

## Highlights

| Area | What it does |
| --- | --- |
| **Two real roles** | `ADMIN` and `STUDENT` sessions with salted PBKDF2 passwords; services authorize every sensitive operation, not just the navigation. |
| **Full-window login** | The living artwork fills the entire window - slow pan, twinkling stars, drifting aurora glows, cursor parallax and click sparkles - with the brand story on the left and the sign-in form floating on a translucent glass card. Portal tabs (Admin / Student), show/hide password, remembered login name, loading feedback, inline validation and a student forgot-password flow all sit in the card. |
| **Student portal** | Dashboard, Explore Events, Calendar, My Registrations, My Attendance and My Profile - with no administrator controls exposed. |
| **Event management** | Create, edit, cancel and delete events; capacity, status and duplicate-name rules; live search, status filters and seat badges. |
| **Event calendar** | A month-at-a-glance grid in both portals: colour-coded event chips per day, today highlighting, month navigation and a detail strip for the selected day. |
| **Participation certificates** | Students can export a high-resolution PNG certificate for any confirmed, attended event, complete with event, venue, date and certificate ID. |
| **Student registration** | Administrators register a student by USN; students self-register. Both paths enforce duplicates, capacity and event status. |
| **Participants** | Search by name / USN / event, filter by status and attendance, inspect details, cancel a booking and reset a student's portal password. |
| **Attendance** | Per-event roster with staged Present / Absent selections, live chips and one confirmed save. |
| **Reports** | Live totals, a full event-wise report table (first screen, scroll-safe on small laptops), participation bar chart, attendance donut, scope filters and CSV export. |
| **Admin dashboard** | Totals for events, registrations, seats and attendance; upcoming events; recent registrations; 7-day activity chart; attendance analytics; quick actions and an activity timeline. |
| **Settings** | Change the administrator password, switch appearance, pick the workspace background and intro options, turn on **Reduce motion**, review the storage backend and the security model. |
| **Light, Dark and System** | A three-way appearance switcher in the login hero, both workspace headers and Settings. System mode follows the desktop light/dark preference, re-checks when the window regains focus and remembers the choice on this computer. Eight accent palettes - Cosmic Violet, Ocean Pulse, **Indigo Gold**, **Sky Blue**, **Light Purple**, Emerald Aurora, Sunset Coral and Royal Gold - restyle highlights, charts, buttons and the sidebar; **Light + Indigo Gold** (indigo `#4F46E5` with amber `#F59E0B`) is tuned for bright daylight projectors, while **Sky Blue** and **Light Purple** tint the light canvas and keep the airy look. Cards are translucent glass panes with darker muted text and solid dialogs/popups, so the chosen artwork shows through without hurting readability. |
| **Feels alive** | Slide-in toasts, confetti on confirmed actions, count-up dashboard numbers, springy buttons with click ripples, countdown chips, segmented seat heatmaps, a cursor-tracking glass sheen on event cards, a soft page fade, a living festival backdrop and a `Ctrl+K` command palette for instant navigation. |
| **Living login hero** | `assets/login-hero.png` fills the whole window as a full-bleed cinematic shot, with the form on a frosted glass card so the art keeps showing through. Twinkling bokeh, drifting violet/cyan glows, a passing light sweep, a breathing push-in, cursor parallax and a sparkle burst on click keep it alive. `make-gif.bat` exports a seamless 960x540, 45-frame loop to `assets/login-hero.gif` with the JDK's built-in GIF writer. |
| **Festival backgrounds** | Three original procedural scenes - **Festival stage**, **Campus lights** and **Cultural night** - loop as seamless 800x450 animated GIFs behind the workspace, with a glass header treatment. Pick **None** for the live aurora, or import your own GIF, PNG or JPG; it is validated, copied into `data/backgrounds/` under a content-hash name and remembered on this computer. Workspace cards float over it as translucent glass panes, so the active scene stays visible behind the data in both light and dark themes. |
| **Cinematic festival intro** | A 3-scene Java2D montage plays on the frame's glass pane after sign-in: film letterboxing, kinetic typography, stage beams, flowing ribbons, confetti motes and a pulsing **TAP TO ENTER** ring. Click or press `Enter`/`Space`/`Esc` to skip; it auto-enters after about 12 seconds. Toggle it or its music in Settings/My Profile, or replay it from `Ctrl+K`. |
| **Original live soundtrack** | `FestivalMusic` composes an 8-bar, 126 BPM anthem in A minor (Am-F-C-G) as MIDI data and plays it through the JDK's built-in synthesizer: saw lead, warm pad, square arpeggio, synth bass and a four-on-the-floor drum groove. No audio files are shipped; if no audio device is available the intro simply stays silent. |
| **Calm mode** | **Settings -> Reduce motion** turns off confetti, page fades, hero drift, count-ups and background GIF motion, and skips the intro autoplay for accessibility or slower machines. Replaying the intro in calm mode shows a still poster. The choice is remembered. |

Other details:

- **Two storage backends**: CSV by default; optional MySQL 8 via `db.properties`, with the same repository interfaces and automatic schema creation.
- **Modern design system**: centralised `Theme`, reusable `GlowButton`, `CardPanel`, `StatCard`, `Chip`, `EventCard`, `ThemeSwitcher`, `ToastHost`, `Confetti`, `CommandPalette`, `PageFade`, `AuroraPanel`, `LoginHeroPanel`, `CertificateExporter`, `Motion`, `AssetLoader`, `ActivityChart`, `DonutChart` and `BarChart`.
- **Pure-Java festival media stack**: `BackgroundPreset`, `BackgroundChoice`, `GifAnimation`, `BackgroundSettings`, `BackgroundLayer`, `BackgroundGallery`, `BackgroundPickerDialog`, `BackgroundCard`, `FestivalIntro`, `FestivalMusic` and `IntroPreferences`, with `tools/BackgroundGifGenerator` producing the bundled scenes from code.
- **Theme-aware from day one**: every colour is a semantic token (`BACKGROUND`, `CARD`, `TEXT`, `BORDER`, `ACCENT`...), so custom-painted cards, chips and charts switch cleanly between light and dark.
- **Safe storage**: RFC 4180 CSV quoting and atomic temp-file writes, so a crash cannot leave half-written data.
- **Readable IDs**: `EVT-001`, `STU-001`, `REG-001`, `ATT-001`, `ADM-001`.
- **Tested**: 36 automated test cases (`test.bat`) with zero external test libraries, including OOP concept checks, boundary and invalid inputs, role authorization, student self-service, persistence coverage, GIF decoding/import validation and MIDI composition checks.
- **VS Code ready**: `.vscode` launch configurations, tasks and Java project settings are included.

---

## Requirements

- **JDK 17** or newer (tested with Oracle JDK 17.0.12). The batch scripts locate a JDK 17+ automatically from `JAVA_HOME`, common install folders or `PATH`, so an older `java` earlier on `PATH` does not break them.
- **VS Code** with the *Extension Pack for Java* (recommended), or any terminal with JDK 17 on `PATH`.
- No Maven or Gradle required. FlatLaf 3.8 and MySQL Connector/J 8.4 are bundled in `lib/`.
- **MySQL is optional.** CSV storage needs nothing extra; MySQL 8 is only required if you enable the database backend.
- Packaging (`package.bat`) needs a JDK 17+ that includes `jlink` (the standard JDK does).

---

## Running the project

### Option A - VS Code (recommended)

1. Open the **project folder** in VS Code (`File > Open Folder...`).
2. Wait for the Java extension to finish importing (the status bar shows a progress indicator).
3. Open **Run and Debug** (`Ctrl+Shift+D`) and choose **Run EventPulse**, or press `F5`.
   - `Run TestRunner` runs the automated tests.
   - `Capture Screenshots` regenerates `docs/screenshots` for both portals.
4. Sign in through the **Admin** or **Student** tab (see [Default accounts](#default-accounts-and-demo-data)).

> If VS Code shows red squiggles on the first open, run `Java: Clean Java Language Server Workspace` from the command palette. The project is a plain Java project, not a Maven project.

### Option B - Batch scripts (Windows)

```bat
build.bat           :: locates JDK 17+, compiles src + test into bin\ and copies assets\
run.bat             :: builds, then starts the desktop application
test.bat            :: builds, then runs the 36 automated test cases
setup-db.bat        :: builds, then runs the optional MySQL setup helper
make-gif.bat        :: builds, then exports assets\login-hero.gif from the hero art
make-backgrounds.bat :: builds, then regenerates the three animated GIFs in assets\backgrounds\
package.bat         :: builds a portable, self-contained release for Windows
```

> The scripts share `tools\locate-jdk.bat` and `tools\find-jdk.ps1`, which pick the newest installed JDK 17 or newer. Set `JAVA_HOME` or `EVENTPULSE_JDK_HOME` to force a specific JDK.

### Option C - Manual commands (PowerShell)

Make sure `javac` and `java` below resolve to the same JDK 17+ installation:

```powershell
Get-ChildItem -Recurse src,test -Filter *.java |
  ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' } |
  Set-Content sources.txt
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin "@sources.txt"
java -Dfile.encoding=UTF-8 -cp "bin;lib/*" com.eventpulse.Main
Remove-Item sources.txt
```

---

## Packaging a desktop build (GitHub Releases)

EventPulse is a desktop Java Swing application, so it is distributed as a **portable ZIP on GitHub Releases**, built automatically by the included GitHub Actions workflow.

### Build the ZIP locally

```bat
package.bat
```

This compiles the app and writes `dist\EventPulse-1.0.0-windows-x64.zip` (about 42 MB, including the bundled runtime and animated event scenes). The ZIP contains:

- `Start EventPulse.bat` - the normal way to launch the app
- `Create Desktop Shortcut.bat` - optional desktop icon
- `app\EventPulse.jar` + `app\lib\*.jar` - the application and its libraries
- `runtime\` - a bundled Java 17 runtime, so **no Java install is needed**
- `data\` - where your CSV data is stored
- `README.txt` - quick start and demo accounts

The bundled runtime is created with `jlink` and launched through its signed `java.exe`. This matters on Windows 11 machines with **Smart App Control** turned on: an unsigned custom `.exe` is blocked, while the signed Java runtime runs normally. If Windows still flags the downloaded ZIP, right-click it, choose *Properties*, tick **Unblock**, then extract it.

### Publish with GitHub Actions

The workflow at `.github/workflows/release.yml` builds and tests on `windows-latest`, produces the ZIP and attaches it to a GitHub Release.

1. Create the repository and push the project:

   ```bat
   git init
   git add .
   git commit -m "EventPulse 1.0.0"
   git branch -M main
   git remote add origin https://github.com/<your-user>/<your-repo>.git
   git push -u origin main
   ```

2. Tag a release and push the tag:

   ```bat
   git tag v1.0.0
   git push origin v1.0.0
   ```

3. Open **Actions** in GitHub - the *Release* workflow builds the app and publishes `v1.0.0` with the ZIP attached. You can also run it manually from the **Run workflow** button.

Share the Release page link; anyone can download the ZIP, extract it anywhere and run `Start EventPulse.bat`.

> The workflow runs `build.bat`, the 36-test suite and `package.bat`, so a release can only be published if everything passes.

---

## Optional MySQL backend

EventPulse uses **CSV by default**. To connect it to MySQL 8:

1. Make sure the **MySQL80** service is running.
2. Run:

   ```bat
   setup-db.bat
   ```

   Or use the VS Code task **setup MySQL database**.
3. Enter your MySQL **root password** when prompted. Accept the defaults for
   host, port and names, or choose your own.
4. The setup script will:
   - create the `eventpulse` database,
   - create a dedicated `eventpulse` MySQL user with the password you choose,
   - write `db.properties`,
   - create all tables automatically,
   - seed the default admin and demo data,
   - verify the connection by opening the real application context.
5. Start the app normally with `run.bat` or `F5`.

The root password is used only for that one setup connection and is **never
written to disk**. Only the dedicated application password goes into
`db.properties`, which is excluded by `.gitignore`.

### Manual configuration

Copy `db.properties.example` to `db.properties` and edit it:

```properties
db.enabled=true
db.url=jdbc:mysql://localhost:3306/eventpulse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
db.user=eventpulse
db.password=your-password
```

The schema is created automatically on the next start. To return to CSV,
delete `db.properties` or set `db.enabled=false`.

The sidebar footer always shows the active store, either **Storage: CSV files**
or **Storage: MySQL**, so it is obvious which backend is in use.

> The CSV and MySQL stores are independent. Enabling MySQL does not import
> existing CSV rows; a new database starts with the demo data. Use the Reports
> screen to export CSV data for reference before switching.

---

## Screens

### Administrator portal

| Login | Dashboard |
| --- | --- |
| ![Admin login](docs/screenshots/01-login-admin.png) | ![Dashboard](docs/screenshots/03-dashboard.png) |

| Festival intro after sign-in | Custom artwork background |
| --- | --- |
| ![Festival intro](docs/screenshots/03a-festival-intro.png) | ![Custom background](docs/screenshots/03c-admin-custom-background.png) |

| Calendar | Events |
| --- | --- |
| ![Calendar](docs/screenshots/03b-admin-calendar.png) | ![Events](docs/screenshots/04-events.png) |

| Register student | Participants |
| --- | --- |
| ![Registration](docs/screenshots/05-registration.png) | ![Participants](docs/screenshots/06-participants.png) |

| Attendance | Reports |
| --- | --- |
| ![Attendance](docs/screenshots/07-attendance.png) | ![Reports](docs/screenshots/08-reports.png) |

| Background picker | Settings |
| --- | --- |
| ![Background picker](docs/screenshots/09b-background-picker.png) | ![Settings](docs/screenshots/09-settings.png) |

### Student portal

| Student login | Student dashboard |
| --- | --- |
| ![Student login](docs/screenshots/02-login-student.png) | ![Student dashboard](docs/screenshots/10-student-dashboard.png) |

| Explore events | Calendar |
| --- | --- |
| ![Explore events](docs/screenshots/11-student-explore.png) | ![Student calendar](docs/screenshots/10b-student-calendar.png) |

| My registrations | My attendance |
| --- | --- |
| ![My registrations](docs/screenshots/12-student-registrations.png) | ![My attendance](docs/screenshots/13-student-attendance.png) |

| My profile | Custom artwork in the student portal |
| --- | --- |
| ![My profile](docs/screenshots/14-student-profile.png) | ![Student custom background](docs/screenshots/10c-student-custom-background.png) |

---

## Default accounts and demo data

On first launch EventPulse creates:

- the administrator `admin` with password `admin123`;
- one student portal account, USN `1AB21CS001`, password `student123`;
- four demo events, five students, eight registrations and three attendance records so the dashboards are not empty.

Credentials are **never shown on the login screen**. The table below is for this README and for your own verification only.

| Portal | Login | Password |
| --- | --- | --- |
| Administrator | `admin` | `admin123` |
| Student | `1AB21CS001` | `student123` |

Every password is stored as a salted **PBKDF2-HMAC-SHA256** hash (120,000 iterations), never as plaintext.

The demo data is created once. With CSV it is guarded by `data/.seeded`; with MySQL it is inserted when the `events` table is empty. Delete the CSV `data` folder, or drop/recreate the database, to start fresh. The default admin is always recreated if missing.

> **Changing passwords:** administrators use **Settings -> Change administrator password**. Students use **My Profile -> Change password**. A student who forgets a password can use **Forgot password?** on the student tab, which requires the USN and the registered email to match. An administrator can also reset a student password from **Participants**. To recover a locked CSV administrator account, delete `data/admin.properties` and restart; for MySQL, delete the admin row and restart.

---

## Project structure

```text
EVENT PULSE-SMART COLLEGE EVENT COORDINATOR/
├── src/com/eventpulse/
│   ├── Main.java                    Application entry point
│   ├── AppContext.java              Wires repositories to services once; picks CSV or MySQL
│   ├── SeedData.java                First-run admin, demo student and demo data
│   ├── DatabaseSetup.java           Interactive MySQL setup helper
│   ├── ScreenshotRunner.java        Optional PNG capture helper for both portals
│   ├── model/                       Person, Admin, Student, Event, Registration, Attendance,
│   │                                Role + status enums
│   ├── security/                    Session, AccessControl, Role-aware authorization
│   ├── repository/                  Repository interfaces (abstractions)
│   │   ├── file/                    CSV + properties implementations
│   │   └── mysql/                   JDBC implementations, schema, connection settings
│   ├── service/                     Business rules and authorization
│   │   ├── AuthService.java         Admin + student sign-in, role session
│   │   ├── StudentService.java      Signup, profile, password change/reset
│   │   ├── EventService.java
│   │   ├── RegistrationService.java
│   │   ├── ParticipantService.java
│   │   ├── AttendanceService.java
│   │   ├── ReportService.java       Admin + student analytics
│   │   ├── dto/                     EventInput, StudentInput, StudentSignup, ParticipantRow,
│   │   │                            DashboardStats, StudentOverview, TimelineEntry...
│   │   └── ReportExporter.java      CSV export
│   ├── util/                        CsvUtil, PasswordUtil, Validation, DateUtil, IdGenerator,
│   │                                PreferenceSupport
│   ├── exception/                   Checked + unchecked domain exceptions
│   ├── tools/                       BackgroundGifGenerator (procedural event-scene GIFs)
│   └── ui/                          Swing screens
│       ├── Theme.java, Ui.java      Palette, typography and widget factory
│       ├── LoginFrame.java          Full-window artwork login + glass form card
│       ├── MainFrame.java           Administrator sidebar + CardLayout workspace
│       ├── StudentMainFrame.java    Student sidebar + CardLayout workspace
│       ├── component/               RoundedPanel, CardPanel, StatCard, Chip, EventCard,
│       │                            NavButton, FormGrid, GlowButton, GradientPanel, AuroraPanel,
│       │                            ThemeSwitcher, ToastHost, Confetti, CommandPalette, PageFade,
│       │                            CertificateExporter, LoginHeroPanel, Motion, AssetLoader,
│       │                            ActivityChart, DonutChart, BarChart,
│       │                            MessageLabel, SimpleTableModel, StatusRenderer, WrapLayout,
│       │                            BackgroundPreset, BackgroundChoice, GifAnimation,
│       │                            BackgroundSettings, BackgroundLayer, BackgroundGallery,
│       │                            BackgroundPickerDialog, BackgroundCard, FestivalIntro,
│       │                            FestivalMusic, IntroPreferences
│       └── panel/                   Admin panels + StudentDashboardPanel, ExploreEventsPanel,
│                                    EventCalendarPanel, MyRegistrationsPanel, MyAttendancePanel,
│                                    StudentProfilePanel, SettingsPanel
├── test/com/eventpulse/TestRunner.java
├── lib/flatlaf-3.8.jar
├── lib/mysql-connector-j-8.4.0.jar
├── data/                            Created at runtime for CSV mode (+ data/backgrounds/ custom art)
├── db.properties.example            MySQL settings template
├── docs/                            Test cases, UML, developer handoff and screenshots
├── assets/                          Login hero artwork + exported GIF
│   └── backgrounds/                 Three generated animated event scenes (800x450, 20 frames)
├── build.bat / run.bat / test.bat / make-gif.bat / make-backgrounds.bat
├── package.bat                      Portable Windows release (jlink runtime + ZIP)
├── tools/                           JDK 17 locator, icon and shortcut helper scripts
├── .github/workflows/release.yml    Builds and publishes GitHub Releases
├── setup-db.bat                     One-time MySQL setup
└── .vscode/                         launch.json, tasks.json, settings.json
```

### Where the data lives

| File | Contents |
| --- | --- |
| `data/events.csv` | `event_id, name, category, date, venue, description, capacity, status` |
| `data/students.csv` | `student_id, usn, name, department, semester, email, password_hash, salt, iterations` |
| `data/registrations.csv` | `registration_id, student_id, event_id, registration_date, status` |
| `data/attendance.csv` | `attendance_id, registration_id, status, marked_date` |
| `data/admin.properties` | PBKDF2 hash, salt and iteration count per administrator |
| `data/backgrounds/` | Custom GIF/PNG/JPG backgrounds copied on import, named `custom-<crc32>.<ext>` |
| `data/.seeded` | Marker so demo data is only inserted once |

Older six-column `students.csv` files still load; the missing credential columns are treated as "no portal password yet", and the student can claim the record at signup.

The data directory defaults to `<project>/data`. Override it with:

```bat
java -Deventpulse.data.dir="D:\eventpulse-data" -cp "bin;lib\*" com.eventpulse.Main
```

In MySQL mode the same information is stored in five InnoDB tables:

| Table | Contents |
| --- | --- |
| `events` | Event details, capacity and status; unique `(event_name, event_date)` |
| `students` | Student details and PBKDF2 credentials; unique `usn` |
| `registrations` | Links students to events; unique `(student_id, event_id)` |
| `attendance` | One row per marked registration; unique `registration_id` |
| `admins` | PBKDF2 hash, salt and iterations per administrator |

Foreign keys and `ON DELETE CASCADE` keep registrations and attendance consistent.
The schema is created automatically by `MySqlSchema` on first connection.

---

## Roles and security

| Capability | Administrator | Student |
| --- | --- | --- |
| Sign in | Yes | Yes |
| Create / update / cancel / delete events | Yes | No |
| Register a student manually | Yes | No |
| View every participant and reset portal passwords | Yes | No |
| Mark attendance | Yes | No |
| Read dashboards / reports | Yes | Own overview only |
| Self-register and cancel own seat | n/a | Yes |
| Edit own profile and change own password | Admin password in Settings | Yes |

- Authentication publishes a real `Session` carrying an `ADMIN` or `STUDENT` role.
- `AccessControl.requireAdmin()` and `AccessControl.requireSelf(studentId)` guard sensitive service methods. Hiding a navigation item is never the only protection.
- `AccessDeniedException` is returned for cross-role or cross-student access attempts.
- Passwords are verified with constant-time PBKDF2 comparison; a wrong username and a wrong password produce the same generic message.
- Remember-me stores only the login name on the local machine, never the password or a token.

`AccessControl` defaults to a system administrator session for non-interactive callers (the automated suite and seeding). The desktop login replaces it with the real session before opening a workspace.

---

## Business rules

- Only an event with status **UPCOMING** and a date today or later accepts registrations.
- A student is identified by **USN** (case-insensitive, stored uppercase). A confirmed registration blocks a duplicate for the same event.
- At most one registration row exists per `(student, event)`. Re-registering after a cancellation **reactivates** that row instead of duplicating it.
- Capacity is the number of **confirmed** registrations. Cancelling a registration immediately frees the seat.
- A registration can only be cancelled if it is confirmed; cancelling also deletes its attendance record.
- Attendance is tri-state in the UI (**Unmarked / Present / Absent**) but only Present and Absent are stored. A missing attendance row means Unmarked.
- Attendance selections are staged on screen and written only after a confirmed save.
- Events with registration records cannot be deleted; they can be cancelled so history is preserved.
- Event names must be unique per date (case-insensitive).
- Updating capacity below the number of confirmed registrations is rejected.
- Student signup requires a unique USN, a valid email, a semester between 1 and 8 and a password of at least 8 characters with confirmation.
- Validation and authorization happen in the service layer, not only in the UI, so every rule is covered by the automated tests.

---

## Tests

Run:

```bat
test.bat
```

Expected output:

```text
[PASS] TC01 - Administrator login accepts correct credentials and rejects wrong ones
[PASS] TC02 - Event form validation rejects blank names, past dates and bad capacity
[PASS] TC03 - Duplicate event name on the same date is rejected
[PASS] TC04 - Registration stores the student and blocks a duplicate
[PASS] TC05 - Capacity limit is enforced and seats are reported correctly
[PASS] TC06 - Registration is blocked for cancelled and completed events
[PASS] TC07 - Cancelling a registration frees the seat, removes attendance and can be reactivated
[PASS] TC08 - Attendance can be marked, changed and applied to everyone
[PASS] TC09 - Participant search filters correctly and recursive USN search finds the index
[PASS] TC10 - Dashboard totals, CSV export and reload from disk are consistent
[PASS] TC11 - Student signup and login publish a real STUDENT role
[PASS] TC12 - Student self-service registration and ownership are enforced
[PASS] TC13 - Password change and administrator reset follow the credential rules
[PASS] TC14 - Student overview and admin analytics reflect live activity
[PASS] TC15 - Person references dispatch role() polymorphically and sessions use it
[PASS] TC16 - Generics and the Repository interface allow interchangeable storage
[PASS] TC17 - Capacity boundaries accept 1 and 10000 and reject 0, -1 and 10001
[PASS] TC18 - Event text fields enforce minimum, maximum and whitespace rules
[PASS] TC19 - Student signup validates USN, email, semester and password boundaries
[PASS] TC20 - Rejected registration leaves new and existing student records unchanged
[PASS] TC21 - Attendance and cancellation reject invalid states without corrupting data
[PASS] TC22 - Event update, cancel and delete rules protect registration history
[PASS] TC23 - Date boundaries and event search behave correctly
[PASS] TC24 - Recursive search and participant search handle boundary inputs
[PASS] TC25 - CSV round-trip preserves commas, quotes, newlines and Unicode
[PASS] TC26 - USN normalisation blocks duplicate accounts in any letter case
[PASS] TC27 - Administrator password change validates current, length and confirmation
[PASS] TC28 - Students are denied every administrator operation and foreign lookups
[PASS] TC29 - Student profile and password edits enforce boundaries and persistence
[PASS] TC30 - Mixed operations persist across reload and leave no temporary files
[PASS] TC31 - Bundled backgrounds, presets and value objects decode and compare correctly
[PASS] TC32 - Background preferences round-trip and custom paths are guarded
[PASS] TC33 - Custom artwork import validates, copies, deduplicates and rejects bad files
[PASS] TC34 - Animated GIF decoder reads delays, loops, clamps and caps frames
[PASS] TC35 - Festival soundtrack composes a valid 8-bar MIDI score in pure data
[PASS] TC36 - Motion, intro switches, listeners and session override stay safe

-----------------------------------------------
Result: 36 passed, 0 failed
```

Each test runs in its own temporary directory and cleans up afterwards, so `test.bat` never touches `data/`. The background/intro cases also run without a display or audio device: MIDI composition is checked as pure data, custom-art tests use an isolated temporary `Preferences` node, and the two real intro switches are restored in a `finally` block. Full steps, data and expected results are in [`docs/TEST_CASES.md`](docs/TEST_CASES.md).

---

## Design and architecture

EventPulse follows a layered design:

```text
UI (Swing)  ->  Services (rules + authorization)  ->  Repositories (interfaces)  ->  CSV / MySQL
```

- **Model** classes hold data and simple behaviour (`isOpenForRegistration`, `isConfirmed`, `hasPassword`).
- **Security** (`Session`, `AccessControl`) is a first-class layer read by services, not a UI convention.
- **Repositories** abstract persistence. `repository.file` contains the CSV implementations and `repository.mysql` the JDBC ones, both behind the same interfaces; services and screens do not know which is active.
- **Services** own validation, authorization and cross-entity rules and return friendly messages.
- **DTOs** flatten data for the screens (`ParticipantRow`, `DashboardStats`, `StudentOverview`) and isolate form input (`EventInput`, `StudentInput`, `StudentSignup`).
- **AppContext** creates every dependency once and is shared by all screens, so no panel creates its own repository.
- **Theme/Ui/components** keep the look consistent without duplicating style code.

More diagrams and the class responsibilities are in [`docs/UML.md`](docs/UML.md).

### Visual design system

| Token | Value |
| --- | --- |
| Midnight navy | `#101827` |
| Deep indigo | `#20213D` |
| Electric violet | `#7966F5` |
| Neon cyan | `#29D9D0` |
| Soft white | `#F5F7FB` |
| Slate grey | `#8491A5` |

- **LoginHeroPanel** fills the whole login window with the artwork - a full-bleed cinematic shot with aurora glows, twinkling bokeh, a diagonal light sweep, a breathing push-in and a left/bottom scrim so the copy stays readable. The form floats above it on a translucent `RoundedPanel` glass card. It also supports a framed-poster mode for narrow non-full-bleed hosts. The artwork is never stretched, and the 16:9 frame keeps cropping to a minimum.
- **Motion** stores the Reduce-motion preference and provides easing helpers; `GlowButton`, `NavButton`, `StatCard`, `EventCard`, `PageFade`, `AuroraPanel`, `BackgroundLayer`, `ToastHost`, `Confetti`, `FestivalIntro` and the login hero all honour it.
- **AssetLoader / GifHeroGenerator** load bundled art from the classpath or `assets/`, and export the hero loop to a real animated GIF with `javax.imageio` - no ffmpeg, Pillow or extra jars.
- **BackgroundLayer** sits behind every workspace card. It paints the selected animated GIF or custom still full-bleed with a cinematic scrim, switches to a glass header treatment while artwork is active, repaints only when the GIF frame changes, pauses when hidden or when Reduce motion is on (showing frame 0), and falls back to the live **AuroraPanel** when no artwork is selected or loading fails.
- **GifAnimation / BackgroundSettings** decode animated GIFs in pure Java - per-frame delays, wrap-around timeline, zero-delay default, 20-2000 ms clamping and frame/dimension caps - and copy validated custom art into `data/backgrounds/` with a CRC32 content-hash name. A missing or corrupt file safely falls back to the aurora instead of crashing the workspace.
- **BackgroundGallery / BackgroundPickerDialog / BackgroundCard** provide the same tile gallery in admin Settings, the student profile and the modal picker opened by the header **Background** chip; the card also holds the intro and music switches.
- **FestivalIntro** is a blocking glass-pane overlay drawn live at ~30 fps with Java2D: three bundled scenes with crossfades, letterbox bars, kinetic titles, light ribbons, floating motes, a pulsing enter ring, music/skip pills and an exit flash. It saves and restores any key bindings it installs, disables itself when Reduce motion is on, and hands control back to the workspace before the welcome toast and confetti fire.
- **FestivalMusic** builds a 6-track MIDI `Sequence` (conductor + lead, pad, bass, arpeggio and drums) entirely in code and plays it with the JDK's Gervill synthesizer; `start()` returns `false` cleanly if no audio device exists.
- **BackgroundGifGenerator** (in `src/com/eventpulse/tools/`) procedurally paints and writes the three original bundled scenes with Java2D and `javax.imageio`; `make-backgrounds.bat` regenerates `assets/backgrounds/*.gif` and copies them into `bin/`.
- **PageFade** wraps the page layout in a `JLayer` and washes the new page in over 200 ms, without touching the glass pane used by confetti.
- **EventCalendarPanel** builds a six-week month grid with colour-coded event chips, today highlighting and a selected-day detail strip.
- **CertificateExporter** renders a print-quality PNG certificate with Java2D, using a fixed cream/violet/gold palette so it looks identical on every machine.
- **ActivityChart / DonutChart / BarChart** animate on data change with rounded, gradient-filled shapes, hover highlights and per-point tooltips.
- **EventCard** adds a live countdown pill, an 18-segment seat heatmap, a cursor-tracking glass sheen and a click ripple.
- **GlowButton / CardPanel / StatCard / EventCard / Chip** provide a consistent rounded, shadowed surface and hover/pressed states.
- **Theme** resolves Light, Dark or the operating-system preference, re-installs FlatLaf and UIManager tokens, and rebuilds the active window so painted components pick up the new palette. Cards use a translucent glass `CARD` tone, with opaque `CARD_SOLID` reserved for popups, dialogs, toasts and chart nodes, and subtle `CARD_INNER` / `CARD_HOVER` fills for nested rows, tiles and calendar cells so transparency never stacks. Table viewports are non-opaque and light-mode muted text is darkened for contrast over artwork.
- Layouts use `BorderLayout`, `GridLayout`, `BoxLayout`, `FlowLayout` and `WrapLayout` so screens adapt as the window is resized.

### Festival backgrounds, intro and soundtrack

**Built-in workspace backgrounds**

| Choice | What is shown |
| --- | --- |
| **Festival stage** (default) | Concert truss and LED wall ("CAMPUS FEST"), sweeping stage beams, speakers, a cheering crowd silhouette and drifting confetti. |
| **Campus lights** | Dusk plaza with a Ferris wheel, striped CHAI / SNACKS / GAMES stalls, festoon lights, bunting and students walking below. |
| **Cultural night** | Sky lanterns, hanging paper lanterns, marigold garlands, classical dancers, a glowing rangoli with diyas and a seated audience. |
| **None** | The live EventPulse aurora backdrop (violet/cyan glows and faint grid over navy). |

Each bundled scene is an original 800x450, 20-frame seamless GIF generated in code by `BackgroundGifGenerator` (2.4 s loop, 120 ms per frame) - no stock footage or third-party artwork is bundled.

**Custom artwork rules**

- Choose **Background** in either workspace header, or open **Settings -> Workspace background** (admin) / **My Profile -> Workspace background** (student). The gallery is also available from the command palette.
- **Choose image/GIF...** accepts `.gif`, `.png`, `.jpg` and `.jpeg` files up to 60 MB.
- A file is validated as a readable image before it is accepted; unsupported extensions, empty files, corrupt images and unreadable files show a warning and never change the current background.
- Accepted files are copied to `data/backgrounds/custom-<crc32>.<ext>` (`.jpeg` is stored as `.jpg`), so the original file can be moved or deleted afterwards. Re-importing identical content reuses the same file. The last custom artwork stays available as a gallery tile even after switching to a preset or None.
- Animated GIFs loop using their own frame delays (zero delays default to 100 ms; delays clamp to 20-2000 ms; very large GIFs cap at 140 frames and 1440 px on the long edge). Static PNG/JPG files render as a single frame.
- If a stored custom file is later deleted or corrupted, the workspace falls back to the aurora; stale path traversal values are rejected.
- To use your own festival footage, export a few seconds as an animated GIF (or a frame as PNG/JPG) and import it with **Choose image/GIF...** - pure JDK 17 has no built-in MP4/H.264/WebM decoder.

**Intro and music behaviour**

| Action | How |
| --- | --- |
| Play / skip the intro | Plays after admin or student sign-in; click anywhere or press `Enter`, `Space` or `Esc` to enter immediately. It also auto-enters after about 12 seconds. |
| Toggle intro sound | Click the music pill in the intro's bottom bar or press `M`. |
| Disable intro or music | Uncheck **Play festival intro after sign-in** or **Festival intro music (synthesised live)** in Settings or My Profile. |
| Replay the intro | `Ctrl+K` -> **Replay festival intro** in either workspace. |
| Reduce motion | Setting **Reduce motion** stops the intro auto-playing after sign-in, freezes GIF backgrounds on their first frame and makes a manual replay a still poster. The intro switches stay under your control. |

Preferences live alongside appearance settings in the local Java `Preferences` node `com/eventpulse/appearance`: `background.mode` (`none`, `preset` or `custom`), `background.preset`, `background.customFile`, `background.customName`, `festivalIntro.enabled` and `festivalIntro.sound`.

### Appearance and shortcuts

| Action | How |
| --- | --- |
| Switch Light / Dark / System | Segmented control in the login hero, either workspace header, or **Settings -> Appearance** |
| Switch accent palette | Click the accent-name chip in either workspace header to cycle, pick a pill under **Settings -> Appearance & accent palette**, or `Ctrl+K` -> **Color: ...** |
| Change workspace background | Click the **Background** chip in either workspace header, pick a tile in Settings / My Profile, or use `Ctrl+K` -> **Background: ...** |
| Command palette | `Ctrl+K` in either workspace: type a page name, `Up`/`Down` to move, `Enter` to run, `Esc` to close |
| Browse the calendar | Choose **Calendar** in either sidebar: `Prev`/`Next` change month, `Today` jumps back, click a day for details |
| Download a certificate | **My registrations -> Certificate PNG** (enabled for confirmed registrations marked Present) |
| Calm the interface | **Settings -> Reduce motion** stops confetti, page fades, count-ups, button ripples, GIF background motion and intro autoplay, and keeps the ambient login/backdrop drift still |
| Dismiss a toast | Toasts fade automatically; they never block clicks |

The appearance preference is stored in the local Java `Preferences` node `com/eventpulse/appearance`, together with **Reduce motion**, the workspace background and the intro switches. System mode reads the Windows registry, macOS interface style or GNOME colour scheme without extra dependencies; if detection is unavailable it safely falls back to light.

### Java concepts demonstrated

- **Encapsulation**: private fields with validated access through services; password hashes and salts never leave the model as plaintext.
- **Inheritance**: `Admin` and `Student` extend the abstract `Person`; `AbstractCsvRepository<T>` and `AbstractJdbcRepository<T>` share persistence templates.
- **Polymorphism**: `Person.role()` is abstract and overridden by `Admin`/`Student`; `Session.forPerson(...)` and the UI role label call it through a `Person` reference. `Repository<T>` is implemented by both CSV and MySQL repositories.
- **Abstraction**: interfaces `Repository<T>`, `EventRepository`, `StudentRepository`, `RegistrationRepository`, `AttendanceRepository`, `AdminRepository` and `Refreshable`; abstract classes `Person`, `AbstractCsvRepository<T>`, `AbstractJdbcRepository<T>`.
- Arrays, `ArrayList`, `HashMap`, `Set`, `Comparator`, `Optional`, records, enums and streams.
- **Recursion**: `ParticipantService.recursiveFindUsn` performs a recursive binary search.
- **Method overloading**: `ParticipantService.search(String)` and `search(String, SearchField)`.
- **Static members**: `Event.createdCount`, `PasswordUtil`, `AccessControl`, factory creation, constants.
- **Generics**: `Repository<T>`, `SimpleTableModel`.
- **Exception handling**: checked domain exceptions, `AccessDeniedException` and `StorageException`.
- **File I/O**: buffered CSV reading/writing, RFC 4180 quoting, atomic `Files.move`, CRC32-hashed custom artwork copies, `ImageIO` GIF/PNG/JPG decoding.
- **GUI**: Swing, layouts, `CardLayout`, `JTable`, custom painting and animation with `Timer`, `FlatLaf`; a glass-pane intro overlay, layered background panel, modal dialogs, key bindings and a `Scrollable` viewport-tracking column.
- **Observer pattern**: appearance, motion and background listener lists (`CopyOnWriteArrayList`) keep every open frame, gallery and backdrop in sync; a failing listener never blocks the others.
- **Java2D and javax.sound.midi**: procedural event-scene GIF generation, antialiased kinetic typography, gradients, paths and clips; runtime MIDI sequence composition and Gervill synthesis.
- **Security**: PBKDF2 password hashing, salted credentials, role-based authorization, ownership checks, custom file validation and path-traversal rejection.

---

## Troubleshooting

| Problem | Fix |
| --- | --- |
| `javac` is not recognized | Install JDK 17 and add its `bin` folder to `PATH` (or set `JAVA_HOME`), then reopen the terminal. |
| `UnsupportedClassVersionError` or wrong Java version | An older `java` is first on `PATH`. Run through `run.bat` / `test.bat` (they locate JDK 17+ automatically), or set `JAVA_HOME` to your JDK 17 folder. |
| `Missing lib\flatlaf-3.8.jar` | Restore the jar from the project download, or re-download FlatLaf 3.8. |
| `Missing lib\mysql-connector-j-8.4.0.jar` | Restore the driver jar, or re-download MySQL Connector/J 8.4. The CSV backend still works without it. |
| `Could not connect to MySQL` | Confirm the MySQL80 service is running, then check `db.url`, `db.user` and `db.password` in `db.properties`. Re-run `setup-db.bat` to recreate the database and user. |
| MySQL setup says `Access denied` | The root password was wrong. Run `setup-db.bat` again and type the password set during MySQL installation. |
| Want to go back to CSV | Set `db.enabled=false` in `db.properties`, or delete the file, and restart. |
| Login fails with `admin` / `admin123` | Delete `data/admin.properties` (or the `admins` row) and restart; the default admin is recreated. |
| Student cannot sign in | Claim the record first with **Create student account**, or ask an administrator to reset the password from Participants. |
| Forgot-password says details do not match | The USN must exist, already have a password, and the email must equal the one stored on the student record. |
| Data looks stale or demo rows are missing | Delete the whole `data` folder and restart to recreate the default accounts and demo data. |
| VS Code cannot resolve `com.formdev.flatlaf` | Confirm `lib/flatlaf-3.8.jar` exists and reload the Java project. |
| Text looks garbled on Windows | Run through `run.bat`/VS Code, which set UTF-8; do not change `files.encoding`. |
| Festival intro is silent | The soundtrack is synthesised live through the JDK MIDI synthesizer. If no audio output device is available, the intro still plays silently; check the music pill/intro switch in Settings or My Profile. |
| Background does not animate | Check **Reduce motion** in Settings; calm mode freezes GIFs on their first frame. Re-run `make-backgrounds.bat` if `assets\backgrounds\*.gif` are missing. |
| A custom background stopped appearing | Its copied file in `data\backgrounds\` was moved or deleted; pick the image again. Reimports are content-hashed, so identical files do not pile up. |

---

## Future enhancements

- Email/SMS confirmations and calendar invites (`.ics`) for registered students.
- PDF export of certificates and event reports (PNG certificates are already available).
- Additional administrator accounts with an audit trail.
- Waitlists that promote students automatically when a seat frees up.
- Trend charts across semesters and department-level analytics.
- One-click data migration from CSV files into MySQL.

---

**Course project:** EventPulse - Smart College Event Coordinator
**Technology:** Java 17, Java Swing, FlatLaf 3.8, CSV file storage, optional MySQL 8 via JDBC
**Default accounts:** admin `admin` / `admin123`; student `1AB21CS001` / `student123`
