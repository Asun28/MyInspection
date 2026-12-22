---
id: T2-CAP2-SVC-DEFAULTS
title: CaptureDefaultsStore keeps the seven settings of the Defaults registry in the preferences of the app, so a new process reads them back equal
status: merged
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
