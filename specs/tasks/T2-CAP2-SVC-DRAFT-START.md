---
id: T2-CAP2-SVC-DRAFT-START
title: Drafts.start saves a draft with the given photo policy through the one DraftDiscard of the assembly, refuses a second draft of a property, and writes nothing once the assembly is retired
status: merged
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
