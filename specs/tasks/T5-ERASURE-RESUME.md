---
id: T5-ERASURE-RESUME
title: A start of the app repeats a deletion of all data that did not finish, before it opens the records
status: todo
depends_on: [T5-ERASURE-RUN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/erasure/EraseAllData.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/erasure/EraseAllDataTest.kt
  - specs/tasks/T5-ERASURE-RESUME.md
plan_ref: plans/local-data-erasure.md
sweep: "On 117f122a, git grep startupRecovery finds AppComposition.kt only, and its list is empty. AppRoot.kt is the one reader of CompositionResult.Maintenance beside PhotoOrphanCleanupWorker.kt, which runs no cleanup then."
requirements:
  - R1. WHILE the marker of T5-ERASURE-RUN exists, each run of AppComposition shall call Android again and not open the main database.
  - R2. WHILE no marker exists, a start of the app shall not call Android.
  - R3. The erasure shall be the first startup recovery task.
  - R4. IF Android refuses the repeat, THEN the marker shall stay.
  - R5. WHILE the deletion is not finished, the root of the app shall show the texts of section Texts with Try again, and no record.
forbid:
  - A caller of EraseAllData.start. T5-LOCAL-DATA-ERASURE adds the only one
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
non_goals:
  - "The page and the confirmation: T5-LOCAL-DATA-ERASURE and T5-ERASURE-RULES"
  - "The restore task: T5-RESTORE-SWAP"
  - "A restart of a phone in the middle of a deletion"
acceptance:
  - "A1 [R1][R2][R4][R5] EraseAllDataTest, a start without a marker deletes nothing, and a start with one asks Android again and opens no record (dod)."
  - "A2 [R3][R5] startupRecovery holds the erasure as its first task, and AppRoot shows the two texts of section Texts (reviewer-verified against the diff)."
  - "A3 [R1][R2] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test, the wiring, and a run that only returns COMPLETED. The new test of EraseAllDataTest fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.*" --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: EraseAllDataTest passes, with a lambda in place of Android that deletes nothing. The other tests of the platform package and AppRootTest pass. With the stub of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the new test (A1) - a start without a marker deletes the data; a start with a marker opens the records; a refusal at the start opens the records; a refusal at the start removes the marker; the root shows the state of another recovery
doc_sync: T5-ERASURE-DOCS changes the four documents.
---

# T5-ERASURE-RESUME

## Deliverable
`EraseAllData` is the first startup recovery task of the app. No page writes a marker yet, so a start finds none.

## Decisions
- **After a refusal the marker stays.** Part of the data can be gone already, so the app must not open the rest.
- **A marker that cannot be read.** `File.exists` answers false then, and the app opens the records. It must not delete data on a guess, and it must not lock out a user who never asked for a deletion.
- **The start without a page.** WorkManager can also start the process. The cleanup worker composes the app, so it reaches the same task. WorkManager opens its own database before that. The call deletes that database too.
- The recovery reports PENDING when Android accepted the call. The process ends then, and no screen is needed.

## Texts
| Use | Text | Source |
|---|---|---|
| Title | Data removal incomplete | `context/DESIGN.md` |
| Text | You asked to delete all local data, but the deletion has not finished. Some records may already be gone, and the rest stay closed. Tap Try again to delete the rest. MyInspection then closes. | ruling, 2026-12-25 |

## Device check
On an emulator with API 35, never on a phone, with the debug APK of the candidate, and `-s` in each adb call. All data is made up. Make each folder that is missing.
`U` is `run-as nz.myinspection.app`. `P` is `/data/user/0/nz.myinspection.app`, `D` is `/data/user_de/0/nz.myinspection.app`, and `S` is `/sdcard/Android`.

| Row | Steps | Met when |
|---|---|---|
| no marker | Add a property, change the photo quality, end the app, start it | The property is there |
| one file in each place | End the app. With `U`, make the file `probe` in `P/databases`, `P/files`, `P/shared_prefs`, `P/no_backup`, `P/cache` and `D/files`. With the shell, make it in `S/data/nz.myinspection.app` and `S/media/nz.myinspection.app` | `find` lists all eight files |
| marker | With `U`, make the empty file `D/no_backup/erase-all-data`. Start the app | The app closes by itself. Before the next start, `U find P D -type f` and `find S/data/nz.myinspection.app S/media/nz.myinspection.app -type f` list no file: no probe, no database, no marker. Section How to read the lists says when |
| jobs and alarms | Read `dumpsys jobscheduler` and `dumpsys alarm` before the next start | No job and no alarm of the package |
| next start | Start the app again | It shows the empty list of properties, and the photo quality has its first value |

**How to read the lists.** Android deletes after the app ended. So repeat both commands until they list no file, for at most 60 seconds, and record the first and the last output.
An empty list counts only with exit code 0. The error "No such file or directory" for one of the two folders in `S` counts as empty too. Every other error is a failed check, not an empty place.

IF a file stays in one of the eight places after that time, THEN the lane stops and reports it. The choice of way 1 in `plans/local-data-erasure.md` is then open again.

## Not proven
- No test restarts a phone in the middle of a deletion. The order of the storage areas is read in the source of Android 8.0 and 15.
- Android does not report a file that it could not delete.
- If a managed phone starts to protect the app while a marker exists, the records stay closed until it allows the call again.
- The check runs on an emulator, not on the phone of the owner.

## Order
After T5-ERASURE-RUN. T5-RESTORE-SWAP also changes `startupRecovery`, so the two do not run at the same time.
IF T5-RESTORE-SWAP is merged first, THEN this card puts its task in front of the restore, and PhotoOrphanCleanupWiringTest must still pass.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler, its Compose plugin and TestNG, without Gradle.
- RED, the stub of A4: the new test failed on an assertion.
- GREEN, the prototype: 4 of 4 tests of EraseAllDataTest passed.
- Mutants: 5 of 5 failed a named test, and the unchanged control passed.
- Gradle: not run on this form. A run of 2026-12-24 passed 126 JVM tests on the earlier form of the cards, before the rulings of 2026-12-25.

## Size estimate
A prototype changes 46 lines by `git diff --numstat`, added/deleted: `EraseAllData.kt` 12/3, `EraseAllDataTest.kt` 16/0, `AppComposition.kt` 4/3, `AppRoot.kt` 7/1.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
