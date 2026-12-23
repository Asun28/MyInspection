---
id: T3-REPORT-PDF-WRITE
title: PdfReportWriter composes a projected report, builds the print program and writes the PDF to a stream
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfReportWriter.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfReportWriterTest.kt
  - specs/tasks/T3-REPORT-PDF-WRITE.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. WHEN write gets a ReportContent, a quality and a stream, PdfReportWriter shall write the composed report at that quality into the stream and leave the stream open.
  - R2. PdfReportWriter shall open only photos that the content holds, each through the path that the caller gives for its id.
  - R3. IF a photo does not open, THEN write shall fail, close the document and write no byte to the stream.
forbid:
  - A decision about audience or privacy
  - A read of the database, a receipt or a file path of the report
  - A change to the composer, the program builder or the executor
non_goals:
  - "The photo stream of the media root and the report font (later card 2 of the plan wires both)"
  - "The size of the PDF (issue 686)"
  - "A name or another personal detail that a user typed into a note: the report prints the note"
  - "The HTML writer"
acceptance:
  - "A1 [R1][R2] PdfReportWriterTest - over the real composer, program builder and executor, the tenant output holds the address, the note, the shown picture and its reference, and holds neither the damage mark, the remediation nor the private photo; only the shown photo was opened (dod)."
  - "A2 [R1] PdfReportWriterTest - the landlord output of the same report holds the remediation, the HIGH output asks for other picture pixels than the LOW one, each write closes its document once, and the stream stays open (dod)."
  - "A3 [R3] PdfReportWriterTest - a photo that throws FileNotFoundException fails the write, the stream holds no byte, and the document is closed (dod)."
  - "A4 RED first - the test commit holds a stub that writes nothing. The DoD exits 1, and both tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest"
dod_exit: 0
dod_assert: PdfReportWriterTest passes with a one-line text measurer and a recording document in place of the Android classes. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the document gets the photo id in place of its path (A1); the quality is always LOW (A2); the stream is closed (A2); a photo that does not open is skipped (A3)
doc_sync: None after merge.
---

# T3-REPORT-PDF-WRITE

## Deliverable
The step from `ReportContent` to PDF bytes in `:app`.

## Why
The composer, the program builder, the text measurer and the Android document exist and are tested one by one. No product code joins them.

## Design notes
- The measurer, the document factory and the photo opener are constructor parameters, so the test runs on the JVM without an emulator.
- A real file from `PdfDocument` was checked on a phone in T3-PDF-DEVICE-ACCEPTANCE. This card changes none of those classes.

## Order
- Needs no other card and shares no file with one. Later card 2 of the plan wires it.

## Size estimate
A prototype changes 98 lines: `PdfReportWriter.kt` 23 and `PdfReportWriterTest.kt` 75.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of PdfReportWriterTest passes.

## PR summary
### What
New class `PdfReportWriter` in `:app` file `export/pdf/PdfReportWriter.kt`, with `PdfReportWriterTest`.
### Why / Intent
The composer, the program builder, the text measurer and the Android document exist and are tested one by one. No product code joined them.
### How / Behaviour
`write(content, quality, photoPath, out)` composes the content, builds the print program at the quality and runs it into the stream. The stream stays open.
The document asks for a photo by id. The writer opens it through the path that `photoPath` gives.
A photo that does not open fails the write. The document is closed and the stream gets no byte.
### System impact
One new source file and one new test file. No existing class changes. Nothing calls the writer yet; later card 2 of `plans/report-export-core.md` does.
### Security
The writer decides nothing about audience or privacy. It prints what `ReportContent` holds, and it opens no photo that the content leaves out.
### Tests and review
Two JVM tests run the real projector, composer, program builder and executor. The four card mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The Android document does not run on the JVM, so the test reads the drawn operations. No device run is part of this card.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-REPORT-PDF-WRITE.
### Docs
No document changes.

## Attempt evidence
T1 is `the file holds the projected content, and what the projection leaves out is neither opened nor drawn`.
T2 is `a photo that does not open fails the report before a byte is written`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | T1: the tenant output holds `1 Test St`, `a scratch`, `PICTURE of path/p1` and `1.R.01`, and none of `DAMAGE`, `REPAIR` and `1.R.02`. The set of opened paths of all three writes is `path/p1` | pass |
| A2 | T1: the landlord output holds `DAMAGE` and `REPAIR`. The HIGH output of the tenant differs from the LOW one in picture pixels. The calls of three writes are three `close` of a document, and no close of the stream | pass |
| A3 | T2: `FileNotFoundException` leaves the write, the stream size is 0, and the document is closed once | pass |
| A4 | RED commit 53af9cf1, stub returns Unit: DoD exit 1, `2 tests completed, 2 failed`. T1 fails on its first assertTrue with an empty output (`java.lang.AssertionError: `). T2: `java.lang.AssertionError: Expected an exception of class java.io.FileNotFoundException to be thrown, but was completed successfully.` | pass |
| Test change after RED | 16945731 adds `calls.clear()` at the start of both tests. TestNG shares one test instance, so the calls of one test reached the other. No assertion changed | pass |
| DoD | 16945731: exit 0, `tests="2" skipped="0" failures="0" errors="0"` | pass |
| Size | 99 added lines, 0 deleted, outside this card file: `PdfReportWriter.kt` 23, `PdfReportWriterTest.kt` 76. Budget 120 | pass |
| Hygiene | One Gradle run on 16945731, unchanged copy green. Photo id in place of its path: T1 fails, the output does not hold `PICTURE of path/p1`. Quality always LOW: T1 fails, `the quality sets the pixels of a picture`. Stream closed: T1 fails, `out closed` is in the calls. A photo that does not open is skipped: T2 fails, no exception | pass |
| Guards | The change adds no guard: no comparison, filter or early return | pass |
