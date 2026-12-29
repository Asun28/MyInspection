---
id: T5-RESTORE-CANCEL-READ
title: The app reads a chosen document on a thread of its own, so a cancel never waits for the app that provides it
status: todo
depends_on: [T5-RESTORE-UNPACK]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/CancellableDocument.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/CancellableDocumentTest.kt
  - specs/tasks/T5-RESTORE-CANCEL-READ.md
plan_ref: plans/backup-restore.md
sweep: "On 8fb0e565e, git grep finds no class CancellableDocument. The main code opens a document for reading in DocumentStore and ReportingDocument, for the check of a new backup. Both stay as they are."
requirements:
  - R1. The document shall be opened, read and closed on one thread of its own, one call after the other.
  - R2. The reader shall get the bytes of the document unchanged and in order, then its end. An exception of an open, a read or a close shall come through as the same object. An opening that gives null shall give null.
  - R3. WHILE a call runs, the reader shall wait for it in steps of 100 ms. IF the user cancelled, THEN each open and each read shall end with an IOException, also while the call goes on, and a close shall not wait.
  - R4. IF a call gives its answer after the cancel, THEN the document shall be closed, and no array of the reader shall change.
  - R5. The thread shall end after the last call of the document.
  - R6. A read shall give the bytes that are there, and shall not wait to fill the array of the reader. A read of the document that gives no byte shall be neither a byte nor the end: the document is asked again. The borders between two reads can differ from those of the document.
forbid:
  - A change to DocumentAccess.kt, AndroidDocuments.kt, DocumentStore.kt, RestoreRun.kt or a file of core
  - A change to context/DESIGN.md or to a frozen path, a new dependency or a new permission
non_goals:
  - "The state of a cancelled check and the deletion of its files: T5-RESTORE-COMMIT"
  - "A cancel of a backup"
acceptance:
  - "A1 [R1][R2][R5][R6] CancellableDocumentTest, a document gives its bytes in order without a wait for more, its end and its exceptions. Its cases are 200,000 bytes, a document that gives three bytes a time and gets requests of mixed sizes (1, then 4), a read of no byte before a byte and before the end, an empty document, no document, and an Exception and an Error of an open, a read and a close (dod)."
  - "A2 [R3][R4][R5] CancellableDocumentTest, after a cancel nobody waits for a call that hangs, and its late answer only closes the document. Its cases are an open, a read and a close that hang. Each wait of the test has a limit, so wrong code fails and does not hang (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the final signatures, and open gives the document itself. Both tests fail, A2 on an assertion or on the limit of a wait."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*"
dod_exit: 0
dod_assert: Every test of the package feature.restore passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a call runs on the thread of the reader, a read waits to fill the array, the rest of a read of the document is lost, a read of no byte is a byte or the end, the end or an exception is lost or gets another type, a byte above 127 is negative (A1); a cancel is seen only before a call, the open, the read or the close waits for the provider, a late answer goes into the array of the reader, a document that opens late stays open, or the thread stays (A2, in the check after each test)
doc_sync: None after merge.
---

# T5-RESTORE-CANCEL-READ

## Deliverable
`CancellableDocument.open(isCancelled) { … }` gives an `InputStream`. No code calls it yet. T5-RESTORE-COMMIT puts it between the document and the check.

## Why
The app that provides the document can leave a call without an answer, for example a cloud app without a connection. Android passes no signal with `ContentResolver.openInputStream` (its call of `openAssetFileDescriptor` has `null` there), and a close from another thread does not free each kind of read. The check holds the lock of the staging folder. So a check that waits for such a call would block each later restore until the process ends.

## Decisions
- **The check never waits for the provider after a cancel, and the reader thread does.** That thread holds bytes of the encrypted document only. It has no access to the staging folder, so a late answer writes nothing.
- **The thread has a buffer of its own.** A late answer goes into it and not into the array of a check that has gone on.
- **The buffer has 64 KiB.** That is about one encrypted chunk of a backup and what a pipe holds. One hand-over between the threads took about 20 µs on the drafting computer (1 GiB in 0.3 to 0.4 s, and nearly no time without the thread). So the thread adds less than half a second for each GiB there. A phone is slower, and its number is not measured.
- **A read never waits to fill the array.** It gives the rest of the last read of the document, or else asks the document once more. So the borders can differ: a document that gives three bytes a time answers requests of 1 and 4 bytes with 1 and 2 here, and with 1 and 3 directly. Core does not depend on the borders, because it reads on until its array is full or the document ends (`readUpTo` in BackupFormat.kt).
- **A read of no byte asks the document again**, with the look at the cancel in between. `InputStream` forbids such an answer, but the provider is another app. Core asks again too when it reads into an array. Between two chunks it reads one byte alone (`hasMore` in BackupCrypto.kt). Without this rule that call would get a byte 0 that is not in the document, and core would call a good backup damaged.
- **One executor with one thread.** The close waits in its queue behind the call that hangs. So a document that opens late is closed, and then the thread ends. The queue also keeps an exception of a late close, which would end the app if it reached the top of a thread.
- **A close waits for its end if nobody cancelled**, so that its exception comes through as before.
- **100 ms** is the longest time that a cancel goes unnoticed while the provider is silent. A call that answers wakes the reader at once.

## Not proven
- A call that hangs keeps its thread, its 64 KiB and possibly one file descriptor until it ends or the process ends. The app sets no upper limit: each check that the user cancels during such a call adds one. Each check needs the password again, so the user adds them one by one by hand.
- No test ran with a document of Android.

## Order
It needs no open card, so it can start beside T5-RESTORE-RUN. T5-RESTORE-COMMIT needs it.

## Drafting evidence
Runs of 2026-12-30 on 8fb0e565e with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A3: both tests of `CancellableDocumentTest` fail on an assertion (`ev/red.txt`).
- GREEN, the prototype: 2 of 2 tests of `CancellableDocumentTest` pass.
- Mutants: 18 of 18 and the stub fail `CancellableDocumentTest` (`ev/mutants.txt`). Two of them, "the thread stays" and "no document keeps the thread", fail in `every thread ends`, which runs after each test.
- Gradle, the DoD command on the prototypes of T5-RESTORE-FILES-REQUEST, T5-RESTORE-RUN, this card and T5-RESTORE-COMMIT: exit code 0 after 155 s, with 11 tests in 3 classes of the package.

## Size estimate
A prototype changes 106 lines by `git diff --numstat`, added/deleted: `CancellableDocument.kt` 49/0, `CancellableDocumentTest.kt` 57/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package `feature.restore` passes.

## Attempt evidence
RED is the test commit 886296ebf, GREEN is 8f6d48d5f, and the repair of the first review decision is ac1b88c28. The base was 0caf1711c. The change has 120 lines: 54 in the class and 66 in the test.
| Item | Proof | Result |
|---|---|---|
| A1 | CancellableDocumentTest, "a document gives its bytes in order without a wait for more, its end and its exceptions" | RED fails on an assertion, GREEN and the repair pass |
| A2 | CancellableDocumentTest, "after a cancel nobody waits for a call that hangs, and its late answer only closes the document" | RED fails on the limit of a wait, GREEN and the repair pass |
| A3 | The `dod_command` on 886296ebf | Exit 1: 4 tests in 2 classes, 2 failed, both of CancellableDocumentTest on assertions |
| F1 of the review | The test of A2 with an answer and a failure directly after the cancel, on the class of GREEN and on the repair | It fails on GREEN in 10 of 10 runs (the open gives the document), and passes on the repair |
| DoD | The `dod_command` on ac1b88c28 | Exit 0: 4 tests in 2 classes, 0 failed, 0 skipped |

The test differs from the prototype in these points:
- The 200,000 bytes repeat after 251 bytes, not after 256. With 256, each block of 64 KiB was equal, and a block that came again passed.
- A read fails also after good bytes, so a failure cannot look like the end.
- Each document has exactly one thread.
- The cancel comes only after the reader has looked at it three more times during the call. So a look only before the call fails each time.
- A call also ends directly after the cancel, before the reader looks again. The test does both inside a look of the reader, so the order is certain.
- After a cancel a read also ends while bytes of the last read are there.
- A read into an empty array gives 0, also at the end, and a second close does nothing.

Guard sweep and mutants, each alone against CancellableDocumentTest, without Gradle: 35 of 35 fail.
- Thread (A1, A2): the open, the read or the close runs on the thread of the reader, or each call can get another thread.
- Bytes (A1): a read fills the array, the rest is lost, the rest or a block comes twice, a byte is negative, a read into an empty array asks the document.
- End and failures (A1): a read of no byte is a byte or the end, the end is an exception, an IOException or a failure after good bytes is the end, an exception or an Error is wrapped, a failure of the close is lost.
- Cancel (A2): it is seen only before a call, only after 40 s, or not while bytes are there. The open, the read or the close waits. An answer or a failure directly after the cancel counts, or the look comes before the question if the call has ended. A close after a cancel throws, and a second close throws.
- Late answer and end (A2, and the check after each test): it goes into the array of the reader, the late document stays open, a close skips the document, the thread stays, no document keeps the thread.

The test class ran 24 times in new processes, four at a time, beside mutants and builds of other lanes: 24 of 24 passed, each in 4 to 9 s.

No verify skill covers the two files: section Coverage of verify-main-screen and of verify-schedule names no file of `feature/restore`.
