---
id: T3-REPORT-READABLE-WORDS
title: Both formats of a report print words in place of the code names of the type, the reader, the status, the wear, the photo source and the origin, and the HTML those of the urgency
status: todo
depends_on: [T3-REPORT-READABLE-TIMES]
parallelizable_with: [T3-PDF-PHOTO-SAMPLE-SIZE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportWording.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportWordingTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheetTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfReportWriterTest.kt
  - specs/tasks/T3-REPORT-READABLE-WORDS.md
plan_ref: plans/report-look.md
sweep: "On c947137c, each text that ReportComposer.kt and ReportHtmlRenderer.kt draw was read. Six places of the PDF, nine of the HTML and the caption in ReportContent.kt print a code name. One of the six, the urgency in the remediation block, belongs to T3-REPORT-PDF-LABELS. The glossary of the HTML prints one beside its word. git grep in the tests of the app module: PdfReportWriterTest.kt looks for DAMAGE in a landlord PDF. The code names: Audience, Urgency, PhotoSource, ReportOrigin, the inspection types and statuses of TemplateDomains, and WEAR_OR_DAMAGE_VALUES of InspectionRepository.kt."
requirements:
  - R1. ReportWording shall hold the words for each code name that a report prints, and both formats shall print these words. The remediation block of the PDF is not part of this card.
  - R2. The glossary of the HTML shall print the word of a status without its code name.
  - R3. IF a value has no words, THEN the report shall print the value itself.
  - R4. The content, its fields, the fingerprints and the drawn order shall stay as they are.
forbid:
  - A change to a stored value, to a value in the content or to the projector
  - A change to a test other than those that the acceptance list names, or to a frozen path
non_goals:
  - "The remediation block of the PDF, which prints HIGH until T3-REPORT-PDF-LABELS changes its order, its labels and the word of its urgency"
  - "Another title of the document than its type, and the words on the screens of the app"
  - "The name of the extractor of an imported report (DOCX-EXTRACT-1) and the id of the template: they are references, not words"
  - "A label for the wear in the item line of the PDF"
acceptance:
  - "A1 [R1][R2] ReportComposerGoldenTest, neither format prints a code name - new, for both readers, in the texts of the PDF and in the whole HTML. Its list of code names has no HIGH, because the PDF still prints it (dod)."
  - "A2 [R1][R3] ReportWordingTest, every code name that a report prints has words of its own - new, it reads the enums and TemplateDomains and states each word of section Deliverable. An unknown value prints itself (dod)."
  - "A3 [R1] The tests of the PDF that state a drawn text state its words - the cover, room count and summary tests of ReportComposerGoldenTest and ReportComposerPaginationTest, and the caption test without an EXIF time of ReportComposerLayoutContractTest (dod). PdfReportWriterTest finds Damage in the landlord PDF and not in that of the tenant (dod)."
  - "A4 [R1] ReportHtmlRendererTest states the title Routine and the urgency High, and ReportHtmlStylesheetTest finds the statuses Good and Poor (dod)."
  - "A5 [R1][R2] ReportHtmlStreamTest passes with the four digests of section Digests (dod)."
  - "A6 [R4] The other tests of the report packages pass without a change, ReportContentProjectorTest with its two pinned fingerprints and RemediationLabelsTest among them (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes the eight test files, and adds ReportWording.word in a form that returns the value itself, so that the tests compile. The tests of A1 to A5 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*"
dod_exit: 0
dod_assert: no test of the report packages and of the PDF export fails, the classes of the acceptance list among them. Without the change of the four main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a test of A1 to A5 - the code name comes back in each single place, five in the PDF, the caption and ten in the HTML; a code without words (A2); an unknown value fails (A2)
doc_sync: None after merge.
---

# T3-REPORT-READABLE-WORDS

## Deliverable
| Code name | Words |
|---|---|
| ROUTINE, INGOING, EXIT, ANNUAL | Routine, Ingoing, Exit, Annual |
| LANDLORD, TENANT | Landlord, Tenant |
| GOOD, FAIR, POOR, NOT_APPLICABLE and the four statuses of the annual inspection | the words of the glossary: Good, Fair, Poor, Not applicable, No issue, Monitor, Maintenance item, Significant defect |
| FAIR_WEAR, DAMAGE, UNDETERMINED | Fair wear and tear, Damage, Cause not determined |
| LOW, MEDIUM, HIGH | Low, Medium, High |
| CAMERA, IMPORTED | Camera, Imported |
| NATIVE, LEGACY_DOCX_IMPORT | Recorded in the MyInspection app, Imported from a Word report |

## Why
Both formats print names of the code where a reader expects words: "ROUTINE", "Audience: LANDLORD", "NOT_APPLICABLE", "FAIR_WEAR". The glossary of the HTML prints "GOOD Good".

## Decisions
- The words of the inspection types stand in `context/DESIGN.md` line 868, and those of the statuses in `ReportWording`. The other words are the plainest ones, and the owner can change them in one table.
- One function `word` takes the code name. No two code names of a report are equal with another meaning.
- The words are chosen when a format draws a text. The content keeps the code names, so no fingerprint changes.
- The words of a wear value are a fixed text now. The HTML marks them as English, no longer as a text of the user.

## Digests
Made from the old documents by text replacement, without application code. The style hash does not change.

| Value | After T3-REPORT-READABLE-TIMES | New |
|---|---|---|
| File 1 of ReportHtmlStreamTest | `047e9ead2c45c7a7` | `b0375a685965fc36` |
| File 2 of ReportHtmlStreamTest | `8656bdecff9f1db5` | `74e5e28083ec5a5d` |
| File 3 of ReportHtmlStreamTest | `319962ca0fe9f495` | `48f7ccef2563b698` |
| File 4 of ReportHtmlStreamTest | `7fcc6b4ed7766a72` | `863ddc7131f92e21` |

The forms of the HTML to which these values belong. A word stands where its code name stood, without a new element. Only the wear value gets the element of a fixed text:

```html
<title>Routine · 12 Aroha Ave</title>
<dd>Routine</dd>
<dt><span class="text-en" lang="en">Good</span></dt>
<td>Good</td>
(Poor)
</span>: High</p>
</span>: <span class="text-en" lang="en">Damage</span></p>
```

IF the values of the middle column are not those of the merged code, or IF the lane writes the HTML differently, THEN the lane derives the new ones again and records them in Attempt evidence.
It uses the four steps in `T3-REPORT-HTML-STATUS-WIDTH.md`, never the output of a failing test.

## Not proven
No report was printed on a device with the new words.

## Order
It waits for T3-REPORT-READABLE-TIMES, with which it shares six files. It does not run beside T3-REPORT-EXPORT-WIRING, because both change `PdfReportWriterTest.kt`. The card that comes second starts on the merged master of the first.
No row of the device check in T3-REPORT-EXPORT-WIRING changes: `Private photos: left out`, `Agreement and signatures` and `Tenant signature` stay.

## Drafting evidence
Runs of 2026-12-25 on c947137c, after the prototypes of the three cards before. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG, on all test classes of the report packages except the database readers.
- RED, the tests and a `word` that returns the value itself: 12 tests failed on their assertions, 182 passed. PdfReportWriterTest was not in this run.
- GREEN, the prototype: 194 of 194 passed. The four documents and both fingerprint texts that the prototype writes are equal to the derived ones, byte for byte.
- Mutants: each of the 18 mutants of `hygiene` fails a test, and the control runs are green.
- `dod_command` with Gradle on the prototype, merged with master 8e100ed0: exit code 0, 529 tests, 0 failed, 1 skipped itself (the fixture with the approved photos).

## Size estimate
A prototype changes 106 lines by `git diff --numstat`: 47 in the four main files and 59 in the eight test files.
The remediation block of the PDF went to T3-REPORT-PDF-LABELS, which changes each of its lines and has its test.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and no test of the report packages and of the PDF export fails.

## Attempt evidence
Runs of 2026-12-25 on base 3c1071364. The test commit is 59afafe5e and the code commit 0385645d3.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`, neither format prints a code name | passes; mutants M1 to M5, M8 to M15 and M17 fail it |
| A2 | `ReportWordingTest`, every code name that a report prints has words of its own | passes; mutants M18 and M19 fail it |
| A3 | the cover, room count and summary tests of `ReportComposerGoldenTest` and `ReportComposerPaginationTest`; without an EXIF time only a camera photo shows the time of its row, in `ReportComposerLayoutContractTest`; the content test of `PdfReportWriterTest` | pass; mutants M1 to M4 fail the first group, M7 the caption test |
| A4 | the title and urgency tests of `ReportHtmlRendererTest`; dark and forced colours preserve a visible textual status, in `ReportHtmlStylesheetTest` | pass; mutants M8, M16 and M14 fail them |
| A5 | `ReportHtmlStreamTest` with the four digests of section Digests | passes; mutants M8 to M17 fail it |
| A6 | the other tests of the report packages, unchanged, `ReportContentProjectorTest` and `RemediationLabelsTest` among them | pass |
| A7 | the `dod_command` on 59afafe5e, which changes the eight test files and adds `ReportWording.word` in the form that returns the value itself | exit code 1; 12 of 445 core tests and 1 of 78 app tests failed, each on an assertion; the tests of A1 to A5 are among them |
| dod | the `dod_command` on 0385645d3 | exit code 0; 445 core tests, 6 e2e tests and 78 app tests, 0 failed, 1 skipped (the fixture with the approved photos) |

Digests: before the GREEN commit, a script without application code derived the four values again from the recorded documents, with the words of section Deliverable. It first gave the four values of the middle column. The four new values are equal to the table.

Mutants, each with a green control:
- The code name comes back in one place. PDF: M1 type, M2 reader, M3 room counts, M4 summary, M5 item line. Both formats: M7 caption.
- HTML: M8 title, M9 type, M10 reader, M11 glossary, M12 room counts, M13 adverse list, M14 item status, M15 wear, M16 urgency, M17 origin.
- M18, once for each of the 16 code names in `words` and once for the statuses together: the code has no words. M19: an unknown value throws.

Guards: the change adds two, both in `ReportWording.word`. Without the lookup of the statuses, or without the fallback to the value itself, the test of A2 fails (M18, M19).

Pictures that were looked at, both of test fixtures:
- The first PDF page and the page of the room, drawn on a computer from the real render program and the real text measurer with the font Arial. They print Routine, Landlord, Good, Poor, Damage, Camera and Imported.
- The HTML in headless Chrome at 390 px. It prints the words, and the glossary prints each status once.
