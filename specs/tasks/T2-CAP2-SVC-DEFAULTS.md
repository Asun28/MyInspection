---
id: T2-CAP2-SVC-DEFAULTS
title: CaptureDefaultsStore keeps the seven settings of the Defaults registry in the preferences of the app, so a new process reads them back equal
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-SVC-DRAFT-START, T2-CAP2-SVC-DRAFT-DISCARD, T2-CAP2-SVC-HISTORY, T2-CAP2-SVC-HISTORY-PORT, T2-CAP2-SVC-RETAKE, T2-CAP2-SVC-PHOTO-RUN, T2-CAP2-SVC-PHOTO-CLEANUP, T2-CAP2-SVC-CLEANUP-READY, T2-CAP2-SVC-CLEANUP-DB, T2-CAP2-SVC-DRAFT-CLEANUP]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/defaults/CaptureDefaultsStore.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/defaults/CaptureDefaultsStoreTest.kt
  - specs/tasks/T2-CAP2-SVC-DEFAULTS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. CaptureDefaultsStore.write shall replace the stored settings with the CaptureDefaultsCodec encoding of the given defaults in one synchronous commit, and return the result of that commit.
  - R2. CaptureDefaultsStore.read shall return readCaptureDefaults of the stored strings, so a setting never stored reads its first value.
  - R3. IF the preferences file holds a key or a value that does not decode, THEN read shall return Failed.
forbid:
  - A change to a frozen path, or a change of CaptureDefaults or its codec in :core
non_goals:
  - "The Defaults page (issue #706, screen fix 7) and the screens that read a default"
  - "An AppServices group: the store is app-owned, as PhotoQualityPreferenceStore is"
acceptance:
  - "A1 [R1][R2] CaptureDefaultsStoreTest - an empty file reads the first values; seven chosen values written by one store are read back equal by a new store on the same file, which holds 7 keys (dod)."
  - "A2 [R3] CaptureDefaultsStoreTest - a file with an unknown policy name, a value that is not a string or an unknown key reads Failed (dod)."
  - "A3 [R1] CaptureDefaultsStoreTest - a write on a file with an unknown key removes it, so the file reads Loaded again (dod)."
  - "A4 [R1] CaptureDefaultsStoreTest - a write commits once; when that commit fails, write returns false and the file still reads the first values (dod)."
  - "A5 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without CaptureDefaultsStore the compile fails. With read stubbed to the first values and write returning true after its commit, A1, A2 and A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest"
dod_exit: 0
dod_assert: CaptureDefaultsStoreTest passes on a map-backed SharedPreferences - the seven settings read back equal through a new store, a value that does not decode reads Failed, a write removes an unknown key, and a failed commit makes write return false.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - read ignores the stored file (A1); write keeps the old keys (A3); write returns true without commit (A1); write returns true after a failed commit (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-DEFAULTS

## Deliverable
`CaptureDefaultsStore` keeps the seven settings of the Defaults registry in a preferences file of `:app` (issue #703, fix 4).
New: `CaptureDefaultsStore` in `app/feature/settings/defaults/` and `CaptureDefaultsStoreTest`.

## Why
Issue #703: no file under `android/app/src/main` names `CaptureDefaults`, so no screen can read the default photo policy that a draft start needs.
`core/defaults/CaptureDefaults.kt` says that `:app` keeps the stored form in its preferences.

## Design notes
- The store follows `PhotoQualityPreferenceStore`: a class over `SharedPreferences` with `from(context)`. Navigation builds it from its context, so it is no `AppServices` group.
- The file `capture_defaults` holds only the keys of the codec. `write` clears it first, so a key of an older version does not fail every later read.
- `write` uses `commit`, so the caller knows the result. It blocks: call it off the main thread.
- A stored value that is not a string makes the cast throw, and `readCaptureDefaults` turns any exception into `Failed`.
- The test fakes `SharedPreferences` with a `java.lang.reflect.Proxy` that answers only `getAll`, `edit`, `clear`, `putString` and `commit`, and fails on any other call, `apply` included. Its `commit` can fail, and it logs each result.
- A real process restart is checked on the emulator by the Defaults page card (issue #706, screen fix 7).

## Size estimate
A prototype changes 103 lines: `CaptureDefaultsStore.kt` 28 and `CaptureDefaultsStoreTest.kt` 75. It was applied last on the stack of the other ten cards, with which it shares no file.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
Run of 2026-12-23 (local date) by the orch lane (session 03bae268, goal g-20261222220855-0717b4), on base 408f972d. Each step is one run of the `dod_command`.

| Step | Result |
| --- | --- |
| RED 1 (A5) at 8d9118b7: the new test class, no CaptureDefaultsStore | DoD exit 1 in 56 s, the test compile fails |
| RED 2 (A5) at 715eebec: read stubbed to the first values, write returns true after its commit | DoD exit 1 in 35 s, 4 tests, 3 failed on assertions |
| GREEN at a02bad3d | DoD exit 0 in 30 s, 4 tests, 0 failed, 0 skipped |

RED 1 output: `CaptureDefaultsStoreTest.kt:51:62 Unresolved reference 'CaptureDefaultsStore'`, and the same error at each other use.

The RED 2 failures (the values are cut at `...`):
- A1: `expected [Loaded(defaults=CaptureDefaults(inspectionType=ANNUAL, ...))] but found [Loaded(defaults=CaptureDefaults(inspectionType=ROUTINE, ...))]`.
- A2: `stored (photo_policy, SOMETIMES) expected [Failed] but found [Loaded(...)]`.
- A4: `Expected value to be false.`

An earlier RED 2 run at bc365822 failed the same three tests. After it, 715eebec changed the value that is not a string from an Int to a Boolean for a Boolean setting, because the Int could not detect mutant M5.

| Item | Proof (CaptureDefaultsStoreTest) | Result |
| --- | --- | --- |
| A1 | `the seven settings are equal after a new store reads the same file` | pass |
| A2 | `a stored key or value that does not decode reads Failed` | pass |
| A3 | `a write removes an unknown key, so the file reads Loaded again` | pass |
| A4 | One commit: the commit log of the A1 and A4 tests. Failed commit: `a write whose commit fails returns false, and the stored settings stay` | pass |
| A5 | The rows RED 1 and RED 2 | exit 1 twice |
| Size | 111 added lines outside this card file, of 120 | pass |

Mutants and guard sweep on a02bad3d, each alone, then the file restored and compared by SHA-256. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 read ignores the stored file | A1, A2 |
| M2 write keeps the old keys | A3 |
| M3 write returns true without commit | A1, A3, A4 |
| M4 write returns true after a failed commit | A4 |
| M5 read converts a value with toString in place of the String cast | A2 |
| M6 write commits twice | A1, A4 |

M5 and M6 are additions of this run. M5 loosens the one guard that the change adds, the cast to String.

## PR summary
### What
A new `CaptureDefaultsStore` keeps the seven capture defaults in the app preferences. Issue #703.
### Why / Intent
No app code could read the default photo policy that a draft start needs.
### How / Behaviour
A write replaces all stored settings in one commit and returns its result. A read returns the first value of a setting never stored. A read returns `Failed` when a stored key or value does not decode.
### System impact
The app gets one preferences file, `capture_defaults`. No screen uses the store yet. No schema or dependency changes.
### Security
The file is private to the app and holds only settings. The change adds no permission or network access.
### Tests and review
Four tests use a map in place of the preferences file. Six mutants each fail a named test. No test ran on a device. The Defaults page card checks a real restart.
### Risk
Low. A write blocks, so a caller must run it off the main thread.
### Ownership
Card T2-CAP2-SVC-DEFAULTS, plan `plans/capture-2.md`.
### Docs
None. The registration commit updated the plan.
