---
id: T2-CAP2-SVC-ROOM-COUNT
title: Core tells how many bedrooms a property has, and stores another number for its next inspection
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RoomCounts.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftDiscard.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RoomCountsTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftDiscardTest.kt
  - specs/tasks/T2-CAP2-SVC-ROOM-COUNT.md
plan_ref: plans/capture-2.md
sweep: "git grep on 08e418c63 (2027-01-02) under android for setRepeatableRoomCount, propertyRoomConfigQueries and planRoomInstances: only tests call setRepeatableRoomCount. InspectionRepository.createInspection, the restore of an item, the room snapshots, DbCompletenessChecker and the live check of a report import plan the rooms from the stored count. No member of AppServices reads or stores it."
requirements:
  - R1. WHEN a page asks for the room counts of a property and a template, core shall give each room that the template repeats, in template order, with its stored count or 1.
  - R2. WHEN a page stores a count from 1 to 99, the next inspection of that property shall get that number of rooms. No other property shall change.
  - R3. WHILE the property has an active draft, core shall write nothing and say so.
  - R4. WHILE Undo can still restore a discarded draft of the property, core shall write nothing and say so. The Undo shall stay possible.
  - R5. IF the count, the room, the property or the template is wrong, THEN core shall throw and write nothing.
  - R6. IF the assembly is retired, THEN core shall write nothing and say so.
forbid:
  - A change to a schema or query file, to a template, to InspectionRepository.kt or to context/DESIGN.md, or a new dependency
  - An end of the Undo window by a change of a count
  - A database, driver, query, file or path type in a public member of RoomCounts.kt
non_goals:
  - "The control on a page, its words, and the member of AppServices with the surface tests: a page card, not registered. It needs the emulator and a text in context/DESIGN.md"
  - "More than one bathroom, living room or other room: routine-v2 repeats only BEDROOM, and a change of the template is a decision of the owner"
  - "Another number of rooms in an open draft"
  - "A name for a room, such as Main bedroom"
acceptance:
  - "A1 [R1][R2] RoomCountsTest, on real SQLite - after 3 and then 2 bedrooms core gives 2, and another property gives 1. A new draft of the first has Kitchen, Bedroom 1 and Bedroom 2, and one of the other has Kitchen and one bedroom. Kitchen is not in the list (dod)."
  - "A2 [R3][R4] RoomCountsTest, on real SQLite - with a draft the answer is ACTIVE_DRAFT. Just after its discard it is UNDO_OPEN, while another property gets SAVED. The count stays 1, and the Undo restores the draft. After the inspection is finished the answer is SAVED (dod)."
  - "A3 [R4] DraftDiscardTest - 5,999 ms after the discard a change does not run, and the draft can be restored. A change for another property runs. After the restore, and 6,000 ms after a later discard, a change runs (dod)."
  - "A4 [R1][R5][R6] RoomCountsTest, on real SQLite - the counts 0 and 100, the room Kitchen, an unknown property and an unknown template throw. A retired assembly gives UNAVAILABLE, and the count stays 1. A removed room of the template is not in the list (dod)."
  - "A5 The check of the draft and the write run under the lock of DraftDiscard, which each discard and restore takes (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the types, a changeRooms without its check and a fixed answer. The three tests of RoomCountsTest and the new test of DraftDiscardTest fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RoomCountsTest" --tests "nz.myinspection.core.application.DraftDiscardTest" --tests "nz.myinspection.core.application.DraftCreateTest" --tests "nz.myinspection.core.application.CommandSurfaceTest"
dod_exit: 0
dod_assert: RoomCountsTest and DraftDiscardTest pass - a stored number of bedrooms reaches the next inspection of its property only. A draft, an open Undo and a retired assembly each refuse a change. The other named tests pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the stored count is ignored (A1); a room without a stored count has 0 (A1); a room that does not repeat or a removed room is in the list (A1, A4); a missing property or template passes (A4); a draft is not seen (A2); nothing is stored (A1); an open Undo reads as a draft (A2); a retired assembly reads as an open Undo (A4); the wrong property is checked for an Undo (A2); a wrong count is made to fit (A4); no check of the window, the window of each property, a window without an end, 1 ms too long or 1 ms too short (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-ROOM-COUNT

## Deliverable
The command behind the number of bedrooms of a property (issue #706, screen fix 2).
New: `RoomCounts` with its test. Changed: `DraftDiscard` gets `changeRooms`.

## Why
Each property has one bedroom in the app. Core can plan 1 to 99 bedrooms, and `routine-v2` repeats `BEDROOM`. But no code outside the tests stores a count.
So a user with a house of two or more bedrooms has no place for the answers, notes and photos of the second one.

## Rules and their sources
| Case | Rule | Source |
|---|---|---|
| No stored count | 1 | `PropertyRoomConfig.sq`: "A missing row means one instance" |
| Limits | 1 to 99 | The CHECK of the table and `setRepeatableRoomCount` |
| Active draft | Refused | `PropertyRoomConfig.sq` guards each write against a draft. Finalize needs each planned room |
| Undo of a discard is open | Refused, for at most 6 s | `context/DESIGN.md`: `Undo` restores the draft with every rating, note and photo. The same section names what ends the window, and a change of a count is not in that list |
| Finished inspection | No effect on it, and it refuses nothing | It keeps its own room rows |
| Lower count | The next inspection leaves out the highest numbers. Their answers and photos stay in the finished inspections. After a higher count, compare pairs each number again | `planRoomInstances`. `ComparePanes` pairs by room key and number |

## Decisions
- **An open Undo refuses the change.** Without this rule a user can discard a draft, store 2 bedrooms and tap `Undo`. The draft then has one bedroom and finalize needs two. Finalize refuses it, and no page can add the room.
- **`UNDO_OPEN` is its own answer.** The cause ends without the user after at most 6 s, so a page can try again. An active draft stays until the user finishes or discards it.
- **Wrong values throw.** A page offers only rooms of the list and counts within the limits, as `Drafts.start` expects a known property.
- **No change to `AppServices`.** The page card adds the member with its first caller, as T2-CAP2-SVC-ROOM-PHOTOS does.

## Not proven
- No device run, because no page calls the command.
- No test lets a discard run between the check and the write (A5).
- No test has two rooms that repeat, because `routine-v2` has one. The query of the template rooms gives their order (R1).
- A report import creates its draft without the lock of `DraftDiscard` (open item W3 of the plan). The SQL guard then refuses the write, and core throws.

## Order
It needs no open card and shares no file with one, so it runs beside every other card.
The page card needs it. Its control can stand on the page `New inspection` or on the page of the property. Its text says that a lower number leaves out the last bedroom.

## Size estimate
The prototype adds 114 lines: `RoomCounts.kt` 42, `DraftDiscard.kt` 5, `RoomCountsTest.kt` 54, `DraftDiscardTest.kt` 13, by `git diff --numstat` on 08e418c63. The budget is 120 lines, the limit of the plan, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 08e418c63 in one worktree.
- RED: exit 1. The three tests of RoomCountsTest and the new test of DraftDiscardTest failed on their assertions. The other named tests passed.
- GREEN: exit 0, together with the prototype of T2-CAP2-SVC-ITEM-ABSENT, for all tests of `core.application`, `core.capture` and `core.finalize` and for `:app:compileDebugKotlin`.
- GREEN of the exact `dod_command`, with this prototype alone, on 356e74ad0: exit 0, 12 tests, none skipped.
- Mutants: each of the hygiene line fails a test, 17 in all. The unchanged copies pass.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RoomCountsTest`, "the next inspection gets the stored number of bedrooms, and another property keeps one" | Pass. It stores 3, 2 and 2 again. Each answer is SAVED |
| A2 | `RoomCountsTest`, "a draft and an open Undo of the property refuse a change, and a finished inspection does not" | Pass |
| A3 | `DraftDiscardTest`, "the rooms of a property change only when Undo cannot restore its draft" | Pass |
| A4 | `RoomCountsTest`, "a wrong count, room, property or template throws, and a retired assembly writes nothing" | Pass |
| A5 | `RoomCountsCommand.set` reads the draft and writes inside the lambda of `DraftDiscard.changeRooms`, which runs under `lock`. `discard`, `restore` and `create` take the same `lock`. Every command takes the write gate first, then `lock`, then the database | For the reviewer |
| A6 | `dod_command` on the test commit ee1d7bc95, 2027-01-02T12:48Z | Exit 1. 4 of 12 tests fail, each on an assertion: the three of `RoomCountsTest` and the new one of `DraftDiscardTest` |

GREEN: `dod_command` on the code commit, 2027-01-02T12:49Z: exit 0, 12 tests, none skipped. The report times are later than the start of the run.

Mutants, one run on the code commit: 18 of 18 killed, both unchanged copies pass.
| Guard | Loosened form | Failing test |
|---|---|---|
| The stored count, or 1 | Always 1; 0 without a stored count | A1 |
| Repeatable rooms only; no removed rooms | Each filter taken out | A1; A4 |
| The property and the template exist | Each read taken out | A4 |
| The check for a draft | Taken out | A2 |
| The write | Taken out | A1 |
| The answers UNDO_OPEN and UNAVAILABLE | Each replaced by another answer | A2; A4 |
| The property of the open Undo | The room key in its place; any property | A2; A3 |
| The count reaches the repository unchanged | Forced into 1 to 99 | A4 |
| The window of 6,000 ms | No check; without an end; 1 ms longer; 1 ms shorter | A3 |
| No other draft of the property | Taken out | A3 |

Differences from the prototype:
- `changeRooms` also looks for an active draft. A report import saves its draft without `DraftDiscard`, so a window can be open beside an active draft. `restore` refuses then, so the answer is ACTIVE_DRAFT (R3, R4). A3 holds the case.
- The test of A2 moves the start of its Undo window, a private field, far ahead. So a pause of more than 6 s on a slow machine cannot end the window. The limit itself is tested in A3 on a fixed clock.

Comments against the code:
- `RoomCount`: `planRoomInstances` reads the stored count, or 1.
- `RoomCountChange`: ACTIVE_DRAFT, UNDO_OPEN and UNAVAILABLE each return before a write. `gatedWrite` is closed for a retired assembly and for one that asks for a restore.
- `of`: the query orders by `sort`. The two reads with `executeAsOne` throw.
- `set`: a refusal comes before the checks of the values, so a wrong count with an active draft gives ACTIVE_DRAFT and writes nothing.
- `changeRooms`: same lock, and no run of the change while `restore` can succeed.
