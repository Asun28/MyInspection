---
id: T5-BACKUP-ANDROID-DOCUMENT
title: The app writes a backup into a document of Android, and the end of the write means that a local file is on the storage
status: todo
depends_on: [T5-RESTORE-SWAP]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/AndroidDocuments.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/AndroidDocumentsTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-BACKUP-ANDROID-DOCUMENT.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'DocumentAccess\\|openFileDescriptor\\|openOutputStream' on c976b2b44, android: DocumentAccess has test forms and no Android form. DocumentStore closes the document once, before it reads it back. SkeletonScreen.kt holds the only call of openOutputStream, for a demo PDF. No class calls openFileDescriptor."
requirements:
  - R1. The Android form of DocumentAccess shall open a document for writing with the mode that empties it, and for reading, through ContentResolver.
  - R2. WHEN the app closes a written document, the form shall sync it before the close.
  - R3. IF the sync fails for another reason than R4, THEN the close shall fail with that error, and the document shall be closed.
  - R4. IF Android refuses the sync with EINVAL, THEN the form shall close the document without a failure.
  - R5. The form shall pass each block on as one write.
forbid:
  - A deletion or a rename of a document, or a lasting permission for one
  - A change to DocumentStore, to DocumentAccess, to core or to a frozen path
  - A new dependency or a new permission
non_goals:
  - "The picker and the name of the document: the card Action of the plan"
  - "The construction of the form: the card Composition of the plan"
  - "The folder of an automatic backup"
acceptance:
  - "A1 [R2][R5] AndroidDocumentsTest, a document gets each block whole, and is synced once between its last byte and its close - a second close does nothing (dod)."
  - "A2 [R3] AndroidDocumentsTest, a failed sync is the failure of the close, and the document is closed (dod)."
  - "A3 [R1][R4] The mode is `wt`. Of the errors of the sync only EINVAL is no failure (reviewer-verified against the diff)."
  - "A4 StoragePlacesTest passes with one new line in PLACES, for AndroidDocuments, in the group of the data that the user put outside of the app (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the line in PLACES, and a SyncedStream that inherits all of FilterOutputStream. Both tests of A1 and A2 fail on an assertion, and so does A4 while no class opens a document."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: AndroidDocumentsTest and StoragePlacesTest pass, and the other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - each byte goes alone (A1); no sync (A1, A2); the sync comes after the close (A1); a second close syncs again (A1); a failed sync leaves the document open (A2) or is hidden (A2); no code for the line in PLACES (A4)
doc_sync: None after merge.
---

# T5-BACKUP-ANDROID-DOCUMENT

## Deliverable
`AndroidDocuments` in `export/backup`, the Android form of `DocumentAccess`. Nothing constructs it yet.

## Why
- `DocumentBackup` writes and reads through `DocumentAccess`, and no class connects that to Android.
- The app reads the document back to verify it. Without a sync that read can come from the memory of the phone while the USB drive does not have the bytes yet. The user would unplug the drive after `Encrypted backup verified`.

## Decisions
- **The sync is part of the close.** `DocumentStore` closes the document before it reads it back, and it reports a failed close as a failed write. So a full drive that shows only at the sync gets its text, and no other class changes.
- **A refused sync is no failure.** A cloud app can give a pipe, or a file that it plays through `ProxyFileDescriptorCallback`. Both refuse a sync with EINVAL, the second one unless the app wrote `onFsync` (read in the Android sources). As a failure it would stop each backup into such an app. There the read back is the only proof.
- `statSize` does not tell the two apart from a real file: a played file has a size as well.
- The mode is `wt`. Android does not promise that `w` empties a document. `DocumentStore` writes only into an empty document, so the mode takes nothing from the user.
- Only the stream with the sync has a JVM test. The `android.jar` of the tests throws at each call of ContentResolver. The card Composition runs the real calls with a debug probe.
- T3-REPORT-PAGE-SAVE, a draft, plans a class of the same name in `DocumentAccess.kt`. It can use this one and drop its own.

## Not proven
- No device wrote a document. The card Composition writes one on the emulator. The card Action takes the USB drive and a cloud app.
- A drive can report a sync and still keep the bytes in its own memory. No app can see that.

## Order
After T5-RESTORE-SWAP, because both change `StoragePlacesTest.kt`. The code needs no other card. The card Composition of the plan waits for this one.

## Drafting evidence
Runs of 2026-12-29 on 60cf71687 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said. The drafts of T5-BACKUP-RUN-RECORD and T5-RESTORE-SWAP lay under it.
- RED, the stub of A5: 2 of 2 tests of AndroidDocumentsTest failed on an assertion.
- GREEN, the prototype: 2 of 2 passed, with the tests of DocumentStore, ReportingDocument and DocumentBackup, and StoragePlacesTest.
- Mutants: 7 of 7 failed as named, and the unchanged control passed.
- Gradle, one run on the four prototypes from T5-BACKUP-RUN-RECORD to T5-BACKUP-FIRST-FILE: exit code 0. 66 tests of the app and 4 of core passed, and the debug app was built.

## Size estimate
A prototype changes 67 lines by `git diff --numstat`, added/deleted: `AndroidDocuments.kt` 39/0, `AndroidDocumentsTest.kt` 27/0, `StoragePlacesTest.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package and StoragePlacesTest pass.

## Attempt evidence
Runs of 2026-12-29 (UTC) on the base 011625095. The test commit is 96ddc07e6, the code commit f5870d3af.

| Item | Proof | Result |
|---|---|---|
| A1 | `AndroidDocumentsTest`, a document gets each block whole, and is synced once between its last byte and its close | pass |
| A2 | `AndroidDocumentsTest`, a failed sync is the failure of the close, and the document is closed | pass |
| A3 | `AndroidDocuments.openForWrite` passes `wt`, and its sync catches only an `ErrnoException` with EINVAL | for the reviewer; no test runs these lines |
| A4 | `StoragePlacesTest`, with the new line for `AndroidDocuments` | pass |
| A5 | the `dod_command` on 96ddc07e6 | exit code 1; 17 tests, 3 failed, each on an assertion, see below |
| dod | the `dod_command` on f5870d3af | exit code 0; 17 tests in 7 classes, 0 failed, 0 skipped |

The three failures of A5:
- A1: expected `write 2 5, byte, flush, sync, close`, found `byte` six times, `flush, flush, close`.
- A2: expected an `IOException`, but the close completed.
- A4: `line without a place in the code: app/export/backup/AndroidDocuments openFileDescriptor`.

Mutants of `AndroidDocuments.kt` in one Gradle run on f5870d3af. The unchanged copy passed, and the worktree was clean after the run.

| Mutant | Failed test |
|---|---|
| each byte goes alone | A1 |
| no sync | A1 and A2 |
| the sync comes after the close | A1 |
| a second close syncs again | A1 |
| a failed sync leaves the document open | A2 |
| a failed sync is hidden | A2 |
| no code for the line in PLACES: the run of A5 | A4 |

Guard sweep. The change adds three guards.
- `if (isClosed) return`: without it A1 fails, as the table shows.
- `errno != EINVAL`: no test can reach it, because the `android.jar` of the tests throws at each call of `Os`. A3 gives it to the reviewer.
- `?: return null`: `DocumentAccess` lets the form return null, and `DocumentStore` reports that as UNAVAILABLE. No test reaches this line of the form. Kotlin does not compile the constructor call with a nullable document.

Not proven: a real document, on a phone or on the emulator. The card Composition writes one.

Size by `git diff --numstat`, the card file not counted: 67 lines.
