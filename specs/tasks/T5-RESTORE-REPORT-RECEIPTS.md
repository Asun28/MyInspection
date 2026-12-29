---
id: T5-RESTORE-REPORT-RECEIPTS
title: A restore deletes the report receipts in the restored database, so that a report can be made again
status: todo
depends_on: [T5-RESTORE-SWAP-CHECK]
parallelizable_with: [T5-RESTORE-SWAP, T1-VERIFIED-REPORT-STAGING, T5-BACKUP-RUN, T3-REPORT-PDF-ROOM-CONTINUED]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreCheckTest.kt
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T5-RESTORE-REPORT-RECEIPTS.md
plan_ref: plans/backup-restore.md
sweep: "On 2080d01d, git grep for report_export_receipt under android/core/src/main outside the frozen folder: no hit. MediaArchiveLedger.kt and ReportPublisher.kt read and write the table through queries. No query deletes a receipt, and no trigger refuses the deletion."
requirements:
  - R1. WHEN the check of a restored database gives Complete, the swap shall delete each row of report_export_receipt in the live place before it ends with RESTORED.
  - R2. IF the deletion fails or the process ends in it, THEN the old database, its side files and the old photos shall be back byte for byte.
  - R3. The swap shall change no other row and no file of a report.
  - R4. WHEN a report of the restored data is exported, ReportPublisher shall write its file and store a new receipt, also over a file that an earlier export left.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A change of the backup document, of the unpacked archive before the user confirms, or of ReportPublisher
  - A deletion after RESTORED. A process that ends between the two would keep the receipts
non_goals:
  - "The receipts of backups and of a report import. They stay in the restored database"
  - "The list or the deletion of old report files on the phone"
  - "The photos of an archived inspection, which a new report needs. T5-LOCAL-MEDIA-RETENTION gets them back from the older backup"
acceptance:
  - "A1 [R1][R3][R4] RestoreCheckTest, a restore deletes the report receipts and no other row or file, so a report can be made again - a backup with a PDF receipt, an HTML receipt, an import receipt, a backup receipt with an entry, and the state of a photo. After the start the table of report receipts is empty, and each other table has the rows of the backup with every value. The PDF on the phone keeps its bytes. Then ReportPublisher gives an artifact for the same report, writes its file and stores one receipt (dod)."
  - "A2 [R2] RestoreCheckTest, a deletion of the report receipts that fails or ends the process gives every old byte back - an error of the statement, an error of the close after it, and a process that ends at either place. After an error the same start ends with NOT_RESTORED and has every old byte back. The next start ends with NOT_RESTORED and does not run the swap again (dod)."
  - "A3 The other tests of the command pass without a change (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only RestoreCheckTest.kt. The tests of A1 and A2 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DatabaseCheckTest" --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreCheckTest passes on SQLite files - a restore leaves no report receipt and changes no other row, and a failed deletion leaves every old byte. Without the change of RestoreSwap.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - only the PDF receipts are deleted (A1); the import receipts are deleted too (A1); the backup receipts are deleted too (A1); the state of the photos is deleted too (A1); the photo rows are deleted too (A1); a failed deletion counts as done (A2); only an error of the statement counts as done (A2); a value of another table changes (A1); the deletion comes before the check (A3); the connection of the deletion stays open (A2)
doc_sync: In the closing commit, docs/DATABASE-DESIGN.md, row report_export_receipt, gets the sentence "A restore deletes all rows."
---

# T5-RESTORE-REPORT-RECEIPTS

## Deliverable
One statement in the swap: after a good check it deletes the report receipts of the restored database.

## Why
The owner ruled on 2026-12-24: after a restore the app deletes the report receipts in the unpacked database, so that a report can be made again. Old report PDFs on the phone stay, and the backup file keeps its receipts.

A backup holds the receipts and not the report files. `ReportPublisher` answers `ReceiptTaken` if the file of a receipt is gone, and no query deletes a receipt. So the app could never make that report again.
`cleanupEligible` also counts the receipts. With them it would accept the archive of photos although the phone has no report file.

## Decisions
- After a restore, an inspection with archived photos has no report receipt. Its report can be made again only when its photos are back from the older backup. An old PDF stays on the phone, but the app does not open it. The owner sees this before T5-LOCAL-MEDIA-RETENTION starts.
- The deletion runs in the live place, between the check and the rename to `RESTORED`. So the new data counts only without the receipts, and a failure needs no second repair.
- The deletion uses SQL text through the driver, because the folder with the queries is frozen. `DatabaseCheck.kt` also reads through the driver.
- An old report file can have the same name as a new one. `ReportFiles.write` replaces a file without a receipt, so the new export works.
- The app shows no report from before the restore after this, because only a receipt leads to a file. The user makes the report again.
- Windows refuses to rename a file that is open. So on Windows the mutant that leaves the connection of the deletion open fails A2. A Linux run does not show it.

## Not proven
- The deletion with the Android driver on a phone. The Restore page takes that evidence with its full round.
- A power cut directly after the deletion. No test cuts the power.

## Order
After T5-RESTORE-SWAP-CHECK and before the Restore page. T5-RESTORE-SWAP shares no file with this card, so the two can run at the same time.

## Drafting evidence
Runs of 2026-12-25 with the prototypes of the swap cards up to T5-RESTORE-SWAP-CHECK, with the Kotlin 2.4.10 compiler and TestNG on Windows, with RestoreCheckTest and DatabaseCheckTest.
- RED: without the change of RestoreSwap.kt, 2 tests failed on an assertion and 9 passed.
- GREEN: with the prototype, 11 tests passed and 0 failed.
- Mutants: 10 of 10 failed a named test.
- Gradle: the `dod_command` on c947137c with the prototypes ended with exit code 0 and 26 passed tests. RED was not run with Gradle.
- The files that this card builds on are the same on 2080d01d.

## Size estimate
A prototype changes 52 lines by `git diff --numstat`, added/deleted: `RestoreSwap.kt` 5/2, `RestoreCheckTest.kt` 43/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreCheckTest`: `a restore deletes the report receipts and no other row or file, so a report can be made again` | Pass. M1 to M5, M8, G1 and G2 fail it. |
| A2 | `RestoreCheckTest`: `a deletion of the report receipts that fails or ends the process gives every old byte back` | Pass. M6, M7, M9, M10, G2 and G3 fail it. |
| A3 | The `dod_command` on the implementation e4aa13811 | Exit 0, 26 tests, 0 failed, 0 skipped. The diff changes no earlier test. M5, M9 and G4 also fail earlier tests of `RestoreCheckTest`. |
| A4 | The `dod_command` on the test commit 6b9fc880e, which changes only `RestoreCheckTest.kt` | Exit 1, 26 tests, 2 failed: the tests of A1 and A2, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`), without the values:
- A1: `at the rename to RESTORED expected [...] but found [...]`. The found rows hold the receipts.
- A2: `the same start goes back expected [...] but found [...]`. The found bytes are those of the backup.

The test of A1 also holds these points:
- The first sync after the rename to `RESTORED` moves the database file away from its side files and reads it. So the deletion is in the file itself at that moment, and each side file is empty or absent.
- The next start gives RESTORED again, and the database opens with the empty journal beside it.
- One of the three receipts is a superseded one, which T3-REPORT-EXPORT-AFTER-SUPPLEMENT keeps as proof. The restore deletes it too, because R1 says "each row".

In the test of A2, the two cases at the close leave a journal with content beside the new database. The way back takes it away, and the old journal is back.

Mutants of e4aa13811, each a copy of `RestoreSwap.kt` with its own copy of `RestoreCheckTest`. The unchanged copy passed its 5 tests. M1 to M10 are the mutants of the `hygiene` line in its order. M3 is two mutants, one for each table of the backup receipts.
Mutants that the `hygiene` line does not name:
- G1 a superseded receipt stays; G2 no deletion.
- G3 an error of the close counts as done. M7 is the same for an error of the statement.
- G4 the answer of the check is ignored.

M10 fails A2 because the failure at the close never comes. The JVM driver closes its connection after each statement, so no rename on Windows shows a driver that stays open.
No test cuts the power. SQLite syncs the deletion at its commit, because the app sets `synchronous=FULL`.

Size by `git diff --numstat`, the card file not counted: 66 lines, main file 7, test file 57 and `docs/DATABASE-DESIGN.md` 2.
