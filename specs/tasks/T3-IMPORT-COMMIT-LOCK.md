---
id: T3-IMPORT-COMMIT-LOCK
title: One exclusive lock serialises every commit and recovery that shares a marker directory, so recovery never removes a live attempt
status: todo
depends_on: [T3-IMPORT-COMMIT-COMMITTER]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitter.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitLockTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-LOCK.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportCommitter.commit or ImportCommitter.recover runs, the committer shall hold a non-blocking exclusive FileLock on <markerDir>.lock, beside the marker directory, from before its first file or database access until it returns or throws.
  - R2. IF that lock is held by another committer instance or another process, THEN commit and recover shall throw ImportCommitBusy and shall read, write and delete nothing else.
forbid:
  - Any change to staging, recovery, writer or plan files; any change to a .sq or .sqm file (frozen)
  - A blocking wait for the lock
non_goals:
  - Locking between this committer and other photo pipelines, which never touch the marker directory
acceptance:
  - "A1 [R1, R2] ImportCommitLockTest on real SQLite and real temporary directories - while committer A is paused in its afterStage seam, a second committer instance B on the same directories throws ImportCommitBusy from recover and from commit of another plan; A's marker, attempt files and published photo are unchanged at that moment; A then returns Committed and its draft's photo file exists (dod). Supports old A2, clause - recovery removes unpublished media (only of an attempt that is not live)."
  - "A2 [R1] After A returns, a new committer's recover returns an empty result; the lock file is outside the marker directory, so the marker directory is empty after each commit (dod)."
  - "A3 RED first - on base the DoD exits 1 because no test matches ImportCommitLockTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitLockTest"
dod_exit: 0
dod_assert: ImportCommitLockTest passes on real SQLite and temporary directories - a second committer cannot recover or commit while the first holds the lock, the paused attempt keeps every file and then commits, and the lock is free afterwards. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 80
hygiene: R4 mutants, each must fail a named test - take the lock in commit but not in recover (A1 recover row); release the lock before the writer runs (A1 commit row, the draft photo is removed by B or B commits)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-LOCK

## Deliverable
`ImportCommitter` takes an exclusive lock on `<markerDir>.lock` in `commit` and `recover`; new `ImportCommitBusy`. New
`ImportCommitLockTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
Recovery treats a marker with no receipt as abandoned. Without exclusion, a second committer's recovery can delete the
photos of an attempt that is still running, and that attempt then commits rows that name missing files.

## Design notes
- The same pattern as `PendingPhotoLease`: `FileChannel.tryLock()`; a null result or `OverlappingFileLockException`
  (another channel in the same JVM) means busy. The channel and lock close in `finally`.
- The lock file sits beside the marker directory, so recovery never lists it and the marker directory stays empty
  after a commit.
- A busy result is a retryable condition for the caller (T3-REPORT-IMPORT-UI); the committer never waits.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportCommitter.kt` 18 added and 3 deleted;
`ImportCommitLockTest.kt` 39 lines. Total 60; budget 80. The card text is registered on base before the run; its PR
summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitLockTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
