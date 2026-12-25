---
id: T3-REPORT-PDF-LABELS
title: The PDF labels a remediation, its urgency in a word and a supplement, names the room and the item in each appendix caption, and prints all photos of a room before its items
status: todo
depends_on: [T3-REPORT-READABLE-WORDS]
parallelizable_with: [T3-PDF-PHOTO-SAMPLE-SIZE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/RemediationLabelsTest.kt
  - specs/tasks/T3-REPORT-PDF-LABELS.md
plan_ref: plans/report-look.md
sweep: "On c947137c, ReportComposer.kt is the only file that makes a block of the PDF. imageBlock has three callers: the two branches of the room loop and the appendix. imageSlot has two: imageBlock and the item row, whose caption stays. splitBlock keeps the fixed texts of a split block at the top. The HTML has this photo order already, and the order place, urgency and text for a remediation."
requirements:
  - R1. The PDF shall print a remediation as "Remediation:" with the room and the item, then "Urgency:" with Low, Medium or High, then its text, when the block fits in one piece.
  - R2. The PDF shall print "Supplement" before the reference of each supplement.
  - R3. The PDF shall print every photo of a room before the first item of that room.
  - R4. Each caption of the photo appendix shall end with the room name, and for a photo of an item with the room and the item name, as far as its three lines hold them.
  - R5. IF a remediation or a supplement does not fit in the space of its page, THEN the PDF shall split it and print each text once, the labels of a remediation below its text. A remediation text that alone does not fit is refused, as today.
forbid:
  - A change to the HTML, to the content, to a fingerprint or to a page margin
  - A change to a test other than those that the acceptance list names, or to a frozen path
non_goals:
  - "The words of the footer, a label for the tenancy, and the name of the room on a page that continues it"
  - "The HTML, which has no photo appendix and whose captions name no place"
  - "The captions of the photos in the item rows: they stand below their item"
acceptance:
  - "A1 [R1] RemediationLabelsTest - its tests state the place, the urgency and the text in the new order, with the labels. The test of a block that splits states the text first and the labels after it, each once. In ReportComposerGoldenTest, the test for code names finds no HIGH either, and the tenant cover test also forbids Low, Medium and High (dod)."
  - "A2 [R2] ReportComposerGoldenTest, closing tail pins exact disclaimer supplement and audience-specific blocks - it states the texts of both supplements in place of their number (dod)."
  - "A3 [R3] ReportComposerPaginationTest, each photo of a room comes before its first item - new. The first room has three photos and four items, the second two photos and one item. The heading of the second room stands on the page of its first photo, although it alone would fit on the page before (dod)."
  - "A4 [R4] ReportComposerLayoutContractTest - an appendix caption ends with Kitchen / Lounge · Carpet, that of the room photo with Kitchen / Lounge, and the list of measured texts has the longer caption. The test without an EXIF time compares the captions without their place. In the test of A3 the appendix names Lounge for the photos of the first room and Bedroom for those of the second (dod)."
  - "A5 [R5] ReportComposerPaginationTest - the test of a supplement longer than a page states its label, and the other split tests pass without a change (dod)."
  - "A6 [R4] ReportComposerGoldenTest - in the pinned layout only the height of the appendix photo with the longer caption changes, from 114 to 118 mm (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the four test files. The tests of A1 to A6 fail on their assertions, apart from the unchanged split tests of A5, the tenant cover test and the test without an EXIF time."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*"
dod_exit: 0
dod_assert: no test of the report packages and of the PDF export fails, the four classes of the acceptance list among them. Without the change of ReportComposer.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - no place in an appendix caption (A4); a photo of an item names only the room (A4); the other room photos follow the items (A3); the old order for a room with two photos (A3); a room with items and more photos leaves its heading alone (A3); each room photo has the name of the first room (A3); no label before the place (A1); no label before the urgency (A1); the urgency as a code name (A1); no label before a supplement (A2, A5); the fixed text keeps its old place when a block splits (A1, A5)
doc_sync: None after merge.
---

# T3-REPORT-PDF-LABELS

## Deliverable
| Place | Before | After |
|---|---|---|
| Remediation | Replace the seal. / Bathroom · Shower / HIGH | Remediation: Bathroom · Shower / Urgency: High / Replace the seal. |
| Supplement | S1 | Supplement S1 |
| Appendix caption | 3.14.01 · Camera · 22 Dec 2026, 10:02 | 3.14.01 · Camera · 22 Dec 2026, 10:02 · Bathroom · Shower |
| Second photo of a room | after the first item | before the first item |

## Why
The PDF prints the bare words of a remediation and of a supplement. The HTML labels them.
The second photo of a room prints below the first item and looks like the evidence of that item.
A reference such as 3.14.01 uses numbers that the PDF prints nowhere. A reader of the appendix cannot tell what the photo shows.

## Decisions
- The words for the urgency stand in `ReportWording` since T3-REPORT-READABLE-WORDS, which prints them in the HTML.
- The order of a remediation is that of the HTML. "Urgency:" is its label too. "Remediation:" and "Supplement" repeat its two headings, which the PDF does not have.
- The numbers of a reference stay. The place in the caption answers the question of the reader.
- A room with one photo keeps its heading, its photo and its first item together, as today. With two or more photos, the heading stays with the first photo, and the items follow the last one.
- Labels are neutral texts. A split moves them below the fixed text, so a long room name cannot refuse a report. The fixed text then starts at the top of its page.

## Not proven
No report was printed on a device with the labels. No report from the database of the app prints a remediation yet: `FinalizedReports.kt` passes none.

## Order
It waits for T3-REPORT-READABLE-WORDS, with which it shares four files. The content does not change, so no fingerprint and no digest of the HTML changes.
No row of the device check in T3-REPORT-EXPORT-WIRING changes: the texts that it quotes stay. The number of its pages can change, and the check reads it from the PDF.

## Drafting evidence
Runs of 2026-12-25 on c947137c, after the prototypes of the four cards before. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG, on all test classes of the report packages except the database readers.
- RED, the tests alone: 10 tests failed on their assertions, 185 passed.
- GREEN, the prototype: 195 of 195 passed. The four HTML documents and both fingerprint texts are those of T3-REPORT-READABLE-WORDS, byte for byte.
- Mutants: each of the 11 mutants of `hygiene` fails its named test, and the control runs are green.
- `dod_command` with Gradle on the prototype, merged with master 8e100ed0: exit code 0, 530 tests, 0 failed, 1 skipped itself (the fixture with the approved photos).

## Size estimate
A prototype changes 97 lines by `git diff --numstat`: 45 in `ReportComposer.kt` and 52 in the four test files.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and no test of the report packages and of the PDF export fails.

## Attempt evidence
Runs of 2026-12-25 on base 9a3023884. The test commit is a5cdb4e9c and the code commit 1caf6d702.

| Item | Proof | Result |
|---|---|---|
| A1 | `RemediationLabelsTest`; the code name and tenant cover tests of `ReportComposerGoldenTest` | pass; mutants M4, M5, M7 and M11 fail them |
| A2 | `ReportComposerGoldenTest`, closing tail pins exact disclaimer supplement and audience-specific blocks | passes; mutant M6 fails it |
| A3 | `ReportComposerPaginationTest`, each photo of a room comes before its first item | passes; mutants M3, M8, M9 and M10 fail it |
| A4 | `ReportComposerLayoutContractTest`, the caption tests and the list of measured texts; the test of A3 for the room names | pass; mutants M1, M2 and M9 fail them |
| A5 | `ReportComposerPaginationTest`, the supplement longer than a page; the other split tests, unchanged | pass; mutants M6 and M7 fail them |
| A6 | `ReportComposerGoldenTest`, the pinned layout | passes; mutants M1 and M2 fail it |
| A7 | the `dod_command` on a5cdb4e9c, which changes only the four test files | exit code 1; 10 of 446 core tests failed, each on an assertion |
| dod | the `dod_command` on 1caf6d702 | exit code 0; 446 core tests, 6 e2e tests and 78 app tests, 0 failed, 1 skipped (the fixture with the approved photos) |

The 10 failed tests of A7 are two of `RemediationLabelsTest`, three of `ReportComposerGoldenTest`, three of `ReportComposerLayoutContractTest` and two of `ReportComposerPaginationTest`.
The split test of `RemediationLabelsTest` also states the urgency as the last text. The prototype did not state it.

Mutants, with a green control:
- M1 no place in an appendix caption. M2 a photo of an item names only the room. M3 the other room photos follow the items.
- M4 no label before the place. M5 no label before the urgency. M6 no label before a supplement.
- M7 the fixed text keeps its old place when a block splits. M8 a room with items and more photos leaves its heading alone.
- M9 each room photo has the name of the first room. M10 the old order for a room with two photos. M11 the urgency as a code name.

Guards: the change adds one condition, `room.items.isEmpty() || roomPhotos.size > 1`.
- With one photo in the same branch, the two tests of the reduced space of a room opening fail.
- Without the check for a room without items, "a room with no items keeps its heading with its first photo" fails.

Pictures that were looked at: the 12 pages of a landlord report of a test fixture, drawn on a computer from the real render program and the real text measurer with the font Arial. Grey boxes stand for the photos.
Three rooms have three, two and one room photos. One room and one item have long names. No text is cut, no line is wider than its column, and each room heading stands above its first photo.
