---
id: T3-IMPORT-COMMIT-RECOVERY
title: Discard and marker recovery remove every file of an uncommitted attempt, and keep a committed draft while removing only its attempt files and marker
status: merged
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

## PR summary
### What
New internal `ImportCommitRecovery(db, mediaRoot, markerDir)` with `run`, `discard` and `clearAttempt`, and `ImportRecoveryResult`, in `:core` package `report.importing.commit`, with `ImportCommitRecoveryTest`.
### Why / Intent
Fifth of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). ADR-0007: after a process death before commit the staging is deleted; after the transaction the ordinary draft stays.
### How / Behaviour
`run` reads the marker directory in file-name order.
A `<id>.import.tmp` without `<id>.import` is deleted: publishing starts only after the marker is in place.
A marker that does not parse, holds an unsafe id segment or is not named `<inspectionId>.import` is kept and reported as retained.
For a well-formed marker, `selectImportReceiptByInspection` decides. A receipt means the draft committed: `clearAttempt` deletes the attempt files, the attempt directory and the marker, and keeps the photos and rows.
No receipt: `discard` deletes each named photo, then the attempt files, the attempt directory and the marker.
Each file is deleted through `NoFollowLeafDeletion`. The attempt directory is deleted only when it is an empty plain directory whose real path equals its canonical path under the marker directory, never a link or junction, and only when the marker directory itself is a plain directory. It is deleted by that canonical path, as `NoFollowLeafDeletion` deletes files, never through an alias above the marker directory.
An absent marker directory gives an empty result; a marker directory that cannot be listed makes `run` throw. A marker temporary that cannot be deleted is reported as retained.
The marker is deleted last and only when every earlier deletion succeeded; otherwise it stays for the next run and is reported as retained.
### System impact
One new source file and one new test file. No database write and no change to staging, the draft writer or the shared fixture. Nothing calls the recovery yet; T3-IMPORT-COMMIT-COMMITTER does.
### Security
Recovery deletes only the files a marker names or its attempt directory holds, and never through a parent alias.
### Tests and review
Five tests on real SQLite and real temporary directories through `ImportCommitFixture`, `ImportMediaStaging` and `ImportDraftWriter`. The three card mutants and the guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. Exclusive access to the marker directory is T3-IMPORT-COMMIT-LOCK; recovery assumes no commit runs at the same time.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-RECOVERY.
### Docs
No document changes. The plan defers ADR-0007 and the other documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `an attempt interrupted at the marker, during staging or after staging loses every file and is reported as discarded`: three states in turn - the marker with `<photo>.src` in `<id>.parts`, the marker with a staged `<photo>.jpg-1.tmp`, and a full `ImportMediaStaging` stage with the published photo. After each, `run` returns `discarded = [id]`, the marker directory is empty and the media root holds no file | pass |
| A2 | `a committed attempt keeps its draft and photo and loses only its attempt files and marker`: stage, `ImportDraftWriter.write` with the marker ids, then the marker and a leftover `<photo>.src`. The photo keeps the fixture bytes, `run` returns `committed = [id]`, the inspection is `DRAFT` and the marker directory is empty | pass |
| A3 | `a lone marker temporary is deleted, and a renamed or torn marker is retained with its files`: a lone `<uuid>.import.tmp` is deleted; `other.import` (renamed) and four torn markers (cut short, another header, an upper-case digest, the photo id `../escape`) are returned as retained and stay, with `other.import.tmp` beside its marker; a temporary `zz.import.tmp` that is a directory cannot be deleted and is returned as retained; the photo still exists | pass |
| R1 marker last | `a discard that cannot delete a named photo or the attempt directory keeps the marker and reports it as retained`: an attempt directory that is a regular file, and a photo path that is a directory; each time `run` returns `retained = [<id>.import]` and the marker stays | pass |
| Marker directory | `an absent marker directory is empty, one that is not a directory throws, an aliased one keeps its files, and one below an alias is recovered`: an absent directory gives an empty result; a regular file in its place makes `run` throw `NotDirectoryException`; a marker directory that is a junction (Windows, `mklink /J`; a symbolic link elsewhere) to a directory with the marker and an empty `<id>.parts` gives `retained = [<id>.import]`, and both entries stay in the referent; the same plain directory reached through a junction above it gives `discarded = [id]` and ends empty | pass |
| A4 | RED on base 733e4d11: DoD exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.report.importing.commit.ImportCommitRecoveryTest](--tests filter)` | pass |
| DoD | Exit 0; `TEST-...ImportCommitRecoveryTest.xml` reports `tests="5" skipped="0" failures="0" errors="0"` | pass |
| Size | 145 added lines, 0 deleted, outside this card file: `ImportCommitRecovery.kt` 59, `ImportCommitRecoveryTest.kt` 86. Budget 145 | pass |
| Hygiene | Each mutant ran alone under the DoD on the code of the second repair; the source was restored and its SHA-256 compared after the batch (match). A certain-kill mutant failed A1 first. Receipt lookup skipped: A2 test fails (the photo is discarded). Marker deleted without the attempt files and directory: A1, A2 and R1 marker-last tests fail. File-name check dropped: A3 test fails (`other.import` is discarded) | pass |
| Guards | Temporary deleted beside its marker: A3 test fails. Refused temporary deletion not reported: A3 test fails. Marker-directory plainness check dropped: marker-directory test fails (the referent `<id>.parts` is deleted). Unlistable marker directory read as empty: marker-directory test fails. Every name parsed as a marker: all five tests fail. Unparsed marker not reported: A3 test fails. Failed clear reported as discarded: R1 marker-last and marker-directory tests fail. Photo result ignored: R1 marker-last test fails. Directory result ignored: R1 marker-last test fails. Directory-type check dropped: R1 marker-last test fails (the regular file is deleted). Absent directory counted as a failure: A1 test fails. Size, header, digest and safe-id checks each dropped: A3 test fails. Equivalent: the attempt-file result (a file that stays keeps the directory non-empty, so its deletion fails) and the catch around the directory deletion (the attempt-file result already stops before a non-empty directory), and the deletion by the canonical path in place of the lexical one (after the real-path check both name the same entry; only a concurrent alias change tells them apart). Not covered: the link, junction and real-path checks of the attempt directory itself; a junction test for them does not fit the 145-line budget | pass |
| R3 decision 1 | Block, three findings, all repaired. F1 (deletion through an aliased marker directory): the attempt directory is deleted only when the marker directory itself is a plain directory; the marker-directory test proves a junction referent keeps its empty `<id>.parts`, and the mutant without the check fails it. F2 (unlistable marker directory read as empty): only an absent directory is empty; a directory that cannot be listed makes `run` throw. F3 (ignored temporary deletion): a temporary that cannot be deleted is reported as retained (A3, `zz.import.tmp`) | repaired |
| R3 decision 2 | Block, F1 re-raised for an alias above the marker directory. Repaired: the empty attempt directory is deleted by its canonical path (the real path of the marker directory plus its name), as `NoFollowLeafDeletion` does, after the check that the real path of the attempt directory equals it. The marker-directory test adds a plain marker directory below a junction, which recovers to `discarded`. A test cannot tell the canonical from the lexical deletion: both remove the same directory entry | repaired |
