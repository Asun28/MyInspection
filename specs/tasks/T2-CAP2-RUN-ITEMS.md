---
id: T2-CAP2-RUN-ITEMS
title: photoRunItems lists the photo run items of a room in template order, and a pending item photo takes an item out of the run
status: todo
depends_on: [T2-CAP2-ITEM-PHOTO]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/PhotoRunItemsTest.kt
  - specs/tasks/T2-CAP2-RUN-ITEMS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHILE the stored policy is EVERY_RATED_ITEM, photoRunItems shall return each item of the room that is not suppressed, has no photo, is not NOT_APPLICABLE and is not ROOM_PANORAMA, in template order, rated or not.
  - R2. IF the stored policy is ADVERSE_ONLY, THEN photoRunItems shall return an empty list.
  - R3. Each run item shall state whether the item already has a rating.
  - R4. The item photo counts of capture shall include a pending photo of an unrated item, by its stable id.
forbid:
  - A change to a frozen path or to computeMissingPhotos
non_goals:
  - "The run state of the camera: the current item, skip and exit (wave 2b)"
  - "A run over several rooms; the page contract runs one room at a time"
acceptance:
  - "A1 [R1][R3] PhotoRunItemsTest - the kitchen run is KIT-BENCH-01, KIT-SINK-01, KIT-TAP-01, all unrated, though the defs were inserted out of sort order, and KIT-ROOM-01 is left out (dod)."
  - "A2 [R1][R3][R4] PhotoRunItemsTest - after a pending KIT-BENCH-01 photo, KIT-SINK-01 NOT_APPLICABLE and KIT-TAP-01 GOOD, the run is KIT-TAP-01, rated (dod)."
  - "A3 [R1] PhotoRunItemsTest - a suppressed KIT-SINK-01 is not a run item (dod)."
  - "A4 [R2] PhotoRunItemsTest - an ADVERSE_ONLY draft has no run items (dod)."
  - "A5 InspectionRepositoryTest passes unchanged in the same Gradle run (dod)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.PhotoRunItemsTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest"
dod_exit: 0
dod_assert: PhotoRunItemsTest passes on real SQLite - the run items of a room follow template order and leave out panorama, photographed, not applicable and suppressed items, and an ADVERSE_ONLY inspection has none. InspectionRepositoryTest passes.
review_gate: codex {verdict:pass}
budget: 113
hygiene: R4 mutants, each must fail a named test - no policy gate (A4); ROOM_PANORAMA items enter (A1); NOT_APPLICABLE items stay (A2); a pending photo is not counted (A2); the rated flag is always false (A2)
doc_sync: None after merge.
---

# T2-CAP2-RUN-ITEMS

## Deliverable
`InspectionRepository.photoRunItems(inspectionId, roomInstanceId)` lists the photo run items of a room in template order.
New: `data class PhotoRunItem(val stableId: String, val rated: Boolean)` in `capture/PhotoRun.kt`, and `PhotoRunItemsTest`.

## Why
`context/DESIGN.md` line 1885 (Photo run): the run exists only under `EVERY_RATED_ITEM`. Its items come in template order: not suppressed, no photo, not `NOT_APPLICABLE`, not `ROOM_PANORAMA`, unrated included.
The page contract names "one query for the run items of a room, in template order".

## Design notes
- The function reuses `loadRoomSnapshots`, which already holds the template order, the suppression filter and the photo counts.
- `itemPhotoCounts` gains `?: p.item_stable_id`, so a pending photo of an unrated item counts for its item. The completeness gap rules do not read unrated items, so their results do not change.
- A room that is not in the inspection gives an empty list.

## Size estimate
A prototype on the stack of the four earlier cards changes 91 lines: 18 in `InspectionRepository.kt`, 4 in the new `PhotoRun.kt` and 69 in the new test.
The budget of 113 is 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the four earlier cards applied:
- RED, test only: exit 1 in 34 s, `Unresolved reference 'PhotoRunItem'`.
- GREEN: exit 0 in 39 s on the stack of the earlier cards.
- Control: the same DoD on the stack of all thirteen prototypes, exit 0 in 23 s. PhotoRunItemsTest 3/3, InspectionRepositoryTest 65/65.

| Mutant | Change | Failing test |
| --- | --- | --- |
| R1 | an ADVERSE_ONLY inspection gets run items | PhotoRunItemsTest, `an ADVERSE_ONLY inspection has no run items` |
| R2 | ROOM_PANORAMA items enter the run | PhotoRunItemsTest, `a suppressed item is not a run item` |
| R3 | a NOT_APPLICABLE item stays in the run | PhotoRunItemsTest, `the run lists rated and unrated items in template order and leaves out panorama, photographed and not applicable items` |
| R4 | a pending item photo is not counted | PhotoRunItemsTest, `the run lists rated and unrated items in template order and leaves out panorama, photographed and not applicable items` |
| R5 | the rated flag is always false | PhotoRunItemsTest, `the run lists rated and unrated items in template order and leaves out panorama, photographed and not applicable items` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

### Run of 2026-12-19 (attempt 1, base origin/master aae7fc46)
- RED, test only (commit 401f4629): the DoD exits 1. Gradle reports `Unresolved reference 'photoRunItems'` and `Unresolved reference 'PhotoRunItem'` in `PhotoRunItemsTest.kt`.
- Behavioural RED: `PhotoRun.kt` as delivered and a stub `photoRunItems` that returns `emptyList()`, with no change to `itemPhotoCounts`. The DoD exits 1 with `69 tests completed, 3 failed`. A1 fails with `expected [[PhotoRunItem(stableId=KIT-BENCH-01, rated=false), PhotoRunItem(stableId=KIT-SINK-01, rated=false), PhotoRunItem(stableId=KIT-TAP-01, rated=false)]] but found [[]]`. A2 fails with `expected [[PhotoRunItem(stableId=KIT-TAP-01, rated=true)]] but found [[]]`. A3 fails with `expected [[KIT-BENCH-01, KIT-TAP-01]] but found [[]]`.
- GREEN: the DoD exits 0. PhotoRunItemsTest 5/5, InspectionRepositoryTest 65/65, no skipped test.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PhotoRunItemsTest, `the run lists the unrated items in template order and leaves out the panorama item` | pass |
| A2 | PhotoRunItemsTest, `a pending item photo and a not applicable rating take items out of the run, a rated item stays` | pass |
| A3 | PhotoRunItemsTest, `a suppressed item is not a run item` | pass |
| A4 | PhotoRunItemsTest, `an ADVERSE_ONLY inspection has no run items` | pass |
| A5 | InspectionRepositoryTest in the same Gradle run, 65 tests | pass |
| A6 | The two RED runs above | exit 1 each |

The design note "a room that is not in the inspection gives an empty list" has the test `a room that is not in the inspection has no run items`.

Guard sweep. Each mutant ran alone with the DoD. The file was restored and its SHA-256 matched the GREEN file.

| Guard | Loosened form | Failing test |
| --- | --- | --- |
| Policy gate | the `EVERY_RATED_ITEM` check removed | `an ADVERSE_ONLY inspection has no run items` |
| Panorama filter | `ROOM_PANORAMA` items enter | A1, A2 and A3 tests |
| Photo filter | a photographed item stays | A2 test |
| Not applicable filter | a `NOT_APPLICABLE` item stays | A2 test |
| Pending photo count | `?: p.item_stable_id` removed | A2 test |
| Rated flag | always `false` | A2 test |
| Unknown room | `first` in place of `find ... ?: return emptyList()` | `a room that is not in the inspection has no run items` |

## PR summary

### What
A query for the photo run items of one room.

### Why / Intent
The photo run of the capture page contract: one tap per item, in template order, under `EVERY_RATED_ITEM` only.

### How / Behaviour
The items of the room snapshot, filtered by the run rules, each with its rating state.

### System impact
No caller yet; wave 2b connects the camera. Capture photo counts now include pending photos of unrated items.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoRunItemsTest` has 5 tests on real SQLite. Seven guard mutants each fail a named test. `InspectionRepositoryTest` passes unchanged.

### Risk
Low.

### Ownership
Card T2-CAP2-RUN-ITEMS, plan `plans/capture-2.md`.

### Docs
None.
