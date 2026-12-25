---
id: T3-REPORT-READABLE-TIMES
title: A report prints a time as 22 Dec 2026, 09:00 and names New Zealand time once, and its disclaimer says that it is for general reference only
status: todo
depends_on: [T3-REPORT-SIGNATURE-LINES]
parallelizable_with: [T3-PDF-PHOTO-SAMPLE-SIZE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportTime.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixture.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixtureTest.kt
  - docs/spike/PDF-DEVICE-FIXTURE.md
  - specs/tasks/T3-REPORT-READABLE-TIMES.md
plan_ref: plans/report-look.md
sweep: "On c947137c, git grep for reportTime: ReportTime.kt defines it, and ReportComposer.kt, ReportHtmlRenderer.kt and ReportContent.kt (the caption) call it. git grep for the old form of a time in the tests of the report: ReportComposerGoldenTest.kt, ReportComposerLayoutContractTest.kt and ReportHtmlRendererTest.kt. git grep for REPORT_DISCLAIMER: ReportModel.kt, and the projector puts it into the content. No plan and no document states the old form of a time. git grep for the pinned fingerprints: ReportContentProjectorTest.kt, PdfDeviceFixture.kt, PdfDeviceFixtureTest.kt and PDF-DEVICE-FIXTURE.md."
requirements:
  - R1. Both formats shall print each time as the New Zealand day and time in English, in the form "22 Dec 2026, 09:00", in each language setting of the phone.
  - R2. Each format shall state "New Zealand time" once, under the label Times, among the facts at the top of the report.
  - R3. The disclaimer shall start with the sentence "This report is for general reference only." and keep its other sentences.
  - R4. The new fingerprints shall be derived from the recorded texts, not read from a failing test.
forbid:
  - A change to a stored time, to a time in the content, to the code that writes the canonical JSON, or to the native data_hash
  - A change to the content contract version, or to the recorded results in docs/spike/PDF-DEVICE-ACCEPTANCE.md
  - A change to a test other than those that the acceptance list names, or to a frozen path
non_goals:
  - "Words in place of the code names: T3-REPORT-READABLE-WORDS"
  - "The times on the screens of the app and in the inspection notice"
  - "The source report date of an imported report, which prints as 2026-03-01"
acceptance:
  - "A1 [R1] ReportComposerGoldenTest, the cover draws labelled totals and readable New Zealand times rather than epoch milliseconds - the changed form of the test for ISO-8601 times: 16 Aug 2025, 12:00 and 22 Dec 2026, 09:00. A day in the last week of the year prints 28 Dec 2026, 13:00. The formatter has the language Locale.ENGLISH, not that of the phone (dod)."
  - "A2 [R1] ReportComposerLayoutContractTest, photo captions render reference, source and the New Zealand day and time - the changed form of the caption test. The test without an EXIF time expects 3 Feb 2027, 13:00, and the list of measured texts has the new caption (dod)."
  - "A3 [R1][R2] ReportComposerGoldenTest, the cover states the finalized time, the audience, the template and the photo scope in the words of the HTML - both formats state the new fact Times. The texts of all PDF pages contain New Zealand time exactly once, and so does the HTML (dod)."
  - "A4 [R1] ReportHtmlRendererTest, identity timestamps are spelled as the composer spells them - with the new form in four identity and caption texts and for the summer time (dod)."
  - "A5 [R3] ReportComposerGoldenTest, closing tail pins exact disclaimer supplement and audience-specific blocks - the disclaimer has the new first sentence (dod)."
  - "A6 [R3][R4] ReportContentProjectorTest, ReportHtmlStreamTest and PdfDeviceFixtureTest pass with the values of section Digests. PDF-DEVICE-FIXTURE.md states the new value of the fixture and names the old one (dod)."
  - "A7 [R3][R4] PdfDeviceFixtureTest, real80 approved input reproduces the frozen digests - one more run on the approved photos, as docs/spike/PDF-DEVICE-FIXTURE.md describes it: MYINSPECTION_REAL80_DIR is set, and Gradle gets --rerun-tasks --no-build-cache. Without the variable this test skips itself, and a wrong value of the fixture stays green. Attempt evidence holds its [REAL80-FIXTURE] line (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the six test files. The tests of A1 to A6 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*"
dod_exit: 0
dod_assert: every test of the report packages and of the PDF export passes, the classes of the acceptance list among them. Without the change of the four main files and of the fixture the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the old form of a time (A1, A2, A4); a clock with twelve hours (A3); a day with two digits (A2); month names of another language (A1); no language named (A1); the year of the week (A1); UTC (A1); each time names the zone (A3); the PDF does not name the zone (A3); the HTML does not name the zone (A3); the disclaimer without its first sentence (A5)
doc_sync: docs/spike/PDF-DEVICE-FIXTURE.md in this card.
---

# T3-REPORT-READABLE-TIMES

## Deliverable
The first lines of the PDF, before and after:

```
ROUTINE · 2026-12-22T10:00:00+13                          ROUTINE · 22 Dec 2026, 10:00 · Times: New Zealand time
Finalized: 2026-12-22T11:42:00+13 · Audience: LANDLORD    Finalized: 22 Dec 2026, 11:42 · Audience: LANDLORD
```

A photo caption prints "1.R.01 · CAMERA · 22 Dec 2026, 10:02". The HTML has the same times, and a field "Times: New Zealand time" below "Finalized".
The disclaimer starts: "This report is for general reference only. This report records visible conditions at the inspection time."

## Why
A tenant or a landlord does not read `2026-12-22T10:02:47+13` as a date at a glance.
`docs/inspection-app-requirements.md` line 203 sets the content of the disclaimer. Its first part, "for general reference only", is missing in the text of today.

## Decisions
- The owner fixed the form of the time and the sentence on 2026-12-25 (`plans/report-look.md`). This replaces the ruling of 2026-12-23, which T3-REPORT-TIME-NZ carried out. That card is merged and stays as it is.
- The screens of the inspection notice print times in the same form (`NoticeReasonText.kt`). The text of the notice keeps its own form, 2026-08-21 10:00 NZST.
- No test runs with another language of the phone, because the formatter is made once for each process. The test of A1 reads the language of the formatter instead.
- The zone stands as a fact of its own, so that a reader does not take it for a remark on one of the times. In the PDF it stands on the first line below the address. In the layout of the tests the next line would wrap, and the cover would hold one row less.
- The form has no seconds and no offset. The stored value keeps its milliseconds. In the night in which summer time ends, two times one hour apart can print the same.
- `REPORT_DISCLAIMER` keeps a Chinese text beside the English one. Its new first sentence is "本报告仅供一般参考。". The Chinese label of the HTML field Times is "时间". A report prints neither.
- The disclaimer is part of the content, so both fingerprints change. No frozen path holds it, and no version number belongs to it. No product code writes a report file yet, so no file in use gets another name.
- The debug fixture of the device acceptance pins the fingerprint of one report, so it changes too. Its pinned value is already wrong on c947137c: since T3-REPORT-IMPORTED-PHOTO-TIME the 80 imported photos have no time in the content, and the code gives `509ade964d932322ba500c67f8fff2b553e74049e4576ba037895a4626a1aea5` (19,439 bytes). No gate saw it, because the test on the approved photos skips itself. The new value holds both changes.

## Digests
Made without application code. The documents: old documents, text replacement of the times, the new field, the sentence and the fingerprint. The fingerprints: the recorded canonical texts with the sentence added. The same script first gives the old values.

| Value | After T3-REPORT-SIGNATURE-LINES | New |
|---|---|---|
| File 1 of ReportHtmlStreamTest | `ed692f1455898c26` | `047e9ead2c45c7a7` |
| File 2 of ReportHtmlStreamTest | `227da093f2e4833b` | `8656bdecff9f1db5` |
| File 3 of ReportHtmlStreamTest | `f3b00390746f4bc1` | `319962ca0fe9f495` |
| File 4 of ReportHtmlStreamTest | `74a878dd8722d19b` | `7fcc6b4ed7766a72` |
| Landlord fingerprint | `ebf1b402c629d4b008e78d564cdd595e1e119440d2f69bd5dd8002314306f874` | `1c0674f32e486240ae0db7bcf8971101e4c019f273968734349be48daa864e35` |
| Tenant fingerprint | `d702fc37269e3c5b399116b4a8f3c7be1fb2ecc2c2a668b3d5a9df382f83fe8a` | `3d3d515cd52eca3b4eb30645c4dbb53e08c0a26c5c65cd87052c5cc516a8e15e` |
| Fingerprint of the device fixture | `5d49f0121254cb055a828861c53637bdf9c14a94fab009fcefb1372b15ed9992` | `84f5408f714e48fc92edb2e0f57d0509fe2d1ad1c8e62be54e7bfb85b9116b0d` |

The new field of the HTML, right after Finalized, to which the four files belong:

```html
<dt><span class="text-en" lang="en">Times</span></dt>
<dd>New Zealand time</dd>
```

The style hash does not change. The device fixture has 19,482 bytes in place of 20,159: its recorded text without the time of the 80 imported photos, and with the sentence.
IF the values of the middle column are not those of the merged code, or IF the lane writes the field differently, THEN the lane derives the new ones again in the same way, with the four steps in `T3-REPORT-HTML-STATUS-WIDTH.md` and never from a failing test, and records them in Attempt evidence.

## Not proven
No report was printed on a device with the new form.

## Order
It waits for T3-REPORT-SIGNATURE-LINES, with which it shares six files. It merges before the first screen that exports a report, because the fingerprint is part of the file name.
No row of the device check in T3-REPORT-EXPORT-WIRING changes: the texts that it quotes stay. The second line of its page 1 is longer, and its row "text" checks that no line is cut.

## Drafting evidence
Runs of 2026-12-25 on c947137c, after the prototypes of the two cards before. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG, on all test classes of the report packages except the database readers.
- RED, the tests alone: 10 tests failed on their assertions, 182 passed. PdfDeviceFixtureTest was not in this run.
- GREEN, the prototype: 192 of 192 passed. The four documents, both fingerprint texts and the text of the device fixture that the prototype writes are equal to the derived ones, byte for byte. Before the card the code gives the fixture value `509ade96…` that section Decisions names.
- Mutants: each of the 11 mutants of `hygiene` fails its named test, and the control runs are green.
- `dod_command` with Gradle on the prototype, with MYINSPECTION_REAL80_DIR set: exit code 0, 526 tests, 0 failed, 0 skipped. The line of A7 holds photos=80 and semantic=84f5408f714e48fc92edb2e0f57d0509fe2d1ad1c8e62be54e7bfb85b9116b0d. The last checks of A1 and A3 (the last week of the year, the language, the texts of all pages) came after this run and passed without Gradle.

## Size estimate
A prototype changes 82 lines by `git diff --numstat`: 17 in the four main files, 2 in the debug fixture, 60 in the six test files and 3 in the document.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages and of the PDF export passes.

## Attempt evidence
Runs of 2026-12-25 on base 8717db15a. The test commit is cfb79063f and the code commit f32cbdc51.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`, the cover draws labelled totals and readable New Zealand times rather than epoch milliseconds | passes; mutants M1, M2 and M4 to M9 fail it |
| A2 | `ReportComposerLayoutContractTest`, photo captions render reference, source and the New Zealand day and time; without an EXIF time only a camera photo shows the time of its row; the two tests with the list of measured texts | pass; mutant M1 fails all four, M3 fails the second |
| A3 | `ReportComposerGoldenTest`, the cover states the finalized time, the audience, the template and the photo scope in the words of the HTML | passes; mutants M1, M2, M4 and M7 to M10 fail it |
| A4 | `ReportHtmlRendererTest`, identity timestamps are spelled as the composer spells them | passes; mutants M1, M2, M4, M7 and M8 fail it |
| A5 | `ReportComposerGoldenTest`, closing tail pins exact disclaimer supplement and audience-specific blocks | passes; mutant M11 fails it |
| A6 | `ReportContentProjectorTest`, `ReportHtmlStreamTest` and `PdfDeviceFixtureTest` with the values of section Digests; `PDF-DEVICE-FIXTURE.md` states the new value and names the old one | pass |
| A7 | `PdfDeviceFixtureTest` on f32cbdc51 with MYINSPECTION_REAL80_DIR set, `--rerun-tasks --no-build-cache` | exit code 0, 11 tests, 0 failed, 0 skipped; the line stands below |
| A8 | the `dod_command` on cfb79063f, which changes only the six test files | exit code 1; 10 of 443 core tests and 1 of 78 app tests failed, each on an assertion; the tests of A1 to A6 are among them |
| dod | the `dod_command` on f32cbdc51 | exit code 0; 443 core tests, 6 e2e tests and 78 app tests, 0 failed, 1 skipped (the test of A7 without its variable) |

The line of A7:

```
[REAL80-FIXTURE] manifest=8721160680e73a2ce3570666ac416e31515bbd16fefb2a106e180790884ccad5 photos=80 native=f8573b3252196b7ac36201755a2e6dbb9fcd91b2485899679aa5230c32751023 semantic=84f5408f714e48fc92edb2e0f57d0509fe2d1ad1c8e62be54e7bfb85b9116b0d
```

Digests: before the GREEN commit, a script without application code derived all seven values again from the recorded texts. It first gave the seven values of the middle column. The seven new values are equal to the table. The fixture text goes from 20,159 bytes to 19,439 without the times of the 80 imported photos, and to 19,482 with the sentence.

Mutants, one full run of the report tests for each, with a green control of 443 tests. Each fails the test that `hygiene` names:
- M1 the old form; M2 a clock with twelve hours; M3 a day with two digits; M4 German month names; M5 no language named; M6 the year of the week.
- M7 UTC; M8 each time names the zone; M9 the PDF does not name the zone; M10 the HTML does not name the zone; M11 the disclaimer without its first sentence.

Guards: the change adds no condition, no bound and no filter.

Pictures that were looked at, both of test fixtures:
- The first PDF page, drawn on a computer from the real render program and the real text measurer with the font Arial. The line with the zone stands on one line below the address.
- The HTML in headless Chrome at 390 px. The field Times stands below Finalized, and the page does not scroll sideways.
