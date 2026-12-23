---
id: T2-CAP2-DB-JOURNAL-MODE
title: One driver factory asks for a TRUNCATE rollback journal and synchronous FULL when the app database opens, and the design document holds the measured reason
status: todo
depends_on: [T2-CAP2-SVC-CLEANUP-DB]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriver.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriverTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - android/core/build.gradle.kts
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T2-CAP2-DB-JOURNAL-MODE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'AndroidSqliteDriver(' 637da3fd -- android (2026-12-23): AppComposition.kt, PhotoOrphanCleanupWorker.kt and the debug TemplateAssetProbeActivity.kt construct the driver, and PhotoOrphanCleanupWiringTest.kt checks the text. T2-CAP2-SVC-CLEANUP-DB removes the one in the worker, so this card changes the other two."
requirements:
  - R1. WHEN the app database opens, the driver shall turn write-ahead logging off, request journal_mode TRUNCATE and then set synchronous FULL on that connection, before the schema is created or migrated.
  - R2. The app shall construct AndroidSqliteDriver in appDatabaseDriver only, in the main and debug source sets.
  - R3. WHEN the debug template probe runs, its log line shall end with the journal mode and the synchronous level that the write connection of the app driver reports.
  - R4. docs/DATABASE-DESIGN.md shall state (a) the mode and the level, (b) the measured p50 and p95 of one save for each compared mode, (c) the power-loss risk, and (d) which database files a backup, a restore and an erasure handle.
forbid:
  - A change to a frozen path, to the schema, or to the worker
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The code of backup, restore and erasure (T5-BACKUP-IO, T5-PROPERTY-RESTORE-INTEGRATION, T5-LOCAL-DATA-ERASURE). R4 (d) gives them the file rule."
  - "A run of the debug probe of the app on the owner's phone. It needs an install over the owner's app, so the owner decides on it (section Phone)."
  - "A check of the mode at run time. The callback does not compare the row that the PRAGMA returns, and a database that opens in another mode still opens. A4 reads the values back on one emulator, so this card proves no other device."
acceptance:
  - "A1 [R1] AppDatabaseDriverTest - onConfigure calls disableWriteAheadLogging, runs PRAGMA journal_mode=TRUNCATE and steps to its row, then runs PRAGMA synchronous=FULL, in this order and with no other call. The test shows the requests, not the mode that results (dod)."
  - "A2 [R1][R2] PhotoOrphanCleanupWiringTest - AppComposition opens appDatabaseDriver with PhotoRuntimeStorage.DATABASE_NAME, and the factory passes JournalModeCallback to AndroidSqliteDriver; the other guards of the test pass unchanged (dod)."
  - "A3 [R2] git grep -n 'AndroidSqliteDriver(' -- android/app/src/main android/app/src/debug gives one line, in AppDatabaseDriver.kt (reviewer-verified against the diff)."
  - "A4 [R3] Attempt evidence holds the TEMPLATE-PROBE line of section Device check on the candidate APK. It ends with _journal=truncate_sync=2 (reviewer-verified against the diff)."
  - "A5 [R4] docs/DATABASE-DESIGN.md states (a) to (d), with the numbers of section Measurement (reviewer-verified against the diff)."
  - "A6 AppCompositionTest and PhotoOrphanCleanupWorkerTest pass unchanged (dod)."
  - "A7 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without the factory the compile of :app and the wiring test fail. With a factory that passes no callback and a callback that sets nothing, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppDatabaseDriverTest" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --continue
dod_exit: 0
dod_assert: AppDatabaseDriverTest passes - the callback turns WAL off, requests TRUNCATE and then FULL. PhotoOrphanCleanupWiringTest passes with the driver in appDatabaseDriver. AppCompositionTest and PhotoOrphanCleanupWorkerTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no disableWriteAheadLogging (A1); journal_mode PERSIST (A1); the row of the PRAGMA is not read (A1); synchronous NORMAL (A1); the factory passes no callback (A2); AppComposition constructs a driver of its own (A2)
doc_sync: After merge issue 710 stays open for the phone run of section Phone. The pull request names the issue without a closing keyword.
---

# T2-CAP2-DB-JOURNAL-MODE

## Deliverable
The app asks for a `TRUNCATE` rollback journal and `synchronous=FULL` each time it opens `myinspection.db`, on every phone (issue #710, option A).
New: `appDatabaseDriver` and `JournalModeCallback` in `AppDatabaseDriver.kt`, and `AppDatabaseDriverTest`.
Changed: the one driver call of `AppComposition`, the debug template probe, one guard of the wiring test, and `docs/DATABASE-DESIGN.md`.

## Why
Issue #710: no code sets the journal mode, so the Android framework of each phone chooses it.
On the owner's phone the framework chooses the mode that this card asks for. The card changes nothing there, and another phone no longer depends on its framework default.

## Measurement
A separate debug app ran the real `PhotoRun.save` on the owner's SM-A346E on 2026-12-23: API 33, SQLite 3.32.2, on USB power, thermal status 0.
One save is one transaction that rates one item and adds one photo row. A run is 92 saves. Each cell is p50 / p95 in ms over 736 saves in 8 runs.

| Mode, level | New database | New database, 200 ms pause before each save | 80 inspections stored |
| --- | --- | --- | --- |
| Nothing set (reads back TRUNCATE, FULL) | 4.19 / 5.31 | 7.18 / 8.43 | 2.77 / 4.28 |
| TRUNCATE, FULL | 4.29 / 5.40 | 7.14 / 8.50 | 2.66 / 4.14 |
| WAL, FULL | 4.55 / 9.65 | 6.82 / 9.21 | 2.15 / 6.70 |
| WAL, NORMAL | 1.87 / 7.13 | 4.42 / 10.55 | 1.64 / 8.20 |

- With FULL in both, WAL has one steady gain at p50, 0.3 ms with the pause. Its p95 is higher in all three tests.
- WAL with NORMAL is faster at p50 by 1 to 3 ms. It does not sync at commit, so a power cut can remove the last saves.
- The plan target is 1 s from the shutter to the next item, so 1 to 3 ms do not matter. The rows are the owner's records, so FULL stays.
- The measurement app made the same calls on a file that WAL had written, and on a copy of such a file with its `-wal`. Both kept their 10 rows and read back `truncate` and `2`.
- Not measured: a power cut, a save while another thread reads, the JPEG write, and another phone.

## Design notes
- `disableWriteAheadLogging` also stops the write-ahead logging that Android 9 can choose by default.
- `PRAGMA journal_mode=TRUNCATE` returns a row, and `execSQL` refuses a statement that returns one. So the callback uses `query` and reads the row.
- `synchronous` belongs to one connection. Without WAL the pool of Android holds one connection, and `onConfigure` sets it when the database opens. No test covers a connection that Android opens later in its place.
- The probe reads both values inside a transaction. With WAL a read outside one can use another connection of the pool.
- The probe uses its own database file and the same factory as the app.

## Device check
1. Take the emulator turn of the machine. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner.
2. Build: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Write this flow to a file outside every worktree:

```powershell
Mark 'probe'
Dev logcat -c
Dev shell am start -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity | Out-Null
Start-Sleep 15
$line = "$(Dev logcat -d -v raw -s TEMPLATE-PROBE:I)"; $line
if ($line -notmatch 'secondRunUnchanged=true_journal=truncate_sync=2\s*$') { $script:bad++ }
```

4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready '<first text of the start page>' -Flow <the flow file>`. On 637da3fd the start page shows `Walking skeleton`.
5. Record in Attempt evidence the API level, the APK sha256, the probe line and the exit code 0.

The drafter ran steps 2 to 5 on 2026-12-23 with the APK of the prototype, on Pixel_6 (API 35). The driver ended with exit code 0, and the line was:
`TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true_journal=truncate_sync=2`.

## Phone
The issue asks for the printed value on the test phone. The debug probe belongs to the package of the app, so this needs `install -r` over the owner's app.
The lane does not do that. The measurement app read `truncate` and `2` on that phone with its own copy of these calls. That does not replace a run of the app driver.
This run is an acceptance item of issue #710 that stays open after the merge. After an install that the owner agrees to, start the probe once and record the line in the issue.
Close the issue only if the line ends with `_journal=truncate_sync=2`. This card gives no permission for that install.

## Order
- T2-CAP2-SVC-CLEANUP-DB merges first. Then `AppComposition` holds the only driver of the main source set (plan, open item W6).
- T2-CAP2-SVC-PROPERTIES also changes `AppComposition.kt`, in other lines. Do not run the two in parallel. Either order works.
- T5-OPERATION-EVENT-STORE allows `android/core/build.gradle.kts`. The card that merges second takes master first.

## Size estimate
A prototype on 637da3fd with the two cleanup cards below it changes 87 lines: `AppDatabaseDriver.kt` 21 added, `AppDatabaseDriverTest.kt` 25 added, `AppComposition.kt` 1 added and 2 deleted, `TemplateAssetProbeActivity.kt` 10 and 4, `PhotoOrphanCleanupWiringTest.kt` 3 and 1, `android/core/build.gradle.kts` 1 added, `docs/DATABASE-DESIGN.md` 19 added.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223110029-8ff3f1), on base fce3f67d. Each step is one run of the `dod_command`. RED 2 and GREEN add `--rerun` to both test tasks, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A7) at 0c1bfc01: the new tests without the factory | DoD exit 1 in 263 s. The test compile of `:app` fails: `Unresolved reference 'JournalModeCallback'`. The wiring test fails on its assertion `the process database must use the single runtime storage database name` |
| RED 2 (A7) on the code of 11fc17dd: a factory that passes no callback, and a callback that sets nothing | DoD exit 1 in 137 s, 10 tests, 2 failed on their assertions. A1: expected the five calls, found none. A2: `the app driver must pass the callback that sets the journal mode` |
| GREEN at b84f7323 | DoD exit 0 in 95 s, 10 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | AppDatabaseDriverTest `configure turns write-ahead logging off, sets the TRUNCATE journal, then synchronous FULL` | pass |
| A2 | PhotoOrphanCleanupWiringTest `worker uses internal runtime storage and the process database, and scheduler keeps one constrained daily job` | pass |
| A3 | `git grep -n 'AndroidSqliteDriver(' -- android/app/src/main android/app/src/debug` | one line, `AppDatabaseDriver.kt:10` |
| A4 | The device run below | exit 0, the line ends with `_journal=truncate_sync=2` |
| A5 | `docs/DATABASE-DESIGN.md`, section 2, `Journal mode of the main database (issue #710)`. TableIdentityContractTest, which reads this file, also passes: 4 tests | ready for the reviewer |
| A6 | AppCompositionTest, 5 tests, and PhotoOrphanCleanupWorkerTest, 2 tests, files not changed | pass |
| A7 | The rows RED 1 and RED 2 | exit 1 each time |
| Size | 83 added and 7 deleted lines outside this card file, of 120 | pass |

Device run of section Device check on the APK of b84f7323: serial emulator-5580, API 35, APK sha256 `6379bb600a46b67f35aa5c05ba009bb519d74316e4704161c9cb73acb88b7d12`, driver exit 0. `-Ready` was `Properties`, the first text of the start page on this base. The line was:
`TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true_journal=truncate_sync=2`.
The run did not use the phone.

Mutants on b84f7323, each alone, then the file restored. The unchanged code passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 no `disableWriteAheadLogging` | A1 |
| M2 `journal_mode=PERSIST` | A1 |
| M3 the row of the PRAGMA is not read | A1 |
| M4 `synchronous=NORMAL` | A1 |
| M5 the factory passes no callback | A2 |
| M6 `AppComposition` constructs a driver of its own | A2 |
| M7 `AppComposition` opens another database name | A2 |

M7 is an addition of this run. A first form of M6 did not compile, so M6 was repeated with an import. M5 ran without `--rerun` and changed only `AppDatabaseDriver.kt`, so its failure also shows that `:core:test` has this file as an input. Guard sweep: the change adds no comparison, filter or early return. The debug probe has no JVM test; the device run covers it.
R4 (d) names the files only. The backup cards decide how a safe copy is made.
