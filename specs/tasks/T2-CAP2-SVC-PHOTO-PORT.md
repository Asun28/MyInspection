---
id: T2-CAP2-SVC-PHOTO-PORT
title: PhotoRun gives the path context and the stored files of a photo, and records a room photo or an item photo outside a photo run
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-UI-PHOTO-SAVE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunCommandTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-PORT.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'PhotoAssociationRecorder(' eac29685a -- android/*/src/main (2026-12-28): PhotoRun.kt only, for a photo of a run. git grep -n 'selectActiveAssetsByPropertyAndContentHash' eac29685a -- android/*/src/main/kotlin: only a comment in PhotoIngest.kt, no caller. git grep -n 'PhotoWrite\\.' eac29685a -- android/app/src: no use, so the new value breaks no when."
requirements:
  - R1. WHEN pathContext gets the id of a room instance, PhotoRun shall return the property and the inspection of that room.
  - R2. WHEN activeAssets gets a property and a content hash, PhotoRun shall return the paths of the active photos of that property with that content, and of no other property.
  - R3. WHEN record gets a landed photo of a room, or of an item by its stable id, in an active draft, PhotoRun shall store the photo with its source, capture time and privacy flag, and shall change no rating and no note.
  - R4. IF the draft recheck refuses the inspection, THEN record shall store nothing and return RejectedByGuard. orphanedFileRemains shall then be true for a new file, because record has not deleted it.
  - R5. WHEN the target already has an active photo with the content and the file of a reuse plan, record shall store nothing and return Recorded with the id and the path of that photo.
  - R6. IF the room already has an active photo with the content of a reuse plan for another target or in another file, THEN record shall store nothing and return AlreadyInRoom.
  - R7. IF the target names its item by the item row, THEN record shall fail and store nothing.
  - R8. IF the assembly is retired, THEN record shall write nothing and return Unavailable.
  - R9. IF the insert refuses a new photo or fails, THEN record shall discard its new file once. It shall return RejectedByGuard for a refusal and throw a failure.
forbid:
  - A change to a frozen path, to PhotoAssociationRecorder or to a stored photo of another target
  - A database, driver, query, file or path type in a public member of PhotoRun.kt
  - A rating or a note that record writes
non_goals:
  - "The file work and the first caller: T2-CAP2-SVC-PHOTO-IMPORT"
  - "A room that does not exist: pathContext and record throw. Both pipelines call pathContext before they write a file"
  - "One photo as the evidence of two items of one room: the unique index idx_photo_active of the frozen Photo.sq allows one active row for each room and content"
  - "A new photo with the content of an active photo whose file is lost. The unique index refuses it, and R9 applies. The user takes another photo"
  - "A change of the privacy flag after the save: no query of the frozen Photo.sq does it"
acceptance:
  - "A1 [R3] PhotoRunCommandTest - after the only room photo is gone, a new room photo ends the gap ROOM_PHOTO. A photo of an unrated item is stored. After the rating FAIR with a note that item has no gap, and one more photo changes neither the rating nor the note. The first two rows hold the item, the source, the time and the flag of the call, and no status exists before the rating (dod)."
  - "A2 [R1][R2] PhotoRunCommandTest - the path context names the property and the inspection. activeAssets finds the path of a stored content, and gives nothing for another content, for another property and after the photo is removed (dod)."
  - "A3 [R4][R9] PhotoRunCommandTest - a photo for the item that uses the room photo gives RejectedByGuard, and its new file is discarded once. A room photo for a discarded draft gives RejectedByGuard with orphanedFileRemains true, discards nothing and stores no row. For a reuse plan orphanedFileRemains is false (dod)."
  - "A4 [R5][R6][R9] PhotoRunCommandTest - the same content for the same target gives the id of the stored photo, for the room and for an item. It gives AlreadyInRoom for another item of the room, for the room when an item row has it, and for the same target in another file. In another room it is stored with the same path. A new plan with a stored content throws and discards its new file (dod)."
  - "A5 [R7][R8] PhotoRunCommandTest - a target with an item row throws, a retired assembly gives Unavailable, and neither discards a file or stores a row (dod)."
  - "A6 CommandSurfaceTest passes unchanged - the public members of PhotoRun name no database, driver, query, file or path (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests and the three members with fixed answers: an empty path context, no stored files, and AlreadyInRoom. The five new tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoRun*" --tests "nz.myinspection.core.application.CommandSurfaceTest"
dod_exit: 0
dod_assert: PhotoRunCommandTest passes on real SQLite in memory - a room photo and an item photo outside a run are stored once for their target and rate nothing, and a discarded draft, a retired assembly and a photo that the room has for another target store nothing. The other tests of PhotoRun and CommandSurfaceTest pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - activeAssets gives nothing (A2); it gives the files of every property (A2); record does not check the draft (A3); a refused new file is not named (A3); the file of a refused photo is not discarded (A3); a stored content is inserted again (A4); a photo of another target counts as stored for this one (A4); a photo in another file counts as stored (A4); a photo that names only the item row counts as a room photo (A4); a new plan with a stored content leaves its file (A4); a target with an item row is taken (A5); record works after the assembly is retired (A5)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-PORT

## Deliverable
The records that the ingest of one photo needs (issue #706, screen fix 3, and open item W1 of the plan).
Changed: `PhotoRun.kt` with three new members, and `PhotoRunCommandTest`.

## Why
Open item W1: `PhotoRun` covers the record step of a run photo and of a retake. It does not cover the path context, the reuse lookup, a room photo or an item photo outside a run.
Both pipelines of `:app` need all of these. A screen gets no database, so nobody can call a pipeline today. Finalize needs a room photo for each room with a panorama item, so no inspection can be finished.

## Design notes
- The members are in `PhotoRun` and not in a new port. It holds the same recorder, gate and outcome type, `AppServices` has it already, and `CommandSurfaceTest` walks it already.
- `record` checks the draft in its own transaction. `Photo.insert` refuses a finished inspection, but it takes a room photo for a discarded draft, and `Photo.sq` is frozen. `insertItemPhoto` refuses both.
- After that refusal the file stays, and `orphanedFileRemains` says so. The publication lease of the ingest then keeps its marker, and the photo cleanup deletes the file. This is the path that `PhotoIngestPendingLease` has for this answer.
- `finalize` counts an item photo by its stable id. So `record` takes no target that names the item row.
- An unrated item takes a photo, because `insertItemPhoto` takes one before the item has a row.
- The user can choose the same photo twice. Without R5 and R6 the second insert throws on `idx_photo_active`. With R5 a second try after an unclear failure is safe.
- `AlreadyInRoom` is a value of `PhotoWrite`, because `PhotoAssociationResult` is also the answer of the photo run and of the retake, which cannot give it.

## Order
- This card has no open dependency. It shares no file with a registered card that can start now.
- T2-CAP2-SVC-PHOTO-IMPORT follows and is the first caller.
- T2-MEDIA-SYMLINK-PROOF is no dependency: this card opens, writes and deletes no file. The discard is a parameter that `:app` gives.

## Size estimate
A prototype changes 114 lines: `PhotoRun.kt` 45, `PhotoRunCommandTest.kt` 69.
Checked by the drafter, 2026-12-28, with TestNG: `PhotoRunCommandTest` and `CommandSurfaceTest` pass, the five new tests fail on the stubs of the RED, and each mutant of the hygiene line fails the test that it names. The DoD command also passed with Gradle, on the tree with the prototypes of the four photo cards.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PhotoRunCommandTest` and `CommandSurfaceTest` passes.

## Attempt evidence
The RED commit is `d4554624`. The code is in `2a3be2e3`. The later commit changes only this card file.
The size is 116 changed lines by `git diff --numstat`, the card file not counted: `PhotoRun.kt` 45, `PhotoRunCommandTest.kt` 71.

| Item | Proof | Result |
|---|---|---|
| A1 | `PhotoRunCommandTest`: `a photo of the room and one of an unrated item end their gaps and rate nothing` | passed |
| A2 | `PhotoRunCommandTest`: `the path context names the property and the inspection, and a content is found in its own property only` | passed |
| A3 | `PhotoRunCommandTest`: `the item of the room photo and a discarded draft take no photo` | passed |
| A4 | `PhotoRunCommandTest`: `a stored photo counts once for its target, not for another one in the room, and again in another room` | passed |
| A5 | `PhotoRunCommandTest`: `a photo that names only the row of its item fails, and a retired assembly records nothing` | passed |
| A6 | `CommandSurfaceTest`, unchanged, both tests | see the DoD run |
| A7 | The RED run below | exit 1 |

The five tests passed on `2a3be2e3`, 2026-12-28, as the unchanged control copy of the mutant run. `aidlc card attempt` runs the whole DoD on the committed candidate.

One difference from the prototype: a photo of an imported report names only the row of its item (`ImportDraftWriter`). The prototype gave AlreadyInRoom for that same item. R5 asks for Recorded, so `record` reads the stable id from the row. The test of A4 has one more assertion for it.

### RED (A7)
The `dod_command` ran on `d4554624`, ended 2026-12-28T18:15Z: exit 1, 17 tests, 5 failures. Each failure is a `java.lang.AssertionError`:
- A1: expected two `Recorded` answers, found `[AlreadyInRoom, AlreadyInRoom]`.
- A2: expected the ids of the property and the inspection, found `PhotoPathContext(propertyId=, inspectionId=)`.
- A3: expected `RejectedByGuard`, found `AlreadyInRoom`.
- A4: expected `Recorded(photoId=one, reusedExistingAsset=true)`, found `AlreadyInRoom`.
- A5: expected an `IllegalArgumentException`, found the result `AlreadyInRoom`.

### Mutants
One Gradle run on `2a3be2e3`: the unchanged copy passes 12 tests, and each of the 15 mutants fails the test of the item in the table.

| Mutant | Fails |
|---|---|
| `activeAssets` gives nothing | A2 |
| `activeAssets` gives the files of every property | A2 |
| `record` does not check the draft | A3 |
| a refused new file is not named | A3 |
| the file of a reuse plan is named as left | A3 |
| the file of a refused photo is not discarded | A3, A4 |
| the recorder reports the discard as failed and leaves the file | A3, A4 |
| a stored content is inserted again | A4 |
| a photo of another target counts as stored for this one | A4 |
| a photo in another file counts as stored | A4 |
| a photo that names only the item row counts as a room photo | A4 |
| a new plan with a stored content takes the lookup, so it neither throws nor discards | A4 |
| the first photo of the room counts as the stored one, whatever its content | A4 |
| a target with an item row is taken | A5 |
| `record` works after the assembly is retired | A5 |
