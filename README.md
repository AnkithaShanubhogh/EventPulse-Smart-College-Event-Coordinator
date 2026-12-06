# EventPulse - Smart College Event Coordinator

EventPulse is a premium desktop application for college event administration, written entirely in **Java 17** with **Java Swing** and the **FlatLaf** modern look-and-feel. It covers the full lifecycle of a campus event - creating events, registering students, managing participants, marking attendance and exporting reports - across two separate experiences:

- an **Administrator portal** for running the whole event programme;
- a **Student portal** where students sign up, discover events, reserve their own seat, review participation and manage their profile.

The interface uses a midnight-navy / electric-violet / neon-cyan identity with gradient panels, rounded cards, soft shadows, animated charts and a living, artwork-driven login hero. It ships with two interchangeable storage backends: **CSV files** (default, zero setup) and **MySQL 8** (optional, enabled by a config file). The same services and screens run on either backend.

**Download for Windows:** [EventPulse 1.0.0 portable ZIP](https://github.com/AnkithaShanubhogh/EventPulse-Smart-College-Event-Coordinator/releases/latest/download/EventPulse-1.0.0-windows-x64.zip) &nbsp;·&nbsp; **Website:** [ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator](https://ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator/) &nbsp;·&nbsp; **Run in your browser:** [open the web app](https://ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator/play/)

> **Try it without installing anything.** The [browser version](https://ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator/play/) runs the *same Java Swing bytecode* client-side with [CheerpJ](https://cheerpj.com/), so there is no rewrite and no server doing the work. Data lives in your browser (IndexedDB), and the first launch downloads the Java runtime, so give it a couple of minutes. For real files, MySQL and offline use, use the Windows download.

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
| **Reports** | Dashboard totals, event-wise summaries, participation bar chart, attendance donut, scope filters and CSV export. |
| **Admin dashboard** | Totals for events, registrations, seats and attendance; upcoming events; recent registrations; 7-day activity chart; attendance analytics; quick actions and an activity timeline. |
| **Settings** | Change the administrator password, switch appearance, turn on **Reduce motion**, review the storage backend and the security model. |
| **Light, Dark and System** | A three-way appearance switcher in the login hero, both workspace headers and Settings. System mode follows the desktop light/dark preference, re-checks when the window regains focus and remembers the choice on this computer. |
| **Feels alive** | Slide-in toasts, confetti on confirmed actions, count-up dashboard numbers, springy buttons with click ripples, countdown chips, segmented seat heatmaps, a cursor-tracking glass sheen on event cards, a soft page fade, a drifting aurora-lit workspace and a `Ctrl+K` command palette for instant navigation. |
| **Living login hero** | `assets/login-hero.png` fills the whole window as a full-bleed cinematic shot, with the form on a frosted glass card so the art keeps showing through. Twinkling bokeh, drifting violet/cyan glows, a passing light sweep, a breathing push-in, cursor parallax and a sparkle burst on click keep it alive. `make-gif.bat` exports a seamless 960x540, 45-frame loop to `assets/login-hero.gif` with the JDK's built-in GIF writer. |
| **Calm mode** | **Settings -> Reduce motion** turns off confetti, page fades, hero drift and count-ups for accessibility or slower machines. The choice is remembered. |

Other details:

- **Two storage backends**: CSV by default; optional MySQL 8 via `db.properties`, with the same repository interfaces and automatic schema creation.
- **Modern design system**: centralised `Theme`, reusable `GlowButton`, `CardPanel`, `StatCard`, `Chip`, `EventCard`, `ThemeSwitcher`, `ToastHost`, `Confetti`, `CommandPalette`, `PageFade`, `AuroraPanel`, `LoginHeroPanel`, `CertificateExporter`, `Motion`, `AssetLoader`, `ActivityChart`, `DonutChart` and `BarChart`.
- **Theme-aware from day one**: every colour is a semantic token (`BACKGROUND`, `CARD`, `TEXT`, `BORDER`, `ACCENT`...), so custom-painted cards, chips and charts switch cleanly between light and dark.
- **Safe storage**: RFC 4180 CSV quoting and atomic temp-file writes, so a crash cannot leave half-written data.
- **Readable IDs**: `EVT-001`, `STU-001`, `REG-001`, `ATT-001`, `ADM-001`.
- **Tested**: 14 automated test cases (`test.bat`) with zero external test libraries, including role, authorization and student self-service coverage.
- **VS Code ready**: `.vscode` launch configurations, tasks and Java project settings are included.

---

## Requirements

- **JDK 17** or newer (tested with Temurin/Oracle JDK 17.0.12).
- **VS Code** with the *Extension Pack for Java* (recommended), or any terminal with `javac` on `PATH`.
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
build.bat     :: compiles src + test into bin\ and copies assets\
run.bat       :: builds, then starts the application
test.bat      :: builds, then runs the 14 test cases
web.bat       :: builds the browser bundle in play\app\ (JARs for CheerpJ)
make-gif.bat  :: builds, then exports assets\login-hero.gif from the hero art
package.bat   :: builds a portable, self-contained release for Windows
```

### Option C - Manual commands (PowerShell)

```powershell
Get-ChildItem -Recurse src,test -Filter *.java |
  ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' } |
  Set-Content sources.txt
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin "@sources.txt"
java -cp "bin;lib/*" com.eventpulse.Main
Remove-Item sources.txt
```

---

## Deploying a free build (GitHub Releases)

A Swing app cannot be hosted on Netlify (or any static host) - it has to be downloaded and run on the user's PC. The free, permanent option is a **portable ZIP on GitHub Releases**, built automatically by the included GitHub Actions workflow.

### Build the ZIP locally

```bat
package.bat
```

This compiles the app and writes `dist\EventPulse-1.0.0-windows-x64.zip` (about 30 MB). The ZIP contains:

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

### Landing page (GitHub Pages)

The repository root contains `index.html`, a standalone landing page with screenshots and download buttons. With **Settings → Pages → Deploy from a branch → `main` / `(root)`** it is served at:

**https://ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator/**

The download buttons point at the *latest* release, so the page keeps working when you publish a new version. `.nojekyll` tells Pages to serve the files exactly as they are.

### Browser version (CheerpJ)

`play/index.html` is a second public entry point that runs the **actual desktop app** in the browser - the same JARs, the same Swing UI, no separate web rewrite:

**https://ankithashanubhogh.github.io/EventPulse-Smart-College-Event-Coordinator/play/**

- **How it works:** [CheerpJ 5](https://cheerpj.com/) loads a Java 17 runtime compiled to WebAssembly and executes `com.eventpulse.Main`, so the administrator and student portals, validation, CSV business rules and even the artwork all behave exactly as they do on the desktop. Everything runs client-side; nothing is uploaded.
- **Storage:** data is written to CheerpJ's persistent `/files` mount, which lives in the browser's IndexedDB. The launcher passes `-Deventpulse.data.dir=/files/data` and `-Deventpulse.web=true`. Use **Reset data** on the launcher page to return to the seeded demo state.
- **Exports:** CSV reports and PNG certificates open in the browser's normal download flow through `/files/downloads`.
- **Performance:** the first visit downloads the Java runtime (a minute or two on a good connection) and the sign-in screen appears well before later visits. The browser build starts with **Reduce motion** on, because Swing animation loops are too expensive under WebAssembly; the setting can still be changed in Settings.
- **Licensing:** this build uses the **CheerpJ Community Edition**, which is free for personal and non-commercial use. See [cheerpj.com/docs/licensing](https://cheerpj.com/docs/licensing). CheerpJ is © Leaning Technologies; EventPulse is not affiliated with them.
- **Rebuilding:** after changing the Java sources, run `web.bat` to rebuild `play/app/EventPulse.jar` (with `assets/`) plus the FlatLaf and MySQL Connector/J jars, then commit and push. The launcher loads them from the same GitHub Pages site, and the page tracks progress from CheerpJ's display status rather than from `main()` (Swing apps keep running after `main` returns).

> The desktop ZIP remains the recommended way to use EventPulse for real work: it supports MySQL, local data files and offline use, and has no runtime download.

> The workflow runs `build.bat`, the 14-test suite and `package.bat`, so a release can only be published if everything passes.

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

| Calendar | Events |
| --- | --- |
| ![Calendar](docs/screenshots/03b-admin-calendar.png) | ![Events](docs/screenshots/04-events.png) |

| Register student | Participants |
| --- | --- |
| ![Registration](docs/screenshots/05-registration.png) | ![Participants](docs/screenshots/06-participants.png) |

| Attendance | Reports |
| --- | --- |
| ![Attendance](docs/screenshots/07-attendance.png) | ![Reports](docs/screenshots/08-reports.png) |

| Settings | |
| --- | --- |
| --- | --- |
| ![Settings](docs/screenshots/09-settings.png) | |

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

| My profile | |
| --- | --- |
| ![My profile](docs/screenshots/14-student-profile.png) | |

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
│   ├── util/                        CsvUtil, PasswordUtil, Validation, DateUtil, IdGenerator
│   ├── exception/                   Checked + unchecked domain exceptions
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
│       │                            MessageLabel, SimpleTableModel, StatusRenderer, WrapLayout
│       └── panel/                   Admin panels + StudentDashboardPanel, ExploreEventsPanel,
│                                    EventCalendarPanel, MyRegistrationsPanel, MyAttendancePanel,
│                                    StudentProfilePanel, SettingsPanel
├── test/com/eventpulse/TestRunner.java
├── lib/flatlaf-3.8.jar
├── lib/mysql-connector-j-8.4.0.jar
├── data/                            Created at runtime for CSV mode
├── db.properties.example            MySQL settings template
├── docs/                            Test cases, UML and screenshots
├── assets/                          Login hero artwork + exported GIF
├── build.bat / run.bat / test.bat / make-gif.bat
├── package.bat                      Portable Windows release (jlink runtime + ZIP)
├── tools/                           Icon + shortcut helper scripts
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

-----------------------------------------------
Result: 14 passed, 0 failed
```

Each test runs in its own temporary directory and cleans up afterwards, so `test.bat` never touches `data/`. Full steps, data and expected results are in [`docs/TEST_CASES.md`](docs/TEST_CASES.md).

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
- **Motion** stores the Reduce-motion preference and provides easing helpers; `GlowButton`, `NavButton`, `StatCard`, `EventCard`, `PageFade`, `AuroraPanel`, `ToastHost`, `Confetti` and the login hero all honour it.
- **AssetLoader / GifHeroGenerator** load bundled art from the classpath or `assets/`, and export the hero loop to a real animated GIF with `javax.imageio` - no ffmpeg, Pillow or extra jars.
- **AuroraPanel** paints the workspace backdrop: two soft violet/cyan glows and a faint grid that sit behind translucent cards, with an almost-imperceptible drift.
- **PageFade** wraps the page layout in a `JLayer` and washes the new page in over 200 ms, without touching the glass pane used by confetti.
- **EventCalendarPanel** builds a six-week month grid with colour-coded event chips, today highlighting and a selected-day detail strip.
- **CertificateExporter** renders a print-quality PNG certificate with Java2D, using a fixed cream/violet/gold palette so it looks identical on every machine.
- **ActivityChart / DonutChart / BarChart** animate on data change with rounded, gradient-filled shapes, hover highlights and per-point tooltips.
- **EventCard** adds a live countdown pill, an 18-segment seat heatmap, a cursor-tracking glass sheen and a click ripple.
- **GlowButton / CardPanel / StatCard / EventCard / Chip** provide a consistent rounded, shadowed surface and hover/pressed states.
- **Theme** resolves Light, Dark or the operating-system preference, re-installs FlatLaf and UIManager tokens, and rebuilds the active window so painted components pick up the new palette.
- Layouts use `BorderLayout`, `GridLayout`, `BoxLayout`, `FlowLayout` and `WrapLayout` so screens adapt as the window is resized.

### Appearance and shortcuts

| Action | How |
| --- | --- |
| Switch Light / Dark / System | Segmented control in the login hero, either workspace header, or **Settings -> Appearance** |
| Command palette | `Ctrl+K` in either workspace: type a page name, `Up`/`Down` to move, `Enter` to run, `Esc` to close |
| Browse the calendar | Choose **Calendar** in either sidebar: `Prev`/`Next` change month, `Today` jumps back, click a day for details |
| Download a certificate | **My registrations -> Certificate PNG** (enabled for confirmed registrations marked Present) |
| Calm the interface | **Settings -> Reduce motion** stops confetti, page fades, count-ups, button ripples and the ambient login/backdrop drift |
| Dismiss a toast | Toasts fade automatically; they never block clicks |

The appearance preference is stored in the local Java `Preferences` node `com/eventpulse/appearance`, and **Reduce motion** is stored alongside it. System mode reads the Windows registry, macOS interface style or GNOME colour scheme without extra dependencies; if detection is unavailable it safely falls back to light.

### Java concepts demonstrated

- Encapsulation, inheritance (`Person` -> `Student` / `Admin`), polymorphism and abstraction (repository/service interfaces).
- Arrays, `ArrayList`, `HashMap`, `Set`, `Comparator`, `Optional`, records, enums and streams.
- **Recursion**: `ParticipantService.recursiveFindUsn` performs a recursive binary search.
- **Method overloading**: `ParticipantService.search(String)` and `search(String, SearchField)`.
- **Static members**: `Event.createdCount`, `PasswordUtil`, `AccessControl`, factory creation, constants.
- **Generics**: `Repository<T>`, `SimpleTableModel`.
- **Exception handling**: checked domain exceptions, `AccessDeniedException` and `StorageException`.
- **File I/O**: buffered CSV reading/writing, RFC 4180 quoting, atomic `Files.move`.
- **GUI**: Swing, layouts, `CardLayout`, `JTable`, custom painting and animation with `Timer`, `FlatLaf`.
- **Security**: PBKDF2 password hashing, salted credentials, role-based authorization, ownership checks.

---

## Troubleshooting

| Problem | Fix |
| --- | --- |
| `javac` is not recognized | Install JDK 17 and add its `bin` folder to `PATH`, then reopen the terminal. |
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
