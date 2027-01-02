---
id: T2-CAP2-DB-LOST-WRITES
title: A new property and the receipt of a report are not called saved when the database can no longer store them
status: merged
depends_on: [T2-CAP2-DB-BEGIN-GUARD]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/Properties.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportPublisher.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PropertiesCommandTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportPublisherTest.kt
  - specs/tasks/T2-CAP2-DB-LOST-WRITES.md
plan_ref: plans/capture-2.md
sweep: "On 512456865, under android/core/src/main and android/app/src/main, the callers of each INSERT, UPDATE and DELETE of the .sq files, and each write with SQL text: each one runs inside a transaction, with four exceptions. Two are the writes of this card, Properties.kt:34 and ReportPublisher.kt:54-55. No code calls MediaArchiveLedger.kt:93. RestoreSwap.kt:31, the one with SQL text, runs at the start on a connection of its own."
requirements:
  - R1. IF no transaction can start, THEN `Properties.create` shall throw the error of BEGIN and write no row.
  - R2. IF no transaction can start after the PDF is written, THEN `ReportPublisher.publish` shall throw the error of BEGIN, and shall neither supersede a receipt nor add one.
  - R3. WHEN SQLite takes writes again, the next export of the same content shall add its receipt.
  - R4. The comment of `Properties.create` shall say that a save that fails throws, also when no transaction can start. The comment in `publish` shall say why an empty transaction comes before the two statements.
forbid:
  - A change to the schema, to a .sq file, or to a file under android/app
  - A transaction around the two statements of the receipt. It hides a full disk
  - A change to a test that exists
non_goals:
  - "A COMMIT of another thread that fails between the empty transaction and the two statements. The receipt is then lost, as today"
  - "A way out of the state after a failed COMMIT. It ends with the process"
  - "A new text for the user. Both screens already show a failed save and offer another try. In this state each try fails until the process ends, and the texts do not say that"
acceptance:
  - "A1 [R1] PropertiesCommandTest, `while SQLite is still inside a transaction ...`: SQLite is inside a transaction that the driver does not know. create throws the message of SQLite, and the list of properties is empty (dod)."
  - "A2 [R2][R3] ReportPublisherTest, `a receipt is not written while SQLite is still inside a transaction ...`: SQLite gets into that state while the PDF is written. publish throws the message of SQLite, and the earlier receipt is the only one and unchanged. After a ROLLBACK the next export adds the receipt (dod)."
  - "A3 [R1][R2] The other tests of both classes and ReportExportsTest pass without a change. Two of them check a full disk (dod)."
  - "A4 [R4] Both comments say it (reviewer-verified against the diff)."
  - "A5 RED first: one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the two new tests only. Both fail on assertFails, because create and publish return a result."
  - "A6 [R1][R2] Both saves still work on Android. Attempt evidence holds parts 2 to 8 of the skill verify-main-screen, each with exit code 0, as one chain in one hold of the emulator lock. It names the commit and the sha256 of the candidate APK. Row `saved` of part 2 shows the new property, and row `report` of part 8 finds one receipt in the database (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PropertiesCommandTest" --tests "nz.myinspection.core.report.exporting.ReportPublisherTest" --tests "nz.myinspection.core.application.ReportExportsTest"
dod_exit: 0
dod_assert: The three test classes pass. The run starts no device, A6 covers that. With the test commit of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 60
hygiene: R4 mutants - A1: no transaction; the insert before an empty transaction; the error swallowed. A2: no empty transaction; it comes after both statements, between them, or before the PDF is written; its error swallowed. A3: both statements inside the transaction (the full-disk test of ReportPublisherTest)
doc_sync: None after merge.
---

# T2-CAP2-DB-LOST-WRITES

## Deliverable
The app no longer calls a property or a report receipt saved when SQLite will lose it.

## Why
Issue #1011, decision D39 of 2027-01-01. After a COMMIT that gives SQLITE_BUSY or does not run, SQLite stays inside the transaction until the process ends. Each later BEGIN throws, so a save in a transaction fails, as it should. These two writes have no transaction. They succeed, and they are gone after the process ends.

## Decisions
- **The property gets a transaction of its own.** A BEGIN that fails then throws, and the page shows a failed save (PropertyForm.kt:26-33). No write of another thread can come between BEGIN and the insert.
- **The receipt gets an empty transaction directly before its two statements.** They stay outside it, as T3-REPORT-EXPORT-AFTER-SUPPLEMENT decided: a full disk can end a transaction, and the rollback then hides the full disk.
- **The empty transaction comes after the PDF.** An export takes a minute or more, and the COMMIT can fail in that time. After an earlier failure the export stops at its first read, which is a transaction.
- **After the guard.** SQLDelight 2.3.2 alone keeps an entry for the thread after a BEGIN that fails. Later writes of that thread then run without a transaction.

## Device check
On the emulator, with the debug APK of the candidate, built and driven as the skill verify-main-screen says. No adb call goes to a physical phone.
- **Parts 2 to 8, one chain.** Part 2 stores a property. Part 8 stores the receipt of a report, and each of the parts 3 to 8 needs the one before it. Parts 1 and 9 reach no changed line and are not run.
- **One hold.** Hold the emulator lock `D:/k/emulator.lock` from the start of part 2 to the end of part 8, 33 to 45 minutes. No other card uses the emulator in that time. After a break the chain runs again from part 2.
- Never uninstall the app and never clear its data. The next lanes use the same data.
- The result also counts for a later commit whose APK has the same sha256, for example after a change of a test or of this card. IF the sha256 differs, THEN the chain runs again.
- IF a part fails, THEN the lane runs the chain once more from part 2. IF a part fails again, THEN the lane stops before the ship and reports both runs.

These parts also pass without this card. They show that both saves still work, and not what happens when no transaction can start.

## Not proven
- The state on Android. By the source, the release app cannot get SQLITE_BUSY at a COMMIT, because it has one connection. The tests make the state with a BEGIN that the driver does not know.
- The end of the process. The test of A2 sends ROLLBACK instead. Its last export sends no BEGIN, because the JDBC driver of SQLDelight 2.3.2 keeps the entry of the one that failed.
- That the insert of the property stands inside the transaction and not after an empty one. Both meet R1, and no test tells them apart.

## Order
After T2-CAP2-DB-BEGIN-GUARD. T1-APP-BOUNDARY-ASSEMBLY, T5-BACKUP-IO and T7-SMOKE-POLISH allow a folder that holds these files, and none of them may run beside this card.
The pull request closes issue #1011.

## Drafting evidence
Runs of 2027-01-01 with Gradle on 512456865, the branch of T2-CAP2-DB-BEGIN-GUARD before its merge.
- RED, the `dod_command` on the two new tests alone: exit code 1, 19 tests, 2 failed. Both new tests failed on assertFails: create returned Created, and publish returned a report.
- GREEN, the `dod_command` on the prototype: exit code 0, 19 tests passed.
- Mutants: each of the 9 in `hygiene` failed the named test, and the unchanged copies passed. With both statements inside the transaction the error was "cannot rollback" in place of the full disk.

## Size estimate
A prototype changes 27 lines by `git diff --numstat`, added/deleted: `Properties.kt` 5/2, `ReportPublisher.kt` 2/0, `PropertiesCommandTest.kt` 6/0, `ReportPublisherTest.kt` 12/0.
IF a review repair takes the count above 60, THEN the lane stops before ship and reports. A split is one card for each write.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0.
