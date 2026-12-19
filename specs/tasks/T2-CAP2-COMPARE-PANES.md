---
id: T2-CAP2-COMPARE-PANES
title: ComparePanes pairs a current room or item with an earlier inspection and returns one of the five pane outcomes with its photo
status: todo
depends_on: [T2-CAP2-SCHEMA-V7]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-ITEM-PHOTO, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/history/ComparePanes.kt
  - android/core/src/test/kotlin/nz/myinspection/core/history/ComparePanesTest.kt
  - specs/tasks/T2-CAP2-COMPARE-PANES.md
plan_ref: plans/capture-2.md
requirements:
  - R1. ComparePanes.pane shall pair the current room with the active room of the earlier inspection that has the same room key and instance number, and return NO_MATCH when none exists.
  - R2. For an item that is not ROOM_PANORAMA, the target shall be the photos of the paired room that name its stable id or the active item row with that stable id; pane shall return NO_MATCH when neither that row nor such a photo exists.
  - R3. For a room photo or a ROOM_PANORAMA item, pane shall use the room photos of the paired room, which have no item row and no stable id.
  - R4. pane shall name the first photo of the target by creation time, then id, and return NO_PHOTO when the target has none.
  - R5. pane shall return ARCHIVED when the local state of the photo is ARCHIVED or RESTORING, READY when PhotoReadable says it is readable, and FAILED otherwise, also when PhotoReadable throws.
forbid:
  - A change to a frozen path, or a file read or decode inside :core
non_goals:
  - "The overlay, the layouts and the labels of compare-panes (wave 2b)"
  - "The other photos of a target; MEDIA_PREVIEW reaches them"
acceptance:
  - "A1 [R1][R3][R4] ComparePanesTest - the kitchen room photo and the ROOM_PANORAMA item KIT-ROOM-01 both show room-1, the first by time then id of three room photos; an earlier pending KIT-TAP-01 photo is not a room photo (dod)."
  - "A2 [R1][R2][R4] ComparePanesTest - BED-WALL-01 shows wall-1 in the first bedroom and wall-2 in the second; KIT-TAP-01, a pending photo with no item row, shows tap-0; KIT-BENCH-01, rated with no photo, reads NO_PHOTO, and with its row gone NO_MATCH (dod)."
  - "A3 [R1] ComparePanesTest - once the earlier bedroom is removed, BED-WALL-01 reads NO_MATCH (dod)."
  - "A4 [R5] ComparePanesTest - an ARCHIVED and a RESTORING photo read ARCHIVED; an unreadable photo reads FAILED with its id, and a PhotoReadable that throws reads FAILED (dod)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.history.ComparePanesTest"
dod_exit: 0
dod_assert: ComparePanesTest passes on real SQLite - rooms pair by key and instance, items also by stable id with or without an item row, a ROOM_PANORAMA item uses the room photo, the pane names the first photo by time then id, and each of the five outcomes appears for its case.
review_gate: codex {verdict:pass}
budget: 150
size_exception: "owner pre-approval 2026-12-13: growth below 200 lines; 167 lines, extra A3 test and mutant assertions (Codex AGREE 2026-12-19)"
hygiene: R4 mutants, each must fail a named test - the newest photo is shown (A1); a ROOM_PANORAMA item looks for an item photo (A1); RESTORING reads READY (A4); an unreadable photo reads READY (A4); a missing item reads NO_PHOTO (A2); a room pane includes pending item photos (A1); a pending photo is ignored (A2); no id tie-break (A1); the instance number is ignored (A2); a throwing read reads READY (A4)
doc_sync: None after merge.
---

# T2-CAP2-COMPARE-PANES

## Deliverable
`ComparePanes.pane(roomInstanceId, stableId, earlierInspectionId)` pairs a current room or item with an earlier inspection and returns one of the five pane outcomes with its photo.
New: `PaneOutcome`, `EarlierPane`, `PhotoReadable` and `ComparePanes` in `core/history/ComparePanes.kt`, and `ComparePanesTest`.

## Why
`context/DESIGN.md` (Compare, Pairing and Outcomes): core pairs rooms by room key and instance number and items also by stable ID, names one photo for each pane, and states exactly one outcome. The UI derives none of them.
This is the second core part of the rewrite of `T3-HISTORY-COMPARE`.

## Design notes
- The queries exist: `roomInstanceQueries.selectActiveByIdentity`, `inspectionItemQueries.selectActiveByRoomAndStableId`, `photoQueries.selectByRoomInstance` and `mediaArchiveQueries.selectLocalAssetStateByPath`.
- `ROOM_PANORAMA` is read from the current inspection's template version.
- A room photo has `inspection_item_id` and `item_stable_id` both NULL, the rule of T2-CAP2-ITEM-PHOTO.
- An item photo names its stable id, its item row, or both. A photo of an earlier inspection saved before its rating names only the stable id (plan, open item 6), and the pane still finds it.
- `NO_MATCH` for an item means the earlier room has neither its item row nor a photo of its stable id. A row without a photo reads `NO_PHOTO`.
- `PhotoReadable` is a port. `:app` answers it from its media store; `:core` opens no file.
- The first photo by creation time is the recommendation of owner question 4 of the plan.

## Size estimate
A prototype on the stack of the 8 earlier wave 3 cards changes 127 lines: 40 in `ComparePanes.kt`, 87 in `ComparePanesTest.kt`.
The budget of 150 is the cap; 1.25 times the count is 158. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `ComparePanesTest` passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only: exit 1 in 26 s on the stack of all fourteen prototypes with `ComparePanes.kt` set aside, on the test before room-1b got its own hash, `Unresolved reference 'ComparePanes'`.
- GREEN and control on the final test: exit 0 in 20 s on the stack of all fourteen prototypes. ComparePanesTest 3/3.
- Control of the first mutant batch: the same DoD on the stack of all fourteen prototypes with the test before room-1b got its own hash, exit 0 in 17 s. ComparePanesTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| C1 | the pane shows the newest photo | ComparePanesTest, `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo`; ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |
| C2 | a ROOM_PANORAMA item looks for an item photo | ComparePanesTest, `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo` |
| C3 | RESTORING reads READY | ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |
| C4 | an unreadable photo reads READY | ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |
| C5 | a missing item reads NO_PHOTO | ComparePanesTest, `an item pairs by room instance and stable id, a pending photo counts, no photo reads NO_PHOTO, and no item reads NO_MATCH` |
| C6 | a room photo set includes pending item photos | ComparePanesTest, `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo`; ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |
| C7 | a photo saved before the rating is ignored | ComparePanesTest, `an item pairs by room instance and stable id, a pending photo counts, no photo reads NO_PHOTO, and no item reads NO_MATCH` |
| C8 | photos of the same time are not ordered by id | ComparePanesTest, `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo`; ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |
| C9 | the room instance number is ignored | ComparePanesTest, `an item pairs by room instance and stable id, a pending photo counts, no photo reads NO_PHOTO, and no item reads NO_MATCH` |
| C10 | a failing read reads READY | ComparePanesTest, `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` |

C6 survived the first revision of the test, which had no pending item photo. The first revision also read NO_MATCH for an earlier pending photo; C5 and C7 guard that branch. C8 survived the second revision, because the active-photo index on room and content hash listed room-1 first. The final test gives room-1b the lower hash. C8 ran on the final test; the other mutants ran on the test before it.
Each mutant ran alone on the stack of all fourteen prototypes, and its file was restored and compared by SHA-256.

Run of 2026-12-19 on base aae7fc46.
- The earlier inspection stays a draft, because the photo insert queries refuse a finalized inspection. `pane` does not read the finalized state.
- RED A5, test only on the base (commit 5d4b1db6): the DoD exits 1 in 52 s, `Unresolved reference 'ComparePanes'` in `:core:compileTestKotlin`.
- Behavioural RED: the test with a stub `pane` that always returns NO_MATCH. The DoD exits 1 in 63 s, and all 4 tests fail on an assertion, for example `expected [EarlierPane(outcome=READY, photoId=room-1, relPath=photos/room-1.jpg)] but found [EarlierPane(outcome=NO_MATCH, photoId=null, ...`.
- GREEN: the DoD exits 0 in 22 s. ComparePanesTest 4/4.
- After GREEN, the A1 test got one assertion: the room pane of the second bedroom reads NO_PHOTO, because its only photo names an item row. It kills C12.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo` | pass |
| A2 | `an item pairs by room instance and stable id, a pending photo counts, no photo reads NO_PHOTO, and no item reads NO_MATCH` | pass |
| A3 | `a removed earlier room reads NO_MATCH` | pass |
| A4 | `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED` | pass |
| A5 | the DoD on the base with the new test only | exit 1, compile error above |

| Mutant | Change | Failing test |
| --- | --- | --- |
| C0 | control, no change | none, exit 0, 4/4 |
| C1 | the newest photo is shown | A1, A4 |
| C2 | a ROOM_PANORAMA item looks for an item photo | A1 |
| C3 | RESTORING reads READY | A4 |
| C4 | an unreadable photo reads READY | A4 |
| C5 | a missing item reads NO_PHOTO | A2 |
| C6 | a room pane includes pending item photos | A1, A4 |
| C7 | a pending photo is ignored | A2 |
| C8 | no id tie-break | A1, A4 |
| C9 | the instance number is ignored | A2, A3, A4 |
| C10 | a throwing read reads READY | A4 |
| C11 | a photo that names only the item row is ignored | A2, A3, A4 |
| C12 | a room pane includes photos that name an item row | A1 |
| C13 | an item takes the photo of any stable id | A2 |
| C14 | every item defined in the template counts as ROOM_PANORAMA | A2, A3, A4 |
| C15 | any ROOM_PANORAMA item of the template makes every item a room target | A2, A3, A4 |
| C16 | ARCHIVED reads READY | A4 |

Each mutant ran alone through the DoD on the final test file, and each compiled. The production file was restored after each mutant, and its SHA-256 matched the original.

Attempt 1 passed R3 decision 1. CI run 50432431477 of PR 619 was cancelled at the 20-minute job limit. The step `Gradle online build` stopped producing output after `:core:build`, before `:app:packageRelease` finished. The owner's continuation returned the run to BUILD. Attempt 2 merges master 17377d9d, which changes only card files, and keeps the code and tests of attempt 1.

## PR summary

### What
The pairing and the outcome of each earlier compare pane.

### Why / Intent
U3 of `plans/capture-2.md`: compare earlier photos of the same room or item, paired by core.

### How / Behaviour
Pair the room by key and instance, and the item also by stable id. Pick the first photo by time, then id. Read its local state, then ask the port if it is readable.

### System impact
No caller yet; wave 2b connects `compare-panes`.

### Security
Not applicable: no new input from outside the app. The port returns a boolean and no bytes.

### Tests and review
`ComparePanesTest` has 4 tests on real SQLite. Each of 16 mutants fails a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-COMPARE-PANES, plan `plans/capture-2.md`.

### Docs
None.
