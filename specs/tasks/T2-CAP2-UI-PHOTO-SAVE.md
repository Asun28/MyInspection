---
id: T2-CAP2-UI-PHOTO-SAVE
title: The capture page stores a chosen photo between its other saves, reads the draft again, and holds a failed photo until the user answers
status: merged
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
