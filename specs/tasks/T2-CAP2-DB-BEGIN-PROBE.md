---
id: T2-CAP2-DB-BEGIN-PROBE
title: A debug probe shows what the next database writes keep after a transaction that could not start
status: todo
depends_on: [T2-CAP2-UI-REVIEW-FINISH, T5-BACKUP-FIRST-FILE]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TransactionProbe.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/composition/TransactionProbeTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T2-CAP2-DB-BEGIN-PROBE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'currentTransaction\\|noEnclosing\\|afterRollback' 6d31515d8 -- android/app (2027-01-01) has no line. So no probe and no test of the app runs a write after a BEGIN that failed."
requirements:
  - R1. WHEN TemplateAssetProbeActivity starts with the extra transaction=true, it shall run the steps of section Terms once, off the UI thread, and log one TRANSACTION-PROBE line with the result and each observation. Without the extra it shall do what it does now.
  - R2. Driver A shall try its first transaction while driver B holds the write lock. X, Y and Z shall then run on the same thread and on the same open driver A, also when A still has a current transaction.
  - R3. IF a trace is not complete, THEN the result shall be INCOMPLETE. IF a complete trace differs from the clean trace in one value or more, THEN the result shall be DIRTY. Only the clean trace shall give CLEAN.
  - R4. WHEN the steps end or throw, the probe shall close each driver that it opened and delete only the database probe-transaction.db with its side files. IF one of these files stays, THEN the result shall be INCOMPLETE.
forbid:
  - A change under android/app/src/main or android/core, to a manifest or to the template mode of the probe, or a new dependency
  - A sleep, a latch, a retry or a second thread for A or B in the probe
  - A change to the steps, to the clean trace or to the driver because the fault does not show on the emulator
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK inside a checkout, a worktree or a _local folder. The ignored Gradle output is allowed
non_goals:
  - "The repair of the driver: T2-CAP2-DB-BEGIN-GUARD"
  - "The run on a physical phone. It stays with the owner, and issues 907 and 947 stay open"
acceptance:
  - "A1 [R3] TransactionProbeTest - the clean trace gives CLEAN. A complete trace with one changed value gives DIRTY: a current transaction, a missing or a second hook of X, Y or Z, a row X or Y that stayed, a row Z that is missing, another end, or 0 or 2 notices (dod)."
  - "A2 [R3] TransactionProbeTest - a trace without the lock error, with an entered body of the first transaction (an insert that returned or a hook that ran), without row B, or without the insert of X or of Y gives INCOMPLETE, also when another value is wrong (dod)."
  - "A3 [R4] StoragePlacesTest passes (dod)."
  - "A4 [R1][R2][R4] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output, and the three lines of the dirty baseline (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds TransactionProbeTest and the two data classes with a result() that always gives CLEAN. Both tests of TransactionProbeTest fail on their assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.TransactionProbeTest" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass, lint reports no error and the debug app is built. The run starts no device, A4 covers that. With the test commit of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants of result(), each must fail a named test. A1 - a dirty trace passes; the current transaction after the failed BEGIN, the notices or the rows are not compared. A2 - an incomplete trace gets another result; one of the five conditions of a complete trace, or the hook part of (2), is dropped
doc_sync: None after merge.
---

# T2-CAP2-DB-BEGIN-PROBE

## Deliverable
A second mode of the debug template probe, and its result on the emulator with the driver of today.

## Why
SQLDelight 2.3.2 keeps the new transaction for the thread before it sends BEGIN. When BEGIN throws, that entry stays. By its source, the next write on the thread then runs without a transaction, and its rollback undoes nothing (issues 907 and 947). No run on Android has shown the rows. T2-CAP2-DB-BEGIN-GUARD repairs the driver and needs this result before and after.

## Terms
A and B are two drivers of `appDatabaseDriver` on one database file of the probe. All steps run one after the other on one background thread.

| Step | What runs |
|---|---|
| open | A and B each read once, so both are open |
| begin | B starts a transaction and inserts row B. Inside it, A tries a transaction that inserts row A. Then B commits |
| X | A inserts row X and calls `rollback("REJECTED")` |
| Y | A inserts row Y and throws an object of the probe, the sentinel |
| Z | A inserts row Z with `noEnclosing = true` and commits |
| read | A and B close. A new driver reads the ids of all rows |

The steps begin, X, Y and Z each record four values of A:
- `end`: the returned value, `SENTINEL` when the same object came back, or else the class of the exception.
- `inserts`: how many inserts returned.
- `hooks`: each commit hook and rollback hook that ran.
- `current`: whether A has a current transaction directly after the step.

`notices` counts the calls of one query listener of A, which is added after begin. `rows` holds the ids of the last read.

- **Complete trace**: all five hold. (1) begin has `end=SQLiteDatabaseLockedException`. (2) begin has `inserts=0` and no hook, so its body did not start. (3) Row B is in `rows`. (4) X has `inserts=1`. (5) Y has `inserts=1`. Z has no part in this: a refused Z is a result.
- **Incomplete run**: a start whose line says `INCOMPLETE`, or that logs no line within 60 seconds. It is no evidence for the fault and none against it.
- **Clean trace**: the one trace with exactly the values of this table, `notices=1` and `rows=[B, Z]`.

| Step | end | inserts | hooks | current |
|---|---|---|---|---|
| begin | SQLiteDatabaseLockedException | 0 | none | false |
| X | REJECTED | 1 | rollback, once | false |
| Y | SENTINEL | 1 | rollback, once | false |
| Z | DONE | 1 | commit, once | false |

- **Dirty trace**: a complete trace that differs from the clean trace in at least one value.
- **Dirty baseline**: a dirty trace with `current=true` in begin, from the candidate APK of this card. That APK has the driver of today.

Side files are the files in the databases folder whose names begin with `probe-transaction.db`. The empty lock file `probe-transaction.db.lck` that androidx makes in the cache folder is not one of them, and it may stay.

## Decisions
- **One thread for A and B.** Each driver keeps its own current transaction. So A can try inside the transaction of B, and B holds the lock until A is back. No step waits for another thread, so nothing can hang. Only Android waits, for its own limit of a locked database.
- **The mode is an extra of TemplateAssetProbeActivity.** That activity needs the permission DUMP, so no manifest changes.
- **The probe goes on after `current=true`.** The steps after it are the measurement.
- **The probe does not print the journal mode.** The template mode prints it, from the same `appDatabaseDriver`.
- **StoragePlacesTest.kt is allowed, and the prototype does not change it.** The probe uses `appDatabaseDriver`, `deleteDatabase` and `databaseList`, which need no line in PLACES. IF the code asks for `getDatabasePath`, THEN its class gets a line there.
- **The DoD runs lint.** CI runs it too, and it found a call above the minimum API 26 in the probe of T5-BACKUP-FIRST-FILE only after the push. The prototype has no such call.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call. Hold the emulator lock from the install to the last row.
Before: record the sha256 of the APK and `getprop ro.build.version.sdk`, then `run-as nz.myinspection.app ls databases`.
One start: `am force-stop nz.myinspection.app`, `logcat -c`, `am start -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity --ez transaction true`. Wait at most 60 seconds for the TRANSACTION-PROBE line.
Repeat the start until three runs have a complete trace, at most five starts in all. Record the line of each start.

| Row | Met when |
|---|---|
| complete | Three runs have a complete trace |
| dirty baseline | Each of these three lines begins with `DIRTY` and has `current=true` in `begin` |
| measurement | Attempt evidence names `end`, `inserts`, `hooks` and `current` of X, Y and Z, `notices` and `rows` for each of the three lines. Each value is a result, and none of them stops the lane |
| no crash | logcat of each start has no `FATAL EXCEPTION` of nz.myinspection.app |
| own files | After the last start, `ls databases` shows no name that begins with `probe-transaction.db`, and each name from before is there |
| template mode | A start without the extra logs `TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true_journal=truncate_sync=2` |

Expected from the source of 2.3.2, not a condition: X ends with `RollbackException` and `inserts=1`, Y with `SENTINEL` and `inserts=1`, Z with `IllegalStateException` and `inserts=0`. No hook runs, `current` is true after each step, `notices=0` and `rows=[B, X, Y]`.

The lane stops, reports the lines and changes nothing in the probe:
- IF a complete trace gives `CLEAN`, because the fault does not show.
- IF a complete trace gives `DIRTY` with `current=false` in `begin`, because that is another fault.
- IF five starts give fewer than three complete traces.

## Not proven
- One emulator with API 35. The run on a physical phone stays with the owner.
- A BEGIN that fails for another reason than a lock, and an open that fails.
- The loss of a rollback in a real save, such as the one of `PhotoRunSave`.

## Order
After T5-BACKUP-FIRST-FILE, which changes `StoragePlacesTest.kt`. It changes no page file, so it runs beside the page cards. T2-CAP2-DB-BEGIN-GUARD follows and runs the same probe without a change.
The pull request says "Part of #947". It closes no issue.

## Drafting evidence
Runs of 2027-01-01 on 6d31515d8, the branch of T5-BACKUP-FIRST-FILE, with the prototype. No device ran the probe.
- The `dod_command` in a scratch worktree: exit code 0. TransactionProbeTest and StoragePlacesTest pass, lint reports no error and nothing in the files of this card, and the debug app was built.
- RED: with a `result()` that always gives CLEAN, both tests of TransactionProbeTest fail on their assertion. 11 mutants of `hygiene`: each fails one. These runs were without Gradle.
- The steps also ran on a database driver of the JVM with `BEGIN IMMEDIATE`. In the order of 2.3.2 the result was DIRTY with the expected values above. With the entry removed after a failed BEGIN it was CLEAN. Without the lock it was INCOMPLETE. This is no evidence for Android.

## Size estimate
A prototype changes 99 lines by `git diff --numstat`, added/deleted: `TransactionProbe.kt` 69/0, `TransactionProbeTest.kt` 29/0, `TemplateAssetProbeActivity.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and TransactionProbeTest and StoragePlacesTest pass.

## Attempt evidence
The code is that of commit e7d219673. The later commit of the branch changes only this card.

| Item | Proof | Result |
|---|---|---|
| A1 | `TransactionProbeTest`, `only the trace without a fault is clean` | Pass |
| A2 | `TransactionProbeTest`, `a trace without the lock, the row of B or an insert of X or Y is incomplete, clean or not` | Pass |
| A3 | `StoragePlacesTest`, without a change of the file | Pass |
| A4 | The table Device run and the three lines below | Each row Met. Each line is a dirty baseline |
| A5 | The `dod_command` on the test commit c715c7a8b, which holds `TransactionProbeTest` and the two data classes with a `result()` that always gives CLEAN | Exit 1. 3 tests, 2 failed: both tests of `TransactionProbeTest`, each with `java.lang.AssertionError: expected [[]] but found [[TransactionTrace(...` |

GREEN: the `dod_command` on e7d219673 ended with exit code 0. 3 tests, 0 failed, lint reports no error, and the debug app was built. Each test report was written after the start of its run.

### Mutants
One Gradle run on e7d219673, each mutant a copy of `TransactionProbe.kt` with its own copy of the test. The unchanged copy passes 2 tests.

| Mutant of `result()` | Failed test |
|---|---|
| A dirty trace gives CLEAN | A1 |
| The current transaction after begin is not compared | A1 |
| The notices are not compared | A1 |
| The rows are not compared | A1 |
| An incomplete trace gives DIRTY | A2 |
| Without the lock error, without `inserts=0` of begin, without "no hook" of begin, without row B, without the insert of X, without the insert of Y (six mutants) | A2, each |

Guards without a failing test: the `catch` around the steps, the check for files that stay, and the `use` that closes each driver. They need an Android device and a failure that this device check does not make. They were read in the code.

### Device run
2027-01-01, 08:06Z to 08:09Z, emulator-5580 with an AVD of its own and an empty data disk. The lock was held from before the boot to after the last row.
`getprop ro.build.version.sdk`: 35. APK sha256, built and installed: `6d01f5a88fa3c7396405ea1d1a30ae36f411b2caa20201e3a123ada9df109b10`.
Before the list of files, one start of MainActivity made the database of the app. `run-as nz.myinspection.app ls databases` before: `myinspection.db`, `myinspection.db-journal`.
Three starts were enough. Each start was `am force-stop`, `logcat -c` and the `am start` of section Device check, each with `-s emulator-5580`.

```text
start 1: 01-01 21:09:20.504  4091  4125 I TRANSACTION-PROBE: DIRTY TransactionTrace(begin=ProbeStep(end=SQLiteDatabaseLockedException, inserts=0, hooks=[], current=true), x=ProbeStep(end=RollbackException, inserts=1, hooks=[], current=true), y=ProbeStep(end=SENTINEL, inserts=1, hooks=[], current=true), z=ProbeStep(end=IllegalStateException, inserts=0, hooks=[], current=true), notices=0, rows=[B, X, Y])
start 2: 01-01 21:09:29.588  4213  4238 I TRANSACTION-PROBE: DIRTY TransactionTrace(begin=ProbeStep(end=SQLiteDatabaseLockedException, inserts=0, hooks=[], current=true), x=ProbeStep(end=RollbackException, inserts=1, hooks=[], current=true), y=ProbeStep(end=SENTINEL, inserts=1, hooks=[], current=true), z=ProbeStep(end=IllegalStateException, inserts=0, hooks=[], current=true), notices=0, rows=[B, X, Y])
start 3: 01-01 21:09:38.608  4395  4432 I TRANSACTION-PROBE: DIRTY TransactionTrace(begin=ProbeStep(end=SQLiteDatabaseLockedException, inserts=0, hooks=[], current=true), x=ProbeStep(end=RollbackException, inserts=1, hooks=[], current=true), y=ProbeStep(end=SENTINEL, inserts=1, hooks=[], current=true), z=ProbeStep(end=IllegalStateException, inserts=0, hooks=[], current=true), notices=0, rows=[B, X, Y])
without the extra: 01-01 21:09:44.387  4506  4506 I TEMPLATE-PROBE: TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true_journal=truncate_sync=2
```

| Row | Output | Result |
|---|---|---|
| complete | 3 of 3 starts have the lock error, `inserts=0` and no hook in begin, row B, and `inserts=1` in X and Y | Met |
| dirty baseline | Each of the three lines begins with `DIRTY` and has `current=true` in `begin` | Met |
| measurement | The table below | Met |
| no crash | `FATAL EXCEPTION` in the logcat of each of the four starts: 0, of any process | Met |
| own files | `ls databases` after start 3 and after the start without the extra: `myinspection.db`, `myinspection.db-journal` | Met |
| template mode | The line of the start without the extra is the expected one | Met |

The three lines have the same values:

| Step | end | inserts | hooks | current |
|---|---|---|---|---|
| begin | SQLiteDatabaseLockedException | 0 | none | true |
| X | RollbackException | 1 | none | true |
| Y | SENTINEL | 1 | none | true |
| Z | IllegalStateException | 0 | none | true |

`notices=0` and `rows=[B, X, Y]` in each. So on this emulator the rows of X and Y stayed although X called rollback and Y threw, and Z was refused. These are the values that section Device check expects from the source.
No system dialog had the focus after a start, and no log line has "isn't responding" or `ANR in`.

Size by `git diff --numstat`, the card file not counted: 100 lines, 99 added and 1 deleted, budget 120.
