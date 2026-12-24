---
id: T5-BACKUP-PHASES
title: The document of a backup reports the phase and the bytes that the provider took, from the calls of the full backup
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/ReportingDocument.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/ReportingDocumentTest.kt
  - specs/tasks/T5-BACKUP-PHASES.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, DocumentAccess has two methods, openForWrite and openForRead. DocumentStore.kt is its only caller under android/app/src/main, and no class under src/main implements it."
requirements:
  - R1. WHEN the document is opened for writing, ReportingDocument shall report ENCRYPTING with 0 bytes before the call.
  - R2. WHEN the provider accepted a write, ReportingDocument shall report WRITING with the sum of the accepted bytes.
  - R3. WHEN the document is opened for reading after R1, ReportingDocument shall report VERIFYING with that sum before the call.
  - R4. A read before R1 shall report nothing.
  - R5. Each call shall reach the document with the same bytes, and its result or its exception shall come back unchanged.
forbid:
  - A change to DocumentStore.kt, DocumentBackup.kt or a file under android/core/
  - A report of an address or of a name
non_goals:
  - "The phase PREPARING, which has no call on the document: T5-BACKUP-RUN"
  - "The words of the phases: T5-BACKUP-TEXTS"
  - "The Android form of DocumentAccess: the card Composition of the plan"
acceptance:
  - "A1 [R1][R2][R3][R4][R5] ReportingDocumentTest, each phase is reported before its call, with the bytes that the provider took - a DocumentStore writes 4 bytes in two calls and reads them back. The list of all reports and calls has the expected order. Only repeated reads of one stream count once (dod)."
  - "A2 [R2][R4][R5] ReportingDocumentTest, a document with content has no phase, and a failed call is not counted and keeps its reason - five failures give the expected reports and the reason of DocumentStore. A lost document fails the read. A write of a single byte is counted. The exception of each of the four write calls comes back as the same object (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a ReportingDocument that never calls report. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: ReportingDocumentTest passes - the phases come in their order, before their calls, with the bytes that the provider took. The other tests of the package pass. With the stub of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - ENCRYPTING after the open (A1); WRITING before the write (A1); the length of the array is counted (A1); the write starts at the first byte of the array, or takes the whole array (A1, two mutants); each write is reported twice (A1); a single byte is not counted (A2); the count starts again for each write (A1); the first read reports VERIFYING (A1); VERIFYING after the open (A1); VERIFYING without bytes (A1); the flush is lost (A1); the close is lost (A1); a document that gives no stream looks open (A2); a failed write is swallowed (A2); another exception comes back (A2)
doc_sync: None after merge.
---

# T5-BACKUP-PHASES

## Deliverable
`BackupPhase` and `ReportingDocument` in `export/backup`. Nothing calls them yet.

## Why
`context/DESIGN.md` shows the phases Preparing, Encrypting, Writing and Verifying. The full backup reports none, and the plan names them from the calls of the document access.

## Decisions
- `BackupWriter` makes the key after the document was opened and before the first byte. That time is ENCRYPTING. After it, the app encrypts and writes in turn, and the phase is WRITING.
- `DocumentStore` reads the document once before it writes, to look for content. That read is still PREPARING.
- The bytes count what the provider accepted. They are no proof that the provider keeps them: the read back proves that.
- The report runs on the thread of the backup, up to once for each block of the archive.

## Order
No card must merge before this one. T5-BACKUP-RUN waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. One Gradle run on the prototypes of all cards of the run together also passed the tests of the `dod_command`.
- RED, the stub of A3: 2 of 2 tests failed on an assertion.
- GREEN, the prototype: 2 of 2 passed.
- Mutants: 16 of 16 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 88 lines by `git diff --numstat`, added/deleted: `ReportingDocument.kt` 39/0, `ReportingDocumentTest.kt` 49/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportingDocumentTest`: `each phase is reported before its call, with the bytes that the provider took` | Pass. Mutants M1 to M6 and M8 to M13 fail it. |
| A2 | `ReportingDocumentTest`: `a document with content has no phase, and a failed call is not counted and keeps its reason` | Pass. Mutants M1, M2, M6, M7, M9 and M12 to M16 fail it. |
| A3 | The `dod_command` on the test commit 3c0f5b91, whose `ReportingDocument` passes each call on and never calls `report` | Exit 1, 13 tests, 2 failed: both tests of `ReportingDocumentTest`, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `only a repeated read counts once expected [open 1, read 1, close 1, ENCRYPTING 0, open 2, write 2, WRITING 3, write 2, WRITING 4, flush 2, close 2, VERIFYING 4, open 3, read 3, close 3] but found [open 1, read 1, close 1, open 2, write 2, write 2, flush 2, close 2, open 3, read 3, close 3]`
- A2: `expected [(ENCRYPTING 0, UNAVAILABLE)] but found [(, UNAVAILABLE)]`

Mutants, in one Gradle run on 0b06d688. Each mutant had its own copy of the main file and of the test class. The unchanged copy passed its 2 tests, and each mutant failed at least one:
- M1 ENCRYPTING after the open; M2 WRITING before the write; M3 the length of the array is counted.
- M4 the write starts at the first byte of the array; M5 the write takes the whole array; M6 each write is reported twice.
- M7 a single byte is not counted; M8 the count starts again for each write; M9 the first read reports VERIFYING.
- M10 VERIFYING after the open; M11 VERIFYING without bytes; M12 the flush is lost; M13 the close is lost.
- M14 a document that gives no stream looks open; M15 a failed write is swallowed; M16 another exception comes back.

Size by `git diff --numstat`, the card file not counted: 83 lines, main file 39 and test file 44.
