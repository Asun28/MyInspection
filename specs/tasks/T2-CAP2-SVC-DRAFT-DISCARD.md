---
id: T2-CAP2-SVC-DRAFT-DISCARD
title: Drafts finds, discards and restores the draft of a property and gives the discard dialog its counts, AppServices holds Drafts, and the process keeps one composition
status: merged
depends_on: [T2-CAP2-SVC-DRAFT-START]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/Drafts.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftsCommandTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - specs/tasks/T2-CAP2-SVC-DRAFT-DISCARD.md
plan_ref: plans/capture-2.md
requirements:
  - R1. Drafts.activeDraft shall return the id of the active draft of the property, or null.
  - R2. Drafts.discard and Drafts.restore shall run DraftDiscard.discard and DraftDiscard.restore of the one DraftDiscard of the assembly, so every Drafts instance shares one Undo window.
  - R3. IF the assembly is retired, THEN discard shall return Unavailable and restore shall return WINDOW_ENDED, and neither shall write a row.
  - R4. Drafts.counts shall return draftCounts of the inspection.
  - R5. AppComposition.compose shall build AppServices with Drafts from the assembly, and building the Drafts group shall run no SQL.
  - R6. AppComposition.forProcess shall keep the first Ready composition and return it to every later call, and shall keep no Maintenance result.
forbid:
  - A change to a frozen path, or a database, driver, context, asset manager, file or path type on AppServices
non_goals:
  - "The call of forProcess in MainActivity (issue #706, screen fix 1)"
  - "A new composition after retire(); the card that retires the assembly before a restore replaces the kept composition"
acceptance:
  - "A1 [R1][R2][R4] DraftsCommandTest - counts reads 1 rating, 1 photo and 1 note; activeDraft names the draft; a discard through one drafts() instance hides it, a second discard returns NotDraft, and a restore through another instance reads RESTORED (dod)."
  - "A2 [R3] DraftsCommandTest - after retire(), discard returns Unavailable and the draft stays active, and restore returns WINDOW_ENDED and the discarded draft stays discarded (dod)."
  - "A3 [R5] AppCompositionTest - compose with no template asset, on a database whose driver fails on any call, returns Ready, and its services hold Drafts; the surface walk reaches Drafts with no banned type (dod)."
  - "A4 [R6] AppCompositionTest - forProcess composes again after a Maintenance result, keeps the first Ready result, and does not compose after it (dod)."
  - "A5 CommandSurfaceTest and DraftCreateTest pass unchanged in the same Gradle runs (dod)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without the new members the compile fails. With activeDraft, discard, restore and counts stubbed to null, NotDraft, WINDOW_ENDED and zero counts, and forProcess composing on every call, A1, A2 and A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftsCommandTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.application.DraftCreateTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --continue
dod_exit: 0
dod_assert: DraftsCommandTest passes on real SQLite - find, discard and restore share the one Undo window of the assembly, counts read the dialog counts, and a retired assembly writes nothing. AppCompositionTest passes - compose builds Drafts without SQL, and forProcess keeps one Ready composition. CommandSurfaceTest and DraftCreateTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - discard skips gatedWrite (A2); restore skips gatedWrite (A2); forProcess keeps a Maintenance result (A4); forProcess composes on every call (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-DRAFT-DISCARD

## Deliverable
`Drafts` finds, discards and restores the draft of a property and gives the dialog its counts, and `AppServices` holds it (issue #703, fix 1).
New: `activeDraft`, `discard`, `restore`, `counts` and `DiscardOutcome` in `core/application/Drafts.kt`; `AppServices.drafts` and `AppComposition.forProcess`; two tests in `DraftsCommandTest` and one in `AppCompositionTest`.

## Why
Issue #703: `AppServices` holds `roomSaver`, `finalizer` and `templates` only, and nothing in `:app` can find or discard a draft.
`context/DESIGN.md`, Past inspections and draft discard contract: the dialog states the counts, and Undo restores the draft inside the window. The owner chose a window of 6 s in place of 5 s on 2026-12-22 (issue #709); a separate card changes `DraftDiscard`, and no test of this card names a length (plan, open item W5).
Issue #703, fix 1: the process holds one `DraftDiscard`. One composition for the process gives one assembly, which holds the one `DraftDiscard`.

## Design notes
- The DoD ends with `--continue`, so the `:app` task runs after a failed `:core` task. One RED run then records A1, A2 and A4.
- `DiscardOutcome` tells a draft that is not active (`NotDraft`) from a retired assembly (`Unavailable`).
- A retired assembly ends every Undo window, as the end of the process does, so `restore` returns `WINDOW_ENDED` and writes nothing.
- `activeDraft` and `counts` are reads and do not pass the gate, as no read of the existing commands does.
- Each group of `AppServices` takes its own line in the class and in `compose`, so a later group adds lines and changes none.
- `forProcess` keeps only `Ready`. A `Maintenance` result is returned and dropped, so the call after a recovery composes again.
- The compose test passes a database whose `SqlDriver` is a proxy that fails on any call, and a `TemplateAssetSource` that holds no asset. Template bootstrap then reads no row. With its assets, bootstrap still reads and writes the template rows at compose, as on master.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-DRAFT-START changes 105 lines: `Drafts.kt` 37, `DraftsCommandTest.kt` 30, `AppComposition.kt` 16, `AppCompositionTest.kt` 22.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.
