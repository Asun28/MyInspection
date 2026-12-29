---
id: T3-REPORT-PDF-PHOTO-LEFT
title: The PDF puts a photo at the left edge of its frame, above its caption, and writes fi and fl as two letters, so that a search finds the word
status: merged
depends_on: []
parallelizable_with: [T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PHOTO-CHANGED]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfImageFit.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfImageBridge.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfImageFitTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfImageBridgeTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetricsTest.kt
  - specs/tasks/T3-REPORT-PDF-PHOTO-LEFT.md
plan_ref: plans/report-look.md
sweep: "git grep -n 'PdfFitCenter\\|PdfTextPaints\\|fontFeatureSettings' on 1768c87ad, android: PdfImageBridge is the one caller of the fit. AndroidPdfFontMetricsPort and AndroidPdfExecutionPort take each paint from PdfTextPaints, so the measured and the drawn text change together. No file sets a font feature."
requirements:
  - R1. The PDF shall draw each photo whole at the largest size that its frame allows, at the left edge of the frame and centred in its height.
  - R2. The PDF shall draw text without joined letters, so that fittings and subfloor are found by a search in the text of the file.
forbid:
  - A second place for the font feature, or a paint for a PDF that PdfTextPaints does not make
  - A change to the composer, to a caption, to the size of a frame or to the sampling
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The size and the weight of the headings (T3-REPORT-PDF-HEADINGS)"
  - "Two photos beside each other in the space at the right"
  - "The Chinese font: its letters come from another file, and no report prints Chinese since T3-REPORT-ONE-LANGUAGE"
  - "A PDF that was made before: it stays as it is"
acceptance:
  - "A1 [R1] PdfImageFitTest - a portrait photo in a wide frame starts at the left edge and fills the height. A landscape photo is centred in the height. The tests of the clamp and of a refused frame keep their cases (dod)."
  - "A2 [R1] PdfImageBridgeTest - the three expected rectangles start at the left edge of their frame (dod)."
  - "A3 [R2] AndroidPdfFontMetricsTest - the reviewed source has the one line that turns the joined letters off (dod)."
  - "A4 [R1][R2] Attempt evidence holds the run of section Device check: the probe gives its result line, the photo stands above the start of its caption, and the extracted text holds fittings and subfloor and neither U+FB01 nor U+FB02 (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests and the new name PdfFitLeft with the old arithmetic. The tests of A1 to A3 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*" :app:assembleDebug
dod_exit: 0
dod_assert: no test of the PDF export fails, the three classes of the acceptance list among them, and the debug app is built. Without the change of the three main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the photo centred again (A1, A2); its right edge as if it were centred (A1, A2); the photo at the top of its frame (A1, A2); a right edge outside of the frame (A1); the line for the joined letters removed (A3)
doc_sync: None after merge.
---

# T3-REPORT-PDF-PHOTO-LEFT

## Deliverable
The room photo and its caption start at the same left edge. Today the photo stands in the middle of the page and its caption at the left.
A search for "fittings" in the PDF finds the word.

## Why
Faults 4 and 5 of issue #888. Fault 5 was measured on 2026-12-28 on the PDF of the device check of T3-REPORT-EXPORT-WIRING, which has 18 pages.

| Reader | Text of "fittings" | Found of 6 "fittings" | Found of 6 "subfloor" |
|---|---|---|---|
| MuPDF 1.27, text and search | U+FB01 + "ttings" | 0 | 0 |
| pypdf 6.16 | U+FB01 + "ttings" | 0 | 0 |
| Xpdf pdftotext 4.06 | U+FB01 + "ttings" | 0 | 0 |

The file has 17 joined letters. A reader finds the words only after it divides the joined letters itself. The PDF reader of Chrome and of Android was not measured.

## Decisions
- The left edge and not a caption in the middle: the items below start at the left edge too.
- In the item rows a frame is 40 mm wide, so a portrait photo moves there too, above its caption.
- `'liga' 0` turns off the standard joined letters only. The paint measures and draws with the same setting, so no line gets another width than the measured one.
- The object gets the name `PdfFitLeft`, because the old name states the old rule.

## Device check
Run by the lane that owns the emulator, on the candidate, with a serial and a debug APK of this commit.
1. Build with the `dod_command`. Install the APK, start `nz.myinspection.app/.platform.composition.ReportExportProbeActivity` and wait for its result line, as T3-REPORT-EXPORT-WIRING describes.
2. Copy `cache/probe-report` out of the app to a new folder outside of every worktree.
3. Extract the text with `pdftotext -enc UTF-8`. It holds "fittings" and "subfloor", and it holds neither U+FB01 nor U+FB02.
4. Look at the page of the first room: the left edge of its photo stands above the left edge of its caption.

The result line has another number of bytes than before. The number of pages can change, because a text without joined letters is a little wider.

## Not proven
The check ran on one emulator with API 35 and its fonts. No real phone was used, and no report with real photos was made. The unit test only pins the text of the line for R2.

## Order
It waits for no card and can run beside T3-REPORT-PDF-SUMMARY-TEXT. It merges before the first page that makes a report, because a stored PDF keeps its look.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c, without Gradle:
- The 13 test classes of the PDF export: 77 pass. PdfDeviceFixtureTest, the fixture with 80 real photos, skips itself without its folder.
- AndroidPdfFontMetricsTest fails on the old source. The mutants centred, right edge, top and right edge not clamped each fail PdfImageFitTest and PdfImageBridgeTest or one of them.
- A PDF of the old code, read with MuPDF, pypdf and pdftotext: 17 joined letters, and "fittings" and "subfloor" are found in none of 6 places each. No PDF of the new code exists yet.

## Size estimate
A prototype changes 70 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, no test of the PDF export fails, and the debug app is built.
