# EventPulse - Developer Handoff

**Audience:** teammates writing the report, contribution record, demo script and viva preparation.
**Scope of this note:** development facts only (what was built/changed, where it lives, how it was verified).
**Application:** EventPulse - Smart College Event Coordinator, Java 17 + Swing + FlatLaf, CSV by default and optional MySQL 8.

> `main` is the desktop Java application only. Earlier landing-page/browser-launcher files (`index.html`, `play/`, `web.bat`, `render.yaml`, `.nojekyll`) were moved off `main` onto the separate `web-demo` branch; they are not part of the college submission or demo.

---

## 1. What changed in this development pass

1. **Pure desktop source tree**
   - Removed web-only files from `main`.
   - Removed browser-specific hooks from Java source (`WebRuntime`, CheerpJ flags, demo-portal shortcut, browser download-folder branches). The app now always runs as a normal desktop Swing application with local `data/` storage.
   - `README.md`, `docs/UML.md` and `docs/TEST_CASES.md` updated to match.

2. **Reliable JDK 17 launch scripts**
   - On the development PC, plain `java` pointed to Java 8 while `javac` was JDK 17, so `run.bat`/`test.bat` could compile Java 17 bytecode and then crash with `UnsupportedClassVersionError`.
   - Added `tools/find-jdk.ps1` and `tools/locate-jdk.bat`, which select the newest installed JDK 17+ from `JAVA_HOME`, `PATH` candidates, and common install folders (Oracle, Adoptium, Microsoft, Zulu, Corretto, Liberica, JetBrains JBR, etc.).
   - `build.bat`, `run.bat`, `test.bat`, `setup-db.bat`, `make-gif.bat` and `package.bat` now call the shared locator and invoke that JDK's `javac`/`java`.
   - Verified on this PC: found `C:\Program Files\Java\jdk-17` even with Java 8 first on `PATH`.

3. **Live polymorphism through `Person` and `Session`**
   - `Person` now declares `public abstract Role role()`; `Admin` returns `Role.ADMIN`, `Student` returns `Role.STUDENT`.
   - `Person.getRole()` is `final` and returns `role().label()`, so the role label is derived polymorphically.
   - `Session.forPerson(Person, ...)` builds a session using the object's own `role()` override; `AuthService.loginAdmin`, `loginStudent` and `refreshStudentSession` use it.
   - `MainFrame` sidebar footer now uses `AuthService.currentUser().map(Person::getRole)` instead of hard-coded text `"Administrator"`.

4. **Removed decorative interfaces**
   - Deleted `EventOperations` and `RegistrationOperations`; they were implemented but never used as interface types. Real abstractions remain: `Repository<T>` and its sub-interfaces, `Refreshable`, abstract `Person`, abstract repository templates.

5. **Bug fixes found while hardening**
   - `RegistrationService.register(...)`: previously saved a new/updated `Student` before the duplicate/capacity check, so a rejected registration could still modify student data. It now reserves the seat first and saves the student only after success.
   - `RegistrationService.isRegistered(...)`: added `AccessControl.requireSelf(studentId)` so a student cannot query another student's registration state.

6. **Automated tests expanded from 14 to 30**
   - Added TC15-TC30 covering OOP concepts, boundaries, invalid inputs, authorization matrix, CSV round-trip and multi-operation persistence.
   - All 30 pass with zero external test libraries (`test.bat`).

7. **Packaging re-verified**
   - `package.bat` builds the jlink runtime, smoke-tests it and produces `dist\EventPulse-1.0.0-windows-x64.zip` successfully using the located JDK 17.

---

## 2. How to build, run and test

### Windows batch scripts (auto-locate JDK 17+)

```bat
build.bat      :: compile src + test into bin\, copy assets\
run.bat        :: build, then launch the desktop application
test.bat       :: build, then run all 30 automated tests
package.bat    :: build portable jlink runtime + Windows ZIP
setup-db.bat   :: optional MySQL 8 setup helper
make-gif.bat   :: regenerate assets\login-hero.gif
```

Force a specific JDK by setting `JAVA_HOME` or `EVENTPULSE_JDK_HOME`.

### Manual commands (must use JDK 17 for both javac and java)

```powershell
Get-ChildItem -Recurse src,test -Filter *.java |
  ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' } |
  Set-Content sources.txt
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin "@sources.txt"
java -Dfile.encoding=UTF-8 -cp "bin;lib/*" com.eventpulse.TestRunner
java -Dfile.encoding=UTF-8 -cp "bin;lib/*" com.eventpulse.Main
Remove-Item sources.txt
```

### Default accounts (seeded on first run)

| Portal | Login | Password |
| --- | --- | --- |
| Administrator | `admin` | `admin123` |
| Student | `1AB21CS001` | `student123` |

---

## 3. Verified execution evidence (this pass)

### Test run - `cmd /c test.bat`

```text
[BUILD] Using JDK at "C:\Program Files\Java\jdk-17"
[BUILD OK] Classes written to bin\
EventPulse automated test suite
================================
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
-----------------------------------------------
Result: 30 passed, 0 failed
```

### Desktop launch - `cmd /c run.bat`

- Java process launched: `"C:\Program Files\Java\jdk-17\bin\java.exe" -Dfile.encoding=UTF-8 -cp "bin;lib\*" com.eventpulse.Main`
- Window title observed: `EventPulse - Sign in`; process responding.
- Manual demo checklist is in `docs/TEST_CASES.md` (M1-M22).

### Packaging - `cmd /c package.bat`

- Exit code `0`; built bundled runtime, smoke-tested it, produced `dist\EventPulse-1.0.0-windows-x64.zip` (~39.9 MB).

---

## 4. Feature inventory (for demo/report)

**Administrator portal**
- Animated full-window login hero, glass sign-in card, Admin/Student tabs, show/hide password, remembered username, inline validation.
- Dashboard: totals for events, confirmed registrations, capacity/seats, attendance; upcoming events; recent registrations; 7-day activity chart; attendance analytics; quick actions; activity timeline.
- Events: create, edit, cancel, delete; validation; duplicate name/date rule; capacity cannot drop below confirmed count; search; status filters.
- Calendar: month grid with event chips, today highlight, navigation, selected-day details.
- Register student: admin registration by USN with duplicate/capacity/status enforcement.
- Participants: search by name/USN/event, status/attendance filters, details, cancel booking, reset student password.
- Attendance: per-event roster, staged Present/Absent selections, save once, mark all present.
- Reports: dashboard summaries, event-wise table, bar chart, attendance donut, scope filters, CSV export.
- Settings: change admin password, appearance (Light/Dark/System), Reduce motion, storage/security info.
- Command palette (`Ctrl+K`), theme switcher, toasts, confetti, page fades, reduce-motion accessibility mode.

**Student portal**
- Student signup (claims existing participant record or creates new account), login, forgot-password via USN + registered email.
- Personal dashboard, Explore Events, Calendar, My Registrations (self-register/cancel), My Attendance, My Profile (edit profile, change password, PNG participation certificate for confirmed + Present events).
- Every student screen calls services that enforce `requireSelf` / `requireStudent`; hiding UI is not the security boundary.

**Storage and domain**
- CSV default: RFC 4180 quoting, atomic temp-file writes, readable IDs (`EVT-001`, `STU-001`, `REG-001`, `ATT-001`, `ADM-001`), first-run demo seed.
- Optional MySQL 8 backend through the same repository interfaces (`db.properties`), with automatic schema creation.
- Salted PBKDF2-HMAC-SHA256 passwords (120,000 iterations), constant-time verification, generic invalid-login messages, small fixed delay on failure.

---

## 5. OOP concept map (rubric B and viva)

| Concept | Where it is demonstrated (file:line) | How it is used in the running app |
| --- | --- | --- |
| **Encapsulation** | `src/com/eventpulse/model/Student.java:10` (private fields + getters/setters); `src/com/eventpulse/model/Person.java:9-10`; `src/com/eventpulse/service/RegistrationService.java:45-49` | Entity state is private; services validate before calling setters; password hash/salt exposed only as stored values, never plaintext. |
| **Abstraction (abstract class)** | `src/com/eventpulse/model/Person.java:7,34,37` | `Person` cannot be instantiated; every subtype must supply `role()`, while `getRole()` supplies shared behaviour. |
| **Inheritance** | `Admin extends Person` (`Admin.java:6,38`), `Student extends Person` (`Student.java:8,93`), `CsvEventRepository extends AbstractCsvRepository<Event>` (`CsvEventRepository.java:14`), `MySqlEventRepository extends AbstractJdbcRepository<Event>` (`MySqlEventRepository.java:16`) | Shared identity/role logic and shared CSV/JDBC template plumbing. |
| **Polymorphism (runtime dispatch)** | `Person.java:34,37`; `Session.forPerson` (`Session.java:31-34`); `AuthService.java:63,94,135`; `MainFrame.java:217-219` | `Session.forPerson` receives a `Person` and calls `person.role()`; `Admin`/`Student` overrides decide the session role. Sidebar footer calls `Person::getRole` through `currentUser()`. TC15 also checks a fresh `Person` subclass override. |
| **Polymorphism (interface)** | `Repository<T>` (`Repository.java:6`); `AbstractCsvRepository` (`AbstractCsvRepository.java:17`); `AbstractJdbcRepository` (`AbstractJdbcRepository.java:21`); `Refreshable` (`Refreshable.java:4`, implemented by 13 panels, e.g. `EventPanel.java:59`) | Services depend on repository interfaces, so `AppContext` can swap CSV and MySQL backends without changing services/UI. `MainFrame` refreshes pages through `Refreshable`. TC16 verifies interchangeable `Repository<Event>`/`Repository<Student>` usage. |
| **Composition / dependency wiring** | `AppContext.java:61-73,119-127` | Single composition root constructs repositories and injects them into services; UI receives one `AppContext`. |
| **Exception hierarchy** | `EventPulseException` (checked base) -> `ValidationException`, `InvalidEventException`, `DuplicateRegistrationException`, `EventFullException`, `InvalidLoginException`; unchecked `AccessDeniedException`, `StorageException` in `src/com/eventpulse/exception/` | Services throw typed domain exceptions with user-readable messages; UI catches them and displays inline/toast errors. |
| **Generics** | `Repository<T>` (`Repository.java:6`), `AbstractCsvRepository<T>` (`AbstractCsvRepository.java:17`), `AbstractJdbcRepository<T>` (`AbstractJdbcRepository.java:21`) | One persistence contract/template works for `Event`, `Student`, `Registration`, `Attendance`, `Admin`. |
| **Method overloading** | `ParticipantService.search(String)` (`ParticipantService.java:83`) and `search(String, SearchField)` (`ParticipantService.java:87`) | Convenience overload delegates to the field-specific overload. |
| **Recursion** | `ParticipantService.recursiveFindUsn(...)` (`ParticipantService.java:132-152`) | Recursive binary search over sorted USNs; tested with empty, missing, boundary and case-insensitive inputs (TC09, TC24). |
| **Static members** | `Event.createdCount`, `Event.create`, `Event.getCreatedCount()` (`Event.java:13,40,46`); `Validation` static helpers (`Validation.java:16,35,56`); `CsvUtil` static methods | `Event.create` counts newly created events; reading events from storage uses the constructor so the counter is not inflated on reload (TC30). |
| **Centralised validation** | `Validation.java:16` (`requireText`), `:35` (`requireCapacity`), `:56` (`requireUsn`), `requireSemester`, `requireDate`, `requireEmail`; used by `EventService.java:140-148` and `RegistrationService.java:45-49` | Every service path enforces the same limits regardless of which screen called it. |
| **Authorization / security** | `AccessControl.requireAdmin()` (`AccessControl.java:54`), `requireSelf(...)` (`AccessControl.java:69`); `RegistrationService.isRegistered` guard (`RegistrationService.java:123-124`); `PasswordUtil.java:15,33,46` | Every sensitive service operation checks the session role/ownership; TC28 covers the full student-denial matrix. |
| **File I/O and atomicity** | `CsvUtil.java:37-65` (temp file + atomic `Files.move` at `:58`), `CsvUtil.java:67-77` (RFC 4180 escaping) | Quoted commas/newlines/quotes and Unicode round-trip; cancelled/failed operations do not leave half-written CSV or `.tmp` files (TC25, TC30). |
| **Registration atomicity** | `RegistrationService.java:62-65` | Duplicate/capacity checks run in `reserve(...)` before `students.save(student)`; rejected registrations leave new and existing student records untouched (TC20). |

---

## 6. Automated test coverage map (`test/com/eventpulse/TestRunner.java`)

| Group | Cases | What is covered |
| --- | --- | --- |
| Core happy paths and rules | TC01-TC14 | Login/logout, event validation, duplicate events, registration/duplicate, capacity, closed events, cancellation/reactivation, attendance, search + recursion, reports/CSV/reload, student signup/role, student self-service, password lifecycle, analytics. |
| OOP concept checks | TC15-TC16 | Abstract `Person`, `role()`/`getRole()` dynamic dispatch, `Session.forPerson`, `currentUser()`, session refresh; `Repository<T>` interface, abstract CSV/JDBC templates, interchangeable generic storage. |
| Boundary and invalid inputs | TC17-TC19, TC21-TC24, TC25-TC27, TC29 | Capacity 0/1/10,000/10,001; text/description/date nulls and min/max lengths; USN/email/semester/password boundaries; UNMARKED/null attendance; cancel invalid states; event update/cancel/delete rules; date/search/recursion boundaries; CSV quoting/Unicode; USN normalisation; admin password rules; profile/password boundaries. |
| Atomicity, authorization, persistence | TC20, TC28, TC30 | No partial student writes on rejected registration; full admin-vs-student and cross-student denial matrix; multi-entity state + credentials persist across reload with no leftover temp files. |

Each case runs in its own temp directory (cleaned up afterwards) and never touches the real `data/` folder. Expected console output ends with `Result: 30 passed, 0 failed`.

---

## 7. Architecture summary

```text
UI (Swing panels/frames)
  -> Services (validation, rules, authorization; AppContext wires them)
    -> Repository interfaces (Repository<T> + entity repositories)
      -> CSV/Properties implementations (default)  |  MySQL/JDBC implementations (optional)
```

- **model**: `Person`, `Admin`, `Student`, `Event`, `Registration`, `Attendance`, role/status enums.
- **security**: `Session`, `AccessControl`.
- **service**: `AuthService`, `StudentService`, `EventService`, `RegistrationService`, `ParticipantService`, `AttendanceService`, `ReportService`, `ReportExporter`, DTO records.
- **repository**: interfaces + `file` (CSV/properties) + `mysql` (JDBC, schema, settings).
- **ui**: `Theme`, `Ui`, frames, reusable components, admin/student panels.
- **util**: `CsvUtil`, `PasswordUtil`, `Validation`, `DateUtil`, `IdGenerator`, `PreferenceSupport`.
- **exception**: checked domain exceptions + unchecked `AccessDeniedException`/`StorageException`.

Size (current `main`): ~117 Java source files (~14.8k lines) and 1 test file (~1.5k lines), 30 automated cases.

---

## 8. Viva quick notes

- **Why is `Person` abstract?** All people share id/name and a role, but only concrete `Admin`/`Student` know their own role; making `role()` abstract forces each subclass to define it.
- **Where does polymorphism actually run?** During login, `AuthService` passes an `Admin`/`Student` to `Session.forPerson(Person, ...)`, which calls `person.role()`. The same `Person::getRole` is used by the sidebar footer via `currentUser()`.
- **Why did you delete `EventOperations`/`RegistrationOperations`?** They had no callers, so they were decorative abstraction. Real polymorphism is exercised through `Repository<T>` (CSV vs MySQL), `Refreshable` panels and `Person.role()`.
- **How do you switch from CSV to MySQL?** Create `db.properties` (or run `setup-db.bat`); `AppContext` selects `MySql*Repository` implementations without changing services or UI.
- **How are rules enforced outside the UI?** Services call `Validation` and `AccessControl.requireAdmin()` / `requireSelf(...)` before touching data; `TestRunner` calls services directly as tests.
- **What prevents data corruption?** CSV writes go through a temp file and atomic move; rejected registration validates before saving; cancelling removes attendance and frees a seat; deleting events with registrations is blocked.

---

## 9. Evidence map for teammates (rubric A-H)

| Rubric area | Development evidence to cite |
| --- | --- |
| A. Problem / requirements | README feature list; two portals; CSV/MySQL; problem statement can cite manual event-coordination workflow and role separation. |
| B. Design & OOP | Section 5 above; `docs/UML.md` package/domain/security/repository diagrams. |
| C. Java implementation | `src/` packages (~117 files): Swing UI, services, CSV + JDBC repositories, validation, security, exceptions, records/enums/streams. |
| D. Testing / debugging | 30/30 automated cases (`test.bat`, `docs/TEST_CASES.md`); JDK mismatch fixed with launcher; registration atomicity and `isRegistered` ownership bugs fixed; verified JDK 17 build/run/package. |
| E. Demonstration / execution | `run.bat` launch verified (`EventPulse - Sign in`); manual checklist M1-M22; `package.bat` portable ZIP verified. |
| F. Report | Use Sections 1-7 and `docs/UML.md`; screenshots in `docs/screenshots/`. |
| G. Individual contribution | Development commit history on `main` (launcher, OOP wiring, cleanup, tests, docs); teammates add their report/demo contributions. |
| H. Viva | Section 8 quick notes; be ready to show `Person.role()`, `Session.forPerson`, `Repository<T>` implementations, `AccessControl`, and run `test.bat` live. |

---

## 10. Scope notes / known limitations

- The automated suite exercises the CSV backend and OOP/security rules; the MySQL/JDBC repository code is unchanged and still requires a local MySQL 8 instance to verify (see `setup-db.bat` and `docs/TEST_CASES.md` MySQL verification notes).
- Only one administrator account is created by default; the schema supports more rows.
- Waitlist auto-promotion and email/SMS notifications are listed as future enhancements in `README.md`, not implemented.
- `web-demo` branch is intentionally separate from `main` and is not part of the college deliverable.
