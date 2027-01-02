---
id: T2-CAP2-SVC-CAMERA-RUN
title: In a photo run the camera and the import store an item photo with its OK rating in one transaction, and a repeated photo adds nothing twice
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunCommandTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - specs/tasks/T2-CAP2-SVC-CAMERA-RUN.md
plan_ref: plans/capture-2.md
sweep: "git grep on 132e6e18b (2027-01-02) under android for recordLanded and PhotoRun.save: both pipelines of :app call recordLanded, which calls PhotoRun.record or PhotoRun.replace, and no code of :app calls PhotoRun.save. recordLanded in PhotoIngestOutcome.kt and its callers do not change."
requirements:
  - R1. WHEN the record step of a photo run gets an item photo, PhotoRun.inRun shall store it through PhotoRun.save with the rating choice of the run. It shall record a photo of the room as before.
  - R2. IF the rating or the photo cannot be written, THEN core shall keep neither, and a later photo shall store both.
  - R3. WHEN core gets a photo that the item already has, with its file still in place, PhotoRun.save shall add no photo and shall give Recorded with the id of the stored one. It shall rate the item only when the choice is on and the item has no rating.
  - R4. IF the room has the content already for another target, THEN PhotoRun.save shall give AlreadyInRoom and shall leave the item unrated.
  - R5. IF the draft was discarded, THEN a repeat shall give RejectedByGuard and shall leave the item unrated.
  - R6. IF an item photo of a run has a privacy mark, THEN core shall not store it, because PhotoRun.save takes no mark.
  - R7. IF the item has a rating, THEN a new photo of the run shall keep the rating and its note.
  - R8. IF the inspection is finished, THEN core shall change no photo and no rating.
forbid:
  - A change to a frozen path, to a query or to context/DESIGN.md, or a new dependency
  - A rating or a second transaction in :app
  - A changed line in an existing test
non_goals:
  - "The button, the camera page in a run and its words: T2-CAP2-UI-RUN-RULES and the page card. Until then nothing calls inRun"
  - "A privacy mark of a run photo. The camera sets none today"
  - "A status from the panel of the last photo"
acceptance:
  - "A1 [R1] PhotoRunCommandTest, on real SQLite - in a run a photo of the room and an item photo with the choice off leave no rating. An item photo with the choice on brings GOOD. Each of the three photos names its target, its source CAMERA and its time (dod)."
  - "A2 [R2] PhotoRunCommandTest, on real SQLite - when the insert of the rating fails, core has no rating and no photo, and it does not discard the new file. When the insert of the photo fails, core has neither, and it discards the new file once. The next photo stores one rating and one photo (dod)."
  - "A3 [R3][R7] PhotoRunCommandTest, on real SQLite - a repeat with the choice on rates the unrated item and adds no photo. The next repeat changes no row. After the user rates the item POOR with a note, a repeat and a new photo keep both. Each repeat gives the id of the first photo (dod)."
  - "A4 [R4] PhotoRunCommandTest, on real SQLite - the content of the room photo gives AlreadyInRoom for an unrated item, which stays unrated, and the room keeps its one photo (dod)."
  - "A5 [R5][R6] PhotoRunCommandTest, on real SQLite - an item photo with a privacy mark throws, and the room has no photo. After a discard of the draft, a repeat for an unrated item gives RejectedByGuard, and the item has no rating (dod)."
  - "A6 [R1] PhotoImportTest - the record step of :app calls save with the inspection of the room, the item, the choice, the plan, the id, the source and the time, for the choice on and off. After an old photo that is gone it calls the same save (dod)."
  - "A7 [R8] PhotoRunCommandTest, on real SQLite - in a finished inspection a new photo and a repeat for the rated item give RejectedByGuard, and core discards the new file once. A new photo for an unrated item with the choice on throws. Each row of the two rooms stays as it was (dod)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests and an inRun that changes nothing. The five new tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.media.Photo*WiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*"
dod_exit: 0
dod_assert: PhotoRunCommandTest and PhotoImportTest pass - a run photo and its rating are stored together or not at all, and a repeat adds neither again. The other named tests pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a run photo brings no rating (A1); the choice off still rates (A1); a photo of the room is not recorded (A1); the source is lost (A1); the time is lost (A1); the rating is committed before the photo (A2); a repeat is not recognised (A3); a stored photo leaves its item unrated (A3); the content of another target reads as refused (A4); the content of another target rates the item (A4); a repeat rates an item of a discarded draft (A5); a new photo overwrites a rating and its note (A3); a repeat in a finished inspection reads as stored (A7); a marked photo is stored without its mark (A5)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CAMERA-RUN

## Deliverable
The service behind the photo run (issue #706, screen fix 4).
New: `PhotoRun.inRun(rateOk)`. Changed: `PhotoRun.save` recognises a photo that the item already has.

## Why
`context/DESIGN.md`, "Photos and camera": with `Rate OK on photo` on, each confirmed photo of a run attaches the photo and rates an unrated item `OK` in one core operation. `Import` in a run follows the same rule.
`PhotoRun.save` does that, and nothing of `:app` calls it. The camera and the import both end in `recordLanded`, which calls `PhotoRun.record`, and that changes no rating.

## Decisions
- **`inRun` and no new parameter.** It gives a `PhotoRun` whose `record` is the save of the run. The page card passes `photoRun.inRun(rateOk)` to `cameraPhotos` and `photoImport`, and no signature and no fake in `:app` changes.
- **The order.** The pipeline publishes the file first. Then one transaction writes the rating and after it the photo, so that the photo links to the new row of the item. An error in either write rolls both back.
- **The new file after an error.** When the photo cannot be written, the recorder discards the file at once. When the rating cannot be written, the recorder did not run. The publication lease then keeps its marker, and the photo cleanup deletes the file, as after each other error before the record.
- **A repeat.** The answer of a first save can be lost, and the user taps `Try again`. The same bytes then give the same content, and `save` used to fail on the unique index of room and content. Now it gives the stored photo, as `record` does.
- **A repeat still rates an unrated item.** The choice can have been off at the first save. An existing rating and its note never change, for a repeat and for a new photo.
- **A stored photo whose file is gone.** The pipeline then writes a new file, and the insert fails on the unique index, as in `record`. Core keeps neither the photo nor a rating and discards the new file.
- **A finished inspection.** Core refuses each write. For an unrated item with the choice on, the insert of the rating throws, so the caller gets an error and not `RejectedByGuard`. `Finish inspection` needs a rating of each item, so no screen leads there.
- **`Retake` in a run.** `replace` does not change. When the old photo is gone already, the new one counts as a photo of the run and can rate an unrated item.
- **A discarded draft.** The insert of a rating does not see the discard, and the insert of an item photo does. A repeat writes no photo, so `save` asks for the state of the draft first, as `record` does.
- **A privacy mark.** `PhotoRun.save` takes none. The report could then show a photo that the user marked. So `inRun` refuses the mark with an error, and `Try again` would give the same error.

## Not proven
- No JVM test has an Android bitmap. The step from the bitmap to the record step has its tests in T2-CAP2-SVC-CAMERA-PHOTO and T2-CAP2-SVC-PHOTO-ANSWER and does not change.
- No device run, because no page calls `inRun`. The page card runs it on the emulator.

## Order
- It needs no other open card. T2-CAP2-UI-RUN-RULES holds the order of the items and shares no file with it. The page card of the photo run needs both.
- The page card offers no privacy mark for a new photo of a run until `PhotoRun.save` takes one. `context/DESIGN.md` wants the mark on the camera, so that card or one before it adds the parameter.

## Size estimate
The prototype changes 88 lines: `PhotoRun.kt` 28, `PhotoRunCommandTest.kt` 51, `PhotoImportTest.kt` 9, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 in one worktree with the prototype: RED, GREEN and thirteen mutants on 11d27ad0f, `:app:lintDebug` and the mutant with two transactions on 132e6e18b. That mutant ran before the checks of R7 and R8 were added.
- RED: exit 1. The five new tests failed on their assertions: four of PhotoRunCommandTest and one of PhotoImportTest. All other tests of the command passed.
- GREEN: exit 0 for the `dod_command`, and for `:app:lintDebug`.
- Mutants: each of the fourteen of the hygiene line fails the test that it names. The unchanged copy passes.

## Attempt evidence
Base acc2fc147. RED commit 23f7ccd8c (the tests and an `inRun` that changes nothing). Code commit fcbf62f08. All runs 2027-01-02.
The tests of `PhotoRunCommandTest` run on real SQLite:
- T1 `in a run an item photo brings the OK rating when the choice is on, and a photo of the room brings none`
- T2 `when the rating or the photo cannot be written, neither stays, and a second try stores each once`
- T3 `a repeated run photo adds no photo and no rating, the content of another target leaves the item unrated, and a finished inspection keeps its rows`
- T4 `in a run an item photo with a privacy mark is not stored, and a repeat after a discard brings no rating`

T5 is in `PhotoImportTest`: `in a run the record step stores a photo through the save of the run, also after an old photo that is gone`

| Item | Proof | Result |
|---|---|---|
| A1 | T1 | pass |
| A2 | T2: a trigger makes the insert of the rating fail, then the insert of the photo | pass |
| A3 | T3, up to the rating POOR with the note | pass |
| A4 | T3, the content of the room photo for an unrated item of that room | pass |
| A5 | T4 | pass |
| A6 | T5 | pass |
| A7 | T3, after the finish of the inspection | pass |
| A8 | One run of the `dod_command` on 23f7ccd8c, 11:07:24Z to 11:09:52Z: exit 1, 212 tests, 5 failed | the five new tests fail on their assertions, table below |

RED assertions on 23f7ccd8c:

| Test | Assertion failure |
|---|---|
| T1 | `expected [[(BED-WALL-01, GOOD)]] but found [[]]` |
| T2 | `Expected an exception to be thrown, but was completed successfully` |
| T3 | `expected [([one], [GOOD])] but found [([one], [])]` |
| T4 | `Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully` |
| T5 | expected the calls `pathContext` and `save`, but found another list |

GREEN on fcbf62f08, 11:10:09Z to 11:12:49Z: exit 0, 212 tests, 0 failed. The oldest timestamp in the reports of both runs is after the start of its run.

What happens to the data of the user:

| Case | Rows after the call | Proof |
|---|---|---|
| The item has the rating POOR and a note | Both stay, after a repeat and after a new photo | T3 |
| The rating or the photo cannot be written | Neither is there | T2 |
| The same photo comes again | One photo and one rating, as before | T3 |
| The inspection is finished | Each photo and each rating of the two rooms stays | T3 |

Guard sweep on fcbf62f08, one Gradle run. The unchanged copy passes its 17 tests, and each changed copy fails:

| Guard or step | Loosened form | Failing test |
|---|---|---|
| `rateOk` in `inRun` | always false; always true | T1, T2, T3; T1, T4 |
| `itemStableId ?: return record` | the photo of the room is not recorded | T1 |
| `require(!target.privacyFlag)` | removed | T4 |
| `source`, `exifTimeMs` in `inRun` | IMPORTED; null | T1 |
| `storedBefore` in `save` | never finds a photo | T3 |
| A stored photo still rates its item | no rating for a stored photo | T3 |
| `isElsewhere` in the answer | reads as refused | T3 |
| A refusal for the content of another target | reads as recorded, so the rating stays | T3 |
| `recheckDraft` for a repeat | removed; lets a finished inspection through | T3, T4; T3 |
| No new rating over an old one | each new photo writes GOOD | T3 |
| One transaction | the rating is committed before the photo | T2, T3, T4 |

Not proven: no test ends the process between the two writes. One SQLite transaction holds both.

Size: 88 changed lines outside this file (28, 51 and 9), budget 120.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
