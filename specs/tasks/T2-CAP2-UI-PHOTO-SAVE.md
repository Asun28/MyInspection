---
id: T2-CAP2-UI-PHOTO-SAVE
title: The capture page stores a chosen photo between its other saves, reads the draft again, and holds a failed photo until the user answers
status: todo
depends_on: [T2-CAP2-UI-PHRASE-RULES]
parallelizable_with: [T2-CAP2-SVC-PHOTO-PORT, T2-CAP2-SVC-PHOTO-IMPORT]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePhoto.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-PHOTO-SAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CapturePage(' on eac29685a with the prototypes of the registered cards up to T2-CAP2-UI-RESUME-PLACE (2026-12-28), android/app/src: the class, its one use in CaptureScreen.kt, and CapturePageTest.kt. The new parameter comes last and has a default, so CaptureScreen.kt does not change."
requirements:
  - R1. WHEN the user has chosen a photo and no save and no read runs, the page shall store it, and shall take no rating, step or second photo save during that time.
  - R2. WHEN the user has chosen a photo during a save or a read, the page shall store it after that save or read, also when that save fails.
  - R3. WHEN the save of a photo ends, the page shall read the draft again.
  - R4. IF core does not take a photo, THEN the page shall keep the photo, its target and the problem until a second try stores it, another photo takes its place, or the user gives it up.
  - R5. While a failed photo has no answer, the page shall do no waiting step, shall open no other note, shall take no new step, and shall not count as saved.
  - R6. While a failed photo has no answer, the page shall still store typed text.
  - R7. While the save of a photo runs, the page shall keep typed text. IF the pause or the longest time of the typing ends in that time, THEN the page shall store the text after that save.
  - R8. The words for a failed photo shall name the room, the item of an item photo, and the problem. Without a draft they shall name the problem only.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A new save path beside update, or a photo in the state of the page
  - A type of Android or of the media package in CapturePage.kt
non_goals:
  - "The control, the picker and the place of the message: T2-CAP2-UI-PHOTO-ADD. Until then nothing calls addPhoto, and the default of savePhoto refuses each photo"
  - "A list of waiting photos: the picker opens only while no save and no read runs, so at most one photo waits"
  - "A chosen photo that survives the end of the process: a photo without a record is not evidence, and the item still reads that it needs one"
  - "A rating during the save of a photo: the choices are disabled during each save"
acceptance:
  - "A1 [R1][R3][R4] CapturePageTest - a photo that is chosen during a read goes to the store once, after that read. During its save the page counts as saving and not as saved, and takes no rating and no step. After it the page shows the draft that core gives and has no failed photo (dod)."
  - "A2 [R2][R3][R7] CapturePageTest - a photo that is chosen during the save of a note waits for its end and then goes to the store, for a stored and for a failed note. The page then shows a new draft, also when the note was stored after a pause without a read. The failed note is still reported, and text whose pause ends during the save of the photo is stored after it (dod)."
  - "A3 [R4][R5][R6] CapturePageTest - after a failed photo the page holds the photo and its problem, does not count as saved, holds the step that waits, opens no other note, and takes no new step. Typed text still goes to core. A second try gives the same photo to the store, and a second failure stays on the page. During a try the photo cannot be given up. After a success, and after the user gives the photo up, the waiting step comes (dod)."
  - "A4 [R8] CapturePageTest - the words name the room and the item, a room photo reads room photo, and three problems have their own sentence. Without a draft the words name no place (dod)."
  - "A5 The other tests of CapturePageTest pass with their assertions unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests, the new types and members, and an addPhoto that does nothing. The tests of A1 to A3 fail on their assertions, and the test of A4 passes."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - a chosen photo is stored once, after a running save, and the draft of core then shows. A failed photo holds the steps and no typed text, until a second try or the answer of the user. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the save of a photo does not count as saving (A1); a photo that is chosen during a save is lost (A2); it waits for the answer to a failed note (A2); it is stored again and again (A1); the page keeps the old draft (A2); a failed photo is forgotten (A3); a step leaves with a failed photo (A3); typed text waits for the failed photo (A3); the page counts as saved with a failed photo (A3); a new step replaces the waiting one (A3); another note opens during the failure (A3); the photo goes during a try (A3); giving up keeps the photo (A3); a second try does nothing (A3); the room is not named (A4); the item is not named (A4); a room photo reads photo (A4)
doc_sync: None after merge.
---

# T2-CAP2-UI-PHOTO-SAVE

## Deliverable
The rule of the capture page for the save of one chosen photo (issue #706, screen fix 3).
New: `CapturePhoto.kt` with the chosen photo, the four problems and their words. Changed: `CapturePage.kt` with `addPhoto`, `retryPhoto`, `dropPhoto` and `failedPhoto`, and `CapturePageTest`.

## Why
`context/DESIGN.md`: an exit waits for a photo save in progress, a failed photo save keeps its target and offers `Try again` or Import, and nothing counts as evidence before core confirms it.
`CapturePage` has one save at a time for ratings and notes. A photo save beside it would show an old draft or lose a step.

## Design notes
- The picker covers the page. The page then loses its window and stores the open note, so the photo can come back while that save runs. R2 is for this case.
- Android can end the process while the picker is open. The new page then reads its draft first, and the photo comes back during that read.
- `savePhoto` gives null or a `PhotoProblem`. It is a parameter, so this card needs no card of `:core`.
- `goOn` starts the waiting photo before a step or a note, because it runs after each save and each read.
- A failed photo blocks a step but no typed text. An open failure of a photo must not put a note at risk.
- A failed note or rating does not hold back a chosen photo. The two failures have separate state, and the screen shows the failed answer first.
- The draft is read after a failed photo too: core can have stored it before the failure came.
- A second try is safe. Core stores one content once for a target. After a photo that was stored without an answer, the second try finds that file and gives the stored photo back, so it counts as stored (T2-CAP2-SVC-PHOTO-PORT, A3 there).
- Text typed during the save of a photo keeps its own pause, as it does during the save of a rating.
- The longest time of the typing runs on while a failed photo waits. So a note can go to core earlier than it must, and never later.

## Order
- T2-CAP2-UI-PHRASE-RULES merges before. It is the last registered card that changes `CapturePage.kt`. T2-CAP2-UI-PHRASES and T2-CAP2-UI-RESUME-PLACE change other files, so they can merge before or after this card.
- It runs beside no card that changes `CapturePage.kt`.
- T2-CAP2-UI-PHOTO-ADD follows.
- T2-MEDIA-SYMLINK-PROOF is no dependency: this card opens and stores no file.

## Size estimate
A prototype changes 112 lines: `CapturePage.kt` 45, `CapturePhoto.kt` 19, `CapturePageTest.kt` 48.
Checked by the drafter, 2026-12-28, with TestNG: `CapturePageTest` passes, the tests of A1 to A3 fail on the stub of the RED, and each mutant of the hygiene line fails the test that it names. The tests of the package also passed with Gradle, on the tree with the prototypes of the four photo cards.
The prototype stands on the prototypes of the registered cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## PR summary
### What
The capture page can store one chosen photo. `CapturePage` has the new calls `addPhoto`, `retryPhoto` and `dropPhoto` and the new state `failedPhoto`. `CapturePhoto.kt` holds the chosen photo, its four problems and their words.

### Why / Intent
The page runs one save at a time for ratings and notes. A photo save beside it could show an old draft or lose a step. This is screen fix 3 of issue #706. The next card, T2-CAP2-UI-PHOTO-ADD, adds the control.

### How / Behaviour
A chosen photo goes to the store at once, or after the running save or read. After each photo save the page reads the draft again.
A failed photo keeps its target and its problem. Until the user answers, the page does no waiting step, opens no other note and does not read "Saved on this device". Typed text still goes to core.
Read `goOn` in `CapturePage.kt` first, then `storePhoto`, then `CapturePhoto.kt`.

### System impact
CLI/API/state compatibility: `CapturePage` has one new last parameter with a default, so `CaptureScreen.kt` does not change. No stored data changes.
Performance and resource lifetime: The page holds the address of at most one waiting photo and one failed photo, and no bytes.
Concurrency and locking: The photo save uses `update`, the one path of all saves and reads. It runs in the scope of the page.

### Security
Permissions and trust boundaries: Not applicable: this change opens no file and asks for no permission.
Untrusted input: Not applicable: the page passes the address of the photo on and does not read it.
Secrets and personal data: The words for a failed photo name the room and the item. They do not hold the address of the photo.
Dependency changes: Not applicable: no package changes.

### Tests and review
`CapturePageTest` has four new tests. They cover a photo during a read and during a save, a failed note, a failed photo, a second try, another photo and the words.
Failure cases: a failed note before the photo, a failed photo, a failed note while a failed photo waits, a second failure, and a lost draft.
Evidence and verification limits: the card check passes with 60 tests on Windows. No device run: no control calls the new code yet.

### Risk
Low: no screen calls `addPhoto` yet.
Failure and detection: the default of `savePhoto` refuses each photo with a problem, so a missing connection shows as a failed photo.
Rollback and state recovery: revert the commit. No stored data needs a change.

### Ownership
Card T2-CAP2-UI-PHOTO-SAVE, issue #706.

### Docs
Not applicable: no document names these calls. The KDoc of `CapturePage` describes them.

## Attempt evidence
The RED commit is `494ad0f42`. The code is in `96b4e6057`. The later commit changes only this card file.
The size is 114 changed lines by `git diff --numstat`, the card file not counted: `CapturePage.kt` 45, `CapturePhoto.kt` 19, `CapturePageTest.kt` 50.

All tests are in `CapturePageTest`.
Test 1: `a chosen photo is stored once, and the page then shows the draft that core gives`.
Test 2: `a photo waits for the save that runs, also for one that fails, and the text typed during its own save comes next`.
Test 3: `a photo that fails holds the step but no typed text, until a second try stores it or the user gives it up`.
Test 4: `a failed photo names its room and its item, also when the draft is lost`.

| Item | Proof | Result |
|---|---|---|
| A1 | Test 1 | passed |
| A2 | Test 2 | passed |
| A3 | Test 3 | passed |
| A4 | Test 4 | passed |
| A5 | The diff of `CapturePageTest` changes one old line, the constructor call in `Run`. The 33 older tests pass. | passed |
| A6 | The RED run below | exit 1 |

The `dod_command` on `96b4e6057`, 2026-12-28T19:30Z: exit 0, 60 tests, 0 failures.

Differences from the prototype:
- A photo that waits for a read or a save also keeps `isStored` false. Otherwise the page could read "Saved on this device" during the read before the photo save. Test 1.
- Test 2 also ends the longest time of the typing during the photo save (R7).
- Test 3 also covers a note that fails while a failed photo waits, another photo in the place of a failed one (R4), the new draft after a failed photo, and a waiting note after the user gives the photo up.

### Orders of two saves
| First | Then | Result | Proof |
|---|---|---|---|
| A read runs | A photo is chosen | The photo is stored after the read | Test 1 |
| A note save runs | A photo is chosen | The photo is stored after the save, stored or failed | Test 2 |
| A photo save runs | The pause or the longest time ends | The text is stored after the photo | Test 2 |
| A failed note waits | A photo save ends | The note stays failed, and `retry` stores the open text | Test 2 |
| A failed photo waits | Text is typed | The text is stored, the photo stays failed | Test 3 |
| A failed photo waits | A note fails | Both failures stay, and each has its own answer | Test 3 |
| A failed photo waits | Another photo is chosen | The other photo takes its place | Test 3 |
| A step waits | A photo fails | The step comes after the answer | Test 3 |
| A failed photo waits | A step is asked for | The step is not taken | Test 3 |
| A photo save runs | A rating or a second try comes | It is not taken | Test 1 |
| A photo save runs | The user gives the photo up | Nothing changes | Test 3 |
| A failed rating waits | A photo is chosen | The photo is stored, and the rating stays failed | by reading: `goOn` starts the photo before it looks at `failed`, and `storePhoto` does not change `failed` |

### RED (A6)
The `dod_command` ran on `494ad0f42`, ended 2026-12-28T19:25Z: exit 1, 60 tests, 3 failures. Each is a `java.lang.AssertionError`, and test 4 passed:
- Test 1: expected that the waiting photo keeps the page from counting as saved, found a saved page.
- Test 2: expected the photo in the store after the note save, found none.
- Test 3: expected the failed photo with its problem, found none.

### Mutants and guard sweep
One Gradle run on `96b4e6057`: the unchanged copies pass all 37 tests of the class, and each of the 21 mutants fails the test in the table.

| Mutant | Fails |
|---|---|
| the save of a photo does not count as saving | Test 1 (A1) |
| the saving state does not end | Test 1 (A1) |
| a photo that is chosen during a save is lost | Tests 1 and 2 (A2) |
| the photo waits for the answer to a failed note | Tests 2 and 3 (A2) |
| the photo is stored again and again | Tests 1, 2 and 3 (A1) |
| the page keeps the old draft | Test 2 (A2) |
| a waiting photo counts as saved | Test 1 (A1) |
| a failed photo is forgotten | Test 3 (A3) |
| a step leaves with a failed photo | Test 3 (A3) |
| typed text waits for the failed photo | Test 3 (A3) |
| the page counts as saved with a failed photo | Test 3 (A3) |
| a new step replaces the waiting one | Test 3 (A3) |
| another note opens during the failure | Test 3 (A3) |
| the photo goes during a try | Test 3 (A3) |
| giving up keeps the photo | Test 3 (A3) |
| giving up does not open the waiting note | Test 3 (A3) |
| a second try does nothing | Test 3 (A3) |
| another photo is refused during the failure | Test 3 (A3) |
| the room is not named | Test 4 (A4) |
| the item is not named | Test 4 (A4) |
| a room photo reads photo | Test 4 (A4) |
