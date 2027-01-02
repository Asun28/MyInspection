---
id: T2-CAP2-UI-LAST-SHOT-RULES
title: LastShot holds the last photo of the camera page and stores a defect of its item, also during a photo run
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/LastShot.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/LastShotTest.kt
  - specs/tasks/T2-CAP2-UI-LAST-SHOT-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep on 020d426cb (2027-01-02), android/app/src/main, for LastShot, for a call of PhotoRun.round and for RoomSaver: only the capture page stores a status, and no camera page shows its last photo. The card adds two files and changes no caller."
requirements:
  - R1. WHEN core has a photo, LastShot shall give its item with the status that core then holds, and each adverse status that core allows for that item. For a photo of a room it shall offer no status.
  - R2. WHEN the user taps an adverse status, LastShot shall store it once, for the item of the shown photo, with the note that the item has. A photo run shall stay at the item it had reached.
  - R3. WHILE a capture, a photo save or a status save runs, or a failed one waits, LastShot shall start no status and shall say that nothing else can start.
  - R4. IF core does not confirm a status, THEN LastShot shall read the item again. When core holds the chosen status, the save shall count as confirmed. Otherwise LastShot shall name the item and the status until a second try succeeds or the user keeps the recorded status.
  - R5. WHEN the user closes the camera during a status save, LastShot shall close it after the confirmation. A failed status shall keep it open.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A list of adverse statuses in :app. AdverseStatuses in :core stays the authority
  - A type of Android, or a composable function, in LastShot.kt
non_goals:
  - "The panel on the screen, its picture, the focus and the spoken messages: T2-CAP2-UI-RUN-PAGE, with its emulator run. Until then nothing makes a LastShot"
  - "Retake and the mark Contains tenant belongings. Retake needs the id of the stored photo, and the camera path does not give it to the page yet"
  - "The run start on the panel of a room photo. PhotoRun.round gives the run and its count, and the page shows them while no run is active"
  - "A note in the camera. Core reports the missing note, and the user adds it on the capture page or from Review"
acceptance:
  - "A1 [R1] LastShotTest - after a photo of the oven, the panel has the oven with Good and offers Fair and Poor. An Annual item without a status offers its two adverse statuses in the order of the template. A photo of a room, and a failed read, offer none. After a second photo that core refuses, the first one stays (dod)."
  - "A2 [R2] LastShotTest - in a run of two items, a tap before the first photo, and taps on Good, Not applicable and a status that the item does not allow, store nothing. Poor for the first item is stored once, with the note of that item in that room. The run stays at item 2 of 2. After the next photo, Fair goes to the second item (dod)."
  - "A3 [R3] LastShotTest - no status is stored during a capture, a photo save or while a failed photo waits. Of two taps in a row only the first is stored. While core is read after a photo, the panel keeps the photo before it and the camera stays held. While a status is on its way or failed, isFree is false (dod)."
  - "A4 [R4] LastShotTest - an unconfirmed status that core holds counts as confirmed. Another one is named with its item and room, also when the read fails, and also when the last photo is by then of another item that has the chosen status. Two taps on a second try send the same status once. Keep recorded status does nothing during a try, and after it sends nothing and frees the camera. A confirmed status with a failed read is no failure (dod)."
  - "A5 [R5] LastShotTest - Close during a save, or during the read after it, closes the camera only after the confirmation. After a failure the camera stays open, also for a second Close and after a second try that succeeds. The next Close closes it (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: each allowed status is offered, a failed photo becomes the last one, a status save does not count as work, the note is lost, and a failure is forgotten. The five tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: LastShotTest passes - the offered statuses, one stored defect during a run, the blocked moments, a status that core did not confirm, and Close. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the item of another room (A2); another item of the room (A1); each allowed status is offered (A1); the inspection type is ignored (A1); a failed photo becomes the last one (A1); no read after a photo (A1); the camera, a running status or a failed status does not block (A3); a status that is not offered is stored (A2); the recorded status is stored again (A2); a status starts at any time (A3); the note is lost (A2); two tries run at once (A4); the failure is dropped during a try (A4); Keep recorded status does nothing (A4); no second try (A4); Close does not wait (A5); Close drops a failed status (A5); reading does not confirm (A4); only reading confirms (A4); no read after a status (A4); Close still waits after a failure (A5); the waiting Close is forgotten (A5); the item of the last photo confirms a status (A4); the read after a photo does not hold the camera (A3); the photo is shown before its item is read (A3); a status counts as over before the read (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-LAST-SHOT-RULES

## Deliverable
The rules of the last-shot panel for a status, without a screen (issue #706, screen fix 4; issue #709, gap 1).
New: `LastShot.kt` and `LastShotTest`.

## Why
In a photo run each photo rates its item `OK`. The camera offers no way to say that the item has a defect, so an interrupted user can finish an inspection with a defect stored as `OK` (issue #709).
The owner chose option A on 2026-12-22: the panel offers the adverse statuses, one tap stores one, and the run goes on. `context/DESIGN.md` holds the rules in the section on the camera view.

## How the page uses it
- The save of a photo goes through `added(pick) { ... }`, inside `PhotoRound.save` during a run. `CameraPage` stays busy until the item is read, so the panel never mixes one photo with the item of another.
- An import goes through `CameraPage.take` too, so it holds the camera like a capture.
- The page lets the shutter, `Skip`, an import and `Retake` start only while `isFree` is true. `CameraPage` and `PhotoRound` do not know a status save.
- Close, Back and `Done` call `close`. While `problem` is there, the page also focuses `Try again`.
- The words come from merged code: `summary` for the item, `statusWord` for a choice, and `problem`.

## Decisions
- **One object beside `CameraPage`,** and no change to it. The page of a single photo uses `LastShot` in the same way.
- **The note goes with the status,** because `setItemStatus` replaces the note of the item (open item W5 of the plan).
- **A tap on the recorded status stores nothing.** Core has it already.
- **A page that forgets `isFree` loses no status.** A status goes to the item and the note that the panel showed at the tap. Core confirms it by that item, also when the last photo is another one by then. `LastShot` refuses no photo by itself, because a taken photo must reach core.
- **The read holds the camera by design.** `CapturePage` also stays busy until its read ends. Without the hold, the panel could show one photo with the status of another.
- **After a failed read the panel offers no status.** Without the stored note, a tap could delete it. The photo is stored, and the capture page still rates the item.

## Not proven
- The time that the read after each photo adds before the next shot. `T2-CAP2-UI-RUN-PAGE` looks at it on the emulator.
- No device run, because no page uses this file.

## Order
- It only adds files and needs no open card, so it runs beside every other card.
- T2-CAP2-UI-RUN-PAGE needs it, and adds `LastShot.kt` to the Coverage of the verify-main-screen skill.

## Size estimate
The prototype adds 118 lines: `LastShot.kt` 55, `LastShotTest.kt` 63, on 020d426cb by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 020d426cb.
- RED: exit 1. The five tests of LastShotTest failed on their assertions. The other tests of the package passed.
- GREEN: exit 0 for the tests of the `dod_command` with `:app:lintDebug`. The five tests pass.
- Mutants: each of the twenty-eight of the hygiene line fails a test. The unchanged copy passes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `LastShotTest`, `the last photo offers the adverse statuses of its own item with the status that core holds` | passes, DoD exit 0, 91 tests of the package, 2027-01-02T13:25Z |
| A2 | `LastShotTest`, `one tap stores a defect with the stored note, and the run stays at the item it had reached` | passes, same run |
| A3 | `LastShotTest`, `no status starts during a capture or a save or while a photo waits, and nothing starts beside a status` | passes, same run |
| A4 | `LastShotTest`, `a status that core did not confirm waits for a second try or is given up, unless core holds it` | passes, same run |
| A5 | `LastShotTest`, `Close waits for the status, and a failed status keeps the camera open` | passes, same run |
| A6 | the `dod_command` on the test commit f0c34035c, 2027-01-02T13:19Z | exit 1: 91 tests, 5 failed, the five of `LastShotTest`, each on an assertion |

- Mutants, one run with a green control: each of the twenty-eight of the hygiene line fails a test of the item that it names.
- Guard sweep, seven more faulty copies in the same run. Six fail the test of A4: the room of the last photo confirms, a try forgets the failure, the newest draft names the failure, a second try sends another note, a status of any item confirms, a failed read counts as confirmed. `equivalent:` Keep recorded status also closes a camera that waits. No camera waits while no status is on its way, so no input shows it.
- After the test commit, the test of A4 got one more case: the last photo is of the same item in another room. The test data gives that room another status.
- A scratch test, not committed, ran 40000 random sequences of photos, imports, taps, second tries, Close, refused and late answers and a finished inspection. No status reached another item, and no note changed. In the half where the page forgets `isFree`, 9 sequences ended with an older status on the panel. The next read corrects it.
- Size by `git diff --numstat origin/master`, without the card file: 119 lines, `LastShot.kt` 55 and `LastShotTest.kt` 64. Budget 120.
