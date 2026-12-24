---
id: T2-CAP2-UI-SETUP-FORM
title: InspectionSetup holds the choices of a new Routine inspection and starts one draft, or finds the draft that exists
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetup.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupTest.kt
  - specs/tasks/T2-CAP2-UI-SETUP-FORM.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CaptureDefaultsStore\\|drafts.start\\|routineV2Id' 5ab15e5f -- android/app (2026-12-23): no screen reads the stored defaults, starts a draft or uses the template catalog yet."
requirements:
  - R1. WHEN the property, the Routine template and the stored defaults can be read, readSetup shall return a setup with the address, the occupancy, the given time and the stored photo policy as the choice.
  - R2. IF the property is unknown, the template is missing or a read fails, THEN readSetup shall return null and use no first value of a default.
  - R3. WHEN startIn runs, InspectionSetup shall ask core for a ROUTINE draft with the chosen photo policy and with the nullable tenancy ID supplied by the caller, and return the id of a draft that core starts.
  - R4. IF core answers that the property already holds an active draft, THEN startIn shall return what activeDraft gives for that property.
  - R5. IF core is unavailable or throws, THEN startIn shall return null.
  - R6. WHILE a start runs or after a draft was found, InspectionStart shall start nothing; after a failed start it shall count the failure and allow the next start.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in InspectionSetup.kt
  - A tenancy value that core did not give
non_goals:
  - "The page, which is the first caller (T2-CAP2-UI-SETUP)"
  - "Ingoing, Exit and Annual inspections: the template catalog gives only the Routine template until T6-TEMPLATES-REST"
  - "The choice of a date and a time (a later card), and the choice of a tenancy (open item W2)"
acceptance:
  - "A1 [R1] InspectionSetupTest - of two properties the setup holds its own address and occupancy, the template, the time and the stored policy ADVERSE_ONLY, which is not the first value (dod)."
  - "A2 [R2] InspectionSetupTest - an unknown property, a missing template, defaults that read Failed and a property read that throws each give null (dod)."
  - "A3 [R3] InspectionSetupTest - drafts.start gets ROUTINE, the property, the supplied tenancy ID, the template, the time and the policy that the user chose, and startIn returns the new id. One start supplies an ID and one supplies null (dod)."
  - "A4 [R4][R5] InspectionSetupTest - Exists gives the id of activeDraft for the same property; Unavailable and an exception give null (dod)."
  - "A5 [R6] InspectionSetupTest - two taps make one start; a failure is counted and the next start runs; after a draft was found no start runs (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and an InspectionSetup whose readSetup and startIn return null and whose run has no lock. A1, A3 and A5 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.InspectionSetupTest"
dod_exit: 0
dod_assert: InspectionSetupTest passes - the setup starts on the stored photo choice, a failed read gives no setup, a start passes the choices on and opens the new or the existing draft, and only one start runs at a time.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the setup takes the first property (A1); the choice starts on the first value (A1); every property is a rental (A1); failed defaults read as first values (A2); the choice of the user is ignored (A3); the supplied tenancy ID is lost (A3); an existing draft is a failure (A4); two starts run at once (A5); a start runs after a draft was found (A5); a failure is not counted (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-SETUP-FORM

## Deliverable
The rules of the page `New inspection` without a composable (issue #706, screen fix 2).
New: `InspectionSetup.kt` with `readSetup`, `InspectionSetup` and `InspectionStart`, and `InspectionSetupTest`.

## Why
`context/DESIGN.md`, page contract of `INSPECTION_SETUP`: `Photo for` starts on its default, stays editable, and sets the photo policy of this inspection only.
`context/DESIGN.md`, Defaults registry: a failed read neither shows nor writes first values in place of the stored ones.

## Design notes
- `InspectionStart` follows `PropertySave` of T2-CAP2-UI-PROPERTY-SAVE. The page keeps it with `retain`, so a start outlives the activity. The two classes stay apart, because their results differ and `PropertySave` belongs to a running lane.
- Core lets one property hold one active draft. So a start that repeats after the end of the process gets `Exists`, and the user reaches the same draft.
- The caller decides whether a start without a recorded tenancy is permitted, pending the owner’s answer. This card only forwards the supplied tenancy ID.
- `InspectionSetup` is `Serializable`, as `PropertyForm` is, so `rememberSaveable` keeps it.

## Order
- This card adds two new files and depends on merged services only, so it can start now.
- T2-CAP2-UI-SETUP shows it.

## Size estimate
A prototype changes 119 lines: `InspectionSetup.kt` 51, `InspectionSetupTest.kt` 68.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. The tenancy ID became a parameter of `startIn` after that run. Not run, not even compiled: that change, its test lines and its mutant. Not run: the RED run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `InspectionSetupTest` passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | InspectionSetupTest `the setup holds its own property, the template, the time and the stored photo choice` | pass |
| A2 | InspectionSetupTest `an unknown property, a missing template and a failed read give no setup` | pass |
| A3 | InspectionSetupTest `a start passes the choices on and opens the new draft or the one that exists, and a failure opens nothing` | pass |
| A4 | The same test as A3 | pass |
| A5 | InspectionSetupTest `one start runs at a time, a failed or thrown one counts and can run again, a cancelled one does not count, and an opened draft ends it` | pass |
| A6 | The `dod_command` on the test commit 1a1aa698: 4 tests completed, 3 failed, each at an assertion: the tests of A1, A3 with A4, and A5 | exit 1 |
| Repair of R3 decision 1, F1 | The `dod_command` on the test commit e8875300, which adds a start that throws: 1 of 4 tests failed, the test of A5, `expected [[false, 2, new, 3]] but found [[true, 1, null, 2]]`. The page stayed locked. With the repair it passes | exit 1, then pass |
| Size | 120 changed lines outside this card file, all added, of 120 | pass |

The test of A2 passed on the test commit, because its stub gives null for each read. Mutants M1, M4, G1, G2 and G3 show that it can fail.
After the test commit the test of A1 changed once: it now names the photo choice that it expects. Before that, mutant M2 failed only the test of A3. The changed test also fails with the `readSetup` of the test commit.

Mutants on the implementation, each on its own copy of the class and its test. The unchanged copy passed, and each mutant failed a test.

| Mutant | Failing test |
| --- | --- |
| M1 the setup takes the first property | A1 and A2 |
| M2 the choice starts on the first value | A1 |
| M3 every property is a rental | A1 |
| M4 failed defaults read as first values | A2 |
| M5 the choice of the user is ignored | A3 |
| M6 the supplied tenancy ID is lost | A3 |
| M7 an existing draft is a failure | A4 |
| M8 two starts run at once | A5 |
| M9 a start runs after a draft was found | A5 |
| M10 a failure is not counted | A5 |
| G1 an unknown property takes the first one | A2 |
| G2 a missing template is accepted | A2 |
| G3 a read that throws ends in the caller | A2 |
| G4 a start that throws ends in the caller | A4 |
| G5 an unavailable core gives an id | A4 |
| G6 a good start counts as a failure | A5 |
| G7 a start that throws ends the page | A5 |
| G8 a cancelled start counts as a failure | A5 |
| G9 only a start that ends normally frees the page | A5 |

Guard sweep. `readSetup`: G1, G2, M4 and G3. `startIn`: M7, G4 and G5. `run`: M8, M9, M10, G6, G7, G8 and G9.
