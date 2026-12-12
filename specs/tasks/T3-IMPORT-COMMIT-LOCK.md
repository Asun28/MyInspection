---
id: T3-IMPORT-COMMIT-LOCK
title: One exclusive lock serialises every commit and recovery that shares a marker directory, so recovery never removes a live attempt
status: merged
depends_on: [T3-IMPORT-COMMIT-COMMITTER]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitter.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitLockTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-LOCK.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportCommitter.commit or ImportCommitter.recover runs, the committer shall hold a non-blocking exclusive FileLock on <markerDir>.lock, beside the marker directory, from before its probe transaction until the call returns or throws.
  - R2. IF that lock is held by another committer instance or another process, THEN commit and recover shall throw ImportCommitBusy and read, write and delete nothing else.
  - R3. WHEN <markerDir>.lock or its parent directory is absent, the committer shall create it before it takes the lock.
  - R4. IF another committer of this process holds that lock, THEN commit and recover shall throw ImportCommitBusy before they open a channel on <markerDir>.lock.
  - R5. WHILE commit holds the lock, the committer shall resolve earlier attempts through the private recovery path that recover also runs, without a second request for the lock.
  - R6. The committer shall keep every behaviour that ImportCommitterTest pins, including the IllegalStateException refusal of an enclosing transaction.
forbid:
  - Any change to staging, recovery, writer or plan files, or to ImportCommitterTest.kt; any change to a .sq or .sqm file (frozen)
  - A blocking wait for the lock
non_goals:
  - Locking between this committer and other photo pipelines, which never touch the marker directory
  - Two paths to one marker directory (an alias); each path gets its own claim and lock file, so the caller uses one path
  - A link or a non-file at <markerDir>.lock; the open fails and commit and recover throw that IOException before any other access, untested
acceptance:
  - "A1 [R1, R2, R4] ImportCommitLockTest on real SQLite and real temporary directories - while committer A is paused in its afterStage seam and again in its beforeReceipt seam, a second instance B, whose beforeLockOpen seam fails the test, throws ImportCommitBusy from recover and from commit of the same plan; at each pause the files under the test root, which include A's marker, published photo and lock file, are the same before and after B's calls; A then returns Committed (dod). Supports old A2, clause - recovery removes unpublished media (only of an attempt that is not live)."
  - "A2 [R1, R3] After A returns, a new committer's recover returns an empty ImportRecoveryResult, and the only files under the test root are A's photo and <markerDir>.lock, whose parent directory was absent before the first call (dod)."
  - "A3 [R1] After commit throws the IOException of a throwing afterStage seam, a new committer's recover returns an empty result; after recover throws IllegalStateException inside an enclosing transaction, a new committer's commit returns Committed (dod)."
  - "A4 [R2] A second JVM process that ImportCommitLockTest starts holds <markerDir>.lock and prints locked within 30 seconds; meanwhile recover and commit throw ImportCommitBusy and the lock file is the only file under the test root; after that process exits 0, a commit returns Committed (dod)."
  - "A5 [R2] The same holder in a silent mode, which prints nothing and ignores its closed input for 60 seconds, gets a null first line after 2 seconds, is killed, is not alive afterwards, and the test ends within 20 seconds (dod)."
  - "A6 [R5, R6] ImportCommitterTest passes unchanged, among its cases the removal of an abandoned attempt before a commit returns Committed and the refusal of an enclosing transaction by commit and recover (dod)."
  - "A7 RED first - with ImportCommitLockTest added, and only ImportCommitBusy and an unused beforeLockOpen parameter declared in the base ImportCommitter.kt, the DoD exits 1 because the race test of A1 and the process test of A4 fail on assertions; the exit code and the failing tests are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitLockTest" --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
dod_exit: 0
dod_assert: ImportCommitLockTest and ImportCommitterTest pass on real SQLite and temporary directories - a second committer of the test process gets ImportCommitBusy from recover and commit while the first is paused after staging and before its receipt, opens no lock channel and changes no file; the first then commits; the lock is free after a normal return and after commit or recover throws; a lock held by a second JVM process refuses both calls until that process exits, and a silent holder process is given up on after 2 seconds and killed; the lock file sits beside the marker directory; the eight ImportCommitterTest cases still pass. With only ImportCommitBusy and the seam parameter declared on base, it exits 1 on the race and process tests.
review_gate: codex {verdict:pass}
budget: 178
hygiene: R4 mutants, each must fail a named test of ImportCommitLockTest (the race test holds A1 and A2, the release test A3, the process test A4) - M1 take the lock in commit but not in recover (race test - B's recover returns and discards A's attempt; process test); M2 release the claim and the lock after afterStage, before the writer (race test, beforeReceipt pause - B opens the lock file); M3 take the claim and the lock after the probe transaction (race test, beforeReceipt pause - B's probe throws IllegalStateException); M4 release the claim and the lock only on a normal return (release and process tests; ImportCommitterTest enclosing-transaction case); M5 commit calls the public recover under its own lock (all three tests; seven ImportCommitterTest cases); M6 the lock file inside the marker directory (race and process tests; seven ImportCommitterTest cases); M7 ignore a null tryLock result (process test - recover returns while the other process holds the lock); M8 refuse a second committer of this process by a second channel's OverlappingFileLockException instead of the claim (race test - B's beforeLockOpen seam fails)
---

# T3-IMPORT-COMMIT-LOCK

## Deliverable
`ImportCommitter.commit` and `recover` hold one exclusive lock on `<markerDir>.lock`, and a second committer, in this
process or another, gets the new `ImportCommitBusy`. New `ImportCommitLockTest`; the DoD also runs the unchanged
`ImportCommitterTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
Recovery treats a marker with no receipt as abandoned. Without exclusion, a second committer's recovery can delete the
photos of an attempt that is still running, and that attempt then commits rows that name missing files.

## Design notes
- `recover()` and `commit()` each run one private `locked { }` helper. It first adds the normalised lock path to a
  claim set of this process (a `ConcurrentHashMap` key set in a companion object); a path already there throws
  `ImportCommitBusy`. It then creates the parent directory, calls the internal `beforeLockOpen` seam (default empty),
  opens the file with CREATE and WRITE without following a link, and calls `tryLock()`. A null result means another
  process holds the lock and throws `ImportCommitBusy`. Then the closed probe transaction runs unchanged, then the body.
  `use` closes the channel, which releases the lock; a `finally` then removes the claim.
- Why the claim: the FileLock javadoc says that on some systems, closing any channel of a file releases every lock
  this JVM holds on that file. It cannot release a lock that another process holds. A second committer of this
  process therefore never opens a channel while the first holds the lock (R4, M8). An alias path would open one; it is
  a non-goal.
- `commit` keeps its body as a private `commitLocked`, which calls `ImportCommitRecovery.run()` directly. A call to the
  public `recover()` there would meet its own claim and throw `ImportCommitBusy` (M5).
- The claim and the lock come before the probe (docs/LESSONS.md, 2026-12-12, closed probe transaction), so a busy
  committer touches no database. At the beforeReceipt pause, B's probe would run inside A's draft transaction: a B
  that reached it would throw IllegalStateException, not ImportCommitBusy (M3). A B that passed a released claim
  would reach the beforeLockOpen seam, which fails the test (M2).
- The A4 and A5 tests share one helper. It starts `<java.home>/bin/java -cp <java.class.path> ImportCommitLockHolder
  <lock path> <mode>` with ProcessBuilder. `ImportCommitLockHolder` is a test-source object. In hold mode it opens the
  file, calls `tryLock()`, prints `locked` or `busy`, and holds the lock until its standard input closes. In silent
  mode it prints nothing and sleeps 60 seconds. The helper reads the first line on a `CompletableFuture` with
  `completeOnTimeout(null, n seconds)`. In `finally` it closes the holder's input, and a nested `finally` waits n
  seconds, then calls `destroyForcibly()` and waits n seconds again. Every wait is bounded: n is 30 for A4 and 2 for A5.
- `ImportCommitBusy` is an `IOException`, as `PendingPhotoLease` reports a locked marker. A busy result is a retryable
  condition for the caller (T3-REPORT-IMPORT-UI); the committer never waits.
- New comments and messages are in English.

## Size estimate
Measured pre-run sketch of 2026-12-12 on master 459024f5 (`git diff --numstat`, `wc -l`): `ImportCommitter.kt` 40
added and 10 deleted; `ImportCommitLockTest.kt` 92 lines; `ImportCommitterTest.kt` unchanged. Total 142; budget 178,
125% of the sketch. The sketch passes the DoD (4 and 8 tests) in a clone of master. With only `ImportCommitBusy` and
the seam parameter declared on base, the race and process tests fail; each hygiene mutant fails the tests it names.
Owner exceptions of 2026-12-12 (UTC), before the run, in orchestrator session aidlc-7a: "Keep cross-process
(Recommended)" keeps R2, which adds the second-JVM test and the in-process claim set; "Allow 160 (Recommended)" for
that sketch of 127 lines; then "Allow 178 (Recommended)" after the bounded holder waits and A5 that Codex required.
All three answers exceed the 150-line card cap of plan section 1 with the owner's approval.
The card text is registered on base before the run; its PR summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitLockTest" --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
`ImportCommitter.commit` and `recover` now hold one exclusive lock on `<markerDir>.lock`. A second committer gets the new `ImportCommitBusy`. New `ImportCommitLockTest`.
### Why / Intent
Seventh of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). Without the lock, a second committer's recovery can delete the photos of a live attempt.
### How / Behaviour
Each call first adds the lock path to a claim set of this process. A path already claimed throws `ImportCommitBusy` before any channel opens.
The committer then creates the parent directory, opens the lock file without following a link and calls `tryLock()`. A null result throws `ImportCommitBusy`.
The probe transaction and the body run under the lock. Closing the channel releases the lock, and a `finally` removes the claim.
`commit` resolves earlier attempts through the private recovery path, so it never asks for the lock twice.
### System impact
One changed source file and one new test file. No schema change and no change to staging, recovery, the writer or the plan. Nothing calls the committer yet.
### Security
The lock file opens with `NOFOLLOW_LINKS`. A busy committer reads, writes and deletes nothing else. The committer never waits for the lock.
### Tests and review
Four new tests on real SQLite and real temporary directories, one with a second JVM process. The eight `ImportCommitterTest` cases pass unchanged. Mutants M1 to M8 each fail their named tests. R3 review is by Codex.
### Risk
Low. Two paths to one marker directory get two locks; the card names this as a non-goal, and the caller uses one path.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-LOCK.
### Docs
No document changes. The plan defers ADR-0007 and the other documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a second committer gets ImportCommitBusy and changes no file while the first is paused after staging and before its receipt`: at the afterStage and beforeReceipt pauses of committer A, committer B (its beforeLockOpen seam fails the test) throws `ImportCommitBusy` from `recover` and from `commit`; each of the four file lists holds A's marker, photo and `state/report-import.lock`, and the lists before and after B's calls are equal; A returns `Committed` | pass |
| A2 | Same test: `state` does not exist before the first call; after A returns, a new committer's `recover` returns `ImportRecoveryResult()` and the files under the root are exactly A's photo and `state/report-import.lock` | pass |
| A3 | `the lock is free again after commit or recover throws`: commit with a throwing afterStage seam throws `IOException("after stage")`, then a new `recover` returns an empty result; `recover` inside `db.transaction` throws `IllegalStateException`, then a new `commit` returns `Committed` | pass |
| A4 | `a lock held by another process refuses recover and commit until that process exits`: `ImportCommitLockHolder` in a second JVM prints `locked` (30-second bound); `recover` and `commit` throw `ImportCommitBusy`; the only file under the root is the lock file; the holder exits 0 after its input closes; then `commit` returns `Committed` | pass |
| A5 | `a silent holder process is given up on after 2 seconds and killed`: the first line is null, the holder is not alive afterwards, the test ends in under 20 seconds (4.07 s measured) | pass |
| A6 | The eight `ImportCommitterTest` cases pass unchanged (file not in the diff), among them the abandoned-attempt case and the enclosing-transaction refusal | pass |
| A7 | RED at fec5b751 (the new test plus only `ImportCommitBusy` and an unused `beforeLockOpen` parameter on base 24c52b0d): DoD exit 1, `12 tests completed, 2 failed`. The race test and the process test fail on `Expected an exception of class ...ImportCommitBusy to be thrown, but was completed successfully with the result: <ImportRecoveryResult...`; the release and silent tests pass | pass |
| DoD | Exit 0 at 779aafff; `TEST-...ImportCommitLockTest.xml` tests=4 failures=0 errors=0 skipped=0, `TEST-...ImportCommitterTest.xml` tests=8 failures=0 errors=0 skipped=0; no `ImportCommitLockHolder` java process left after any run | pass |
| Size | 156 changed lines outside this card file (`git diff --numstat 24c52b0d`): `ImportCommitter.kt` 47 added and 10 deleted, `ImportCommitLockTest.kt` 99 added. Budget 178 | pass |
| Hygiene | Each mutant ran alone under the DoD on 779aafff; the source was restored and its SHA-256 matched after each run. M1: race and process tests fail (B's `recover` returns). M2: race test fails (B reaches the failing beforeLockOpen seam). M3: race test fails (B throws `IllegalStateException`). M4: release and process tests fail, and the `ImportCommitterTest` enclosing-transaction case. M5: all three tests and seven `ImportCommitterTest` cases fail. M6: race and process tests and seven `ImportCommitterTest` cases fail. M7: process test fails (`recover` returns). M8: race test fails (B reaches the beforeLockOpen seam) | pass |
| Guards | Claim check: M8. Null `tryLock` result: M7. Claim removal and channel close in `finally`/`use`: M4. Lock path beside the marker directory: M6. Parent directory creation removed: race and release tests fail. Not covered: `NOFOLLOW_LINKS` removed passes the DoD (equivalent for these tests; a link at the lock path is a non-goal, untested) | pass |
