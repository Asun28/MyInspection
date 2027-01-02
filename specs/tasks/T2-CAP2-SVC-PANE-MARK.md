---
id: T2-CAP2-SVC-PANE-MARK
title: An earlier pane of compare mode carries the tenant-belongings mark of its photo
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/history/ComparePanes.kt
  - android/core/src/test/kotlin/nz/myinspection/core/history/ComparePanesTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftHistoryTest.kt
  - specs/tasks/T2-CAP2-SVC-PANE-MARK.md
plan_ref: plans/capture-2.md
sweep: "git grep on 2faf21359 (2027-01-02) under android for EarlierPane and ComparePanes: outside tests only ComparePanes.kt makes an EarlierPane. History.pane passes it on, and no screen reads it. Three test classes compare one: ComparePanesTest, HistoryReadsTest and ImportDraftHistoryTest. Only the last has a marked photo. CommandSurfaceTest names the type and compares no value. The query of the pane already selects photo.privacy_flag."
requirements:
  - R1. WHEN an earlier pane names a photo, hasTenantBelongings shall be the stored mark of that photo, also when the photo is archived or cannot be read.
  - R2. WHILE the photo of a pane is not marked, or the pane names no photo, hasTenantBelongings shall be false.
forbid:
  - A change to a frozen path, to a schema or query file, or to context/DESIGN.md, or a new dependency
  - A change to the pairing, to the photo that a pane names, or to an outcome
  - A changed line in an existing test, except the expected pane in ImportDraftHistoryTest, which gains the mark
non_goals:
  - "The mark on the screen, its words and its color: the page card of compare mode. Until then no page reads the field"
  - "Setting the mark of a stored photo. That needs a new query in Photo.sq, which is frozen"
  - "The source and the time of the photo, which the description of the photo needs too"
acceptance:
  - "A1 [R1][R2] ComparePanesTest, on real SQLite - a marked item photo gives a marked pane, and the unmarked photo of the other bedroom gives an unmarked one. A pane of a room is unmarked while only two other photos of the room are marked, and marked when its own photo is (dod)."
  - "A2 [R1] ComparePanesTest, on real SQLite - a marked photo that is archived, and one that cannot be read, each keep the mark beside the outcome, the id and the path (dod)."
  - "A3 [R1] ImportDraftHistoryTest, on real SQLite - the photo of an imported report, which the import stored as tenant belongings, gives a marked pane of the room and of its item (dod)."
  - "A4 [R2] The existing tests of ComparePanesTest and HistoryReadsTest pass unchanged. Their panes are unmarked, those without a photo too (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests and the new field, which nothing fills. The two new tests and the changed one fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.history.*" --tests "nz.myinspection.core.application.HistoryReadsTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest" :app:compileDebugKotlin
dod_exit: 0
dod_assert: ComparePanesTest and ImportDraftHistoryTest pass - each pane has the mark of the photo that it names, for a ready, an archived and a failed pane. The other named tests pass unchanged, and the app compiles.
review_gate: codex {verdict:pass}
budget: 80
hygiene: Mutants, each must fail a named test - no pane is marked (A1, A2, A3); each photo is marked (A1); the mark of any photo of the target counts (A1); the mark of the newest photo counts (A1); only a ready photo keeps its mark (A2); an archived photo loses its mark (A2); a pane without a photo is marked (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PANE-MARK

## Deliverable
One more field of `EarlierPane`: `hasTenantBelongings` (issue #706, screen fix 6).

## Why
`context/DESIGN.md`, "Compare mode", Labels: "Privacy and archived states show as on a photo tile."
Its section on photos says what the state is: "`privacy_flag` means **the photo contains tenant belongings**", and "The capture and photo-tile label is therefore `Contains tenant belongings`".
`media-preview` also needs it: "Tenant-belongings photo uses secure surface".
Core reads the mark with each photo of a pane and drops it, so a page cannot show it.

## Where the mark is today
- `photo.privacy_flag`, `NOT NULL`, with a check that allows only 0 and 1. The card needs no schema change and no new query.
- `PhotoTarget.privacyFlag` and the report import write it. A replacement keeps the mark of the old photo.
- No screen sets it yet. So 1 comes only from an imported report, and each photo of the camera or of a photo import has 0.

## Decisions
- **A photo without a mark.** The database has no third state, and a photo row always holds 0 or 1. `context/DESIGN.md` names the off state of `privacy-chip` as `not marked`. So 0 gives false, and the page shows no label.
- **False is no promise.** It does not say that the photo shows no belongings, because nobody was asked. The comment of the field says so, and the page must not write such a sentence.
- **Each outcome with a photo has the mark.** The contract shows the privacy state and the archived state both.
- **One expected value changes.** ImportDraftHistoryTest compares the pane of a photo that the import stored as tenant belongings. Its expected pane gains the mark, so the test checks more than before.
- **The default is false.** A pane without a photo then needs no new argument, and a caller with three arguments still compiles. Only `ComparePanes` makes a pane with a photo, and it names the field.

## Not proven
- No device run, because no page reads the field. The page card runs it on the emulator.

## Order
- It needs no other open card. T2-CAP2-SVC-CAMERA-RUN, T2-CAP2-UI-COMPARE-RULES and T2-CAP2-UI-COMPARE-WORDS share no file with it and can merge before or after it.
- The page card of compare mode needs this card.

## Size estimate
The prototype changes 29 lines: `ComparePanes.kt` 9, `ComparePanesTest.kt` 18, `ImportDraftHistoryTest.kt` 2, on 2faf21359 by `git diff --numstat`. The budget is 80 lines, the card file not counted.
IF a review repair takes the count above 80, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 2faf21359, in one worktree with the prototype.
- RED: exit 1. The two new tests of ComparePanesTest and the changed test of ImportDraftHistoryTest failed on their assertions. All other tests of the command passed.
- GREEN: exit 0 for the `dod_command`.
- Mutants: each of the seven of the hygiene line fails a test of ComparePanesTest. The mutant that marks no pane also fails ImportDraftHistoryTest. The unchanged copy passes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
