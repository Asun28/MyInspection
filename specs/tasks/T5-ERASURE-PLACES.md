---
id: T5-ERASURE-PLACES
title: A test lists every class of the app that asks Android for a place to keep data, and fails when a new one has no line
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-ERASURE-PLACES.md
plan_ref: plans/local-data-erasure.md
sweep: "On d12236e3, the test finds 25 classes: 13 of the main app that Delete all local data reaches, 2 of the main app whose result stays, and 10 probes of the debug build. No other test lists them."
requirements:
  - R1. IF a class of the debug build names a method of a Context, an Activity or Environment that returns a file, a folder, an output stream, a preferences file or a database, and the table of the test has no line for it, THEN the test shall fail and name the class and the method.
  - R2. The same shall hold for a document or a shared medium that is written, a lasting permission, the clipboard, a notification, an alarm, a job, WorkManager, a Keystore, the SQLDelight driver, and a temporary file from a method that takes no folder.
  - R3. IF a line of the table names a class or a method that the build does not have, THEN the test shall fail and name the line.
  - R4. Each line of the main app shall say what the place holds, and its group shall say whether the erasure deletes it.
forbid:
  - A search in the text of the source files
  - A change to a file of the app
non_goals:
  - "A second file or a second store in a class and method that has a line already, also from a nested class of that class"
  - "A temporary file from File.createTempFile with null in place of the folder. The compiled class does not show the null"
  - "A file that a library writes by itself, and a place that only the module core names. The plan lists the first ones, and core gets its folders from the app"
  - "The erasure itself: T5-ERASURE-RUN"
acceptance:
  - "A1 [R1][R2][R3] StoragePlacesTest, each class that asks Android for a place to keep data has a line in the inventory (dod)."
  - "A2 [R1] The methods of R1 come from the Android library by their return type, and not from a list of names (reviewer-verified against the diff)."
  - "A3 [R4] The lines and their groups agree with the inventory of plans/local-data-erasure.md (reviewer-verified against the diff)."
  - "A4 [R1][R2][R3] Attempt evidence holds the runs of section Guard check, each with the line that the test printed (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test with an empty table. The test fails on an assertion that names the classes."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: StoragePlacesTest passes - the classes that the compiled debug build holds and the lines of the table are the same. With the empty table of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: The runs of section Guard check take the place of mutants. The card changes no code of the app.
doc_sync: None after merge.
---

# T5-ERASURE-PLACES

## Deliverable
`StoragePlacesTest` in the tests of the debug build. It holds for each way of the erasure that `plans/local-data-erasure.md` compares.

## Why
The owner ruled that the erasure deletes everything of the app on the phone. A later card can add a place, and nobody then checks the erasure. This test asks for a line at that moment.

## Decisions
- **Compiled classes, not text.** A call cannot compile without an entry in the constant pool of its class. So the test sees a call through a subclass, a method reference or an alias too, and a comment gives no false result.
- **Name and types, not the owner class.** A call on an Activity names the Activity as its owner. So the test compares the name and the types of the method.
- **A false alarm costs one line.** A method of the app with the same name and types as one of a Context gives one. A document that is opened only to read gives one too. No class of today has either.
- **Debug build.** `src/testDebug` sees the main classes and the probes. The classes come as a jar from Gradle, and the test also reads a folder.
- The table is inside the test, so one file changes when a card adds a place.
- A card that adds a place names this test in its `allow_paths` and adds one line. T5-BACKUP-ATTEMPT and T5-RESTORE-SWAP are the first two.
- **The start.** The table is drafted on d12236e3. IF a class was added since then, THEN the test names it, and this card adds its line.

## Guard check
Each row changes a copy or the worktree for one run only, and the change is then undone.

| Change | The test names |
|---|---|
| a new class calls `getSharedPreferences` | the class |
| a new Activity calls its own `getPreferences` | the class |
| a new function returns `context::getCacheDir` | the file class |
| a new function calls `ContentResolver.insert` | the file class |
| a new function calls `File.createTempFile` or `Files.createTempFile` with two texts | the file class |
| a new function calls `AlarmManager.setRepeating` | the file class |
| a nested class of a listed class calls `getDir` | the listed class with both methods |
| a line of the table is removed | the class of that line |
| a line names a class that does not exist | that line |
| a method with the name `getCacheDir` that returns a number | nothing, the test passes |

## Order
First. It can start at once.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The classes came from the class jar of a debug build of master.
- RED, the empty table: 1 of 1 test failed on the assertion and named the classes.
- GREEN, the prototype: 1 of 1 passed, with the classes as a jar and as a folder.
- Guard check: all ten rows gave the result of the table.
- Gradle: one run of 126 JVM tests on the state after all five cards ended with exit code 0. The `dod_command` did not run on the state of this card alone.

## Size estimate
A prototype changes 103 lines by `git diff --numstat`, added/deleted: `StoragePlacesTest.kt` 103/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the test passes.

## Attempt evidence
Runs of 2026-12-24 on Windows with the exact `dod_command`. Commit 0e3b22f0 holds the test with an empty table, d1d41ea3 holds the full table, and a8cd5db1 holds the repair of the first review decision. The loop ran the `dod_command` on 6f712f83 with exit 0, and it runs it again on the candidate.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on d1d41ea3 and 6f712f83, and on a8cd5db1 with row 10 of the guard check | exit 0, 1 test, 0 failures each |
| A2 | `OF_ANDROID` in `StoragePlacesTest.kt` | it filters the methods of `Activity` and `Environment` by return type: `File`, `File[]`, `FileOutputStream`, `SharedPreferences`, `SQLiteDatabase` |
| A3 | `PLACES`, compared with the inventory of the plan | 13 lines that the erasure deletes, 2 that stay, 10 probes |
| A4 | the runs below | each row gave the result of section Guard check |
| A5 | `dod_command` on 0e3b22f0 | exit 1, 1 test, 1 failure: the assertion named all 25 classes |

### Guard check runs
The changes of rows 1 to 9 were in the worktree together for one run on a8cd5db1. It ended with exit 1, and the one assertion printed a line for each change and no other line. Row 10 was in it too, and no line named it. Row 10 also had a run of its own on a8cd5db1. All changes are undone.
`NEW` stands for the printed text `new place, add its line and check that the erasure reaches it:`, and `GONE` for `line without a place in the code:`.

| Change | Printed |
|---|---|
| 1. a new class calls `getSharedPreferences` | `NEW app/feature/guard/Row1 getSharedPreferences` |
| 2. a new Activity calls its own `getPreferences` | `NEW app/feature/guard/Row2 getPreferences` |
| 3. a new function returns `context::getCacheDir` | `NEW app/feature/guard/Row3Kt getCacheDir` |
| 4. `ContentResolver.insert` | `NEW app/feature/guard/Row4Kt insert` |
| 5. `File.createTempFile` and `Files.createTempFile` with two texts | `NEW app/feature/guard/Row5aKt createTempFile`, `NEW app/feature/guard/Row5bKt createTempFile` |
| 6. `AlarmManager.setRepeating` | `NEW app/feature/guard/Row6Kt setRepeating` |
| 7. a nested class of `PhotoOrphanCleanupScheduler` calls `getDir` | `NEW app/media/PhotoOrphanCleanupScheduler enqueueUniquePeriodicWork getDir getInstance`, `GONE app/media/PhotoOrphanCleanupScheduler enqueueUniquePeriodicWork getInstance` |
| 8. the line of `BackupDetailsStore` is removed | `NEW app/feature/backup/BackupDetailsStore getSharedPreferences` |
| 9. a line names `app/feature/backup/Gone getFilesDir` | `GONE app/feature/backup/Gone getFilesDir` |
| 10. a method `getCacheDir` that returns a number | nothing: exit 0, 1 test, 0 failures |

More calls were in the run of rows 1 to 9, for entries that the prototype did not have. The first five rows are the cases of the first review decision.

| Call | Printed |
|---|---|
| `ContentResolver.bulkInsert` | `NEW app/feature/guard/ExtraBulkKt bulkInsert` |
| `ContentResolver.applyBatch` | `NEW app/feature/guard/ExtraBatchKt applyBatch` |
| `enqueueUniqueWork` on a WorkManager that the function receives | `NEW app/feature/guard/ExtraWorkKt enqueueUniqueWork` |
| `WorkContinuation.enqueue` | `NEW app/feature/guard/ExtraContinuationKt enqueue` |
| the static `WorkManager.getInstance`, called from Java | `NEW app/feature/guard/ExtraJava getInstance` |
| `ContentProviderClient.openFile` | `NEW app/feature/guard/ExtraClientKt openFile` |
| `ContentResolver.openFile` | `NEW app/feature/guard/ExtraFileKt openFile` |
| `DocumentsContract.createDocument` | `NEW app/feature/guard/ExtraDocumentKt createDocument` |
| `Clipboard.setClipEntry` of Compose | `NEW app/feature/guard/ExtraClipKt setClipEntry` |
| `KeyGenerator.getInstance` | `NEW app/feature/guard/ExtraKeyKt getInstance` |
| `KeyStore.setEntry` on a store that the function receives | `NEW app/feature/guard/ExtraKeyEntryKt setEntry` |
| `startForeground` of a new Service | `NEW app/feature/guard/ExtraForeground startForeground` |

One more run on d1d41ea3 gave the test the same classes unpacked in a folder in place of the jar: exit 0, 1 test, 0 failures.
