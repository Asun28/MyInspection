---
id: T2-CAP2-DRAFT-CLEANUP
title: draftCounts gives the discard dialog its counts, and the photos of a discarded draft are removed only after its Undo window
status: todo
depends_on: [T2-CAP2-DRAFT-CREATE, T2-PENDING-SHARED-FILE]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftCleanup.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftDiscard.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftCleanupTest.kt
  - specs/tasks/T2-CAP2-DRAFT-CLEANUP.md
plan_ref: plans/capture-2.md
requirements:
  - R1. draftCounts shall return the number of item rows as ratings, of active photos as photos, and of items whose note is not blank as notes.
  - R2. removeEndedDiscardPhotos shall soft-delete the active photos of each discarded draft whose Undo window has ended, and return their number.
  - R3. WHILE the Undo window of a discarded draft is open, removeEndedDiscardPhotos shall leave its photos active.
  - R4. removeEndedDiscardPhotos shall change no photo of an active or restored draft, and shall run under the lock of DraftDiscard.
forbid:
  - A change to a frozen path, or a file deletion inside :core
non_goals:
  - "The schedule that calls the cleanup, and the dialog (wave 2b)"
  - "File deletion: the existing `OrphanedAssetCleanup` removes a file that no active photo names"
acceptance:
  - "A1 [R1] DraftCleanupTest - a draft with a POOR item noted cracked, a GOOD item with a blank note and one room photo counts 2 ratings, 1 photo and 1 note (dod)."
  - "A2 [R2][R3][R4] DraftCleanupTest - inside the window the cleanup removes 0 photos; at 5000 ms it removes the 1 photo of the discarded draft, and the photo of an active draft stays (dod)."
  - "A3 [R2] DraftCleanupTest - after create saves a new draft of the property, which ends the window, the cleanup removes the photo at once (dod)."
  - "A4 [R3][R4] DraftCleanupTest - a create for another property and a create that throws keep the photos; after Undo and 5000 ms the photo stays; after a new discard, a second DraftDiscard instance, as after a restart, removes it at once (dod)."
  - "A5 DraftCreateTest and DraftDiscardTest pass unchanged in the same Gradle run (dod)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftCleanupTest" --tests "nz.myinspection.core.application.DraftCreateTest" --tests "nz.myinspection.core.application.DraftDiscardTest"
dod_exit: 0
dod_assert: DraftCleanupTest passes on real SQLite - the dialog counts ratings, active photos and non-blank notes, and the photos of a discarded draft are soft-deleted only after its window ends at 5 s, at a new draft of its property or with the process. DraftCreateTest and DraftDiscardTest pass.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - the cleanup ignores the open window (A2, A4); a blank note counts (A1); the window check ignores time (A2)
doc_sync: None after merge.
---

# T2-CAP2-DRAFT-CLEANUP

## Deliverable
`draftCounts(db, inspectionId)` gives the discard dialog its counts, and `DraftDiscard.removeEndedDiscardPhotos()` removes the photos of a discarded draft only after its Undo window.
New: `DraftCounts` and `draftCounts` in `core/application/DraftCleanup.kt`, the method in `DraftDiscard.kt`, and `DraftCleanupTest`.

## Why
`context/DESIGN.md` (Past inspections and draft discard contract): the dialog shows the counts of ratings, photos and notes; core keeps photo files until the window ends.
The page contract names "photo cleanup of a discarded draft, eligible only after the Undo window has ended".

## Design notes
- A rating is an `inspection_item` row: the row exists only once a status is set.
- The cleanup lists `selectDiscardedDrafts`, skips the draft of the open window and soft-deletes each active photo with the existing `photo.softDelete`. A restored draft is no longer discarded, so its photos stay.
- `OrphanedAssetCleanup` then removes a file that no active photo names, through `photo.orphanedAssets`. A file shared with another active photo stays.
- The draft row stays soft-deleted (plan, open item 9).

## Size estimate
A prototype on the stack of the 12 earlier wave 3 cards changes 120 lines: 13 in `DraftDiscard.kt`, 16 in `DraftCleanup.kt`, 91 in `DraftCleanupTest.kt`.
The budget of 150 is 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only: exit 1 in 54 s with `DraftDiscard.kt` at the stage of T2-CAP2-DRAFT-CREATE and `DraftCleanup.kt` set aside, `Unresolved reference 'DraftCounts'`.
- GREEN: exit 0 in 21 s on the stack of all fourteen prototypes.
- Control: the same DoD on the stack of all fourteen prototypes, exit 0 in 21 s. DraftCleanupTest 4/4, DraftCreateTest 3/3, DraftDiscardTest 3/3.
- Control after the DraftCreateTest of T2-CAP2-DRAFT-CREATE bounded its waits: exit 0 in 23 s. DraftCleanupTest 4/4, DraftCreateTest 3/3, DraftDiscardTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| L1 | the cleanup ignores the open window | DraftCleanupTest, `another property, a failed create and an Undo keep the photos, and a new process removes them at once`; DraftCleanupTest, `photos of a discarded draft stay until its window ends, and an active draft keeps its photos` |
| L2 | a blank note counts | DraftCleanupTest, `counts are item rows, active photos and items with a note that is not blank` |
| L3 | the window check ignores time | DraftCleanupTest, `photos of a discarded draft stay until its window ends, and an active draft keeps its photos` |

Each mutant ran alone on the stack of all fourteen prototypes, and its file was restored and compared by SHA-256.

Run of 2026-12-19 on master f9b70208, RED commit b4d5b414 (the test only):
- RED, test only: exit 1 in 33 s, `:core:compileTestKotlin` fails with `Unresolved reference 'DraftCounts'` and `Unresolved reference 'removeEndedDiscardPhotos'`.
- RED, behavioural: with stubs that return `DraftCounts(0, 0, 0)` and 0, exit 1 in 69 s, `10 tests completed, 4 failed`. Each DraftCleanupTest test fails an assertion, for example `expected [DraftCounts(ratings=2, photos=1, notes=1)] but found [DraftCounts(ratings=0, photos=0, notes=0)]` and `expected [1] but found [0]`. DraftCreateTest and DraftDiscardTest pass.
- GREEN: exit 0 in 21 s. DraftCleanupTest 4/4, DraftCreateTest 3/3, DraftDiscardTest 3/3.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DraftCleanupTest, `counts are item rows, active photos and items with a note that is not blank` | pass |
| A2 | DraftCleanupTest, `photos of a discarded draft stay until its window ends, and an active draft keeps its photos` | pass |
| A3 | DraftCleanupTest, `a new draft of the property ends the window, so the cleanup removes the photo at once` | pass |
| A4 | DraftCleanupTest, `another property, a failed create and an Undo keep the photos, and a new process removes them at once` | pass |
| A5 | DraftCreateTest 3/3 and DraftDiscardTest 3/3 in the same Gradle run, both files unchanged | pass |
| A6 | the two RED runs above, exit 1 | pass |

Guard sweep of this run. Each mutant ran alone with the DoD, and both files were restored and checked by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| L1 | the cleanup ignores the open window: no filter on `kept` | A4 test and A2 test |
| L2 | a blank note counts: `isNullOrEmpty` for `isNullOrBlank` | A1 test |
| L3 | the window check ignores time: `kept` is the open draft at any time | A2 test |
| L4 | the window ends after 5000 ms, not at it: `<=` for `<` | A2 test |

- equivalent: the count of `softDelete(...).value == 1L` against a count of every listed photo. The list holds only active photos of a DRAFT inspection, so no input makes the soft delete affect 0 rows.
- The shared photo file guard of T2-PENDING-SHARED-FILE stays: the cleanup deletes no file. `OrphanedAssetCleanup` removes a file only when no active photo names it.

## PR summary

### What
The counts of the discard dialog, and the photo cleanup after the Undo window.

### Why / Intent
U6 of `plans/capture-2.md`: the dialog states what is lost, and Undo can still restore every photo.

### How / Behaviour
`draftCounts` reads item rows and active photos. `removeEndedDiscardPhotos` soft-deletes the photos of each discarded draft whose window has ended.

### System impact
No caller yet; wave 2b connects the dialog and schedules the cleanup.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`DraftCleanupTest` has 4 tests on real SQLite. Four mutants each fail a named test. The cleanup deletes no file, so a photo file that another row uses stays.

### Risk
Low.

### Ownership
Card T2-CAP2-DRAFT-CLEANUP, plan `plans/capture-2.md`.

### Docs
None.
