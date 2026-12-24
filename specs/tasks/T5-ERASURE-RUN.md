---
id: T5-ERASURE-RUN
title: One command writes a marker and then lets Android delete all data of the app
status: todo
depends_on: [T5-ERASURE-PLACES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/erasure/EraseAllData.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/erasure/EraseAllDataTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-ERASURE-RUN.md
plan_ref: plans/local-data-erasure.md
sweep: "On 117f122a, git grep clearApplicationUserData finds no Kotlin file. AppStorageProbeActivity.kt of the debug build is the one other user of createDeviceProtectedStorageContext beside AndroidAppStorageEnvironment.kt, which reads only its path."
requirements:
  - R1. WHEN start is called, the app shall write a marker without data into the no-backup folder of the device-protected storage, sync the file and its folder, and only then call clearApplicationUserData. R3 names the one exception.
  - R2. IF the marker cannot be written and synced, or Android refuses the call, THEN start shall remove the marker, sync its folder and return false. A refusal is the value false or a SecurityException.
  - R3. IF the removal of that marker is not proven, THEN start shall return true, because the next start would delete the data. After a failed write or sync it shall call Android first.
  - R4. Only one start shall run at a time in the process, also when two objects of the class exist.
forbid:
  - A caller of start. T5-LOCAL-DATA-ERASURE adds the only one
  - A file of the app data that this code deletes itself, except the marker
  - A value, a time or a name in the marker, and a log line about the deletion
non_goals:
  - "The repeat at the next start: T5-ERASURE-RESUME"
  - "The page and the confirmation: T5-LOCAL-DATA-ERASURE and T5-ERASURE-RULES"
  - "A check that each file is gone. Android does not report a single file"
acceptance:
  - "A1 [R1] EraseAllDataTest, the marker is on disk before Android gets the call, and it stays after Android took it (dod)."
  - "A2 [R2][R3] EraseAllDataTest, a deletion that did not start leaves no marker, and a marker that cannot be removed counts as started (dod)."
  - "A3 [R1] from builds the marker path from createDeviceProtectedStorageContext and noBackupFilesDir, and passes PhotoDirectoryDurability::sync. start syncs the file descriptor (reviewer-verified against the diff)."
  - "A4 The table of StoragePlacesTest has one new line, for the marker (dod)."
  - "A5 [R4] EraseAllDataTest, a start waits while another one runs in the process, before it writes anything (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the line of A4, and an EraseAllData whose start only returns false. The three tests of EraseAllDataTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.*"
dod_exit: 0
dod_assert: EraseAllDataTest and StoragePlacesTest pass, with a lambda in place of Android that deletes nothing. The other tests of the platform package pass. With the stub of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - Android gets the call before the marker is on disk (A1); the folder is not synced (A1); the marker is synced in place of its folder (A1); the marker goes when Android took the request (A1); each object has its own lock (A5); the marker is written outside of the lock (A5); a marker without a sync stays (A2); Android gets the call without a safe marker (A2); a marker that cannot be removed counts as not started (A2); the removal is taken from exists (A2); a refusal leaves the marker (A2); the removal of the marker is not synced (A2); a refusal counts as started (A2); a refusal that throws ends the app (A2)
doc_sync: T5-ERASURE-DOCS changes the four documents.
---

# T5-ERASURE-RUN

## Deliverable
`EraseAllData` in `platform/erasure` with `start`. Nothing calls it yet, so no user can delete anything with this card.

## Why
Android deletes the whole data of an app with one call, and it ends the app first. The app then cannot see whether the deletion finished. If the phone restarts in the middle, Android does not go on. The marker tells the next start. T5-ERASURE-RESUME reads it.

## Decisions
- **Place of the marker.** Android empties the device-protected storage after the normal private storage, which holds every database, file and preference (`installd`, `clear_app_data`). So a marker there goes after them. `docs/SECURITY.md` forbids tenant data in that storage, and the marker is empty.
- **A refusal.** The source of Android refuses this call only for an app that a managed phone protects. It throws a SecurityException before it ends or deletes anything. Its other refusals concern a package of another app. So `start` removes the marker, and the data stays open. A marker that stays would lock the user out of all records.
- **A proven removal.** `File.exists` also answers false after a read error. `Files.deleteIfExists` throws then, so `start` never says that nothing will be deleted while a marker could be left.
- **A marker that was not safe.** If its sync fails, `start` removes it, and nothing is deleted. If the removal fails too, the next start would delete the data. So `start` then calls Android at once (R3). The user confirmed that deletion.
- **One lock.** The page makes a new `EraseAllData` after a rotation. So the lock is the class and not the object. A second start waits, and then does the same again.

## Not proven
- No call of Android runs in this card. The device check of T5-ERASURE-RESUME is the first one.
- A sync of the folder after the removal of the marker can fail, and `start` cannot repair that.

## Order
After T5-ERASURE-PLACES, because it adds a line to its table. T5-ERASURE-RESUME follows. The two were one card until the rulings of 2026-12-25 took its prototype above 120 lines.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler and TestNG, without Gradle.
- RED, the stub of A6: 3 of 3 tests failed on an assertion.
- GREEN, the prototype: 3 of 3 passed.
- Mutants: 14 of 14 failed a named test, and the unchanged control passed.
- Gradle: not run on this form. A run of 2026-12-24 passed 126 JVM tests on the earlier form of the cards, before the rulings of 2026-12-25.

## Size estimate
A prototype changes 106 lines by `git diff --numstat`, added/deleted: `EraseAllData.kt` 51/0, `EraseAllDataTest.kt` 54/0, `StoragePlacesTest.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
