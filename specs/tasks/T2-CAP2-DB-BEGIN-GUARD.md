---
id: T2-CAP2-DB-BEGIN-GUARD
title: After a transaction that could not start, the next database writes of the app can be rolled back again
status: merged
depends_on: [T2-CAP2-DB-BEGIN-PROBE, T2-CAP2-UI-OPEN-FAILED, T5-RESTORE-COMPOSITION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriver.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriverTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - specs/tasks/T2-CAP2-DB-BEGIN-GUARD.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'AndroidSqliteDriver' dd7a207af -- android (2027-01-01): AppDatabaseDriver.kt makes the one driver of the app, TemplateAssetProbeActivity.kt:21 is the one caller that names the type, and PhotoOrphanCleanupWiringTest.kt:110 matches the text of the constructor. StoragePlacesTest.kt:79 finds the constructor call in the compiled class and needs no change. The comment in PhotoOrphanCleanupExecution.kt:30 names the type and stays, because the file is under android/core/src/main. Section Terms names each caller of the factory and each use of a hook."
requirements:
  - R1. IF the open of the database or BEGIN throws in newTransaction, THEN the driver shall throw the same object, leave the thread without a current transaction, and send no second open, no second BEGIN and no END for that call.
  - R2. WHEN the same thread starts its next transaction after that failure, the driver shall send BEGIN again. It shall open the database first only when the open was what failed.
  - R3. The driver shall send one BEGIN and one END for each outer transaction, with the success mark only when TransacterImpl ends it with successful = true, and none of the three for a child. After a child its parent shall be the current transaction. A transaction of another thread shall have no parent from this thread. The result of a rollback, the hooks and the query notices shall stay those of SQLDelight 2.3.2.
  - R4. WHEN an outer transaction ends, the driver shall send END once and leave the thread without a current transaction, also when the success mark or END throws. IF both throw, THEN it shall throw the error of the mark with the error of END as suppressed. IF one throws, THEN it shall throw that object.
  - R5. Each call of appDatabaseDriver shall make one raw driver with one JournalModeCallback, begin and end transactions on the database that onOpen of that callback got last, and return the type SqlDriver.
forbid:
  - A new dependency, another version of one, or a change to a build file
  - Reflection, a repeated write, or a way for a caller to get the raw driver
  - A change to TransactionProbe.kt or TransactionProbeTest.kt. In TemplateAssetProbeActivity.kt only the type of the field driver and its import change
  - A change to the journal mode, the synchronous level, the corruption handler, the schema, the message of a failed open, or a file under android/core/src/main
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK inside a checkout, a worktree or a _local folder. The ignored Gradle output is allowed
non_goals:
  - "An upgrade of SQLDelight. Section Upgrade or guard says when it replaces this card"
  - "An error of the body that an error of END replaces, and a refused noEnclosing inside a transaction. TransacterImpl of 2.3.2 does both, and a driver cannot change it"
  - "A child that rolls back before a later child commits. TransacterImpl of 2.3.2 keeps only the result of the last child, and the guard does not change that"
  - "Recovery after an END with an unknown result"
  - "The run on a physical phone. It stays with the owner, and issues 907 and 947 stay open"
acceptance:
  - "A1 [R1][R2] AppDatabaseDriverTest, the test of a failed open or BEGIN - one case where the open throws and one where BEGIN throws. Each compares the thrown object, the list of calls and the current transaction, and then runs a second transaction on the same thread. A third case calls appDatabaseDriver with a context that throws at the open, and compares the thrown object and the current transaction (dod)."
  - "A2 [R3] AppDatabaseDriverTest, the test of each outer transaction - TransacterImpl runs over the driver. Six cases compare the list of calls with BEGIN, mark, END, notice and hooks: a commit, rollback with a value, a thrown body, a child that commits, a child whose rollback the parent catches, and a transaction of a second thread inside the first (dod)."
  - "A3 [R4] AppDatabaseDriverTest, the test of an END - three cases, where the mark, END, or both throw. Each compares the thrown object, its suppressed errors, the list of calls and the current transaction, and then runs a second transaction on the same thread (dod)."
  - "A4 [R5] PhotoOrphanCleanupWiringTest finds, in this order, the return type, the one callback, the raw driver with it, the guard on callback.opened, and the line of onOpen. The other tests of AppDatabaseDriverTest, and AppCompositionTest, TransactionProbeTest and StoragePlacesTest pass without a change (dod)."
  - "A5 [R1][R2][R3][R5] Attempt evidence holds each row of section Device check, Met with its command output, from the candidate APK on the emulator. The rows by hand share one hold of the emulator lock, and the chain of the row flows runs in one hold. IF these are two holds, THEN Attempt evidence shows the three conditions for a break in section Device check (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests and a BeginFirstDriver with the order of 2.3.2, and appDatabaseDriver does not use it. The tests of A1 and A3 and the changed test of A4 fail on their assertion. The test of A2 passes there, because it holds what must not change."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppDatabaseDriverTest" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --tests "nz.myinspection.app.platform.composition.TransactionProbeTest" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass, lint reports no error and the debug app is built. The run starts no device, A5 covers that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants of BeginFirstDriver, each must fail the named test. A1 - the entry is kept before BEGIN; END after a failed BEGIN; a second BEGIN; another error object, in the guard and in the factory; the factory does not open the file. A2 - a child sends BEGIN or END; the parent does not come back; the mark without success; one entry for all threads; the database is asked for at each BEGIN. A3 - no END after an error of the mark; the entry stays after an error of END; END is sent twice; the error of END replaces that of the mark, is missing in its suppressed errors, or is dropped when it is the only one. A4 - appDatabaseDriver returns the raw driver; the callback keeps the database of onConfigure, and the open can then still fail in a migration
doc_sync: None after merge. The comment of BeginFirstDriver names the release that removes it.
---

# T2-CAP2-DB-BEGIN-GUARD

## Deliverable
`appDatabaseDriver` returns a driver that begins a transaction first and keeps it for the thread only after that. The probe of T2-CAP2-DB-BEGIN-PROBE then says CLEAN on the emulator.

## Why
`AndroidSqliteDriver` of SQLDelight 2.3.2 keeps the new transaction for the thread before it sends BEGIN. When BEGIN throws, that entry stays for the thread as long as the driver lives. On the emulator, three of three runs of the probe then kept the row of a write that was rolled back and the row of a write that threw. The next write with `noEnclosing` was refused, and no hook or notice ran (issues 907 and 947, pull request 1000).
In the app, by the source, a save on such a thread can then keep the rating of an item whose photo was refused (`PhotoRunSave.kt:23`).

## Terms
- **Raw driver**: the `AndroidSqliteDriver` inside. It opens the file, runs the SQL, keeps the listeners and closes the file. Its own transactions are not used any more.
- **Helper**: the object of androidx.sqlite 2.6.2 that the raw driver makes. It opens the file, calls the callback and returns the database.
- **Guard**: the class `BeginFirstDriver` in `AppDatabaseDriver.kt`. It is the driver that the app gets.
- **Current transaction**: what `currentTransaction()` of the guard returns on the calling thread.
- **Outer transaction**: a transaction that starts while the thread has no current transaction. Each other one is a **child**.
- **BEGIN, mark, END**: the calls `beginTransactionNonExclusive`, `setTransactionSuccessful` and `endTransaction` of the database.
- **Complete trace, dirty trace, dirty baseline, clean trace**: as section Terms of `specs/tasks/T2-CAP2-DB-BEGIN-PROBE.md` defines them.

Callers of `appDatabaseDriver` on dd7a207af with the prototype of T5-RESTORE-COMPOSITION. Each one works with the type `SqlDriver`. Only `TemplateAssetProbeActivity.kt` names the old type, in its field of line 21, and changes:

| Caller | Use |
|---|---|
| `AppComposition.kt:47` | the one driver of the app, for the screens and the cleanup worker |
| `AppComposition.kt:42` | the check of a restored database at the start |
| `RestoreComposition.kt:21` | the check of the records of a backup before a restore |
| `BackupComposition.kt:18` | the check of the copy in a backup |
| `TemplateAssetProbeActivity.kt:45`, `TransactionProbe.kt:63`, `BackupProbeActivity.kt:40`, `ReportExportProbeActivity.kt:42` | debug probes |

`afterCommit` has two users under `src/main`: `DataSnapshot.kt:43` and `ImportCommitter.kt:60`. Both use it to refuse an outer transaction. `afterRollback`, `noEnclosing` and `currentTransaction` have none.

## Upgrade or guard
Read on 2027-01-01: the newest stable release is 2.4.1 of 2026-10-06, and no later tag exists. The fix is pull request 6406 of sqldelight, commit c50060c9c of 2026-12-14. It is 12 commits after the tag 2.4.1, and the change log has it under "Unreleased".

| Way | For | Against |
|---|---|---|
| Upgrade | No code of our own. It also repairs the two points of the second entry of `non_goals` (pull requests 6387 and 6406) | No stable release has the fix. A snapshot is no option. The plugin, the runtime and both drivers change together, and 2.4.0 checks the versions of migration files more strictly |
| Guard, this card | It works with 2.3.2, in about 45 lines of one file, without a build line, and the probe checks it | The app owns this code until the upgrade |

The card takes the guard.
At the start the lane runs `gh release list --repo sqldelight/sqldelight --limit 5` once. IF it shows a stable release later than 2.4.1, THEN the lane changes nothing and reports, because an upgrade changes a dependency and the owner decides that.

## Decisions
- **The guard does not call `newTransaction` of the raw driver.** The old entry is private there, so a wrapper that only catches the error cannot remove it.
- **SQL and BEGIN use one database.** `onOpen` of the callback gets the same object that the helper returns to the raw driver (`getWrappedDb` in `FrameworkSQLiteOpenHelper`). After a migration the helper opens the file again, and calls `onOpen` only for the second one.
- **The query `SELECT 1` opens the file.** It goes through the raw driver, so the file opens as it does today, and an error of the open comes back as the same object. The guard runs it before its first BEGIN, and again only after a failed open.
- **`onOpen` and not `onConfigure`.** After `onConfigure` an open can still fail. In an open that succeeds, both get the same object at the end, so no test of the behaviour tells them apart. The text check of A4 does.
- **`by lazy` for the database, as in the raw driver.** A failed open is tried again at the next transaction.
- **No build line.** The raw driver brings sqlite-framework 2.6.2 into the APK, but hides it from the compiler. So the guard cannot make the helper itself and takes the database from the callback. A new dependency stays with the owner.
- **`use` of Kotlin sends END.** It calls END once, also after an error of the mark, and adds a second error to the first one as suppressed.
- **END does not hide the first error that the driver sees.** That is the error of the mark. The error of a body is not one of them: `TransacterImpl` holds it, and its `finally` loses it when END throws. The pull request text says so.
- **What the JVM can test of the factory.** An open that fails: androidx asks the context for its cache folder when it opens the file, and the context of the test throws there. An open that succeeds needs Android: the wiring test reads the text of the factory, and the device check runs it.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call. Hold the emulator lock `D:/k/emulator.lock` from the install to the last row by hand, and from the start of part 2 to the end of part 8 in the chain that counts. No other card uses the emulator inside a hold. A break between these two is allowed only when Attempt evidence shows all three conditions. (1) The installed APK has the sha256 of the candidate in the rows by hand and in each part. (2) Each file under `databases`, `files` and `shared_prefs` of the app has the same sha256 before and after the rows by hand. (3) Each run of another card in the break is named with its commit, APK sha256, parts and exit codes, and `git diff` of `scripts/` between that commit and the candidate prints nothing. IF one condition is not shown, THEN all rows run again in one hold.
The row "flows" comes last. Its driver starts an adb server and an emulator of its own for each part, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). So the lane starts the emulator on port 5580 itself for the other rows, and ends it and the adb server by their pids before part 2. IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports.
The rows by hand take about 15 minutes, and the parts 2 to 8 took about 45 minutes on this computer on 2027-01-01.
Before: record the sha256 of the APK and `getprop ro.build.version.sdk`, then start MainActivity once, and run `run-as nz.myinspection.app ls databases`.
One start of the probe: `am force-stop nz.myinspection.app`, `logcat -c`, `am start -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity --ez transaction true`. Wait at most 60 seconds for the TRANSACTION-PROBE line.
Repeat the start until three runs have a complete trace, at most five starts in all. Record the line of each start.

| Row | Met when |
|---|---|
| before value | Attempt evidence holds the three `DIRTY` lines of `git show 15ad64881:specs/tasks/T2-CAP2-DB-BEGIN-PROBE.md`, and `git diff --stat 15ad64881 <base of the candidate> --` with the paths of `AppDatabaseDriver.kt`, `TransactionProbe.kt` and `libs.versions.toml` prints nothing. So the old APK is not run again |
| same probe | `git diff --stat <base of the candidate> HEAD --` with the paths of `TransactionProbe.kt` and `TransactionProbeTest.kt` prints nothing |
| clean | Three runs have a complete trace, and the line of each complete trace begins with `CLEAN` and ends with `notices=1, rows=[B, Z])` |
| no crash | logcat of each start has no `FATAL EXCEPTION` of nz.myinspection.app |
| own files | After the last start, `ls databases` shows no name that begins with `probe-transaction.db`, and each name from before is there |
| template mode | A start without the extra logs `TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true_journal=truncate_sync=2` |
| backup | A start of `.platform.composition.BackupProbeActivity` logs a BACKUP-PROBE line with `VERIFIED unfinished=false filesStay=false photos=1 inspections=1` within two minutes. The lane then deletes the document and the probe files as section Device check of `specs/tasks/T5-BACKUP-FIRST-FILE.md` says. After the `am force-stop` it deletes a file only when `pidof nz.myinspection.app` prints nothing |
| flows | Parts 2 to 8 of the skill verify-main-screen end with exit code 0, one after the other in one chain. Part 4 saves a rating and a note, part 6 adds a room photo and an item photo, part 7 keeps an incomplete inspection as a draft, and part 8 finishes a complete one once |

What the lane does when a row is not Met:
- IF the files of the row "before value" differ, THEN the lane first runs the probe with the APK of the base in the same way. It goes on only with three dirty baselines.
- IF one complete trace does not begin with `CLEAN`, THEN the lane stops before the ship, reports all lines, and changes neither the probe nor the clean trace. The owner decides about the next step.
- IF five starts give fewer than three complete traces, THEN the lane stops before the ship and reports the lines. They are no evidence for the guard and none against it.
- IF a part of the row "flows" ends with another exit code, THEN the lane runs the chain once more from part 2. IF a part of that chain fails too, THEN the lane stops before the ship and reports both runs.
- IF another row is not Met, THEN the lane stops before the ship and reports it.

## Not proven
- One emulator with API 35. The owner runs the probe on a physical phone, and issues 907 and 947 stay open until then.
- On Android: a first open that migrates the file, a failed open, a BEGIN that fails for another reason than a lock, and an error of the mark or of END. Only the JVM tests cover the guard there.
- **After an END that fails**, SQLite is still inside the transaction in two cases: COMMIT fails with SQLITE_BUSY, or the statement does not run at all, for example without memory. Android then puts the connection back into its pool like that. After each other error SQLite has ended the transaction, and the next BEGIN works. This is from the source of Android 15 and of SQLite 3.44.3. A run in Node shows the steps of SQLite with BUSY, and no run shows them on Android. BUSY at COMMIT needs a second connection to the same file. By the source, the release app never has two open at the same time. In the two cases, until the process ends:
  - Each later BEGIN throws, so the app calls no later save in a transaction stored.
  - **A write without a transaction still succeeds. The app calls it saved, and it is lost when the process ends.** The app has two: a new property (`Properties.kt:34`) and the receipt of a report (`ReportPublisher.kt:54-55`).
  - With 2.3.2 these two are lost in the same way. So is each later save in a transaction on a thread that keeps an old entry, and the app calls it saved too. The guard ends only that second loss. A follow-up issue covers the two writes.
- On Android: a refused photo that takes its rating back, and a restore with the new driver. Both use the same factory.

## Order
After T2-CAP2-DB-BEGIN-PROBE and after T5-RESTORE-COMPOSITION. Both are merged. The second one and this card change `TemplateAssetProbeActivity.kt` and `PhotoOrphanCleanupWiringTest.kt`. No other open card names a file of this card. Seven open cards allow a whole folder that holds one, and none of them may run beside this card: T1-APP-BOUNDARY-ASSEMBLY, T2-GHOST-EDGE-OVERLAY, T2-MEDIA-ACCESS-BOUNDARY, T5-BACKUP-IO, T5-PROPERTY-RESTORE-INTEGRATION, T6-TEMPLATES-REST and T7-SMOKE-POLISH.
- `TemplateAssetProbeActivity.kt`: T5-RESTORE-COMPOSITION changed the call of `compose` in line 47. This card changes the lines 7 and 21.
- `PhotoOrphanCleanupWiringTest.kt`: this card changes the check of `AppDatabaseDriver.kt`, which stands in the lines 109 to 113.
The prototype of this card applies without a conflict on 4577ecd25 with the branch of T5-RESTORE-PAGE-CHOOSE (969dfb4e9) and the prototype of T5-RESTORE-PREFLIGHT.
The pull request says "Part of #947". It closes no issue.

## Drafting evidence
Runs of 2027-01-01 on dd7a207af with the prototype in a scratch worktree, without T5-RESTORE-COMPOSITION. No device ran the guard.
- The `dod_command`: exit code 0. 18 tests, 0 failed, lint reports no error, and the debug app was built. Its APK names sqlite-framework 2.6.2.
- RED, the same command on the form of A6: exit code 1. 3 tests fail on their assertion: those of A1 and A3, and the changed one of A4. The test of A2 passes.
- 22 mutants in two Gradle runs, with each mutant of `hygiene`: each fails a named test, and the unchanged copy passes. Only the text check of A4 finds the mutant with `onConfigure`.
- All tests of `:core` and `:app`, in one Gradle run with lint, the debug app and the compile of the release: exit code 0. 2132 tests, 0 failed, 5 skipped.
- The steps of the probe ran on SQLite on the JVM with `BEGIN IMMEDIATE`, in an earlier draft with the same class `BeginFirstDriver` and another factory. In the order of 2.3.2 the result was DIRTY, with the values of the emulator. With the guard it was CLEAN with `notices=1` and `rows=[B, Z]`. This is no evidence for Android.

## Size estimate
The prototype changes 115 lines by `git diff --numstat`, added/deleted: `AppDatabaseDriver.kt` 43/2, `AppDatabaseDriverTest.kt` 58/0, `PhotoOrphanCleanupWiringTest.kt` 3/5, `TemplateAssetProbeActivity.kt` 2/2.
The budget counts the lines of numstat, so the count is 115, and 5 lines are left. That is enough for a repair of a line or a text, and not for a new test. 17 of the new test lines join statements, as other tests here do (`CapturePageTest.kt`, `BackupDestinationTest.kt`). With one statement in each line it would be about 141.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before the ship and reports. A repair joins no statements and drops no test to stay at or below 120. The split is then: first the guard with its tests, which nothing uses yet, and second the factory with the callback, the wiring test and the device check.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the five named test classes pass.
