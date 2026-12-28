# EventPulse - Test Cases

All automated cases run against a temporary data directory, so they never modify the real `data/` folder. Run them with:

```bat
test.bat
```

The suite is implemented in `test/com/eventpulse/TestRunner.java`. A non-zero exit code means at least one case failed.

**Test environment**

| Item | Value |
| --- | --- |
| Java | JDK 17 (`java -version` -> 17.x) |
| UI toolkit | Swing + FlatLaf 3.8 |
| Storage | CSV files in a JUnit-free temp folder (the MySQL backend is verified separately) |
| Security | Real `ADMIN` / `STUDENT` sessions enforced by `AccessControl` |
| Test entry point | `com.eventpulse.TestRunner` |
| Test style | Black-box service tests with explicit pass/fail assertions, plus OOP concept checks (reflection, dynamic dispatch, interface polymorphism) |

---

## Summary

| ID | Test case | Type | Result |
| --- | --- | --- | --- |
| TC01 | Administrator login and rejection of bad credentials | Automated | Pass |
| TC02 | Event form validation (blank name, past date, capacity) | Automated | Pass |
| TC03 | Duplicate event name on the same date | Automated | Pass |
| TC04 | Student registration and duplicate prevention | Automated | Pass |
| TC05 | Capacity limit and seat reporting | Automated | Pass |
| TC06 | Registration blocked for cancelled / completed events | Automated | Pass |
| TC07 | Registration cancellation, seat release and reactivation | Automated | Pass |
| TC08 | Attendance marking, changes and bulk marking | Automated | Pass |
| TC09 | Participant search and recursive USN binary search | Automated | Pass |
| TC10 | Reports, CSV export and reload from disk | Automated | Pass |
| TC11 | Student signup, STUDENT role and cross-role denial | Automated | Pass |
| TC12 | Student self-service registration and ownership checks | Automated | Pass |
| TC13 | Password change and administrator reset lifecycle | Automated | Pass |
| TC14 | Student overview and admin analytics from live activity | Automated | Pass |
| TC15 | Person polymorphism, `role()` dispatch and session role | Automated | Pass |
| TC16 | Generics and interchangeable `Repository<T>` implementations | Automated | Pass |
| TC17 | Capacity boundaries 0 / 1 / 10,000 / 10,001 | Automated | Pass |
| TC18 | Event text field boundaries, nulls and trimming | Automated | Pass |
| TC19 | Student signup boundary, format and password validation | Automated | Pass |
| TC20 | Rejected registration leaves student records unchanged | Automated | Pass |
| TC21 | Attendance and cancellation guards on invalid states | Automated | Pass |
| TC22 | Event update, cancel and delete lifecycle rules | Automated | Pass |
| TC23 | Date boundaries, status ordering and event search | Automated | Pass |
| TC24 | Recursive search and participant search boundaries | Automated | Pass |
| TC25 | CSV quoting round-trip with Unicode and persistence | Automated | Pass |
| TC26 | USN normalisation and case-insensitive duplicate blocking | Automated | Pass |
| TC27 | Administrator password change validation and persistence | Automated | Pass |
| TC28 | Authorization matrix for students and foreign lookups | Automated | Pass |
| TC29 | Student profile and password edit boundaries | Automated | Pass |
| TC30 | Mixed persistence across reload and temp-file cleanup | Automated | Pass |
| TC31 | Bundled backgrounds, presets and value objects decode and compare | Automated | Pass |
| TC32 | Background preferences round-trip and custom path guards | Automated | Pass |
| TC33 | Custom artwork import validation, hashing and dedupe | Automated | Pass |
| TC34 | Animated GIF timing, delays, clamping and frame/size caps | Automated | Pass |
| TC35 | Festival soundtrack MIDI composition and safe lifecycle | Automated | Pass |
| TC36 | Reduce motion, intro switches, listeners and session override | Automated | Pass |

---

## TC01 - Administrator login

**Preconditions:** a fresh data directory with the seeded `admin` account.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Log in as `admin` / `admin123` | Login succeeds, `isAuthenticated()` is true, the main window opens. |
| 2 | Log out | Session is cleared, `isAuthenticated()` is false, the login frame returns. |
| 3 | Log in as `admin` with a wrong password | `InvalidLoginException` with "Invalid username or password." |
| 4 | Log in as an unknown username | `InvalidLoginException`; no session is created. |
| 5 | Submit a blank username | `InvalidLoginException` with "Username is required." |

**Actual:** all checks passed.

**Notes:** the password is hashed with PBKDF2-HMAC-SHA256 (120,000 iterations) and compared in constant time; no plaintext password is stored.

---

## TC02 - Event form validation

**Preconditions:** an empty data directory.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Create an event with a blank name | `ValidationException`; nothing is saved. |
| 2 | Create an UPCOMING event dated yesterday | `InvalidEventException` with "An upcoming event cannot be scheduled in the past." |
| 3 | Create an event with capacity 0 | `ValidationException` with the 1-10,000 capacity message. |
| 4 | Create a valid upcoming event | Event saved with an `EVT-###` ID and visible in `listEvents()`. |

**Actual:** all checks passed.

---

## TC03 - Duplicate event

**Preconditions:** one event named "TechFusion" exists on a chosen date.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Create "techfusion" on the same date (different case, different category) | `InvalidEventException`; duplicate is blocked. |
| 2 | Create "TechFusion" on the next day | Allowed; a second event is created. |

**Actual:** all checks passed.

---

## TC04 - Student registration and duplicate prevention

**Preconditions:** one upcoming event with free seats.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Register `1ab21cs001`, "Ananya Rao", CSE, semester 5 | Registration confirmed, student created with a `STU-###` ID, USN stored uppercase. |
| 2 | Check counts | 1 confirmed registration, 1 seat consumed, 29 of 30 seats available. |
| 3 | Register the same student for the same event again | `DuplicateRegistrationException`; still only one confirmed row. |

**Actual:** all checks passed.

---

## TC05 - Capacity enforcement

**Preconditions:** an upcoming event with capacity 2.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Register two different students | Both confirmed. |
| 2 | Inspect available seats | 0 seats left. |
| 3 | Register a third student | `EventFullException` with a message naming the event and capacity. |
| 4 | Check confirmed count | Remains 2; no partial or extra row is created. |

**Actual:** all checks passed.

---

## TC06 - Closed events

**Preconditions:** one upcoming event that is then cancelled; one completed event.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Register for the cancelled event | `InvalidEventException` with "This event has been cancelled...". |
| 2 | Register for the completed event | `InvalidEventException` with "Registration for this event is closed.". |
| 3 | Check registration counts | Zero for both events. |

**Actual:** all checks passed.

---

## TC07 - Cancellation, seat release and reactivation

**Preconditions:** an upcoming event with capacity 20 and one confirmed registration.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Mark the registration Present | Attendance row created; present count = 1. |
| 2 | Cancel the registration | Status becomes CANCELLED; attendance row is deleted; seat count returns to 20. |
| 3 | Register the same student again | The same `REG-###` row is reactivated (no duplicate); confirmed count = 1. |

**Actual:** all checks passed.

---

## TC08 - Attendance

**Preconditions:** an event with two confirmed participants.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Load the roster | Two rows, both Unmarked. |
| 2 | Mark participant 1 Present, participant 2 Absent | Present = 1, Absent = 1. |
| 3 | Change participant 2 to Present | Present = 2; still only two attendance rows (update, not insert). |
| 4 | Mark all present | 0 changes, because everyone is already present. |
| 5 | Cancel a registration after marking | Its attendance row is removed (also covered by TC07). |

**Actual:** all checks passed.

**UI note:** the Attendance screen stages changes locally and writes only after **Save attendance** is confirmed, so a mis-click does not persist.

---

## TC09 - Participant search and recursion

**Preconditions:** two participants with USNs `1AB21CS040` and `1AB21CS041`.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Search `deepa` (ANY) | One matching row. |
| 2 | Search USN `1AB21CS041` with the USN filter | One matching row. |
| 3 | Search `nobody` | Empty list. |
| 4 | Search with a blank query | All participants. |
| 5 | `recursiveFindUsn(sorted, "1AB21CS041")` | Returns index 1. |
| 6 | `recursiveFindUsn(sorted, "9ZZ99ZZ999")` | Returns -1. |

**Actual:** all checks passed.

**Notes:** the USN array is sorted before the binary search; the method is deliberately recursive for the syllabus requirement.

---

## TC10 - Reports, CSV export and persistence

**Preconditions:** two events (one upcoming, later marked completed), three registrations, one Present.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Open the dashboard | 2 events, 3 confirmed registrations, capacity 160, 157 seats available, 1 present. |
| 2 | Open the event summaries | Completed event shows 2 registered, 1 present, 1 unmarked. |
| 3 | Export participants to CSV | File created with a header plus three rows; contains "Riya Kamath". |
| 4 | Create a second `AppContext` on the same folder | Events, registrations and attendance reload with the same counts. |
| 5 | Search after reload | `1AB21CS052` still found. |

**Actual:** all checks passed.

---

## TC11 - Student signup and STUDENT role

**Preconditions:** a fresh data directory with the seeded administrator.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Sign up USN `1ab21cs100`, "Aisha Khan", CSE, semester 4, `aisha@college.edu`, password `student123` | Account created; record has password credentials. |
| 2 | Inspect the stored password | `hasPassword()` is true and the plain password does not appear in the stored hash. |
| 3 | List portal accounts as an administrator | The new student appears. |
| 4 | Log in as `1ab21cs100` / `student123` | Login succeeds and `isStudent()` is true. |
| 5 | Inspect the published session | Role is `STUDENT`; account id equals the student record id. |
| 6 | Call an admin-only service as the student (`reportService.dashboard()`, `studentService.listStudents()`, `eventService.createEvent(...)`, `participantService.all()`, `attendanceService.roster(...)`) | `AccessDeniedException` for every call. |
| 7 | Log in with a wrong student password | `InvalidLoginException`. |
| 8 | Sign up the same USN again | `InvalidLoginException`; no second account is created. |

**Actual:** all checks passed.

**Notes:** the USN is normalised to uppercase inside the service, so lower-case sign-in works. This is genuine authorization, not a hidden button.

---

## TC12 - Student self-service and ownership

**Preconditions:** an upcoming "Robotics Meet" event with capacity 25; two student accounts.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Log in as Aisha and self-register for the event | Registration confirmed. |
| 2 | Check available seats | 24 remaining. |
| 3 | Try to read Rohan's registrations | `AccessDeniedException`. |
| 4 | Try to cancel Rohan's registration | `AccessDeniedException`. |
| 5 | Try to register Rohan for the event | `AccessDeniedException`. |
| 6 | Cancel Aisha's own registration | Cancelled; available seats return to 25. |

**Actual:** all checks passed.

---

## TC13 - Password lifecycle

**Preconditions:** a student account for `1AB21CS103`.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Change password with a wrong current password | `InvalidLoginException`; password unchanged. |
| 2 | Change from `student123` to `newpass123` with matching confirmation | Success. |
| 3 | Update own profile name, department, semester and email | Persisted; only the signed-in student's record changes. |
| 4 | Sign in with `newpass123` | Succeeds. |
| 5 | Sign in with the old `student123` | `InvalidLoginException`. |
| 6 | Log in as administrator and reset the student password to `resetpass1` | Success. |
| 7 | Sign in with `resetpass1` | Succeeds. |
| 8 | Forgot-password with a wrong email | `InvalidLoginException`. |
| 9 | Forgot-password with the matching USN and email, new password `emailpass1` | Success; sign-in with `emailpass1` works. |

**Actual:** all checks passed.

**Notes:** current-password verification is done against the stored PBKDF2 hash; a new salt is generated on every change or reset. The self-service reset requires both the USN and the email already stored on the student record.

---

## TC14 - Student overview and admin analytics

**Preconditions:** an upcoming "Data Science Day" event, one student, one confirmed registration that is cancelled and then reactivated.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Student registers, cancels, then registers again | The same row is reactivated; one confirmed registration remains. |
| 2 | Administrator marks the participant Present | Attendance saved. |
| 3 | Read the admin dashboard | 1 confirmed registration and 1 present participant. |
| 4 | Read recent registrations (limit 5) | Contains the newest confirmed row. |
| 5 | Read the 7-day activity array | Counts sum to 1. |
| 6 | Read the activity timeline | Not empty. |
| 7 | Student reads their own overview | Confirmed 1, upcoming 1, present 1, attendance rate 100%. |

**Actual:** all checks passed.

---

## TC15 - Person polymorphism and sessions

**Preconditions:** `Person` is abstract with an abstract `role()` method; `Admin`, `Student` and a fresh anonymous `Person` subclass are available.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Inspect `Person`, `role()` and `getRole()` modifiers | `Person` is abstract, `role()` is abstract and `getRole()` is final |
| 2 | Call `role()` and `getRole()` through `Person` references to `Admin`, `Student` and an anonymous subclass | `Role.ADMIN` / "Administrator", `Role.STUDENT` / "Student" and the new subclass override are dispatched correctly |
| 3 | Build sessions with `Session.forPerson(...)` | Session role matches the person object's own `role()` override |
| 4 | Log in as admin and then as a student; inspect `currentUser()` and `AccessControl.current()` | `currentUser()` returns `Person` with the correct role label; sessions publish `ADMIN` then `STUDENT` |
| 5 | Refresh the student session after a name change, then log out | Session keeps `STUDENT` and shows the new name; `currentUser()` becomes empty |

**Actual:** all checks passed.

---

## TC16 - Repository abstraction and generics

**Preconditions:** CSV repositories are available on a temporary data directory; JDBC repository classes are on the classpath.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Inspect `Repository`, `AbstractCsvRepository` and `AbstractJdbcRepository` | `Repository` is an interface; both base classes are abstract and implement it; CSV and MySQL subclasses extend their respective templates |
| 2 | Save an `Event` through a `Repository<Event>` reference and save a second event with the same id | First save stores one row; second save replaces it instead of duplicating |
| 3 | Use the same generic helper with a `Repository<Student>` | Student row is stored and read back |
| 4 | Widen `AppContext.eventRepository` to `Repository<Event>` after creating an event through `EventService` | Event is visible through the interface and remains an `EventRepository` at runtime |

**Actual:** all checks passed.

---

## TC17 - Capacity boundaries

**Preconditions:** `Validation.requireCapacity` and a fresh application context.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Validate capacities 1, 10,000, 0, -1 and 10,001 | 1 and 10,000 accepted; 0, -1 and 10,001 raise `ValidationException` |
| 2 | Create a 1-seat event and register one student, then a second | First registration succeeds; second raises `EventFullException`; no seat remains and the rejected student is not stored |
| 3 | Create events with capacity 10,000, 10,001 and -5 | 10,000 accepted; 10,001 and -5 raise `ValidationException` |

**Actual:** all checks passed.

---

## TC18 - Event field boundaries

**Preconditions:** a fresh application context.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Create an event with a 2-character name, blank category, 1-character venue, null description, null status and today's date | Accepted; category becomes "General", description empty, status defaults to `UPCOMING` |
| 2 | Create an event at maximum lengths (80/40/80/500) with surrounding spaces on the name | Accepted and name trimmed to 80 characters |
| 3 | Submit 1- and 81-character names, whitespace name and venue, 81-character venue, 41-character category, 501-character description and null date | Each raises `ValidationException` and no invalid event is stored |

**Actual:** all checks passed.

---

## TC19 - Student signup validation

**Preconditions:** a fresh application context.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Validate USNs of length 3, 4, 20, 21, hyphenated, null and lowercase with spaces | 4 and 20 accepted after trimming/upper-casing; the rest raise `ValidationException` |
| 2 | Submit signup forms with invalid name, department, semester, email, 7-character password, mismatched confirmation and null password | Each raises `ValidationException`; no student is stored |
| 3 | Submit valid forms at minimum boundaries (4-char USN, 2-char name, 1-char department, semester 1, blank email, 8-char password) and maximum boundaries | Both accepted and stored; only two students exist |

**Actual:** all checks passed.

---

## TC20 - Registration atomicity

**Preconditions:** two 1-seat upcoming events; one student registered in the first.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Register the same USN again with different name, department, semester and email | `DuplicateRegistrationException`; stored student details are unchanged |
| 2 | Register a new student for the full event | `EventFullException`; the new student is not stored |
| 3 | Register the existing student for the full event with changed details | `EventFullException`; stored details remain unchanged and only two students exist |

**Actual:** all checks passed.

---

## TC21 - Attendance and cancellation guards

**Preconditions:** an upcoming event with three confirmed registrations.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Mark UNMARKED, null status, unknown registration and unknown event roster | `ValidationException` / `InvalidEventException`; no attendance rows saved |
| 2 | Mark one Present and one Absent, then run `markAllPresent` | Counts are 1/1; mark-all changes the absent and unmarked rows only, returning 2; all three become Present |
| 3 | Cancel the third registration twice, cancel an unknown id and mark attendance for the cancelled row | Second cancel and unknown id raise `InvalidEventException`; marking cancelled row raises `InvalidEventException`; its attendance row is removed and two rows remain |

**Actual:** all checks passed.

---

## TC22 - Event lifecycle rules

**Preconditions:** an upcoming event with two confirmed registrations and a second upcoming event.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Update capacity to 1, then to 2 | 1 raises `InvalidEventException`; 2 succeeds and persists |
| 2 | Update to the other event's name and date, then move the date into the past as UPCOMING | Both raise `InvalidEventException` |
| 3 | Update with a null status and then cancel twice | Status stays `UPCOMING` on update; cancel sets and keeps `CANCELLED` |
| 4 | Delete the event with registrations, delete a fresh empty event, update/delete an unknown id | Protected event raises `InvalidEventException` and remains; empty event is removed; unknown ids raise `InvalidEventException` |

**Actual:** all checks passed.

---

## TC23 - Dates and event search

**Preconditions:** upcoming events today and in 3 days, a completed event 5 days ago, and a cancelled upcoming event.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Read `upcomingEvents()` | Returns today's and future upcoming events in date order; excludes completed and cancelled |
| 2 | Read `listEvents()` | Returns all four ordered UPCOMING, then COMPLETED, then CANCELLED |
| 3 | Search with null, blank, case-varied, trimmed and description/venue/category terms | Null/blank return all; name, venue, description and category matches return the correct event; unknown term returns empty |

**Actual:** all checks passed.

---

## TC24 - Search boundaries

**Preconditions:** two registered participants on one upcoming event.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Call `recursiveFindUsn` with null/empty arrays, null target, single-element array and targets at start/middle/end/out-of-range/lowercase | Returns -1 for missing cases, correct indices 0/2/4, and case-insensitive match at index 3 |
| 2 | Search with null/blank queries and any/name/USN fields | Null/blank return both; field-specific searches match only the chosen field; unknown event has no participants |

**Actual:** all checks passed.

---

## TC25 - CSV quoting round-trip

**Preconditions:** a temporary directory.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Escape plain text, commas, quotes, newlines and null | Quotes added only when required; quotes doubled; null becomes empty |
| 2 | Read a missing file, then write and read rows with commas, quotes, LF/CRLF/tabs, empty fields and Unicode | Missing file returns empty; every cell round-trips exactly; no `.tmp` file remains |
| 3 | Create an event whose name, venue and description contain commas, quotes, newlines and Unicode; reopen the context | All special characters and other fields persist exactly |

**Actual:** all checks passed.

---

## TC26 - USN normalisation

**Preconditions:** a fresh context with the seeded administrator.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Sign up with lowercase USN and surrounding spaces | Stored and looked up as uppercase; null/blank lookups return empty |
| 2 | Sign up again with uppercase and mixed-case/whitespace versions of the same USN | Both raise `InvalidLoginException` |
| 3 | Log in as the student with lowercase USN; then register the same USN for two events as admin using different casing | Login succeeds; both registrations reuse the same student row; only one student exists |

**Actual:** all checks passed.

---

## TC27 - Administrator password change

**Preconditions:** seeded administrator, logged in as admin.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Change password with wrong current password, 7-character new password, mismatched confirmation and null current password | `InvalidLoginException` / `ValidationException`; stored salt and hash unchanged |
| 2 | Change password from `admin123` to `newpass123` | New salt and hash stored; hash differs and does not contain plaintext; iteration count retained |
| 3 | Log out; try old password, then new password | Old fails with `InvalidLoginException`; new succeeds |
| 4 | Log in as a student and attempt an admin password change | `AccessDeniedException` |

**Actual:** all checks passed.

---

## TC28 - Authorization matrix

**Preconditions:** one upcoming event, two student accounts; the first student signed in.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | As a student, call every admin-only method on events, registration, participants, attendance, reports, student management and admin password change | Every call raises `AccessDeniedException` |
| 2 | As the first student, access or modify the second student's profile, password, registrations, attendance, overview and participation history | Every call raises `AccessDeniedException` |
| 3 | As the first student, use own registration state, self-registration, own lists, overview and profile update | All succeed and own seat is confirmed |
| 4 | Log in as administrator and call student-only self-service methods | `AccessDeniedException` |

**Actual:** all checks passed.

---

## TC29 - Student profile and password boundaries

**Preconditions:** one signed-up student logged into the student portal.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Update profile with trimmed 2-character name, 1-character department, semester 8 and blank email | Accepted; session refresh publishes the new name with role `STUDENT` |
| 2 | Submit invalid name/department lengths, semesters 0 and 9 and invalid email | Each raises `ValidationException`; persisted profile stays unchanged; maximum lengths then accepted |
| 3 | Attempt password change with null current, 7-character new, mismatched and null confirmation, then change to `abcdefgh` | Invalid cases raise before saving; old password stops working and the 8-character password works |
| 4 | Recover password with lowercase/whitespace USN and uppercase email, then test blank email and short password | Case-insensitive match succeeds; blank email raises `InvalidLoginException`; short password raises `ValidationException` |

**Actual:** all checks passed.

---

## TC30 - Persistence and cleanup

**Preconditions:** a seeded context with two events, three registrations (one cancelled), two attendance marks, a student account with edited profile/password and a changed admin password.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Create two events and check the static `Event.getCreatedCount()` | Counter increases by exactly 2 |
| 2 | Reopen the context from the same directory and read events and registrations | Two events reload; the created counter does not change; confirmed/cancelled states survive |
| 3 | Verify attendance, logins, dashboard totals and participant search after reload | Attendance rows match; old admin password fails and new works; dashboard shows 1 present, 1 absent, 0 unmarked; participant search finds the row |
| 4 | Log in as the student after reload and inspect profile; list data directory | Changed password and edited profile persist; all five data files exist and no `.tmp` file remains |

**Actual:** all checks passed.

---

## TC31 - Bundled backgrounds, presets and value objects

**Preconditions:** the three bundled files in `assets/backgrounds/` are available on the working directory/classpath; a temporary folder is used for decoded previews.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Enumerate `BackgroundPreset.values()` and resolve ids with `fromId(...)` | Four presets (None + three scenes) with unique ids and non-blank labels/descriptions; `NONE.assetPath()` is null; stored ids, enum-style names and surrounding whitespace resolve; null, blank and unknown ids fall back to `NONE` |
| 2 | Compare `BackgroundChoice` values | `preset(null)` and `preset(NONE)` equal `none()`; none is labelled as the Aurora backdrop; preset and custom choices have value equality and matching `hashCode`; custom paths are stored absolute/normalised; blank custom names fall back to the file name; `isGif()` is true only for `.gif` artwork |
| 3 | Decode every bundled preset with `GifAnimation.load(choice)` | 20 frames, 800x450, animated, total duration 2400 ms, every frame delay 120 ms; `frameIndexAt` returns 0 at 0 and 119 ms, 1 at 120 ms, 19 at 2399 ms, and wraps to 0 at 2400 and 2519 ms; `frameAt(120)` is frame 1; frame 0 writes to a PNG |
| 4 | Load `none()`, a null path and a missing file | Each raises `IOException` cleanly |
| 5 | Decode a 60x30 static PNG | One frame, not animated, duration 0 ms, delay array `{0}`, `frameIndexAt(anything)` returns 0, dimensions preserved |

**Actual:** all checks passed.

---

## TC32 - Background persistence and path guards

**Preconditions:** a temporary data folder, a 40x24 PNG source, and an isolated Preferences node `com/eventpulse/test-bg-<hex>` that is removed in `finally`; the in-memory fallback is reset afterwards.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Install the PNG, `store` it, then `load` | Loaded choice equals the installed custom choice, original display name is preserved and `lastCustom` returns the same artwork |
| 2 | Store the Campus lights preset and reload | Preset round-trips; `lastCustom` still returns the custom artwork |
| 3 | Store `none()` and reload | None round-trips; `lastCustom` still returns the custom artwork |
| 4 | Store `null` and reload | Default festival stage is persisted and returned |
| 5 | Write an unknown mode, then an unknown preset id | Unknown mode falls back to the stored preset; unknown preset id falls back to `none()` |
| 6 | Delete the copied custom file, then reload | Selection resolves to `none()` and `lastCustom` returns null |
| 7 | Write `..\escape.png`, `../escape.png` and blank custom file names | All resolve to `none()`; an image placed in the data root is never picked up via traversal |
| 8 | Call `load(null, dataDir)` | Returns the non-null in-memory fallback without throwing |

**Actual:** all checks passed.

---

## TC33 - Custom artwork import

**Preconditions:** an empty temporary `data/backgrounds/` directory.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Import `My Poster.PNG` (64x36) | Stored as `data/backgrounds/custom-<hash>.png`; bytes equal the source; display name stays `My Poster.PNG`; custom, not GIF; only one file exists and no `.tmp` remains |
| 2 | Re-import the same PNG, then install the already-stored file itself | Both return an equal choice; the folder still contains exactly one file |
| 3 | Import a JPEG named `photo.jpeg` | Stored with a `.jpg` extension; display name stays `photo.jpeg`; copied bytes match; not flagged as GIF |
| 4 | Import a 2-frame animated GIF | Stored as `.gif`, flagged as GIF, and still decodes to 2 frames totalling 240 ms |
| 5 | Try `.txt`, empty `.png`, text disguised as `.png`, truncated `fake.gif`, a missing file and a null source | Every attempt raises `IllegalArgumentException` with a friendly message; the folder still holds exactly the three accepted files and no temp files |

**Actual:** all checks passed.

---

## TC34 - GIF timing, clamping and caps

**Preconditions:** small test GIFs/PNGs generated in the temp folder with the JDK's `ImageIO` writer; no UI or audio device is needed.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Decode a 48x27 GIF with three frames and delays 10/20/5 centiseconds | Three animated frames, 350 ms total, delays `{100, 200, 50}`; mutating the returned delay array does not alter the animation |
| 2 | Probe `frameIndexAt` across boundaries | Negative time returns 0; 0-99 ms -> frame 0; 100-299 -> frame 1; 300-349 -> frame 2; 350-449 -> frame 0; very large elapsed times wrap with modulo; `frameAt(250)` is frame 1; frame centres are dominated by red, green and blue respectively |
| 3 | Decode GIFs with zero delays and with delays 1/300 centiseconds | Zero delays become `{100, 100}` (200 ms); extreme delays clamp to `{20, 2000}` (2020 ms) |
| 4 | Decode a one-frame GIF | Treated like a static image: one frame, not animated, duration 0 ms, delay `{0}` |
| 5 | Decode a 150-frame tiny GIF | Frame count capped at `GifAnimation.MAX_FRAMES` (140) and duration equals the retained frames (14,000 ms) |
| 6 | Decode a 2000x1000 PNG and a 500x1600 PNG | Scaled to 1440x720 and 450x1440 - the long edge is capped at `MAX_SIDE` 1440 px |

**Actual:** all checks passed.

---

## TC35 - Festival soundtrack composition

**Preconditions:** none; the test inspects MIDI sequence data and never opens an audio device or calls `start()`.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Call `FestivalMusic.compose()` | PPQ sequence at 480 ticks/quarter; 6 tracks (conductor + 5 instruments) matching `trackCount()`; `BPM` is 126 and `TOTAL_TICKS` is 15,360 (8 bars of 4/4) |
| 2 | Inspect every MIDI event on every track | Tracks are non-empty and tick-ordered; all events sit within 0..15,360; data bytes are 0..127; each track ends with an End-of-Track meta event at tick 15,360 |
| 3 | Inspect conductor track and channel usage | Exactly one tempo meta event (~476,190 us per quarter for 126 BPM), a 4/4 time signature, four Program Change events, notes on channels 0/1/2/3/9, more than 400 note-ons, and note-off count equals note-on count |
| 4 | Recompose and compare | Same track layout and identical `noteOnCount()`, confirming deterministic composition |
| 5 | Exercise lifecycle helpers | A fresh `FestivalMusic` is not playing and `stop()` is a safe no-op; `FestivalIntro.isShowing(null)` is false; `skip(null)` and `setMusicSuppressed(...)` are safe without a frame |

**Actual:** all checks passed.

---

## TC36 - Motion, intro switches, listeners and override

**Preconditions:** original values of `Motion.isReduced()`, `IntroPreferences.isEnabled()`, `IntroPreferences.isSoundEnabled()` and `FestivalIntro.isSuppressed()` are saved and restored in `finally`.

| Step | Action | Expected result |
| --- | --- | --- |
| 1 | Register a motion listener, toggle `Motion.setReduced(...)`, restore, remove the listener and toggle again | Listener receives each new value; after removal it is not called; original preference is restored; `Motion.stagger(2, 50)` returns 0 when reduced, 100 when not |
| 2 | Call easing and interpolation helpers with 0, 1 and out-of-range inputs | `easeOutCubic`, `easeInOut` and `lerp` clamp to their valid ranges; `easeInOut(0.5)` is 0.5 |
| 3 | Toggle both `IntroPreferences` switches and inspect the appearance preference node | Getters flip immediately; `festivalIntro.enabled` and `festivalIntro.sound` are written; restoring the switches writes back the originals |
| 4 | Toggle `FestivalIntro.setSuppressed(...)` and restore | Flag flips and restores |
| 5 | Add a counting and a deliberately throwing background listener, then call `setSessionOverride(...)`, `setSessionOverride(null)` and `clearSessionOverride()` | Counting listener runs on each change; the throwing listener is caught and does not block it; `current()` reflects each override and is never null afterwards; removing listeners stops callbacks; `defaultChoice()` is Festival stage; `MAX_CUSTOM_BYTES` is 60 MB |

**Actual:** all checks passed.

---

## Manual UI checklist

These checks are quick to perform after `run.bat`:

| # | Check | Expected |
| --- | --- | --- |
| M1 | Open the login screen | Full-window animated hero with a frosted glass sign-in card; no demo credentials are visible. |
| M2 | Log in as `admin` with a wrong password | Red inline message, password cleared, focus returns to the password field. |
| M3 | Toggle show/hide password | The text is revealed and hidden without losing the value. |
| M4 | Switch to the Student tab and back | Branding and fields update; the remembered login name is per portal. |
| M5 | Administrator sidebar | Dashboard, Calendar, Events, Register Student, Participants, Attendance, Reports, Settings and Log out all load. |
| M6 | Create an event | Success message with the new `EVT-###`; status chips and row update. |
| M7 | Select an event | Form fills; Add is disabled; Update / Cancel / Delete become enabled. |
| M8 | Register a student twice | Second attempt is blocked and no extra row is created. |
| M9 | Search and filter participants | Count/chips and rows update; status and attendance filters apply. |
| M10 | Reset a student password as admin | Confirmation is required; the student can sign in with the new password. |
| M11 | Mark attendance | Selections show as Pending; Save asks for confirmation; Discard reverts. |
| M12 | Export reports | `JFileChooser` opens, CSV saves, opens correctly in Excel. |
| M13 | Change the admin password in Settings | Wrong current password is rejected; the new one works after logout. |
| M14 | Create a student account from the Student tab | Requires USN, name, department, semester, email and matching password confirmation. |
| M15 | Student dashboard after login | Shows only personal events, registrations and attendance; no admin navigation. |
| M16 | Student explores and reserves an event | Seat is reserved; the event moves to My Registrations; cancelling frees it. |
| M17 | Student tries to reach another student's data | Blocked by the service with an access error (not merely a hidden page). |
| M18 | Student forgot-password flow | Wrong USN/email pair is rejected; matching pair lets the student set a new password. |
| M19 | Student updates profile and password | Details persist; old password stops working after a change. |
| M20 | Log out of either portal | Confirmation dialog; the login frame returns; data is unchanged. |
| M21 | Restart the app | All changes persist; demo data is not duplicated. |
| M22 | Optional MySQL backend | Run `setup-db.bat`, enter the root password, restart. The sidebar footer shows `Storage: MySQL`, and both portals reload the seeded data from the database. |
| M23 | Sign in as admin or student with intro enabled | The cinematic festival intro overlay plays across the window with kinetic titles, ribbons and motes, and original music if an audio device is available; the welcome toast and confetti wait until it finishes. |
| M24 | Skip the intro | Clicking anywhere, pressing `Enter`/`Space`/`Esc`, or waiting about 12 seconds enters the workspace; the `M` key or music pill toggles sound. |
| M25 | Workspace background | The Festival stage GIF animates behind translucent glass cards by default, and header chips switch to glass styling. Use the **Background** chip or Settings/My Profile to pick None, Campus lights or Cultural night - each applies instantly and survives a restart. |
| M26 | Import custom artwork | Choose a `.gif`, `.png` or `.jpg`; it is copied to `data/backgrounds/custom-<hash>.<ext>`, applied immediately and offered as a Custom artwork tile. Re-picking the same file reuses the copy; a `.txt` or corrupt file shows a warning and leaves the current background unchanged. |
| M27 | Intro and music switches | In Settings or My Profile, uncheck/check **Play festival intro after sign-in** and **Festival intro music**; the next sign-in respects both and the choices remain after restart. |
| M28 | Replay intro from the palette | `Ctrl+K` -> **Replay festival intro** plays the overlay over the current workspace without signing in again. |
| M29 | Reduce motion and missing audio | With **Settings -> Reduce motion** on, the background GIF freezes on its first frame and sign-in skips intro autoplay; manual replay shows a still poster. With audio disabled/unavailable, the intro still plays silently without errors. |
| M30 | Accent palettes and glass surfaces | Cycle the accent chip or pick **Sky Blue** / **Light Purple** under Settings -> Appearance: the light canvas takes a soft sky or purple tint, cards, tables, calendar tiles and gallery tiles stay translucent so the animated artwork shows through, and every label, chip and button remains clearly readable in both Light and Dark. Dialogs, toasts and the command palette stay solid and readable. |

---

## Automated run

```bat
test.bat
```

The suite creates isolated temporary folders and seeds only what each case needs, so it never reads or changes the real `data/` folder or a MySQL database. Expected output: `Result: 36 passed, 0 failed`. The scripts automatically locate JDK 17 or newer, even when an older `java` appears first on `PATH`.

The festival cases (TC31-TC36) need no display and no audio device: MIDI is validated as pure sequence data, custom-art tests use their own throw-away Preferences node, and the intro switches on the real `com/eventpulse/appearance` node are saved and restored in a `finally` block. `ScreenshotRunner` additionally rendered the login frames, intro overlay, picker dialog, Settings/Profile galleries and custom-art showcase into `docs/screenshots/` from a temporary data directory.

### MySQL backend verification

The optional MySQL backend was also checked end-to-end against an isolated temporary MySQL 8.0.46 instance, so no real data or existing database was touched:

| Check | Result |
| --- | --- |
| `AppContext` selects the MySQL repositories from `db.properties` | Pass |
| Schema is created automatically and demo data is seeded exactly once | Pass |
| Default administrator logs in from the `admins` table | Pass |
| Student credentials persist in the `students` table and sign in | Pass |
| New registration is written to `registrations` | Pass |
| Attendance is written to `attendance` | Pass |
| Report export works with MySQL data | Pass |
| A fresh application context reloads the saved rows without duplicating them | Pass |

---

## Defect log

No open defects. Resolved during development:

| ID | Description | Resolution |
| --- | --- | --- |
| D1 | Batch build failed when the project path contained spaces | `build.bat` now writes quoted, forward-slash paths to the `javac` argument file. |
| D2 | FlatLaf rejected unsupported button style keys (`borderWidth`, `borderColor`, `arc`) | Removed the keys; shared arcs and borders come from `UIManager` defaults in `Theme`. |
| D3 | Registration would fail for a completed event used by attendance tests | Tests register first, then update the event to COMPLETED, matching real usage. |
| D4 | Demo student login failed after the screenshot helper switched to a temp data folder | `AppContext` now exposes its data directory and `SeedData` resolves the `.seeded` marker from it, so temp contexts seed their own demo student. |
| D5 | Attendance saved on every click, with no chance to review | The panel now stages a draft, shows Pending values, and commits only after a confirmed save. |
| D6 | Embedded background gallery in Settings and My Profile clipped its right-hand tiles and hint text on narrow windows | Added `Ui.scrollableColumn()` (a `Scrollable` column that tracks the viewport width) for both right columns and sized the embedded gallery to fit three tiles per row; verified with fresh screenshots. |
| D7 | Festival intro corner orb overlapped the top-left `FESTIVAL INTRO` tag and the tag position drifted with generated chrome width | Simplified the compact orb (no orbit ring) and positioned the tracked tag from `trackedWidth` so it sits cleanly beside the brand; verified in `03a-festival-intro.png`. |
| D8 | Reports screen nested BorderLayouts crushed the event report table to 0-7 px visible height on laptop-sized windows, hiding all data rows | Rebuilt `ReportPanel` as a viewport-width-tracking scrollable column: totals, the full event report table with export actions, then the charts. The table keeps a real viewport height at every window size and the narrowed status column no longer truncates "Completed"; verified in `08-reports.png` and at 1297x817, 1297x768 and 1180x760. |
| D9 | Dark Cosmic Violet was hard to read from the back of a bright room during a daytime projector demo | Added the high-contrast **Indigo Gold** accent (indigo `#4F46E5` + amber `#F59E0B`) to the existing palettes, then **Sky Blue** and **Light Purple** with softly tinted light canvases; the Settings appearance card was widened and wraps all eight pills cleanly. **Light + Indigo Gold** was verified across the screenshot suite, and **Light + Light Purple** is used for the refreshed docs screenshots. |
| D10 | Solid white cards completely hid the festival artwork in light themes, especially Light + Light Purple | Converted `Theme.CARD` to a translucent glass tone with opaque `CARD_SOLID` for popups, dialogs, toasts, chart nodes and table defaults, added `CARD_INNER` / `CARD_HOVER` for nested rows, calendar cells and gallery tiles, made table viewports non-opaque, and darkened light-mode muted/faint text for contrast. After screenshot review the light-surface alpha was raised to 214/255 and inner/hover fills to 96/140 so text stays crisp; verified in 20 Light + Light Purple, 20 Light + Sky Blue and 20 Dark captures. |
