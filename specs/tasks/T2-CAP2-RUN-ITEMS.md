---
id: T2-CAP2-RUN-ITEMS
title: photoRunItems lists the photo run items of a room in template order, and a pending item photo takes an item out of the run
status: merged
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
