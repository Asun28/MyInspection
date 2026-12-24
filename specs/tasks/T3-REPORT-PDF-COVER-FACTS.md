---
id: T3-REPORT-PDF-COVER-FACTS
title: The PDF cover states the finalized time, the audience, the template and the photo scope in the words of the HTML
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - specs/tasks/T3-REPORT-PDF-COVER-FACTS.md
plan_ref: plans/report-export-core.md
sweep: "On 29ea09a1, git grep -n -E 'finalizedAt|templateVersion|privatePhotoScope' under android/core/src/main/kotlin/nz/myinspection/core/report finds the content, its projector and ReportHtmlRenderer.kt (:79-83 and :298). It finds no line of ReportComposer.kt. That file reads the audience once (:108), for DocumentPlan, and prints it nowhere. ReportComposerPaginationTest pins the number of status rows on the cover."
diagnosis: "Issue #837: ReportComposer.coverBlock prints the address, the kind with the planned time, the tenancy and the counts. It never reads the other identity fields, the audience or the photo scope of ReportContent."
requirements:
  - R1. The PDF cover shall state the finalized time, audience, template with version and photo scope with the labels and values of the HTML.
  - R2. IF the cover has no room for a status row, THEN the summary page shall print that row once and in order.
forbid:
  - A change to ReportHtmlRenderer.kt, to the report content or to its fingerprint
  - Other words than those of the HTML
  - A weaker assertion in ReportSourcePurityTest or in the checks of the marker, the order, the overflow and the footer in ReportComposerPaginationTest
  - A change to a frozen path
non_goals:
  - "Readable texts for EXPLICITLY_INCLUDED and EXCLUDED: a question for the owner, for both formats together"
  - "The content fingerprint in the PDF: plans/report-export-core.md allows that difference"
  - "The line with the kind and the planned time, which stays as it is"
acceptance:
  - "A1 [R1] ReportComposerGoldenTest, the cover states the finalized time, the audience, the template and the photo scope in the words of the HTML - the cover holds the four labels with their exact values. The HTML of the same content holds the same. The test covers both audiences, with and without private photos (dod)."
  - "A2 [R2] ReportComposerPaginationTest, the cover and the summary draw every room status row once, in order - it has the four counts of section Changed counts. Its other checks stay as they are (dod)."
  - "A3 ReportSourcePurityTest passes without a change (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the two test files. The tests of A1 and A2 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: every test of the report packages passes, ReportComposerGoldenTest, ReportComposerPaginationTest and ReportSourcePurityTest among them. Without the change of ReportComposer.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - Finalized shows the planned time; the audience is always TENANT; the photo scope is always EXCLUDED; the template has no version; the HTML uses another word for Finalized
doc_sync: None after merge.
---

# T3-REPORT-PDF-COVER-FACTS

## Deliverable
Two lines on the cover of the PDF, below the kind and the planned time:

    Finalized: 2025-08-16T14:00:00+12 · Audience: LANDLORD
    Template: tpl-routine-v3 v3 · Photo scope: EXCLUDED

## Why
Issue #837. `docs/inspection-app-requirements.md` (ruling of 2026-09-02) fixes one content for both formats. A reader of the PDF cannot see today which audience it is for or when the inspection was finalized.

## Decisions
- The words are those of the HTML today: `Finalized`, `Audience`, `Template`, `Photo scope`, and the enum names as values. The test compares both formats, so one of them cannot change alone.
- The photo scope says whether private photos were allowed. It does not say that the report holds one.
- Two facts share a line. Four lines would take more status rows from the cover.
- The test is in `ReportComposerGoldenTest.kt`, because `ReportSourcePurityTest` lists each test file of the package.

## Changed counts
A long report prints as many status rows on the cover as fit. The rest go to the summary pages.

| Report | Rows on the cover | Summary pages |
|---|---|---|
| 60 rooms, landlord | 58 to 56 | `[3]`, no change |
| 60 rooms, tenant | 60 to 57 | none to `[3]` |
| 200 rooms, landlord | 58 to 56 | `[3, 4, 5, 6]`, no change |
| 200 rooms, tenant | 59 to 57 | `[3, 4, 5, 6]`, no change |

The two reports of 50 rooms keep all rows on the cover.

## Question for the owner
Should both formats print a readable text for the photo scope? Proposal: `Private photos: left out` and `Private photos: allowed`. It would change the HTML digests and both renderers, so it is a card of its own. This card does not wait for the answer.

## Not proven
The Android PDF writer was not run. The tests read the drawn text of the page plan.

## Order
T3-REPORT-IMPORTED-PHOTO-TIME changes another part of `ReportComposer.kt`. The two cards do not run at the same time, and either can go first. That one is recommended first.
T3-REPORT-WORDING defines room names and status words. It does not define these labels, so neither card waits for the other.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG. One Gradle run held the prototypes of four cards: the three of this review and T5-BACKUP-INSPECTION-COUNT. It passed 793 core tests, 6 e2e tests and 90 app tests. Four core tests, which need symbolic links, and one app test were skipped. The `dod_command` was not run on its own.
- RED, the tests alone: the tests of A1 and A2 failed on their assertions. The other 43 tests of the three classes passed.
- GREEN, the prototype on master: 45 of 45 tests of the three classes passed. They also passed together with the prototype of T3-REPORT-IMPORTED-PHOTO-TIME.
- Mutants: 5 of 5 failed A1, and the unchanged control passed.

## Size estimate
A prototype changes 30 lines by `git diff --numstat`, added/deleted: `ReportComposer.kt` 5/0, `ReportComposerGoldenTest.kt` 17/0, `ReportComposerPaginationTest.kt` 4/4.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.
