---
id: T2-CAP2-SVC-DRAFT-START
title: Drafts.start saves a draft with the given photo policy through the one DraftDiscard of the assembly, refuses a second draft of a property, and writes nothing once the assembly is retired
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/Drafts.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftsCommandTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T2-CAP2-SVC-DRAFT-START.md
plan_ref: plans/capture-2.md
requirements:
  - R1. Drafts.start shall save a new draft with the photo policy it is given, inside the create of the one DraftDiscard that the assembly holds.
  - R2. IF the property holds an active draft, THEN Drafts.start shall return Exists and write no inspection row.
  - R3. IF the assembly is retired, THEN Drafts.start shall return Unavailable and write no inspection row.
  - R4. The public JVM surface of Drafts, DraftStart and their facade shall name no database, driver, transacter, query, file or path type.
forbid:
  - A change to a frozen path
non_goals:
  - "Find, discard, restore, the dialog counts and the AppServices wiring (T2-CAP2-SVC-DRAFT-DISCARD)"
  - "Routing the draft creation of report import through DraftDiscard.create (plan, open item 8)"
  - "A missing property or template version: start throws as createInspection does, and the screen card decides its message"
acceptance:
  - "A1 [R1][R2] DraftsCommandTest - a start of a property with EVERY_RATED_ITEM returns Started and storedPhotoPolicy reads EVERY_RATED_ITEM; a second start returns Exists and the inspection table holds 1 row; a start with ADVERSE_ONLY stores ADVERSE_ONLY (dod)."
  - "A2 [R1] DraftsCommandTest - after the assembly's DraftDiscard discards a draft, a start of the same property ends that Undo window, so restore reads WINDOW_ENDED (dod)."
  - "A3 [R3] DraftsCommandTest - after retire(), start returns Unavailable and the inspection table holds 0 rows (dod)."
  - "A4 [R4] CommandSurfaceTest walks the DraftsKt facade and reaches Drafts and DraftStart.Started with no finding (dod)."
  - "A5 DraftCreateTest passes unchanged in the same Gradle run (dod)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without Drafts.kt the compile fails. With start stubbed to a direct createInspection call, A1, A2 and A3 fail on their assertions (ADVERSE_ONLY, RESTORED, Started)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftsCommandTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.application.DraftCreateTest"
dod_exit: 0
dod_assert: DraftsCommandTest passes on real SQLite through ApplicationAssembly.assemble - start stores the given policy, a second start of a property writes no row, start ends the window of the assembly's DraftDiscard, and a retired assembly writes nothing. CommandSurfaceTest and DraftCreateTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - start passes no photoPolicy, so ADVERSE_ONLY is stored (A1); start calls createInspection outside DraftDiscard.create (A1); start creates on a DraftDiscard of its own (A2); start skips gatedWrite (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-DRAFT-START

## Deliverable
`ApplicationAssembly.drafts().start(...)` saves a draft with the given photo policy through the one `DraftDiscard` of the assembly (issue #703, fix 1).
New: `Drafts`, `DraftStart`, `DraftsCommand` and `drafts()` in `core/application/Drafts.kt`; the property `draftDiscard` in `ApplicationAssembly`; `DraftsCommandTest`; a facade root and two reached types in `CommandSurfaceTest`.

## Why
Issue #703: `:app` has no command that starts a draft, and no caller passes a photo policy, so `createInspection` stores `ADVERSE_ONLY`.
`docs/inspection-app-requirements.md` line 108 makes `EVERY_RATED_ITEM` the default. The setup form shows `Photo for` as an editable value with the default preselected (owner decision of 2026-12-22 on issue #709), and the screen passes the value of the form.
`DraftDiscard.create` refuses a second draft of a property only when every creation runs under the lock of one instance (plan, open item 8).

## Design notes
- `ApplicationAssembly` holds `internal val draftDiscard`. Every `drafts()` instance uses it, so one assembly has one Undo window.
- The window is timed on `System.nanoTime() / 1_000_000`, which is monotonic in the JVM and on Android. It does not advance in deep sleep. This card states no length: `DraftDiscard` holds it. The owner chose 6 s in place of 5 s on 2026-12-22 (issue #709), and a separate card changes `DraftDiscard` (plan, open item W5).
- `start` has no default for `photoPolicy`, so each caller names it.
- `start` runs `DraftDiscard.create` inside `gatedWrite`, as `RoomSaveUseCase` runs its transaction.
- `Exists` carries no id. `Drafts.activeDraft` of T2-CAP2-SVC-DRAFT-DISCARD names the draft.
- The internal property `draftDiscard` has a `$` in its JVM getter name, so the surface walk skips it.

## Size estimate
A prototype on 5ec6c51d changes 118 lines: 38 added in `Drafts.kt`, 3 added in `ApplicationAssembly.kt`, 69 added in `DraftsCommandTest.kt`, and 6 added and 2 deleted in `CommandSurfaceTest.kt`.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Run of 2026-12-23 (local date) by the orch lane (session 03bae268, goal g-20261222224908-55d76b), on base 1dcaa813. Each step is one run of the `dod_command`.

| Step | Result |
| --- | --- |
| RED 1 (A6) at 416bd029: the new tests, no Drafts.kt | DoD exit 1 in 57 s, the test compile fails |
| RED 2 (A6) at 34400ad7: `draftDiscard` exists, start stubbed to a direct `createInspection` call | DoD exit 1 in 85 s, 8 tests, 3 failed on assertions |
| GREEN at 51c1f05c, with `--rerun` | DoD exit 0 in 33 s, 8 tests, 0 failed, 0 skipped |
| RED 2 again: the tests of 94538afc, the start stub of 34400ad7 | DoD exit 1 in 24 s, the same 3 tests fail on the same assertions |
| GREEN at 94538afc, with `--rerun` | DoD exit 0 in 16 s, 8 tests, 0 failed, 0 skipped |

RED 1 output: `CommandSurfaceTest.kt:87:13 Unresolved reference 'Drafts'` and `CommandSurfaceTest.kt:87:33 Unresolved reference 'DraftStart'`.

The RED 2 failures, all in DraftsCommandTest:
- A1: `expected [EVERY_RATED_ITEM] but found [ADVERSE_ONLY]`.
- A2: `expected [WINDOW_ENDED] but found [RESTORED]`.
- A3: `expected [Unavailable] but found [Started(inspectionId=...)]`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DraftsCommandTest `a start stores the given photo policy, and a second start of the property writes no row` | pass |
| A2 | DraftsCommandTest `a start runs through the one DraftDiscard of the assembly and ends the Undo window of its property` | pass |
| A3 | DraftsCommandTest `a retired assembly starts no draft` | pass |
| A4 | CommandSurfaceTest `the assembly and command surface names no database, driver, transacter, query, file or path` | pass |
| A5 | DraftCreateTest, 3 tests in the same Gradle run; the file has no change | pass |
| A6 | The rows RED 1 and RED 2 | exit 1 twice |
| Size | 116 added and 4 deleted lines outside this card file, of 120 | pass |

Mutants and guard sweep on 94538afc, each alone, then the file restored and compared by SHA-256. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 start passes no photoPolicy | A1 |
| M2 start calls createInspection outside DraftDiscard.create | A1, A2 |
| M3 start creates on a DraftDiscard of its own | A2 |
| M4 start skips gatedWrite | A3 |
| M5 the assembly makes a new DraftDiscard for each access | A2 |
| M6 start always stores EVERY_RATED_ITEM | A1 |

M5 and M6 are additions of this run. M5 passed every test at 51c1f05c. Commit 94538afc makes the A2 test hold one `DraftDiscard`, and M5 then fails it.
No test reads the time source of the window. DraftDiscardTest covers the window length on an injected clock.

## PR summary
### What
`ApplicationAssembly.drafts().start(...)` saves a new draft with the photo policy that the caller gives. Issue #703.
### Why / Intent
The app had no command that starts a draft. No caller passed a photo policy, so each draft stored `ADVERSE_ONLY`.
### How / Behaviour
The assembly holds one `DraftDiscard`, and each start runs under its lock. A second start of a property returns `Exists`. A start on a retired assembly returns `Unavailable`. Both write no row.
### System impact
No screen calls the command yet. No schema or dependency changes.
### Security
The public types name no database, driver, file or path type. The change adds no permission or network access.
### Tests and review
Three new tests use real SQLite. The surface test now includes the new types. Six mutants each fail a named test. No test ran on a device.
### Risk
Low. A start blocks, so a caller must run it off the main thread. Report import does not use this lock yet.
### Ownership
Card T2-CAP2-SVC-DRAFT-START, plan `plans/capture-2.md`.
### Docs
None. The plan already describes the command.
