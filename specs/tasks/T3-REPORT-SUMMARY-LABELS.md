---
id: T3-REPORT-SUMMARY-LABELS
title: The PDF cover and summary rows name each room and item by its bilingual label, not by its id
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - specs/tasks/T3-REPORT-SUMMARY-LABELS.md
diagnosis:
  root_cause: "summaryBlock draws `<roomId> · <itemId> · <status>`, and roomStatusCountRuns draws `<roomId> · <status> · <count>`. Neither reads a label, although ReportContent carries the room labels and, since PR 633, itemLocations."
  same_class: "The cover rows and the left-out summary rows share roomStatusCountRuns (issue 609). The remediation line reads itemLocations. Room titles and item rows draw labels. The HTML summary draws room and item labels. The describe() messages name blocks by id and are never drawn."
requirements:
  - R1. WHEN the summary lists an adverse item, the composer shall draw its row as the NEUTRAL text "<room en> · <item en> / <room zh> · <item zh> · <status>".
  - R2. WHEN the cover or the summary draws a room status row, the composer shall draw it as the NEUTRAL text "<room en> / <room zh> · <status> · <count>".
  - R3. The composer shall look up each label by the row's own id, the adverse item in ReportContent.itemLocations and the room in ReportContent.rooms.
  - R4. The composer shall keep the cover on one page with its elision marker, and keep the ids in the fields of CoverBlock, RoomStatusCountBlock and SummaryItemBlock.
  - R5. The KDoc comments shall state (a) roomStatusCountRuns draws the bilingual room label, never the room id, on the cover and in the summary alike; (b) summaryBlock draws the itemLocations label, never the ids.
forbid:
  - A change to a frozen path, ReportContent, the projection, the fingerprint input, the HTML renderer, the PDF program builder or a DocumentPlan type
  - A drawn id in place of a label, a smaller font, a second cover page, or a removed elision marker (issues 609 and 625)
non_goals:
  - "Status words in place of status codes; the HTML summary also prints the code"
  - "The adverse item note in the PDF summary row; the PDF item row draws the note"
  - "Two rooms with one label; RoomInstancePlanning.kt numbers repeated rooms, and the row repeats the label the snapshot gives"
  - "Ids in the composer's refusal messages (describe); they name blocks for diagnosis and are never drawn"
acceptance:
  - "A1 [R1][R2][R3] ReportComposerPaginationTest `summary rows draw the bilingual labels of their own room and item, never the ids` - two rooms, POOR in room 1 and then in room 2, both audiences. The drawn rows are the two room status rows and the adverse row of the POOR room. No drawn text holds a room or item id (dod)."
  - "A2 [R2][R4] ReportComposerPaginationTest `the cover and the summary draw every room status row once, in order` passes with its row texts moved to labels. The 50, 60 and 200 room reports keep their cover counts and summary pages. `a sixty-room property still has exactly one cover on exactly one page` passes and counts its drawn rows by the label prefix `Room ` (dod)."
  - "A3 [R1] ReportComposerPaginationTest `an individually oversized summary line is refused rather than placed beyond the body` passes with its trigger moved to the label row of a second carpet, `Rug / 地毯 2` (dod)."
  - "A4 [R2][R4] ReportComposerGoldenTest keeps its six-page layout and block geometry. Its cover test finds the row `Kitchen / Lounge / 厨房 / 客厅 · GOOD · 1` (dod)."
  - "A5 ReportComposerLayoutContractTest, ReportContentAdapterTest, ReportSourcePurityTest, ReportContentProjectorTest with its two fingerprint literals, and RemediationLabelsTest pass unchanged in the same Gradle run (dod)."
  - "A6 [R5] The KDoc comments of roomStatusCountRuns and summaryBlock state R5 (a) and (b) (reviewer-verified against the diff)."
  - "A7 RED first - with the test changes on the base of this card, the DoD exits 1. The five tests of A1 to A4 fail on assertions. The exit code and the messages are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.ReportComposerPaginationTest" --tests "nz.myinspection.core.report.ReportComposerGoldenTest" --tests "nz.myinspection.core.report.ReportComposerLayoutContractTest" --tests "nz.myinspection.core.report.ReportContentAdapterTest" --tests "nz.myinspection.core.report.ReportSourcePurityTest" --tests "nz.myinspection.core.report.content.ReportContentProjectorTest" --tests "nz.myinspection.core.report.content.RemediationLabelsTest"
dod_exit: 0
dod_assert: ReportComposerPaginationTest and ReportComposerGoldenTest pass. Every room status row and summary row of the PDF draws bilingual labels and no id, for both audiences, and the layout keeps its geometry. The five other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 90
hygiene: R4 mutants, each must fail a named test of ReportComposerPaginationTest or ReportComposerGoldenTest. M1 the summary row draws the ids (A1, A2, A3). M2 the room status row draws the room id (A1, A2, A4). M3 the summary row names the room only (A1, A2, A3). M4 the room status row draws the EN label only (A1, A2, A4). M5 the summary row draws the EN location only (A1, A2, A3). M6 the summary row takes its location by list position (A1, A2, A3). M7 the cover rows keep the room id while the summary rows draw labels (A1, A2, A4).
doc_sync: None after merge.
---

# T3-REPORT-SUMMARY-LABELS

## Deliverable
Each room status row and each summary row of the PDF names its room and item by bilingual label, not by id.
The rows read the labels that ReportContent already carries. No new type and no new map in ReportContent.
This card fixes issue #625.

## Why
Issue #625: a summary row draws `room-bed-1 · item-carpet-1 · POOR`.
In production these ids are UUIDs, so a landlord cannot tell which room or item a row means.
On origin/master 7bb46986, `summaryBlock` (`ReportComposer.kt:263-267`) draws the room id and the item id.
`roomStatusCountRuns` (`ReportComposer.kt:236-239`) draws the room id for the cover rows and for the left-out summary rows.
The HTML renderer draws room and item labels in the same two places (`ReportHtmlRenderer.kt:116-131`).
`docs/inspection-app-requirements.md` line 205 lets the two formats differ only in pagination, visual layout and encoding.
Issue #609 left the room labels out (T3-REPORT-SUMMARY-OVERFLOW, non_goals). Issue #612 left the summary rows out (T3-REPORT-REMEDIATION-LABELS, non_goals).

## Design notes
- The adverse row reuses `ReportContent.itemLocations` (PR 633), as the remediation line does. Its text is the remediation location plus ` · <status>`.
- The room status row takes the room label from `content.rooms`, as the HTML renderer does. `compose` builds this map once and passes it to `coverBlock`.
- Both maps come from the audience-filtered rooms. Every room status row and every adverse item belongs to one of these rooms, so `getValue` never fails.
- Each row is measured as NEUTRAL text containing both languages, `<en> / <zh>`, like the remediation location line.
- Wrapping produces multiple runs, which may continue across summary pages.
- A row with one line keeps its height, so the cover counts and the golden layout do not change. A wrapped row on the cover leaves more rows to the summary, as issue #609 designed.
- The block fields keep their ids. Only the drawn text changes.
- ReportContent and its fingerprint JSON do not change. No golden digest moves: the fingerprint literals of ReportContentProjectorTest and the frozen digests of PdfDeviceFixtureTest do not depend on the composer.
- Four existing tests assert the old row texts. Their expected texts move to labels, and no assertion is removed.
- The oversized-row test gives its second carpet its own label, so its trigger text still names one row.

## Sequencing
T3-REPORT-SUMMARY-OVERFLOW (PR 628), T3-REPORT-REMEDIATION-LABELS (PR 633) and T3-REPORT-HTML-STREAM (PR 639) are merged.
No registered todo card lists a path of this card in `allow_paths`.
T2-CAP2-RUN-SAVE runs beside this card and changes no report file.

## Size estimate
A prototype on origin/master 7bb46986 changes 60 lines: 27 in `ReportComposer.kt`, 31 in `ReportComposerPaginationTest.kt` and 2 in `ReportComposerGoldenTest.kt`.
Issue #625 states no line cap. The budget of 90 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget leaves 30 lines for run records; about 15 is the planning estimate.
IF the card PR exceeds 90 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the seven classes passes.
## PR summary
### What
The PDF cover and summary rows draw bilingual room and item labels in place of raw ids. Issue #625.
### Why / Intent
Production ids are UUIDs, so a landlord cannot tell which room or item a row names. The HTML report already draws labels.
### How / Behaviour
A room status row reads its label from `content.rooms`. An adverse row reads `content.itemLocations`, as the remediation line does.
### System impact
Only `ReportComposer` changes. ReportContent, the fingerprint, the block fields and the golden layout stay the same.
### Security
No new input, storage or permission. The rows draw labels that the report already prints elsewhere.
### Tests and review
Four existing tests move their expected texts from ids to labels; one new test covers both rooms and audiences. R3 reviews the candidate.
### Risk
Low. A long label can wrap and push more cover rows to the summary, as issue #609 designed.
### Ownership
Report composer, core module.
### Docs
Not applicable. KDoc comments state the new rule.
## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1-A5 | DoD on the GREEN candidate: 7 classes, 82 tests | exit 0, 0 failures |
| A6 | KDoc of `roomStatusCountRuns` and `summaryBlock` | in the diff |
| A7 | DoD on RED commit d566086e (tests only) | exit 1; the 5 tests of A1-A4 fail on assertions |
| Guards | Mutants M1-M7 on ReportComposer.kt, M0 identity control | M0 exit 0; M1-M7 exit 1, each failing 3-4 named tests of A1-A4 |
