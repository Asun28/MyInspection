---
id: T2-CAP2-UI-RUN-RULES
title: PhotoRound leads the camera through the items of a room that need a photo, one confirmed photo or one skip at a time
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/PhotoRound.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/PhotoRoundTest.kt
  - specs/tasks/T2-CAP2-UI-RUN-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep on 132e6e18b (2027-01-02), android/app/src/main, for PhotoRound and for a call of PhotoRun.items and PhotoRun.save: no match, so no screen starts a photo run yet. The card adds two files and changes no caller."
requirements:
  - R1. WHEN a photo run starts, round shall take the items that core lists for the room, in the order of core, and the rating choice of that moment. IF core lists no item or the read fails, THEN it shall give no run.
  - R2. WHEN core has the photo of the current item, the run shall go to the next item and count that photo once.
  - R3. IF core does not take the photo, THEN the item shall stay, and a second try shall give the same item and the same rating choice.
  - R4. WHEN the user skips the current item, the run shall go to the next item without a save and without a count. While the camera takes or saves a photo, while a failed photo waits, and after the last item, a skip shall do nothing.
  - R5. During the run its words shall name the current item and its place among the items of the start. After the last item they shall tell how many items have a photo.
  - R6. IF a photo comes after the last item, THEN the run shall give it to no item and shall report it as not stored.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A rule in :app that decides which item needs a photo. PhotoRun.items in :core stays the authority
  - A type of Android, of CameraX or of the media package in PhotoRound.kt
non_goals:
  - "The write of a run photo from the camera through PhotoRun.save, which rates an unrated item OK: a service card of the media package"
  - "The button, the camera page with Skip and Done, and Rate OK on photo from the stored defaults: the page card, with its emulator run. Until then nothing makes a PhotoRound"
  - "Retake, the last photo on the screen and its status choices: T2-CAP2-UI-CAMERA-RETAKE and its page card, both not registered. Neither calls PhotoRound, so neither moves the run"
acceptance:
  - "A1 [R1] PhotoRoundTest - a run of sink and oven visits them in this order, with the room of the run. An empty list and a failed read give no run. The button reads 'Photograph 1 item' and 'Photograph 12 items' (dod)."
  - "A2 [R2][R3][R5] PhotoRoundTest - on a real CameraPage the words stay 'Oven, 1 of 2' during the save and after a failure, and the photo waits. The second try gives the same photo, item and rating choice, with the choice on and with it off, and then the words read 'Sink, 2 of 2' (dod)."
  - "A3 [R4][R5] PhotoRoundTest - a skip during a save and one with a failed photo change nothing. Later a skip goes on without a save. After one photo and two skips the words read '1 of 3 items photographed', also after one more skip (dod)."
  - "A4 [R2][R5][R6] PhotoRoundTest - two photos read 'All 2 items photographed', and one reads '1 item photographed'. A photo after the end reaches no item and waits as not stored. Without a draft the words give the place only (dod)."
  - "A5 [R2] PhotoRoundTest - two saves that run for one item move the run once (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: no photo and no skip moves the run, and the label has no noun. The five tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: PhotoRoundTest passes - the items of core in their order, one step for each confirmed photo or skip, and the words of each place and of the end. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a failed photo moves the run (A2); two saves move it twice (A5); a photo does not move it (A1); a photo is not counted (A4); a skip during a save (A3); a skip with a failed photo (A3); a skip counts as a photo (A3); the rating choice is always on (A2); the choice is lost (A2); another order (A1); a run without an item (A1); a failed read escapes (A1); a photo after the end reads as stored (A4); a wrong place (A2); a total that shrinks (A2); a skipped item is hidden at the end (A3); one item reads as many at the end (A4); one item reads as many on the button (A1)
doc_sync: None after merge.
---

# T2-CAP2-UI-RUN-RULES

## Deliverable
The rules of the photo run of a room, without a screen (issue #706, screen fix 4).
New: `PhotoRound.kt` and `PhotoRoundTest`.

## Why
With a photo for every rated item, the user opens and closes the camera once for each item. Issue #709 counts the taps of an inspection with 92 photos.
`context/DESIGN.md`, "Photos and camera": `Photograph {N} items` starts one camera session for the items of the room that still need a photo. The camera names the item and its position, such as `Oven, 3 of 12`, goes on after each confirmed save, and offers `Skip`.
These rules need no camera, so a JVM test holds them together with `CameraPage`.

## Decisions
- `save` stands between `CameraPage` and the write: `CameraPage` keeps the photo and the one save at a time, and the run adds the item. So a second try of the camera page goes to the same item without a new rule.
- The camera page passes its state to `skip`, and no caller has to repeat the condition of R4.
- `{N}` is the number of items at the start, also in each position, as `context/DESIGN.md` says.
- For a run of one item the texts are `Photograph 1 item` and `1 item photographed`. `context/DESIGN.md` gives only the plural form.
- An item that the draft does not hold reads as its room, and without a draft only the place shows. `CaptureDraft?.target` decides this for the camera today.
- A failed read of the items gives no run, as an empty list does. Each item then keeps its own `Take photo`.

## Not proven
- `context/DESIGN.md` allows no `Skip` during `Retake`, and `Import` in a run also saves to the current item. `skip` reads only the state of `CameraPage`. The card that adds one of the two has to block `Skip` while it runs; otherwise a stored photo can miss the count.
- After the end of the process the run does not come back. `context/DESIGN.md` says so: the button then counts the items that remain.
- No device run, because no page uses this file. The page card runs it on the emulator.

## Order
- It only adds files, so it runs beside each other card.
- Next: T2-CAP2-SVC-CAMERA-RUN, which lets `CameraPhotos` write through `PhotoRun.save`, and then the page card, T2-CAP2-UI-RUN-PAGE. Both are not registered. That card adds `PhotoRound.kt` to the Coverage of the verify-main-screen skill.

## Size estimate
The prototype changes 105 lines: `PhotoRound.kt` 41, `PhotoRoundTest.kt` 64, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 132e6e18b, in one worktree with the prototypes of the three rule cards of this day.
- RED: exit 1. The five tests of PhotoRoundTest failed on their assertions. All other tests of the two packages passed.
- GREEN: exit 0 for `feature.property`, `feature.inspection` and `:app:lintDebug`. The five tests pass.
- Mutants: each of the eighteen of the hygiene line fails the test that it names, and the unchanged copy passes.

## Attempt evidence
Base 11d27ad0f. RED commit 7025384de (the test and stubs). All runs 2027-01-02.

| Item | Proof in `PhotoRoundTest` | Result |
|---|---|---|
| A1 | `a run starts with the items of core in their order, and without an item or after a failed read there is none` | pass |
| A2 | `only a photo that core has moves the run, and a second try is for the same item with the same rating choice` | pass |
| A3 | `Skip moves on without a save, and not during a save, while a failed photo waits or after the last item` | pass |
| A4 | `the end counts each photo once, and a photo after it goes to no item` | pass |
| A5 | `two saves for one item move the run once` | pass |
| A6 | One run of the `dod_command` on 7025384de: exit 1, 79 tests, 5 failed. The report has the timestamps 10:41:01Z to 10:41:03Z | the five tests fail on their assertions, table below |

RED assertions on 7025384de:

| Item | Assertion failure |
|---|---|
| A1 | expected the picks for `sink` and `oven` in this order, but found another list |
| A2 | `expected [Sink, 2 of 2] but found [Oven, 1 of 2]` |
| A3 | `expected [[Tap, 3 of 3, 2]] but found [[Oven, 1 of 3, 2]]` |
| A4 | `expected [[All 2 items photographed, 1 item photographed]] but found [[Oven, 1 of 2, Oven, 1 of 1]]` |
| A5 | `expected [Sink, 2 of 3] but found [Oven, 1 of 3]` |

Guard sweep on 77c760943, one Gradle run, the unchanged copy passes. After it only one comment in `PhotoRound.kt` changed. Each of the 18 mutants of the hygiene line fails the test that the line names:

| Guard | Loosened form | Failing item |
|---|---|---|
| `problem == null` in `save` | removed | A2 |
| `index == at` in `save` | removed | A5 |
| `camera.canTake` in `skip` | removed; `!camera.isBusy` | A3 |
| `pick ?: return NOT_STORED` | returns null | A4 |
| `isNotEmpty` in `round` | removed | A1 |
| `catch (e: Exception)` in `round` | catches `IOException` only | A1 |
| `photographed < items.size` | never true | A3 |
| `items.size == 1` in `words`, `count == 1` in the label | never true | A4, A1 |
| No stop of `skip` after the last item | equivalent: the index only grows past the end, where `pick`, `save` and `words` give the same answers | none |

Size: 105 added lines outside this file (41 and 64), budget 120.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
