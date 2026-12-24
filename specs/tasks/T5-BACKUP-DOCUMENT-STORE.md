---
id: T5-BACKUP-DOCUMENT-STORE
title: DocumentStore keeps an archive in one empty document, and its first failure has the reason
status: todo
depends_on: [T5-BACKUP-DOCUMENT-ERRORS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/DocumentAccess.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/DocumentStore.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/DocumentStoreTest.kt
  - specs/tasks/T5-BACKUP-DOCUMENT-STORE.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. DocumentStore shall write an archive to the document of the given URI, pass on each flush, close it, and open the same URI again for the read back.
  - R2. IF the document gives a byte before the write, THEN DocumentStore shall report NOT_EMPTY and leave the document as it is, also if its close fails.
  - R3. IF a call on the document throws or an open gives no stream, THEN DocumentStore shall throw a new IOException that holds no text of the provider, and keep the first reason.
  - R4. IF the archive cannot be made, THEN DocumentStore shall close the document, let that exception go on and report no reason, also if the close fails.
  - R5. WHEN it is about to open the document for writing, DocumentStore shall set attempted.
forbid:
  - A call that deletes or renames a document
  - A new dependency, a permission, an account or a network call
  - A log line, or a URI or a file name in a message
non_goals:
  - "The run of a backup and what the user hears: T5-BACKUP-DOCUMENT"
  - "The Android form of DocumentAccess, the system picker and the device evidence: the Backup page of plans/backup-restore.md"
  - "A folder with automatic backups and its .partial names: T5-BACKUP-IO"
acceptance:
  - "A1 [R1][R5] DocumentStoreTest - the calls are open, read and close for the first look, then open, write, flush and close, then open, read and close for the read back. Each open gets the given URI. The bytes that come back are the bytes that went in, a single byte included (dod)."
  - "A2 [R2] DocumentStoreTest - a document with content gives NOT_EMPTY, is not attempted and has its old bytes, with a close that works and with one that fails (dod)."
  - "A3 [R3][R5] DocumentStoreTest - each of the ten calls of A1 fails once with ENOSPC, alone and with later calls that fail with a SecurityException. Each time the reason is FULL, attempted is set from the second open on, and no exception shows the URI (dod)."
  - "A4 [R3][R5] In the same test each of the three opens gives no stream once. The reason is UNAVAILABLE (dod)."
  - "A5 [R4] DocumentStoreTest - a photo that cannot be read is the exception that goes on. There is no reason, attempted is set and the document is closed, with a close that works and with one that fails (dod)."
  - "A6 [R1] In the same test a document that lost bytes gives the shorter bytes and no reason (dod)."
  - "A7 RED first - the test commit holds a DocumentStore that writes into memory, reads back nothing and reports nothing. The DoD exits 1, and the four tests of DocumentStoreTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.DocumentStoreTest" --tests "nz.myinspection.app.export.backup.DocumentAccessTest"
dod_exit: 0
dod_assert: DocumentStoreTest passes with a document in memory - each call that fails first has its reason, an archive that fails first has none, and a document with content is not changed. DocumentAccessTest passes. With the stub of A7 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a document with content is written (A2); attempted is set only after the open (A3); the last reason replaces the first (A2); a close after a failed archive gives a reason (A5); the document stays open after a failed archive (A5); a finished archive is not closed (A1); the write or the read back opens another URI (A1, two mutants); a failed open for writing, open for reading, write, flush, close of the write, read of one byte, read, or close of the read has no reason (A3, eight mutants); a flush is not passed on (A1); the message of the provider goes on (A3); a missing stream has no reason (A4)
doc_sync: None after merge.
---

# T5-BACKUP-DOCUMENT-STORE

## Deliverable
`DocumentStore` is the `ArchiveStore` for one document that the user chose with the system picker. One run uses one store.
New: `DocumentStore` and `DocumentStoreTest`. Changed: `DocumentFailure` gets `NOT_EMPTY`.

## Why
`VerifiedArchiveReceiptService` catches only an IOException and gives one code for each provider failure. A provider can throw any exception, on each call of a stream.
ADR-0006, section 4, gives the protocol for one document: write to the URI, close, open the same URI again, and decrypt all of it.

## A document with content is refused
The picker of Android can return a file that exists: the user can choose an older backup and confirm. The app gets the same kind of URI for it, and no field says that the document is new.
A write would destroy that older backup before the new one is verified. So the store reads one byte first and writes only if there is none.
This is a check and no lock, and it has two limits. The app cannot prevent either:
- Another program can write into the document between the check and the write. Its content is lost.
- A provider can say that a document is empty when it is not. Its content is lost.

## The first failure counts
| What fails first | Reason | attempted |
|---|---|---|
| The first open, read or close | Of the provider | No |
| Nothing, but the document has content | NOT_EMPTY | No |
| The open for writing, a write, a flush or the close | Of the provider | Yes |
| The archive, for example a photo that cannot be read | None | Yes |
| The open for the read back, a read or its close | Of the provider | Yes |

A close that fails after one of these changes nothing.
The store cannot see that the reader refuses the bytes of the read back. A failed close after that gives a reason here, and T5-BACKUP-DOCUMENT leaves it out.

## Design notes
- `attempted` is set before the open, because a provider can empty the document and then throw. It means that the document can hold a part, not that it does.
- `BackupWriter` flushes its output at the end. A provider that buffers can report a full drive only then.
- `BackupWriter` does not close its output, so the store sees each failure of the archive before it closes the document.
- The new IOException has no cause and holds only the reason. The exception of the provider can name the file or the URI.
- A close that fails after a complete read back counts as a failure. `VerifiedArchiveReceiptService` then stores no receipt.
- Lost bytes give no reason here. The reader refuses each truncated archive (`BackupTamperTest`), and the service then stores no receipt.

## Not proven
No real provider was called. A provider that cannot open a new, empty document for reading makes a backup to it impossible: the store reports the reason and writes nothing.
The Backup page cards of the plan bring the Android form of `DocumentAccess` and show this with a real provider on a device.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on compiled classes, without Gradle. The `dod_command` was not run.
- RED, the stub of A7: 4 of 4 tests failed on their assertions.
- GREEN, the prototype: 4 of 4 passed.
- Mutants: 19 of 19 failed a named test.
- A scratch table ran this store with the real writer, reader and receipt service: 1128 rows of the failing step, the kind of error, a later close that works or fails, and bytes that moved or not. Reason, attempted, receipt and closed streams were right in each row, and no exception named the file. The table noticed each mutant of the three document cards.

## Size estimate
A prototype on the prototype of T5-BACKUP-DOCUMENT-ERRORS changes 119 lines by `git diff --numstat`, all added: `DocumentStore.kt` 49, `DocumentStoreTest.kt` 68, `DocumentAccess.kt` 2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of both classes passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DocumentStoreTest`: `an archive goes into an empty document and is read back from it` | Pass |
| A2 | `DocumentStoreTest`: `a document with content is not changed, also if its close fails` | Pass. The first byte of the content is 0, so a check for a value above 0 fails. |
| A3, A4 | `DocumentStoreTest`: `the first failure of each call has its reason and shows no file name` | Pass |
| A5, A6 | `DocumentStoreTest`: `an archive that fails first gives no reason of the provider` | Pass. It also checks that the document is closed after an `OutOfMemoryError`. |
| A7 | The `dod_command` on the test commit 6fad5318, whose `DocumentStore` writes into memory and reads back nothing | Exit 1. All 4 tests of `DocumentStoreTest` failed on an assertion, and the 3 tests of `DocumentAccessTest` passed. |

The failures of A7:
- `an archive goes into an empty document and is read back from it`: `expected [data!] but found []`.
- `a document with content is not changed, also if its close fails`: an IOException was expected, but `expected [data!] but found []` came.
- `the first failure of each call has its reason and shows no file name`: `open 1`, an IOException was expected, but `expected [data!] but found []` came.
- `an archive that fails first gives no reason of the provider`: `expected [(null, true, 1)] but found [(null, false, 0)]`.

Mutants, 23 in one Gradle run with two unchanged copies that passed. Each one failed the test of its item:
- A1: the write or the read back opens another URI (two mutants); a finished archive is not closed; a flush is not passed on.
- A2: a document with content is written; a first byte of 0 counts as no content; the last reason replaces the first.
- A3: `attempted` is set only after the open; a failed open for writing, open for reading, write, flush, close of the write, read of one byte, read, or close of the read has no reason (eight mutants); the exception of the provider goes on as the cause; only an IOException of the provider is caught.
- A4: a missing stream has no reason.
- A5: a close after a failed archive gives a reason; the document stays open after a failed archive; it is closed only after an `Exception`, not after an `Error`; the failed close replaces the first exception.

Changed lines by `git diff --numstat`: 119, all added (`DocumentStore.kt` 49, `DocumentStoreTest.kt` 68, `DocumentAccess.kt` 2). The budget is 120.
