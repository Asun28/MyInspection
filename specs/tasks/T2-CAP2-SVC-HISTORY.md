---
id: T2-CAP2-SVC-HISTORY
title: History gives the screens the past reports, the earlier inspections and the compare panes of the assembly, with photo files checked through a port
status: merged
depends_on: [T2-CAP2-SVC-DRAFT-DISCARD]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/History.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/HistoryReadsTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T2-CAP2-SVC-HISTORY.md
plan_ref: plans/capture-2.md
requirements:
  - R1. History.pastInspections, earlierInspections and pane shall return what PastInspections.finalizedFor, EarlierInspections.of and ComparePanes.pane return on the assembly database.
  - R2. History.pane shall ask the PhotoReadable port that the assembly extension was given, and a pane whose file the port reports unreadable shall read FAILED.
  - R3. The public JVM surface of History and its facade shall name no database, driver, transacter, query, file or path type.
forbid:
  - A change to a frozen path, or a file read inside :core
non_goals:
  - "AppServices.history and the media port of :app (T2-CAP2-SVC-HISTORY-PORT)"
  - "The compare screen and the Past inspections list (issue #706, screen fixes 5 and 6)"
  - "A change of ComparePanes or of its definition read (issue #705)"
acceptance:
  - "A1 [R1] HistoryReadsTest - a finalized Routine is the one past inspection of its property and the one earlier inspection of a later draft, with relation PREVIOUS (dod)."
  - "A2 [R1][R2] HistoryReadsTest - the kitchen pane of the later draft names the earlier room photo and reads READY when the port answers true and FAILED when it answers false; the port was asked for that rel path (dod)."
  - "A3 [R3] CommandSurfaceTest walks the HistoryKt facade and reaches History and EarlierPane with no finding (dod)."
  - "A4 The history tests of :core pass unchanged in the same Gradle run (dod)."
  - "A5 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without History.kt the compile fails. With pastInspections and earlierInspections stubbed to empty lists, A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.HistoryReadsTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.history.*"
dod_exit: 0
dod_assert: HistoryReadsTest passes on real SQLite through ApplicationAssembly.assemble - the past inspection, the earlier inspection and a pane that the port decides READY or FAILED. CommandSurfaceTest and the history tests of :core pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - pane ignores the given port (A2); pastInspections returns an empty list (A1); earlierInspections returns an empty list (A1)
doc_sync: None after merge.
---

# T2-CAP2-SVC-HISTORY

## Deliverable
`ApplicationAssembly.history(readable)` gives the screens the past reports, the earlier inspections and the compare panes (issue #703, fix 2, first part).
New: `History`, `HistoryReads` and `history()` in `core/application/History.kt`; `HistoryReadsTest`; a facade root and two reached types in `CommandSurfaceTest`.

## Why
Issue #703: no file under `android/app/src/main` names `PastInspections`, `EarlierInspections` or `ComparePanes`.
Each takes the database, which a screen must not receive (`specs/android-module-boundaries.md`).

## Design notes
- History is read only, so no call passes the gate.
- `:core` opens no file. The caller of `history(readable)` gives the port; in `:app`, T2-CAP2-SVC-HISTORY-PORT builds it in the media package.
- With the port in the media package and its test, fix 2 measures 140 lines, so it is split in two. This card holds the `:core` reads. T2-CAP2-SVC-HISTORY-PORT holds the wiring of `:app`. Each is tested alone.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-DRAFT-DISCARD changes 98 lines: `History.kt` 36, `HistoryReadsTest.kt` 58, `CommandSurfaceTest.kt` 4, all added.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every selected test passes.
