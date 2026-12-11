---
id: T3-IMPORT-COMMIT-RECOVERY
title: Discard and marker recovery remove every file of an uncommitted attempt, and keep a committed draft while removing only its attempt files and marker
status: todo
depends_on: [T3-IMPORT-COMMIT-DRAFT-TX, T3-IMPORT-COMMIT-STAGING]
parallelizable_with: [T3-IMPORT-COMMIT-HISTORY]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitRecovery.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitRecoveryTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-RECOVERY.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN discard runs for a marker, the recovery shall delete each named photo and each regular file in the attempt directory through NoFollowLeafDeletion, then the attempt directory only if it is an empty plain directory (no link or junction), and shall delete the marker last, only if every earlier deletion succeeded.
  - R2. WHEN ImportCommitRecovery.run finds a well-formed marker whose inspection has no import receipt, the recovery shall discard that attempt and report the inspection id as discarded.
  - R3. WHEN the recovery finds a marker whose inspection has an import receipt, the recovery shall delete only the attempt directory and the marker, keep every photo file and row, and report the inspection id as committed.
  - R4. WHEN the recovery finds a marker temporary <id>.import.tmp with no <id>.import, the recovery shall delete it.
  - R5. IF a marker does not parse, has an unsafe id segment, or its file name differs from its inspection id, THEN the recovery shall keep the marker and every file it names and shall report the marker as retained.
forbid:
  - Any database write; any change to a .sq or .sqm file (frozen)
  - Deleting a file that the marker does not name or own, or a file through a parent alias
non_goals:
  - When the app runs recovery (T3-REPORT-IMPORT-UI A5); exclusive access to the marker directory (T3-IMPORT-COMMIT-LOCK)
acceptance:
  - "A1 [R1, R2] ImportCommitRecoveryTest on real SQLite and real temporary directories - three process deaths before commit are each recovered to empty media and marker directories with the inspection reported as discarded: after the marker with a source scratch in the attempt directory, after a staged temporary in the attempt directory, and after a full stage with a published photo (dod). Old A2, clause - process interruption before commit; recovery removes unpublished media."
  - "A2 [R3] After a stage and an ImportDraftWriter write with the marker ids, plus a leftover file in the attempt directory (a process death after commit, before cleanup), run reports the inspection as committed, the photo keeps its bytes, the inspection is still DRAFT and the marker directory is empty (dod). Old A2, clause - failure after commit preserves the complete draft and clears only its marker."
  - "A3 [R4, R5] A lone <id>.import.tmp is deleted; a marker renamed to other.import and a torn marker with an unsafe id are reported as retained, and the renamed marker and its photo file still exist (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches ImportCommitRecoveryTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitRecoveryTest"
dod_exit: 0
dod_assert: ImportCommitRecoveryTest passes on real SQLite and temporary directories - an attempt interrupted at the marker, during staging or after staging loses every file, a committed attempt loses only its attempt files and marker while the draft and its photo stay, a lone marker temporary is deleted, and a malformed or renamed marker stays with its files. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 145
hygiene: R4 mutants, each must fail a named test - skip the receipt lookup, so a committed attempt is discarded (A2 photo bytes); delete the marker without the attempt directory files (A1 scratch row); drop the file-name check (A3 renamed row)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-RECOVERY

## Deliverable
New internal `ImportCommitRecovery(db, mediaRoot, markerDir)` (with `discard` and `clearAttempt`) and `ImportRecoveryResult` in
`core/report/importing/commit/ImportCommitRecovery.kt`, with `ImportCommitRecoveryTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
ADR-0007: after a process death before commit the staging is deleted; after the atomic transaction the marker is
verified and the ordinary draft stays.

## Design notes
- The receipt decides: `selectImportReceiptByInspection(marker.inspectionId)`. The receipt is written last in the draft
  transaction, so a receipt means the whole draft committed.
- Order of deletion: photos, attempt directory files, attempt directory, marker. `NoFollowLeafDeletion` deletes regular
  files only, so the directory has its own check: read its attributes with `NOFOLLOW_LINKS`, require a directory that is
  not a link or other entry and whose real path equals its path, then a non-recursive `Files.deleteIfExists`. A
  non-empty directory or an alias returns false and keeps the marker. The marker is last, so a failed run
  leaves it for the next run (file ownership: T3-IMPORT-COMMIT-STAGING, Design notes).
- A lone marker temporary means no photo was published: publishing starts only after the marker is in place.
- Parsing: header `MYINSPECTION-IMPORT-MARKER-1`, then property id, inspection id, source SHA-256 (64 lowercase hex),
  then photo ids. Every id must pass `PathSegments.isSafe`; the file name must be `<inspectionId>.import`.
- The interrupted states of A1 and A2 are written by the test in the documented layout (marker lines, attempt
  directory files, published photo), as a process death would leave them.
- Markers are handled in file-name order so the result is deterministic.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportCommitRecovery.kt` 63 lines with discard, the
attempt directory, the empty-directory check and the marker temporary; `ImportCommitRecoveryTest.kt` 52 lines with the
three interrupted states. Total 115; budget 145. The card text is registered on base before the run; its PR summary
and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitRecoveryTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
