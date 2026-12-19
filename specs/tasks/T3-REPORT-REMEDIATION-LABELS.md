---
id: T3-REPORT-REMEDIATION-LABELS
title: Each landlord remediation in the PDF and HTML reports names the room and the item it targets
status: todo
depends_on: [T3-REPORT-SUMMARY-OVERFLOW]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/RemediationLabelsTest.kt
  - specs/tasks/T3-REPORT-REMEDIATION-LABELS.md
diagnosis:
  root_cause: "remediationBlock and the HTML closing section draw only the remediation text and its urgency. RemediationBlock.itemId is metadata that no renderer draws, so two remediations that differ only in their target item draw the same text."
  same_class: "The PDF summary rows draw the room id and the item id, not labels; issue 609 leaves that out of scope. Item rows draw item labels beneath room titles. Supplements name no item."
requirements:
  - R1. WHEN the landlord content carries a remediation, the composer shall draw in its block, after the en/zh remediation text and before the urgency, the NEUTRAL line "<room en> · <item en> / <room zh> · <item zh>" of its target item.
  - R2. WHEN the landlord content carries a remediation, the HTML renderer shall open its remediation box with a paragraph that holds the bilingual "<room> · <item>" label of its target item, escaped as element text.
  - R3. ReportContent shall build one item id map of these labels from its audience-filtered rooms, and both renderers shall read the label from it.
  - R4. WHEN a remediation block splits across pages, the composer shall draw the location line once, wrapped by the measurer, after the en/zh pair.
  - R5. The tenant PDF and the tenant HTML shall not depend on the remediations of the snapshot.
  - R6. The KDoc shall state (a) itemLocations derives the labels once from the filtered rooms, and the fingerprint JSON omits it; (b) remediationBlock draws NEUTRAL location runs after the en/zh pair, also across pages.
forbid:
  - A change to a frozen path, to the fingerprint input, to ReportSnapshot or ReportRemediation, or to how remediations are projected or generated
  - A drawn internal id in place of a label, a database read, or a landlord field in the tenant report (issue 612, stop conditions)
non_goals:
  - "Room and item labels in place of the ids in the PDF summary rows (a follow-up; issue 609 leaves them out)"
  - "Two room instances with one label; RoomInstancePlanning.kt:46 numbers repeated rooms, and the line repeats the label the snapshot gives"
  - "Streaming HTML output (issue 616)"
  - "A new HTML class or style rule for the location paragraph"
acceptance:
  - "A1 [R1][R2][R3] RemediationLabelsTest `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats` - two bedrooms hold a POOR carpet each. Moving the one remediation changes the landlord PdfTextOp texts. Its block draws the text, `Bedroom n · Carpet / 卧室 n · 地毯` and HIGH, and the HTML box opens with the matching bilingual paragraph (dod)."
  - "A2 [R1][R2] The same test - two remediations listed against room order each name their own bedroom, in list order, in both formats (dod)."
  - "A3 [R2][R4] RemediationLabelsTest `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits` - a 61-line remediation text splits its block in two. A room label with <, & and a quote wraps over several lines and joins back to the full location once, after the text. No block leaves the page body. The HTML paragraph escapes <, > and & (dod)."
  - "A4 [R5] The A1 test - for each target, the tenant PdfTextOp texts and the tenant HTML equal those of the same snapshot without remediations (dod)."
  - "A5 [R3] ReportContentProjectorTest passes unchanged with its two fingerprint literals. ReportComposerGoldenTest keeps its six-page layout with the 20 mm remediation block. ReportComposerPaginationTest, ReportContentAdapterTest and ReportHtmlRendererTest pass unchanged in the same Gradle run (dod)."
  - "A6 [R3][R6] The map is internal to :core, built in ReportContent and absent from its JSON. Both renderers read it. The two KDoc comments state R6 (a) and (b) (reviewer-verified against the diff)."
  - "A7 RED first - with the new test on the base of this card, the DoD exits 1 on failing assertions of RemediationLabelsTest. The exit code and the messages are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.content.RemediationLabelsTest" --tests "nz.myinspection.core.report.content.ReportContentProjectorTest" --tests "nz.myinspection.core.report.ReportComposerGoldenTest" --tests "nz.myinspection.core.report.ReportComposerPaginationTest" --tests "nz.myinspection.core.report.ReportContentAdapterTest" --tests "nz.myinspection.core.report.html.ReportHtmlRendererTest"
dod_exit: 0
dod_assert: RemediationLabelsTest passes. Each landlord remediation draws the room and item of its item id in the PDF and the HTML. Long labels wrap, markup is escaped, and a split block draws the line once. The tenant output does not depend on remediations. The five other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 131
hygiene: R4 mutants, each must fail a named test of RemediationLabelsTest. M1 the PDF draws no location line (A1, A3). M2 the HTML draws no location paragraph (A1, A3). M3 the PDF takes the location by list position (A1, A2). M4 the HTML does so (A1, A2). M5 the location line is an EN run, so a split block refuses it (A3). M6 the HTML location is not escaped (A3). M7 the location names the room only (A1, A3).
doc_sync: None after merge.
---

# T3-REPORT-REMEDIATION-LABELS

## Deliverable
Each landlord remediation in the PDF and the HTML report names the room and the item it targets.
New: the internal map `ReportContent.itemLocations`, the location line of `remediationBlock`, the location paragraph of the HTML remediation box, and `RemediationLabelsTest`.
This card fixes issue #612.

## Why
Issue #612: a landlord who reads only the closing section cannot tell a remediation for bedroom 1 from one for bedroom 2.
On origin/master 7ccea941, `remediationBlock` (`ReportComposer.kt:421-427`) draws the remediation text and its urgency only.
The HTML closing section (`ReportHtmlRenderer.kt:250-263`) prints the urgency and the text only.
`RemediationBlock.itemId` is metadata; `PdfRenderProgramBuilder` draws only text runs.
The projection already checks each remediation item id against the report items (`ReportContentProjector.kt:149-150`).
`docs/inspection-app-requirements.md` line 205 lets the two formats differ only in pagination, visual layout and encoding. So one map gives both formats the same words.

## Design notes
- `ReportContent.itemLocations` maps each item id of the filtered rooms to `BilingualText("<room en> · <item en>", "<room zh> · <item zh>")`.
- The projection never drops a room that has items, so every remediation item id has an entry. `getValue` fails loudly if that ever breaks.
- The map is derived and internal. `toJson` does not read it, so both fingerprint literals of ReportContentProjectorTest stay.
- The PDF line is NEUTRAL text, as the cover marker and the provenance lines already are. A NEUTRAL run flows: when the block splits, it follows the en/zh pair and never joins it. So a long label cannot make the composer refuse a remediation that fits today.
- The line sits after the text in both the whole and the split block, so its place never changes.
- The fixture block keeps its 20 mm minimum height: four 4 mm lines plus 2 mm. The golden layout does not change.
- The HTML paragraph comes first in the box, before the urgency. It has no class, so the stylesheet and its hash do not change.
- A tenant content has no remediation, so no tenant output changes.

## Sequencing
T3-REPORT-SUMMARY-OVERFLOW (issue #609) changes `ReportComposer.kt` first. This card shares no other file with it.
This card has two hunks in that file: the `closingBody` line of `compose` (line 89 on 7ccea941) and `remediationBlock` (lines 421-427).
That card changes the summary section of `compose` (lines 39-47), `coverBlock`, `describe` and `withRuns`.
A three-way merge of the two prototypes of `ReportComposer.kt` has no conflict and keeps both changes.
With both prototypes applied, the DoD classes of both cards pass.
The lane records RED and the DoD after T3-REPORT-SUMMARY-OVERFLOW lands.
Issue #616 changes `ReportHtmlRenderer.kt` later. This card does not stream HTML.

## Size estimate
A prototype on origin/master 7ccea941 changes 129 lines: 7 in `ReportComposer.kt`, 7 in `ReportContent.kt`, 1 in `ReportHtmlRenderer.kt` and 114 in the new test.
The budget of 131 is the fix budget of issue #612. It counts the added and deleted lines of every file in the fix diff.
Register this card before implementation. A later edit of this card in the fix diff counts toward the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the six classes passes.

## Attempt evidence
Card run of 2026-12-19 on master b28aee59, after T3-REPORT-SUMMARY-OVERFLOW (PR 628):
- RED, test only (commit a2cc634d): the DoD exits 1. Both tests of RemediationLabelsTest fail on assertions; the five other classes pass (80/80).
- The first test reports `did not expect to find [...]`; the second test reports `expected [Bedroom &lt;2&gt; ...`.
- GREEN: the DoD exits 0. RemediationLabelsTest 2/2, ReportContentProjectorTest 8/8, ReportComposerGoldenTest 9/9, ReportComposerPaginationTest 31/31, ReportContentAdapterTest 8/8, ReportHtmlRendererTest 24/24.
- ReportComposerLayoutContractTest 22/22, ReportHtmlStylesheetTest 5/5, PdfRenderProgramBuilderTest 16/16 and ReportSourcePurityTest 1/1 also pass.

| Item | Proof | Result |
| --- | --- | --- |
| A1, A2, A4 | `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats` | pass; fails on base |
| A3 | `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits` | pass; fails on base |
| A5 | the five other DoD classes in the same Gradle run | pass, unchanged |
| A6 | `itemLocations` is internal and built in ReportContent; `reportContentFingerprint` does not read it; the two KDoc lines | reviewer-verified |
| A7 | the RED run above | exit 1 on assertions |

The mutants below ran again on this candidate, with the same results.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the PDF draws no location line | both tests |
| M2 | the HTML draws no location paragraph | both tests |
| M3 | the PDF takes the location by list position, not by item id | both tests |
| M4 | the HTML takes the location by list position, not by item id | both tests |
| M5 | the location line is an EN run | `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits`: the composer refuses a 262 mm en/zh pair |
| M6 | the HTML location is not escaped | `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits` |
| M7 | the location names the room only | both tests |

Each mutant ran alone. Its file was restored and compared by SHA-256. A control rewrite of each file kept its SHA-256, and an identity mutant ran green.

## PR summary

### What
Each landlord remediation names its room and item in the PDF and the HTML report.

### Why / Intent
Issue #612: two rooms can hold the same item, so the landlord must see which room a remediation targets.

### How / Behaviour
`ReportContent` maps each item id to "room · item" in English and Chinese. The PDF draws the label as one wrapped line after the remediation text. The HTML opens each remediation box with it.

### System impact
Landlord PDF and HTML only. The tenant output, the disclaimer and the semantic fingerprint do not change.

### Security
Labels reach the HTML through the existing element-text escaping. No new input from outside the app.

### Tests and review
`RemediationLabelsTest` has 2 tests. Seven mutants each fail a named test.

### Risk
Low.

### Ownership
Card T3-REPORT-REMEDIATION-LABELS, issue #612.

### Docs
None.
