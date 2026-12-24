---
id: T2-CAP2-SVC-PROPERTIES
title: AppServices holds Properties, which creates a property and lists the active ones by address
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-UI-ROOT, T2-CAP2-UI-NAV, T2-CAP2-UI-HOST, T2-CAP2-UI-BAR]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/Properties.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PropertiesCommandTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - specs/tasks/T2-CAP2-SVC-PROPERTIES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'propertyQueries.insert' 82097f39 -- android (2026-12-23): only tests call it. git grep -n 'AppServices(' 82097f39 -- android: AppComposition.kt is the one caller of the constructor."
requirements:
  - R1. WHEN create gets an address with a visible character, Properties shall store one property with the trimmed address, the kind and the boarding house status, and return its id.
  - R2. IF the address is blank, THEN create shall return BlankAddress and write nothing.
  - R3. IF the assembly is retired, THEN create shall return Unavailable and write nothing.
  - R4. Properties.all shall return the properties that are not deleted, by address without regard to case, then by id.
  - R5. AppServices shall hold Properties, and no type that Properties names shall be a database, driver, file or path type.
forbid:
  - A change to a frozen path, or to Property.sq
  - A default for the kind or the boarding house status
non_goals:
  - "The edit and the deletion of a property"
  - "A tenancy (the setup page needs it: a later service card)"
  - "The next inspection and the last finalized date of a property card"
  - "A check for two properties with one address: two units can share the text that a user types"
acceptance:
  - "A1 [R1] PropertiesCommandTest - a rental boarding house and an owner-occupied home read back with trimmed address, kind and status, and the row holds the time of the clock (dod)."
  - "A2 [R4] PropertiesCommandTest - the list puts a Street before B Street, orders two equal addresses by id against their insertion order, and leaves out a deleted property (dod)."
  - "A3 [R2][R3] PropertiesCommandTest - a blank address and a retired assembly each return their result, and the list stays empty (dod)."
  - "A4 [R5] CommandSurfaceTest reaches Properties and its results with no banned type, and AppCompositionTest reaches Properties through compose without SQL (dod)."
  - "A5 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without Properties the compile fails. With create stubbed to Created without a write, A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" --continue :core:test --tests "nz.myinspection.core.application.PropertiesCommandTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppCompositionTest"
dod_exit: 0
dod_assert: PropertiesCommandTest passes on real SQLite in memory - create stores a trimmed address, kind and status, a blank address and a retired assembly write nothing, and the list is ordered. The two surface tests reach Properties with no banned type.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the address is not trimmed (A1); the boarding house status is always 0 (A1); the list order follows the case (A2); equal addresses keep the insertion order (A2); the blank check goes (A3); create writes outside the gate (A3); Properties gives the database (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PROPERTIES

## Deliverable
The property service that the first screens need (issue #706, screen fix 1a, and open item W2 of the plan).
New: `Properties.kt` with `create` and `all`, and `PropertiesCommandTest`. Changed: `AppServices.properties`.

## Why
Open item W2: no command of `:core` or `:app` creates a property. A draft needs one, so no inspection can start on a phone.

## Design notes
- `create` runs in `gatedWrite`, as the other commands do.
- `PropertyKind` has the two values that the CHECK of the table accepts.
- The boarding house status sets the legal hours of an inspection (`Property.sq`). `create` therefore takes it without a default.
- The order is set in Kotlin, because `selectActive` has no ORDER BY and `Property.sq` is a frozen path.

## Order
- T2-CAP2-SVC-RETAKE and T2-CAP2-SVC-DRAFT-CLEANUP also change `CommandSurfaceTest.kt`. T2-CAP2-SVC-PHOTO-RUN and T2-CAP2-SVC-CLEANUP-READY also change `AppComposition.kt` and `AppCompositionTest.kt`. This card does not run in parallel with these four. Either order merges, and the later card takes master first.
- T2-CAP2-SVC-PHOTO-CLEANUP and T2-CAP2-SVC-CLEANUP-DB share no file with this card. They only belong to the serial chain of the four.

## Size estimate
A prototype changes 116 lines: `Properties.kt` 47, `PropertiesCommandTest.kt` 53, `CommandSurfaceTest.kt` 9, `AppComposition.kt` 2 and `AppCompositionTest.kt` 5.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.
