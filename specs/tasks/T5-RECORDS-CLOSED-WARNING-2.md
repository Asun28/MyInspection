---
id: T5-RECORDS-CLOSED-WARNING-2
title: The screen "Records are closed" warns the user against clearing the data of the app (replaces T5-RECORDS-CLOSED-WARNING)
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - specs/tasks/T5-RECORDS-CLOSED-WARNING-2.md
plan_ref: plans/backup-restore.md
sweep: "On 011625095, git grep -n 'Records are closed\\|clear the app' -- android context finds AppRoot.kt only. AppRoot has two closed screens: one for an open recovery step, one for an SQLite error."
requirements:
  - R1. WHILE a recovery step has not finished, the screen "Records are closed" shall tell the user not to clear the data of the app and not to uninstall it, because that deletes the records on this device.
  - R2. The screen "Records are closed" shall not say that no record was deleted, because the app does not know that there.
  - R3. The text of the screen "Couldn’t open your records" shall stay as it is.
forbid:
  - A change to the heading, the button or the layout of the two screens
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
non_goals:
  - "The texts of a restore that the app refused: T5-RESTORE-TEXTS"
  - "What the user reads after a restore has ended: T5-RESTORE-END"
acceptance:
  - "A1 [R1][R2][R3] AppRootTest, each closed screen warns against clearing the data of the app. The test compares both texts whole (dod)."
  - "A2 The other 4 tests of AppRootTest stay as they are and pass (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the two texts as constants, and the text of Records are closed is the old one. The new test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: Every test of AppRootTest passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - the warning stands only after an SQLite error, Records are closed says that nothing was deleted, the SQLite text loses its first sentence
doc_sync: None after merge. The PR body says that it closes issue 920.
---

# T5-RECORDS-CLOSED-WARNING-2

## Deliverable
`AppRoot.kt`: the text of the screen "Records are closed" ends with the warning that the other closed screen has. This closes issue 920. A user sees it after the merge.

## Why
Since T5-RESTORE-SWAP this screen also shows when an open restore cannot end at the start of the app. For a lasting fault, `Try again` gives the same screen each time. A user who then clears the data of the app deletes all records on the device.

## Text
| Screen | Text |
|---|---|
| Records are closed | A recovery step has not finished. Your inspection records stay closed until it does. Don’t clear the app’s data or uninstall the app: that deletes the records on this device. |
| Couldn’t open your records | This error did not delete any records. Don’t clear the app’s data or uninstall the app: that deletes the records on this device. (as before) |

The text was decided on 2026-12-29 in the orchestrating session, under a delegation of the owner. IF the owner changes a word later, THEN a small card changes `AppRoot.kt`.

## Decisions
- **The two texts share one constant for the warning.** So a later change reaches both screens.
- **The sentence about deleted records stays only on the other screen.** A recovery step can have stopped at any point, and this screen does not know at which one.
- **R3 stays.** The first sentence of "Couldn’t open your records" says only that the SQLite error deleted nothing: `onCorruption` of `AppDatabaseDriver.kt` keeps a damaged file, and a failed migration rolls back. It does not say that the records are undamaged, or what an earlier confirmed restore replaced. Codex asked to drop the sentence at the start check of 2026-12-29. A second, independent reader checked each way in which Android can delete the file and decided that it stays.

## Not proven
- The test compares the texts. It does not draw the screen. The layout stays as it is and scrolls.

## Replaces
T5-RECORDS-CLOSED-WARNING stopped at its ship on 2026-12-29, 11:16 UTC, because the account had used its hourly limit of GitHub requests. Nothing was pushed. Its candidate 61dd47a8f passed the DoD, and R3 passed at decision 1 without a finding. The code commits of that branch are 34de210d7 (the test commit) and 06fdaf362. This card carries the same change and asks for no other.

## Order
It can start now. It shares `AppRoot.kt` with T5-ERASURE-RESUME, which is not started. It shares no file with a running lane.

## Drafting evidence
Runs of 2026-12-29 on the code of 011625095, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A3: the new test fails on an assertion.
- GREEN, the prototype: 5 tests pass, the new one and the 4 that were there.
- Mutants: 3 of 3 fail the test of A1.
- One Gradle run on a tree with the files of this card and of T5-RESTORE-TEXTS, with the filters of both cards: exit code 0, and the 5 tests of `AppRootTest` passed. The two files of this card are the same since.

## Size estimate
A prototype changes 20 lines by `git diff --numstat`, added/deleted: `AppRoot.kt` 7/5, `AppRootTest.kt` 8/0.

The budget of 120 is the stop limit of the owner. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.
