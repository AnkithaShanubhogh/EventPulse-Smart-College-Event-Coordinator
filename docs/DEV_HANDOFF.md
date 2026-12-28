# EventPulse - Developer Handoff

**Audience:** teammates writing the report, contribution record, demo script and viva preparation.
**Scope of this note:** development facts only (what was built/changed, where it lives, how it was verified).
**Application:** EventPulse - Smart College Event Coordinator, Java 17 + Swing + FlatLaf, CSV by default and optional MySQL 8.

> `main` is the desktop Java application only. Earlier landing-page/browser-launcher files (`index.html`, `play/`, `web.bat`, `render.yaml`, `.nojekyll`) were moved off `main` onto the separate `web-demo` branch; they are not part of the college submission or demo.

---

## 1. What changed in these development passes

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

7. **Festival workspace backgrounds and custom artwork import**
   - Added `BackgroundPreset` (None + Festival stage, Campus lights, Cultural night), immutable `BackgroundChoice`, pure-Java `GifAnimation` decoder, `BackgroundSettings` persistence/import validation/dedupe/path guards, `BackgroundLayer` animated backdrop, and `BackgroundGallery` / `BackgroundPickerDialog` / `BackgroundCard` (embedded in admin Settings and student My Profile).
   - The default workspace background is **Festival stage**. Selections persist in the `com/eventpulse/appearance` Preferences node (`background.mode`, `background.preset`, `background.customFile`, `background.customName`). Custom art is accepted up to 60 MB, validated as a readable image, and copied to `data/backgrounds/custom-<crc32>.<ext>`.
   - `tools/BackgroundGifGenerator` (source in `src/com/eventpulse/tools/`) procedurally draws and writes three original bundled GIFs: `assets/backgrounds/festival-stage.gif`, `campus-lights.gif` and `cultural-night.gif` (each 800x450, 20 frames, 120 ms/frame, 2.4 s seamless loop, ~1.3-1.5 MB). `make-backgrounds.bat` regenerates them deterministically (verified identical SHA-256 hashes).
   - Both workspace headers gained a **Background** chip and `Ctrl+K` commands (open picker, None, each preset, replay intro); header chrome switches to glass styling while artwork is active.

8. **Cinematic festival intro and original synthesised soundtrack**
   - `FestivalIntro` overlays the frame's glass pane after sign-in with a 3-scene montage, kinetic typography, light ribbons, floating motes, letterboxing, a pulsing **TAP TO ENTER** ring, music/skip pills, ~12 s auto-enter and an exit flash. `LoginFrame.enterWorkspace(...)` delays the welcome toast/confetti until the intro finishes. Key bindings installed by the intro are saved and restored.
   - `FestivalMusic` composes an original 8-bar, 126 BPM MIDI sequence in A minor (Am-F-C-G) with conductor + lead, pad, bass, arpeggio and drum tracks (480 PPQ, 15,360 ticks) and plays it with the JDK's built-in MIDI synthesizer. `start()` returns `false` silently when no audio device is available; no audio files are bundled.
   - `IntroPreferences` persists `festivalIntro.enabled` and `festivalIntro.sound` in the appearance node. Reduce motion stops intro autoplay after sign-in and shows a still poster on manual replay.

9. **UI polish and screenshot coverage**
    - `Chip` supports mutable glass colours; `BackgroundLayer` pauses/resets timers on component show/hide; `Ui.scrollableColumn()` keeps the Settings/Profile right columns viewport-width so the embedded gallery no longer clips; the intro chrome orb/tag overlap was fixed.
    - `ScreenshotRunner` suppresses intro music, pins the session background to **Festival stage**, captures the intro overlay, picker dialog and custom-art showcase, and regenerated 20 PNGs in `docs/screenshots/`.

10. **Automated tests expanded from 30 to 36**
    - Added TC31-TC36 covering presets and bundled GIF decoding, background preference round-trips and path-traversal guards, custom artwork import validation/dedupe, GIF delays/clamping/caps/scaling, MIDI composition invariants and Reduce-motion/intro/listener/session-override safety.
    - All 36 pass (`test.bat`); the new cases need no display and no audio device.

11. **Packaging re-verified**
    - `package.bat` builds the jlink runtime, runs `ScreenshotRunner` against it as a smoke test (all 20 captures succeeded), and produces `dist\EventPulse-1.0.0-windows-x64.zip` (~42 MB including the bundled runtime and festival GIFs) using the located JDK 17.

12. **Presentation readability and Reports layout**
    - `ReportPanel` now lays out totals, the full event report table with export actions, then the charts inside `Ui.transparentScroll(Ui.scrollableColumn())`. A laptop-sized window previously crushed the table to 0-7 px of visible rows; the table now keeps its own viewport height, shows all rows plus export buttons on first open, and the page scrolls to the charts below. Column widths were retuned so labels such as `Completed` no longer truncate.
    - Added the **Indigo Gold** accent palette (`#4F46E5` indigo + `#F59E0B` amber) for bright-room/daytime projector visibility, plus **Sky Blue** (`#0284C7` + `#38BDF8`, canvas `#EAF7FF`) and **Light Purple** (`#7C3AED` + `#A78BFA`, canvas `#F5F0FF`). All eight palettes appear in Settings, header accent cycling and `Ctrl+K` color commands; the Settings appearance card was widened to hold the extra pills, and `GlowButton` gradients / sidebar glows now derive from the active accent so white labels stay readable on pastel palettes. Recommended presentation combination: **Light + Indigo Gold**; the refreshed `docs/screenshots/` use **Light + Light Purple**.
    - Workspace cards are now translucent glass: `Theme.CARD` is alpha-blended (light white @ 214/255, dark navy @ 212/255) with opaque `CARD_SOLID` for dialogs, the command palette, toasts, chart nodes and table UIManager defaults, and `CARD_INNER` / `CARD_HOVER` for nested timeline rows, calendar day cells and gallery tiles. Table viewports are non-opaque so rows sit on the glass card, light-mode `MUTED` / `FAINT` text was darkened for contrast over artwork, and the result was screenshot-verified over the Festival stage GIF in Light + Light Purple, Light + Sky Blue and Dark.

---

## 2. How to build, run and test

### Windows batch scripts (auto-locate JDK 17+)

```bat
build.bat            :: compile src + test into bin\, copy assets\
run.bat              :: build, then launch the desktop application
test.bat             :: build, then run all 36 automated tests
package.bat          :: build portable jlink runtime + Windows ZIP
setup-db.bat         :: optional MySQL 8 setup helper
make-gif.bat         :: regenerate assets\login-hero.gif
make-backgrounds.bat :: regenerate assets\backgrounds\*.gif (deterministic)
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
[PASS] TC31 - Bundled backgrounds, presets and value objects decode and compare correctly
[PASS] TC32 - Background preferences round-trip and custom paths are guarded
[PASS] TC33 - Custom artwork import validates, copies, deduplicates and rejects bad files
[PASS] TC34 - Animated GIF decoder reads delays, loops, clamps and caps frames
[PASS] TC35 - Festival soundtrack composes a valid 8-bar MIDI score in pure data
[PASS] TC36 - Motion, intro switches, listeners and session override stay safe
-----------------------------------------------
Result: 36 passed, 0 failed
```

### Desktop launch - `cmd /c run.bat`

- Java process launched: `"C:\Program Files\Java\jdk-17\bin\java.exe" -Dfile.encoding=UTF-8 -cp "bin;lib\*" com.eventpulse.Main`
- Window title observed: `EventPulse - Sign in`; process responding.
- Manual demo checklist is in `docs/TEST_CASES.md` (M1-M29).

### Visual verification - `com.eventpulse.ScreenshotRunner`

- Ran with JDK 17 against a temporary data directory (real `data/` and saved background preference untouched; session override used) and exited `0`.
- 20 screenshots written: both login frames, admin dashboard, festival intro overlay, admin calendar, admin custom artwork, events, registration, participants, attendance, reports, settings, background picker dialog, student dashboard, student calendar, student custom artwork, explore events, registrations, attendance and profile.
- Gallery tiles, hint text and intro chrome were visually checked after the width/overlay fixes.

### Packaging - `cmd /c package.bat`

- Exit code `0`; built bundled runtime, smoke-tested it, produced `dist\EventPulse-1.0.0-windows-x64.zip` (~42 MB).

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
- Settings: change admin password, workspace background gallery (None + three animated scenes + custom import) with intro/music switches, appearance (Light/Dark/System), Reduce motion, storage/security info.
- Command palette (`Ctrl+K`), **Background** header chip, theme switcher, toasts, confetti, page fades, reduce-motion accessibility mode, festival intro replay.

**Student portal**
- Student signup (claims existing participant record or creates new account), login, forgot-password via USN + registered email.
- Personal dashboard, Explore Events, Calendar, My Registrations (self-register/cancel), My Attendance, My Profile (edit profile, change password, workspace background + intro switches, PNG participation certificate for confirmed + Present events).
- Every student screen calls services that enforce `requireSelf` / `requireStudent`; hiding UI is not the security boundary.

**Festival experience (both portals)**
- Three original animated workspace backgrounds (Festival stage, Campus lights, Cultural night) as seamless 800x450 GIFs generated in pure Java2D by `BackgroundGifGenerator`, plus None (live aurora) and validated custom GIF/PNG/JPG import copied into `data/backgrounds/`.
- Cinematic `FestivalIntro` glass-pane overlay after sign-in (skippable, auto-enters, music toggle, disable/replay preferences).
- Original `FestivalMusic` MIDI soundtrack synthesised at runtime through the JDK synthesizer, with silent fallback when no audio device exists.
- Reduce-motion support: no intro autoplay, still background frame, still intro poster on replay. Background/intro preferences persist in the local appearance node.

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
| **Immutable value objects & enums** | `BackgroundChoice.java` (record, normalising compact constructor), `BackgroundPreset.java` (stable ids + `fromId` lookup) | Background selections are immutable, value-comparable and safe to share between frames, galleries and preferences; presets carry labels, descriptions and asset paths while unknown stored ids fall back to None (TC31). |
| **Observer / listener pattern** | `BackgroundSettings.addListener/removeListener/notifyListeners` (`BackgroundSettings.java:50,63-116`), `Motion.addListener/removeListener`, `BackgroundLayer`/`BackgroundGallery` subscribe/unsubscribe on show/hide | Changing one setting updates every open frame header, backdrop and gallery; a failing listener is isolated so it cannot block the others (TC36). |
| **Composition** | `FestivalMusic.compose()` (6 MIDI tracks), `FestivalIntro.IntroPane` (three decoded GIF scenes + mote/ribbon layers), `BackgroundLayer` (wraps `GifAnimation` + aurora fallback) | Complex visuals and audio are built from small cooperating objects instead of one monolithic class. |
| **Java2D / MIDI / ImageIO APIs** | `BackgroundGifGenerator.java`, `GifAnimation.java`, `FestivalIntro.java`, `FestivalMusic.java` | Procedural GIF authoring, GIF frame/delay parsing, animated custom painting, glass-pane overlay, runtime MIDI composition/synthesis and image format validation - all with the standard JDK only. |

---

## 6. Automated test coverage map (`test/com/eventpulse/TestRunner.java`)

| Group | Cases | What is covered |
| --- | --- | --- |
| Core happy paths and rules | TC01-TC14 | Login/logout, event validation, duplicate events, registration/duplicate, capacity, closed events, cancellation/reactivation, attendance, search + recursion, reports/CSV/reload, student signup/role, student self-service, password lifecycle, analytics. |
| OOP concept checks | TC15-TC16 | Abstract `Person`, `role()`/`getRole()` dynamic dispatch, `Session.forPerson`, `currentUser()`, session refresh; `Repository<T>` interface, abstract CSV/JDBC templates, interchangeable generic storage. |
| Boundary and invalid inputs | TC17-TC19, TC21-TC24, TC25-TC27, TC29 | Capacity 0/1/10,000/10,001; text/description/date nulls and min/max lengths; USN/email/semester/password boundaries; UNMARKED/null attendance; cancel invalid states; event update/cancel/delete rules; date/search/recursion boundaries; CSV quoting/Unicode; USN normalisation; admin password rules; profile/password boundaries. |
| Atomicity, authorization, persistence | TC20, TC28, TC30 | No partial student writes on rejected registration; full admin-vs-student and cross-student denial matrix; multi-entity state + credentials persist across reload with no leftover temp files. |
| Festival backgrounds, intro and soundtrack | TC31-TC36 | Bundled preset GIF decoding and value semantics; preference round-trips, fallbacks and path-traversal guards; custom artwork validation, content-hash dedupe and rejection paths; GIF delays, loop boundaries, clamping, frame/size caps and scaling; 6-track 8-bar MIDI score validity and silent-safe lifecycle; Reduce-motion helpers, intro switches, listener isolation and session overrides. |

Each case runs in its own temp directory (cleaned up afterwards) and never touches the real `data/` folder. Expected console output ends with `Result: 36 passed, 0 failed`. The background/intro cases also run without a display or audio device; their throw-away Preferences node is removed and the two real intro switches are saved/restored in `finally`.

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
- **ui**: `Theme`, `Ui`, frames, reusable components (including `BackgroundPreset`, `BackgroundChoice`, `GifAnimation`, `BackgroundSettings`, `BackgroundLayer`, `BackgroundGallery`, `BackgroundPickerDialog`, `BackgroundCard`, `FestivalIntro`, `FestivalMusic`, `IntroPreferences`), admin/student panels.
- **tools**: `BackgroundGifGenerator` (procedural authoring of the bundled event-scene GIFs).
- **util**: `CsvUtil`, `PasswordUtil`, `Validation`, `DateUtil`, `IdGenerator`, `PreferenceSupport`.
- **exception**: checked domain exceptions + unchecked `AccessDeniedException`/`StorageException`.

Size (current `main`): 129 Java source files (~19.4k lines) and 1 test file (~2.1k lines), 36 automated cases.

---

## 8. Viva quick notes

- **Why is `Person` abstract?** All people share id/name and a role, but only concrete `Admin`/`Student` know their own role; making `role()` abstract forces each subclass to define it.
- **Where does polymorphism actually run?** During login, `AuthService` passes an `Admin`/`Student` to `Session.forPerson(Person, ...)`, which calls `person.role()`. The same `Person::getRole` is used by the sidebar footer via `currentUser()`.
- **Why did you delete `EventOperations`/`RegistrationOperations`?** They had no callers, so they were decorative abstraction. Real polymorphism is exercised through `Repository<T>` (CSV vs MySQL), `Refreshable` panels and `Person.role()`.
- **How do you switch from CSV to MySQL?** Create `db.properties` (or run `setup-db.bat`); `AppContext` selects `MySql*Repository` implementations without changing services or UI.
- **How are rules enforced outside the UI?** Services call `Validation` and `AccessControl.requireAdmin()` / `requireSelf(...)` before touching data; `TestRunner` calls services directly as tests.
- **What prevents data corruption?** CSV writes go through a temp file and atomic move; rejected registration validates before saving; cancelling removes attendance and frees a seat; deleting events with registrations is blocked.
- **How does the festival "video" work without video files?** `FestivalIntro` draws every frame live with Java2D on the frame's glass pane - three bundled scene GIFs with crossfades, kinetic typography, ribbons and motes - so there is no HTML, browser or codec dependency. The JDK 17 standard library has no built-in MP4/H.264/WebM decoder; users can import their own footage as an animated GIF (or PNG/JPG frame) through **Choose image/GIF...**.
- **How is the music made?** `FestivalMusic.compose()` builds a 6-track MIDI `Sequence` (126 BPM, 8 bars, Am-F-C-G) in memory and plays it through the JDK's built-in synthesizer. Nothing is downloaded or bundled; if no audio device exists `start()` returns `false` and the intro stays silent.
- **How are custom images kept safe?** `BackgroundSettings.installCustom` checks extension (`.gif/.png/.jpg/.jpeg`), non-empty size and the 60 MB cap, proves the file decodes via `ImageIO`, then copies it to `data/backgrounds/custom-<crc32>.<ext>` via a temp file. Preferences store only the file name; `load` resolves it inside `data/backgrounds` and rejects traversal or missing files by falling back to the aurora.
- **How does Reduce motion affect the festival layer?** Sign-in skips intro autoplay, `BackgroundLayer` paints only frame 0 and stops its timer, and manual intro replay shows a still poster. The same preference drives confetti, page fades, count-ups and aurora drift.

---

## 9. Evidence map for teammates (rubric A-H)

| Rubric area | Development evidence to cite |
| --- | --- |
| A. Problem / requirements | README feature list; two portals; CSV/MySQL; pure-Java festival background/intro experience; problem statement can cite manual event-coordination workflow and role separation. |
| B. Design & OOP | Section 5 above; `docs/UML.md` package/domain/security/repository diagrams; immutable `BackgroundChoice`/`BackgroundPreset`, listener/observer updates, composition in `FestivalMusic`/`FestivalIntro`. |
| C. Java implementation | `src/` packages (129 files, ~19.4k lines): Swing UI, services, CSV + JDBC repositories, validation, security, exceptions, records/enums/streams, pure-Java GIF decoder/encoder, Java2D intro and MIDI composition. |
| D. Testing / debugging | 36/36 automated cases (`test.bat`, `docs/TEST_CASES.md`); JDK mismatch fixed with launcher; registration atomicity and `isRegistered` ownership bugs fixed; gallery clipping and intro chrome overlap fixed; verified JDK 17 build/run/screenshots/package. |
| E. Demonstration / execution | `run.bat` launch verified (`EventPulse - Sign in`); manual checklist M1-M29; `ScreenshotRunner` rendered 20 screens including intro overlay, picker and custom art; `package.bat` portable ZIP verified. |
| F. Report | Use Sections 1-7 and `docs/UML.md`; 20 screenshots in `docs/screenshots/`. |
| G. Individual contribution | Development commit history on `main` (launcher, OOP wiring, cleanup, tests, docs, festival background/intro/music stack); teammates add their report/demo contributions. |
| H. Viva | Section 8 quick notes; be ready to show `Person.role()`, `Session.forPerson`, `Repository<T>` implementations, `AccessControl`, the listener/background pipeline, and run `test.bat` live. |

---

## 10. Scope notes / known limitations

- The automated suite exercises the CSV backend and OOP/security rules; the MySQL/JDBC repository code is unchanged and still requires a local MySQL 8 instance to verify (see `setup-db.bat` and `docs/TEST_CASES.md` MySQL verification notes).
- Pure JDK 17 has no built-in MP4/H.264/WebM video decoder, so the festival "video" is an original Java2D motion sequence plus bundled animated GIF scenes, with custom GIF/PNG/JPG import instead of direct video playback.
- The intro soundtrack is synthesised live through the JDK MIDI synthesizer; on machines with no audio output device it safely plays silently. No third-party footage, artwork or music is bundled - all three scenes, the intro visuals and the score are original and generated in code.
- Only one administrator account is created by default; the schema supports more rows.
- Waitlist auto-promotion and email/SMS notifications are listed as future enhancements in `README.md`, not implemented.
- `web-demo` branch is intentionally separate from `main` and is not part of the college deliverable.
