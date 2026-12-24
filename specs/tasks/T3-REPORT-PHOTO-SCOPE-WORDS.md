---
id: T3-REPORT-PHOTO-SCOPE-WORDS
title: Both report formats print Private photos, left out or allowed, in place of the code name of the photo scope
status: todo
depends_on: [T3-REPORT-PDF-COVER-FACTS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-PHOTO-SCOPE-WORDS.md
plan_ref: plans/report-export-core.md
sweep: "On c8d34005, git grep under android for privatePhotoScope, Photo scope and EXPLICITLY_INCLUDED: ReportHtmlRenderer.kt and ReportComposer.kt print the code name once each. ReportContentProjector.kt sets the value and puts its name into the fingerprint. No document under docs or context names the label."
requirements:
  - R1. The PDF cover shall print "Private photos: left out" for EXCLUDED and "Private photos: allowed" for EXPLICITLY_INCLUDED. The integrity list of the HTML shall print the label Private photos with the same value.
  - R2. Neither format shall print EXCLUDED, EXPLICITLY_INCLUDED or the label Photo scope.
  - R3. The semantic fingerprint and the native data hash of a report shall stay as they are.
forbid:
  - A new name of an enum value, or a change to ReportContentProjector.kt
  - A second copy of the two values. Both formats read them from PrivatePhotoScope
  - A change to a test other than the assertions that A1 and A2 name, or to a frozen path
non_goals:
  - "Words for the audience, the origin and the inspection type, which both formats or one of them print as code names too"
  - "The choice to include private photos: later card 6 of plans/report-export-core.md"
acceptance:
  - "A1 [R1][R2] ReportComposerGoldenTest, the cover states the finalized time, the audience, the template and the photo scope in the words of the HTML - for both audiences, with and without private photos, the cover and the HTML hold the new label with its value. Neither holds a name of PrivatePhotoScope or the label Photo scope (dod)."
  - "A2 [R1][R2] ReportHtmlStreamTest, renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound - the four digests of section Digests (dod)."
  - "A3 [R3] ReportContentProjectorTest passes without a change, its two pinned fingerprints included (dod)."
  - "A4 The other tests of the report packages pass without a change, ReportComposerPaginationTest and ReportSourcePurityTest among them (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the two test files. The tests of A1 and A2 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: every test of the report packages passes, ReportComposerGoldenTest, ReportHtmlStreamTest and ReportContentProjectorTest among them. Without the change of the three main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the two values are exchanged (A1, A2); the PDF prints the code name (A1); the HTML prints the code name (A1, A2); the PDF keeps the label Photo scope (A1); the PDF prints both labels (A1); the HTML keeps the label Photo scope (A1, A2); the fingerprint takes the words (A3)
doc_sync: None after merge.
---

# T3-REPORT-PHOTO-SCOPE-WORDS

## Deliverable
| Format | With T3-REPORT-PDF-COVER-FACTS | This card |
|---|---|---|
| PDF, second line of the cover facts | `Template: tpl-routine-v3 v3 · Photo scope: EXCLUDED` | `Template: tpl-routine-v3 v3 · Private photos: left out` |
| HTML, integrity section | `Photo scope`, `EXCLUDED` | `Private photos`, `left out` |

With private photos allowed, the value is `allowed` in place of `EXPLICITLY_INCLUDED`.

## Why
The owner ruled on 2026-12-24: reports print "Private photos: left out" or "Private photos: allowed" in the PDF and in the HTML, in place of the code names `EXCLUDED` and `EXPLICITLY_INCLUDED`.

## Decisions
- The HTML prints the label in one cell of a list and the value in the cell below, like every other value of that list. No label of that list has a colon, so this one has none. The label and the value are the words of the ruling.
- Delegated ruling of 2026-12-24: the label and the value stand in two cells, and the HTML prints no colon. The PDF prints it.
- `PrivatePhotoScope` holds the value in a property `words`. So the two formats cannot differ. `ReportContentPhoto.caption` is the model: one text for both formats.
- The fingerprint keeps the enum name. So a report that was made before this card keeps its fingerprint and its file name.
- `allowed` says that the user allowed private photos. It does not say that the report holds one.
- The unprinted Chinese translation of the HTML label becomes 私密照片, which T3-REPORT-EXPORT-UI already uses for private photos.

## Digests
`ReportHtmlStreamTest` pins the first 16 hex digits of the SHA-256 of four documents. The new values come from the old documents, in which only the label and its value were replaced. No application code made the replacement.

| Case | Old | New |
|---|---|---|
| 0 | d6e32a9d0f813855 | b89187c60183f5db |
| 1 | c69ca8471ae8b2d0 | 33f0c0e56ef22e69 |
| 2 | ee728b340a815d08 | 3c6f7fcc6a156fd9 |
| 3 | 77f76a72b9758573 | 22e312ef4da8940b |

IF another card changes one of these documents first, THEN the lane derives the values again in the same way.

## Not proven
The Android PDF writer was not run, and no browser was opened. The tests read the drawn text of the page plan and the bytes of the HTML.

## Order
After T3-REPORT-PDF-COVER-FACTS, which adds the PDF line and the test of A1. No other open card names one of the five files.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle, on 0adb2748 with commit 9f897518 of T3-REPORT-PDF-COVER-FACTS. That card has merged, and the prototype applies to c8d34005. They ran eight test classes of the report packages.
- RED, the tests alone: the tests of A1 and A2 failed on their assertions, and 112 passed.
- GREEN, the prototype: 114 of 114 passed, the counts of ReportComposerPaginationTest and the fingerprints included.
- Mutants: 7 of 7 failed the tests that `hygiene` names, and the unchanged control passed.
- Not run: the `dod_command` with Gradle, and the e2e tests.

## Size estimate
A prototype changes 19 lines by `git diff --numstat`, added/deleted: `ReportContent.kt` 2/1, `ReportHtmlRenderer.kt` 1/1, `ReportComposer.kt` 1/1, `ReportComposerGoldenTest.kt` 5/3, `ReportHtmlStreamTest.kt` 2/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`: `the cover states the finalized time, the audience, the template and the photo scope in the words of the HTML` | Pass. Mutants M1 to M5, M7 and M8 fail it. |
| A2 | `ReportHtmlStreamTest`: `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound` | Pass with the four digests of section Digests. The lane derived them again from the old documents, without application code, and got the same values. Mutants M1, M3, M5 and M6 fail it. |
| A3 | `ReportContentProjectorTest`, unchanged | 9 of 9 pass. Mutant M6 fails `golden fingerprints and named mutations cover the complete semantic contract`. |
| A4 | The `dod_command` on bcfae0da | Exit 0. 441 tests, 0 failed, 0 skipped: 435 of the report packages and 6 end-to-end tests. |
| A5 | The `dod_command` on the test commit a3cc70d8, which changes only the two test files | Exit 1. 441 tests, 2 failed: the tests of A1 and A2, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `LANDLORD, private photos false: the cover does not state the four facts: ... Template: tpl-routine-v3 v3 · Photo scope: EXCLUDEDTENANCY-42 ...`
- A2: `case 0 expected [[b89187c60183f5db, b89187c60183f5db]] but found [[d6e32a9d0f813855, d6e32a9d0f813855]]`

Mutants on bcfae0da. The change adds no guard, so each mutant is a wrong text:
- `ReportContent.kt`: M1 the two values are exchanged.
- `ReportComposer.kt`: M2 the PDF prints the code name. M4 it keeps the label Photo scope. M7 and M8 it prints both labels, M7 on the line of the scope and M8 on the line before it.
- `ReportHtmlRenderer.kt`: M3 the HTML prints the code name. M5 it keeps the label Photo scope.
- `ReportContentProjector.kt`: M6 the fingerprint takes the words.

M1 and M6 each ran alone with the `dod_command`, because other production code uses their files. The others ran as copies, with a green control in each run.

Size by `git diff --numstat`, the card file not counted: 19 lines, 11 added and 8 deleted.
