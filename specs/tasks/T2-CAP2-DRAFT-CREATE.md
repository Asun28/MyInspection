---
id: T2-CAP2-DRAFT-CREATE
title: DraftDiscard.create saves a new draft under the discard lock, refuses a second draft of a property, and ends that property's Undo window
status: todo
depends_on: [T2-CAP2-DRAFT-DISCARD]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftDiscard.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftCreateTest.kt
  - specs/tasks/T2-CAP2-DRAFT-CREATE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. create shall run the given creation under the lock of discard and restore.
  - R2. IF the property holds an active DRAFT, THEN create shall return null without running the creation.
  - R3. WHEN the creation returns and the property then holds an active DRAFT, create shall end the open window of a draft of that property.
  - R4. IF the creation throws, saves no draft, or saves a draft of another property, THEN create shall keep the open window.
forbid:
  - A change to a frozen path, or a persisted Undo window
non_goals:
  - "Routing every draft creation through create in :app, report import included (wave 2b)"
  - "A database constraint for one draft per property; that is a schema change"
acceptance:
  - "A1 [R2][R3] DraftCreateTest - a new draft of the property ends its window, so restore reads WINDOW_ENDED once that draft is gone; a second create for the property returns null and saves nothing (dod)."
  - "A2 [R4] DraftCreateTest - a create for another property, a create that throws and a create that saves no draft keep the window, and restore reads RESTORED (dod)."
  - "A3 [R1][R3] DraftCreateTest - a restore that starts while a create of the property runs waits for it, reads WINDOW_ENDED, and the property holds one draft (dod)."
  - "A4 DraftDiscardTest passes unchanged in the same Gradle run (dod)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftCreateTest" --tests "nz.myinspection.core.application.DraftDiscardTest"
dod_exit: 0
dod_assert: DraftCreateTest passes on real SQLite - create refuses a second draft of a property, a new draft of the property ends its window, another property, a throw or no saved draft keep it, and a restore during a create waits for it. DraftDiscardTest passes.
review_gate: codex {verdict:pass}
budget: 107
hygiene: R4 mutants, each must fail a named test - a second draft is accepted (A1); a draft of another property ends the window (A2); a create that saves no draft ends the window (A2); a new draft keeps the window (A1); create runs outside the lock (A3)
doc_sync: None after merge.
---

# T2-CAP2-DRAFT-CREATE

## Deliverable
`DraftDiscard.create(propertyId) { ... }` saves a new draft under the discard lock. It refuses a second draft of the property and ends that property's Undo window.
New: the method `create` and the helper `hasDraft` in `core/application/DraftDiscard.kt`, and `DraftCreateTest`.

## Why
`context/DESIGN.md` line 886: core serializes discard, restore and draft creation, so a property never holds two drafts.
The same line: the Undo window ends when a new draft of the property is saved; opening setup or import does not end it.
`createInspection` alone allows a second draft of a property, and the SQL guard of restore only refuses while one exists.

## Design notes
- `create` checks `selectDraftByProperty` before the creation and again after it, under the lock that discard and restore hold.
- The window ends only when its token names the same property and a draft of that property exists after the creation returns.
- A creation that throws leaves the window open; the exception reaches the caller.
- The thread test bounds its spin and its join at 5 s each, so a regression fails the test and never holds the Gradle worker.
- `ImportDraftWriter` and `ImportCommitter` of `:core` call `createInspection` directly. Wave 2b routes them through `create`; this card changes no caller.

## Size estimate
A prototype on the stack of the 11 earlier wave 3 cards changes 86 lines: 11 in `DraftDiscard.kt` and 75 in `DraftCreateTest.kt`.
The budget of 107 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only, before the thread test bounded its waits: exit 1 in 54 s with `DraftDiscard.kt` at the stage of T2-CAP2-DRAFT-DISCARD and the files of T2-CAP2-DRAFT-CLEANUP set aside, `Unresolved reference 'create'`.
- GREEN on the final test: exit 0 in 36 s with `DraftDiscard.kt` at the stage of this card, without the files of T2-CAP2-DRAFT-CLEANUP. DraftCreateTest 3/3, DraftDiscardTest 3/3.
- Control of the first mutant batch: the same DoD on the stack of all fourteen prototypes, before the thread test bounded its waits, exit 0 in 17 s. DraftCreateTest 3/3, DraftDiscardTest 3/3.
- Control on the final test: the DoD of T2-CAP2-DRAFT-CLEANUP, which runs both classes, on the stack of all fourteen prototypes, exit 0 in 23 s. DraftCreateTest 3/3, DraftDiscardTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| K1 | a second draft of the property is accepted | DraftCreateTest, `a new draft of the property ends its window, and a second draft of the property is refused` |
| K2 | a draft of another property ends the window | DraftCreateTest, `a draft of another property, a failed create and a create that saves no draft keep the window open` |
| K3 | a create that saves no draft ends the window | DraftCreateTest, `a draft of another property, a failed create and a create that saves no draft keep the window open` |
| K4 | a new draft of the property keeps the window open | DraftCreateTest, `a new draft of the property ends its window, and a second draft of the property is refused` |
| K5 | create runs outside the lock | DraftCreateTest, `a restore that starts during a create of the property waits for it and then reads WINDOW_ENDED` |

K5 ran again on the final test, exit 1 in 35 s: `expected [WINDOW_ENDED] but found [RESTORED]`. K1 to K4 ran on the test before the bounded waits, which change no assertion.

Run of 2026-12-15 on base cb63da00, where `DraftDiscard` takes a third argument, the monotonic clock `elapsed`.
`DraftCreateTest` supplies that clock as a constant 0, so every window stays inside its 5 s. `DraftDiscardTest` is unchanged.
Each run below is the `dod_command` with `--rerun`, and each report timestamp follows its run.
- A5 RED, compile: the new test on cb63da00, exit 1 in 47 s, `Unresolved reference 'create'` at DraftCreateTest.kt lines 43, 44, 54, 55, 56 and 64.
- A5 RED, behavioural: a throwaway worktree on cb63da00 with a stub `create` that only runs the creation, exit 1 in 99 s.
  DraftCreateTest 2 of 3 fail on assertions: line 44 `did not expect to find [null]` (second draft accepted) and line 71 `expected [WINDOW_ENDED] but found [RESTORED]`. DraftDiscardTest 3/3.
- GREEN: exit 0 in 66 s. DraftCreateTest 3/3, DraftDiscardTest 3/3.

Guard sweep on the final test and the final `DraftDiscard.kt` (SHA-256 3945998616e16f5a...), one mutant at a time. Every mutant compiled.
A control run through the same mutation tool, with the file unchanged, exited 0 with 3/3 and 3/3.

| Mutant | Guard loosened | Exit | Failing test, line |
| --- | --- | --- | --- |
| K1 | `if (hasDraft(propertyId)) return null` becomes `if (false)` | 1 | `a new draft of the property ends its window, and a second draft of the property is refused`, line 44 |
| K2 | `open?.propertyId == propertyId` becomes `open != null` | 1 | `a draft of another property, a failed create and a create that saves no draft keep the window open`, line 57 |
| K3 | the check `hasDraft(propertyId)` after the creation is removed | 1 | `a draft of another property, a failed create and a create that saves no draft keep the window open`, line 57 |
| K4 | `open = null` after the creation becomes `Unit` | 1 | `a new draft of the property ends its window, and a second draft of the property is refused`, line 48 |
| K5 | `synchronized(lock)` becomes `run` | 1 | `a restore that starts during a create of the property waits for it and then reads WINDOW_ENDED`, line 71 |
| K6 | the window ends before the creation runs, without the draft check | 1 | `a draft of another property, a failed create and a create that saves no draft keep the window open`, line 57 |

## PR summary

### What
Draft creation under the discard lock: one draft per property, and a new draft of the property ends its Undo window.

### Why / Intent
U6 of `plans/capture-2.md` and the draft discard contract: a property never holds two drafts.

### How / Behaviour
`create` returns null while the property holds a draft. Otherwise it runs the creation and ends the window of that property once its new draft exists.

### System impact
No caller yet; wave 2b routes every draft creation through `create`.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`DraftCreateTest` has 3 tests on real SQLite, one with a second thread. Five mutants each fail a named test.

### Risk
Low: no caller changes. Until wave 2b routes every creation through `create`, a direct `createInspection` can still save a second draft.

### Ownership
Card T2-CAP2-DRAFT-CREATE, plan `plans/capture-2.md`.

### Docs
None.
