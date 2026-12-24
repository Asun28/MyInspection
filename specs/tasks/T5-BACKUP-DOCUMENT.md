---
id: T5-BACKUP-DOCUMENT
title: DocumentBackup makes a full backup into one document that the user chose and says if it tried to write and has no verified backup
status: todo
depends_on: [T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-FULL-RUN, T5-BACKUP-DOCUMENT-STORE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/DocumentBackup.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/DocumentBackupTest.kt
  - specs/tasks/T5-BACKUP-DOCUMENT.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. DocumentBackup shall run the full backup with a new DocumentStore for the given URI, and return the result of the backup or the exception that ended it.
  - R2. DocumentBackup shall report the document as unfinished exactly if the store attempted a write and the backup is not Verified.
  - R3. IF the backup is Failed with VERIFY_UNAVAILABLE, THEN DocumentBackup shall return the reason of the store, and else no reason.
  - R4. DocumentBackup shall not delete the document.
forbid:
  - A call that deletes or renames a document
  - A new dependency, a permission, an account or a network call
  - A log line, or a suppressed exception as the only sign of an unfinished document
non_goals:
  - "The message to the user with the name of the unfinished file, the system picker and the device evidence: the Backup page of plans/backup-restore.md"
  - "A folder with automatic backups, its lasting permission and the cleanup of its .partial names: T5-BACKUP-IO"
  - "Settings. This version leaves them out of a backup (T5-BACKUP-SNAPSHOT)."
acceptance:
  - "A1 [R1][R2] DocumentBackupTest - the files, the password, the version and the identity with the URI and its provider reach the backup. A verified backup gives no reason and is not unfinished (dod)."
  - "A2 [R2][R3] DocumentBackupTest - a full drive at the open for writing or at the write gives FULL and an unfinished document. A full drive at the first read, a document with content and a missing snapshot are not called unfinished (dod)."
  - "A3 [R1][R2] DocumentBackupTest - an exception that takes no suppressed exception comes back itself. The document is unfinished after a write and not before it (dod)."
  - "A4 [R3] DocumentBackupTest - after a write, VERIFY_READBACK_MISMATCH and a failed close of the read back, there is no reason and the document is unfinished (dod)."
  - "A5 [R4] The diff holds no call that deletes a document, and DocumentAccess has none (reviewer-verified against the diff)."
  - "A6 RED first - the test commit holds a run that always returns NotStarted without a reason and not unfinished. The DoD exits 1, and the four tests of DocumentBackupTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.DocumentBackupTest"
dod_exit: 0
dod_assert: DocumentBackupTest passes with a document in memory - a document that the run attempted to write and did not verify is reported as unfinished, also after an exception, and no other document is. With the stub of A6 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a verified document is called unfinished (A1); a document without a write is called unfinished (A2); an unfinished document is not reported (A2); the reason of the provider is lost (A2); an exception does not come back (A3); each exception calls the document unfinished (A3); bytes that the reader refused get a reason of the provider (A4)
doc_sync: None after merge.
---

# T5-BACKUP-DOCUMENT

## Deliverable
`DocumentBackup.run(uri, provider, password)` makes one full backup into a document that the user chose with the system picker.
New: `DocumentBackup`, `DocumentBackupResult` and `DocumentBackupTest`.

## The run never deletes a document
The run may delete only a document that it created and that no other program holds. The picker of Android creates the document and gives the app a URI. It cannot prove either point.
So the run deletes nothing. It says if an unfinished file can be there, and only then the Backup page names that file to the user, who deletes it.
The owner ruled on 2026-12-24 that the app never deletes an unfinished document: it names it, and the user deletes it. This differs from ADR-0006, section 4, which asks the app to try the delete first.

## Design notes
- "Unfinished" means that this run tried to open the document for writing and has no receipt for it. If the first read fails or finds content, the document can be an older, whole backup, and nobody may tell the user to delete it.
- The state stands in the result beside the exception. A suppressed exception can get lost, because an exception can refuse it.
- The result holds each exception, also an `OutOfMemoryError`. The run card of `plans/backup-page.md` shows it as a failed attempt. It does not hide it as a success, because `backup` has no value then.
- If the receipt cannot be stored after a good read back, the document holds a whole backup that the app does not know. It counts as unfinished too: the page cannot promise that it is good.
- After a failure before the write, a new document stays in its place with no bytes. It holds no data.
- `VerifiedArchiveReceiptService` turns each IOException of the document into VERIFY_UNAVAILABLE. An exception that ends the run has another origin, for example the database, so it comes without a reason of the provider.
- With VERIFY_READBACK_MISMATCH the archive failed first. If the provider then also fails to close the read back, the store has a reason, and the result leaves it out.
- The Backup page puts the date and the time into the file name. The user can still pick an older backup, and then `DocumentStore` refuses it because it has content.
- With a cloud provider a verified backup means that the provider gave the bytes back, not that its upload ended.
- The receipt holds the URI and the authority of the provider. Both stand in the database, so the next backup holds them, encrypted.

## Not proven
No real provider was called. The Backup page cards of the plan save to a real provider on a device.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on compiled classes, without Gradle. The `dod_command` was not run.
- RED, the stub of A6: 4 of 4 tests failed on their assertions.
- GREEN, the prototype: 4 of 4 passed.
- Mutants: 7 of 7 failed a named test.
- The scratch table of T5-BACKUP-DOCUMENT-STORE ran through this class: result, reason, unfinished and the number of receipts were right in each of its 1128 rows.

## Size estimate
A prototype on the prototypes of the cards before it changes 66 lines by `git diff --numstat`, all added: `DocumentBackup.kt` 22, `DocumentBackupTest.kt` 44.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DocumentBackupTest`: `a verified backup is finished in the document of the user` | Pass |
| A2 | `DocumentBackupTest`: `only a document that the run tried to write is called unfinished` | Pass |
| A3 | `DocumentBackupTest`: `an exception that takes no suppressed exception comes back, and the document is unfinished only after a write` | Pass |
| A4 | `DocumentBackupTest`: `bytes that the reader refused are no failure of the provider, also if its close fails` | Pass |
| A5 | `DocumentBackup.kt` calls only `FullBackup.run` and reads two fields of `DocumentStore`. `DocumentAccess` has only `openForWrite` and `openForRead` | For the reviewer |
| A6 | The `dod_command` on the test commit 4b2e3827, whose `run` always returns NotStarted without a reason and not unfinished | Exit 1. All 4 tests failed on an assertion. |

The failures of A6. Each test found `backup=NotStarted, failure=null, unfinished=false`:
- `a verified backup is finished in the document of the user` expected Verified.
- `only a document that the run tried to write is called unfinished` expected VERIFY_UNAVAILABLE with FULL.
- `an exception that takes no suppressed exception comes back, and the document is unfinished only after a write` expected the exception.
- `bytes that the reader refused are no failure of the provider, also if its close fails` expected VERIFY_READBACK_MISMATCH and an unfinished document.

Mutants, 10 in one Gradle run with an unchanged copy that passed. Each one failed the test of its item:
- A1: a verified document is called unfinished; the URI and the provider change places.
- A2: a document without a write is called unfinished; an unfinished document is not reported; the reason of the provider is lost.
- A3: an exception does not come back as a result; each exception calls the document unfinished; an exception after a write calls it finished.
- A4: each result gets the reason of the provider; each Failed result gets it.

Changed lines by `git diff --numstat`: 85, all added (`DocumentBackup.kt` 22, `DocumentBackupTest.kt` 63). The budget is 120.
