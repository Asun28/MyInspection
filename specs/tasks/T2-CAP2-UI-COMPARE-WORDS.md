---
id: T2-CAP2-UI-COMPARE-WORDS
title: The words of compare mode for an earlier inspection and for a pane without a photo, and a pane whose read fails
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CompareWords.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CompareWordsTest.kt
  - specs/tasks/T2-CAP2-UI-COMPARE-WORDS.md
plan_ref: plans/capture-2.md
sweep: "git grep on 132e6e18b (2027-01-02), android/app/src/main, for a call of History.pane, for EarlierPane and for EarlierRelation: no match, so no screen shows a pane yet. The card adds two files and changes no caller."
requirements:
  - R1. The label of an earlier inspection shall have the relation that core names, as Previous, Baseline or Earlier, and its date and time.
  - R2. WHILE a pane has no photo to show, its words shall say why, for the room or for the item that the page asked for. A pane with a photo shall have no words.
  - R3. IF the read of a pane throws, THEN paneOrFailed shall give a failed pane without a photo. Otherwise it shall give the pane of core.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A rule in :app that pairs a room or an item. ComparePanes in :core stays the authority
  - A type of Android or of Compose in CompareWords.kt
non_goals:
  - "Which inspections are chosen, and the layout: T2-CAP2-UI-COMPARE-RULES"
  - "The panes on the screen and the small pictures: the page card, with its emulator run. Until then no page calls this file"
  - "The mark of a tenant photo in a pane. EarlierPane does not name it, and the page card does not start before core gives it"
acceptance:
  - "A1 [R1] CompareWordsTest - three inspections on three days, one for each relation, read Previous, Baseline and Earlier, each with its own date and time (dod)."
  - "A2 [R2] CompareWordsTest - for each of the five outcomes a room and an item have the texts of section Texts, and a ready pane has none (dod)."
  - "A3 [R3] CompareWordsTest - the read gets the room, the item and the earlier inspection. The pane of core comes through, and a read that throws gives a failed pane without a photo (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: each relation reads Earlier, and the words of room and item are exchanged. The two tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CompareWordsTest passes - the label of each relation, the words of each outcome, and a failed read as a failed pane. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a previous inspection reads Earlier (A1); a baseline reads Previous (A1); each label has one time (A1); a failed read escapes (A3); a failed read reads as no photo (A3); the item is not passed on (A3); a room reads as an item (A2); no match reads as no photo (A2); an archived photo reads as failed (A2); a ready pane has words (A2)
doc_sync: None after merge.
---

# T2-CAP2-UI-COMPARE-WORDS

## Deliverable
The words of compare mode, without a screen (issue #706, screen fix 6).
New: `CompareWords.kt` and `CompareWordsTest`.

## Why
`context/DESIGN.md`, "Compare mode": each earlier pane states exactly one outcome, shows its date in full, and reads `Previous` or `Baseline` only where core names that relation.
A pane must never look empty without a reason, because the user would read it as "no damage then".

## Texts
| Place | Text | Source |
|---|---|---|
| Label | `Previous · {date and time}`, and `Baseline` or `Earlier` in the same form | the words are of `context/DESIGN.md`, the form is new |
| No match | `No matching room`, `No matching item` | `context/DESIGN.md` |
| No photo | `No earlier photo for this room`, `No earlier photo for this item` | `context/DESIGN.md` |
| Archived | `This photo is archived.` | new |
| Failed | `Couldn’t load this photo.` | new |

## Decisions
- The label shows the time too, as `Past inspections` does, because two inspections of one day are otherwise the same.
- An item whose photo is the photo of the room reads as an item: that is what the page asked for.
- `paneOrFailed` also fails for an unknown room, for which core throws. The page shows the pane as failed and goes on.

## Not proven
- `context/DESIGN.md` asks a failed pane for its cause. `ComparePanes` gives none, so the text names only the failure.
- No device run, because no page uses this file. The page card runs it on the emulator.

## Order
- It only adds files and needs no other open card, so it runs beside each of them. It shares no file with T2-CAP2-UI-COMPARE-RULES.
- A card in `:core` comes before the page card. It adds the privacy mark to `EarlierPane`, because `context/DESIGN.md` shows it on an earlier pane as on a photo tile. With a default value for the new field, `CompareWords.kt` and its test stay as they are.
- The page card follows both and adds `CompareWords.kt` to the Coverage of the verify-main-screen skill.

## Size estimate
The prototype changes 49 lines: `CompareWords.kt` 23, `CompareWordsTest.kt` 26, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 132e6e18b, in one worktree with the prototypes of both compare cards.
- RED: exit 1. The two tests of CompareWordsTest failed on their assertions. Of the other tests of the package, only those of the second compare card failed.
- GREEN: exit 0 for the `dod_command` with `:app:lintDebug`. The two tests pass.
- Mutants: each of the ten of the hygiene line fails the test that it names. The unchanged copy passes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `CompareWordsTest`, `each label has the relation that core names and the time of its inspection` | passes, DoD exit 0, 86 tests of the package, 2027-01-02T12:24Z |
| A2 | `CompareWordsTest`, `each pane without a photo says why for its room or its item, and a read that fails gives a failed pane`, its two lists of texts | passes, same run |
| A3 | the same test, its loop over an item and a room | passes, same run |
| A4 | the `dod_command` on the test commit 7f3ca3950, 2027-01-02T12:23Z | exit 1: 86 tests, 2 failed, the two of `CompareWordsTest`, each on an assertion |

- Mutants, one run with a green control: each of the ten of the hygiene line fails a test of the item that it names.
- Guard sweep, six more faulty copies in the same run, each killed: no relation reads Previous (A1), no photo reads as no match (A2), a failed pane reads as archived (A2), a room read gets an empty item id (A3), the pane of core loses its tenant mark (A3), a failed pane names a photo (A3).
- Two additions to the prepared test serve A3: a read for a room, and a pane that carries `hasTenantBelongings`.
- Size by `git diff --numstat origin/master`, without the card file: 61 lines, `CompareWords.kt` 31 and `CompareWordsTest.kt` 30. Budget 120.
