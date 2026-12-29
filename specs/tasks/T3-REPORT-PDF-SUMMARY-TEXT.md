---
id: T3-REPORT-PDF-SUMMARY-TEXT
title: The cover says what the document is and names the template in words, the summary gives the reason for each adverse item, and a report without one has no empty summary page
status: todo
depends_on: []
parallelizable_with: [T3-REPORT-PDF-PHOTO-LEFT, T3-REPORT-PHOTO-CHANGED]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContentProjector.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-PDF-SUMMARY-TEXT.md
plan_ref: plans/report-look.md
sweep: "git grep -n 'templateId\\|roomStatusCounts\\|\"summary\"' on 1768c87ad, android/core/src/main/.../report: coverBlock and the HTML header print the template id, and only toJson of the projector reads it besides. The composer and the HTML read roomStatusCounts, and only the projector makes them. The composer starts the summary section in one place."
requirements:
  - R1. The cover of the PDF shall print the type of the inspection and "inspection report" before the time of the inspection.
  - R2. The PDF and the HTML shall print the template as the type of the inspection with its version, and shall not print its id.
  - R3. While an adverse item has a note with text, its row in the summary of the PDF shall print the note below the place and the status.
  - R4. IF no item is adverse and the cover holds each status count, THEN the PDF shall have no summary page.
  - R5. The status counts of a room shall follow the order of the status glossary.
forbid:
  - A change to the snapshot, to its data hash or to a frozen path
  - A digest in ReportHtmlStreamTest that is read from the failing test
  - A change to a test other than those that the acceptance list names
non_goals:
  - "The look of the headings, a room name on a page that continues the room (T3-REPORT-PDF-HEADINGS)"
  - "The summary of the HTML, which stands on one page with its items"
  - "The glossary, which keeps a page of its own, and the label of the hash in the footer, which the device acceptance pins"
  - "The wording of the published template, version 2"
acceptance:
  - "A1 [R1][R2] ReportComposerGoldenTest, the two tests of the cover - the cover reads Routine inspection report before the time, both formats print Routine inspection, version 3, and neither prints tpl-routine-v3 (dod)."
  - "A2 [R3][R4] ReportComposerGoldenTest, the summary gives the note of each adverse item - new, for both audiences. Of three adverse items, two have a note. The third has none or a blank one, and its row has one line. A row holds the place, the status and the note, and nothing else. The same report without an adverse item goes from the glossary to the first room (dod)."
  - "A3 [R5] ReportContentProjectorTest, the status counts of each room follow the order of the glossary - new, with a room whose first item is Poor and whose second is Good (dod)."
  - "A4 [R1][R2][R3][R4] ReportComposerPaginationTest - a note of 20,000 characters splits its row in the summary and reads once, end to end. Three counts change. The report without an adverse item has 63 pages and not 64. The longer cover lines wrap in the measurer of the test, so the cover holds two counts less. The items of a long summary are counted by their id (dod)."
  - "A5 [R2] ReportHtmlStreamTest - the four digests are those of the old documents with the one text of the template replaced, as section Digests describes (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the four test files. The tests of A1 to A5 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*"
dod_exit: 0
dod_assert: no test of the report packages and of the PDF export fails, the four classes of the acceptance list among them. Without the change of the four main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the cover without the words inspection report (A1); the template id on the cover (A1); the template id in the HTML (A1); a summary page without a row (A2); no note in the summary (A2); a line for a blank note (A2); the counts in the order of the items (A3)
doc_sync: None after merge.
---

# T3-REPORT-PDF-SUMMARY-TEXT

## Deliverable
| Place | Before | After |
|---|---|---|
| Cover | Routine · 22 Dec 2026, 09:00 · Times: New Zealand time | Routine inspection report · 22 Dec 2026, 09:00 · Times: New Zealand time |
| Cover and HTML, template | tpl-routine-v3 v3, on a device a UUID | Routine inspection, version 3 |
| Summary, adverse item | Bathroom · Shower · Poor | Bathroom · Shower · Poor, and below it the note |
| Report without an adverse item | a page with the word Summary alone | no such page |
| Counts of a room | in the order of its items | Good, Fair, Poor, as in the glossary |

## Why
Issue #888, faults 1 and 2. A tenant who reads the summary sees that the shower is Poor and has to search the pages for the reason.

## Decisions
- Every note of an item is for both audiences, and the item row prints it for both today. So the summary shows no reader more than before.
- Finalize refuses an adverse item without a note. Such an item still keeps its one line.
- The template keeps its id and its hash in the content and in the fingerprint. Only the printed text changes. `ReportIdentity.templateWords` gives it to both formats.
- The cover already prints "Adverse items: 0". So a report without an adverse item loses no fact with its summary page.
- R5 changes the fingerprint of a report whose items do not follow the glossary. The fingerprint is part of the file name, so this card merges before the first page that makes a report. No fixture of the repository changes its fingerprint.

## Digests
The four digests belong to the old documents with one replacement: `<dd>tpl-routine-v3 v3</dd>` becomes `<dd>Routine inspection, version 3</dd>`, once in each document.
The drafter wrote the documents of the base to files, replaced the text with a script and hashed the result. IF the lane writes another text, THEN it derives the digests again in this way.

## Order
It waits for no card. T3-REPORT-PDF-HEADINGS changes `ReportComposer.kt` after it, and its device check shows this change too.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c, without Gradle:
- The four changed test classes on the old main code: 8 of 61 tests fail, each on its assertion.
- With the prototype the 45 report test classes: 449 pass, and two fail with and without the change for want of a resource folder.
- Each of the seven mutants fails its test. The four HTML digests come from the bytes of the old code with the one replaced line.

## Size estimate
A prototype changes 88 lines by `git diff --numstat`: 30 in the four main files and 58 in the four test files.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and no test of the report packages and of the PDF export fails.

## Attempt evidence
Runs of 2026-12-29 on base 1b61fbde5. The test commit is 1dddf9883 and the code commit a2b72514a.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`, the two tests of the cover | pass; mutants M1, M2 and M3 fail them |
| A2 | `ReportComposerGoldenTest`, the summary gives the note of each adverse item, and a report without one has no summary page | passes; mutants M4, M5 and M6 fail it |
| A3 | `ReportContentProjectorTest`, the status counts of each room follow the order of the glossary, not of the items | passes; mutants M7 and M9 fail it |
| A4 | `ReportComposerPaginationTest`, the tests of the eighty photos, of the status rows on cover and summary, and of the long original text | pass; mutants M4, M8 and M5 fail them, in this order |
| A5 | `ReportHtmlStreamTest`, renderTo and render give the bytes of the base | passes; the section below says where its digests come from |
| A6 | the `dod_command` on 1dddf9883, which changes only the four test files | exit code 1; 8 of 451 core tests failed, each on an assertion |
| dod | the `dod_command` on a2b72514a | exit code 0; 451 core tests, 6 e2e tests and 78 app tests, 0 failed, 1 skipped (the fixture with the approved photos) |

The 8 failed tests of A6 are three of `ReportComposerGoldenTest`, three of `ReportComposerPaginationTest`, one of `ReportContentProjectorTest` and one of `ReportHtmlStreamTest`.

Digests: a scratch test, which is not committed, wrote the four documents of the unchanged base to files.
A script outside the code of the app hashed them and got the four old digests of the test. The old text of the template occurs once in each file.
The script replaced it with `<dd>Routine inspection, version 3</dd>` and hashed the result. This gives the four new digests. No digest comes from a failing test.

Mutants, each run with a green control or alone with a restored file:
- M1 the cover without the words inspection report. M2 the template id on the cover. M3 the template id in the HTML.
- M4 a summary page without a row. M5 no note in the summary. M6 a line for a blank note. M7 the counts in the order of the items.
- M8 a summary page only when an item is adverse. The test with 60 rooms and no adverse item fails, because the cover leaves counts out.
- M9 a count for each status of the glossary, also when no item has it.

Guards: the change adds three. `summary.isNotEmpty()` is loosened in M4 and M8, `isNotBlank()` in M6, and the filter of the statuses in M9.

A second scratch test used the line breaking of the app and a fixed character width, for both audiences, with the photo of the item public and private.
Six notes were read back from the summary: line breaks with an empty line, a short and two long Chinese notes, 20,000 Latin characters, and emoji.
Each note read once, end to end, with the characters of its item row. The summary row held the place, the status and the note, and no text of a photo or of a remediation.
