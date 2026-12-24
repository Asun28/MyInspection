---
id: T3-REPORT-CONTENT-ENGLISH
title: The projection keeps the English text only, so no translation is in the content of a report or in its fingerprint
status: merged
depends_on: [T3-REPORT-HTML-ENGLISH]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContentProjector.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportContentAdapterTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixture.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixtureTest.kt
  - docs/spike/PDF-DEVICE-FIXTURE.md
  - specs/tasks/T3-REPORT-CONTENT-ENGLISH.md
sweep: a search for the old fingerprints, for the short form zh and for equal texts of the content over android/ and docs/ found these files; the recorded evidence in PDF-DEVICE-ACCEPTANCE.md, ADR-0007 and T3-PDF-DEVICE-FIXTURE.md stays
plan_ref: plans/report-language.md
requirements:
  - R1. ReportContentProjector shall put the English text of each fixed text into the content, and no translation.
  - R2. WHEN only a translation of a fixed text is added, changed or removed, and the snapshot and the template stay the same, the semantic fingerprint shall stay the same.
  - R3. The native data_hash and contract_version 1 shall stay the same.
forbid:
  - A change to the canonical JSON code or to InspectionSnapshot
  - A new fingerprint literal that was read from a failing test instead of derived from the old canonical JSON
  - A change to the recorded results in docs/spike/PDF-DEVICE-ACCEPTANCE.md or docs/adr/0007-report-interchange.md
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "A parameter for the language of a report"
  - "A new device run: the recorded run printed both languages and stays as evidence of its date"
acceptance:
  - "A1 [R1][R2] ReportContentProjectorTest - for each audience the same report with its Chinese texts, without them and with other ones gives one fingerprint, and no text of the content holds a translation (dod)."
  - "A2 [R1][R3] ReportContentProjectorTest - the two new fingerprint literals pass, and the data hash literal and contract version 1 pass unchanged (dod)."
  - "A3 [R1][R3] PdfDeviceFixtureTest - the fixture holds the new semantic literal and the old native literal. The run on the approved photos follows docs/spike/PDF-DEVICE-FIXTURE.md: MYINSPECTION_REAL80_DIR is set, and Gradle gets --rerun-tasks --no-build-cache; Attempt evidence holds its [REAL80-FIXTURE] line with both digests (dod)."
  - "A4 [R2] ReportHtmlStreamTest - the four file digests equal the files of T3-REPORT-HTML-ENGLISH with only the fingerprint replaced (dod)."
  - "A5 RED first - the test commit changes only the tests. The DoD command with --continue exits 1, and the tests of A1, A2, A3 and A4 fail on their assertions in both modules; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.Report*" --tests "nz.myinspection.core.report.content.*" --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest" --tests "nz.myinspection.app.export.pdf.PdfDeviceFixtureTest"
dod_exit: 0
dod_assert: every report test and both fixture literals pass. With the old projection the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the projection keeps the translation of one of these: room label, item label, remediation, glossary label, glossary meaning, disclaimer, tenant agreement (A1); the report language is zh (A2); the contract version is 2 (A2)
doc_sync: docs/spike/PDF-DEVICE-FIXTURE.md in this card.
---

# T3-REPORT-CONTENT-ENGLISH

## Deliverable
`ReportContentProjector` settles the language of the content in one place, `REPORT_LANGUAGE`. The short form `zh` of `ReportText` goes.

## Why
The fingerprint covers the Chinese disclaimer and each Chinese label that nobody sees. The file name of an export holds the fingerprint. An app update that corrects one translation would then change the name of an English report, and an exact repeat would be refused.

## Design notes
- The PDF writer and the HTML renderer exist, but no product code joins them to a stored inspection, and no table stores a fingerprint. The new values break no stored report. This card must merge before T3-REPORT-EXPORT-CORE.
- Values of the prototype: landlord `d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde`, tenant `08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3`, device fixture `5d49f0121254cb055a828861c53637bdf9c14a94fab009fcefb1372b15ed9992` (20,159 bytes).
- Each value is the SHA-256 of the old canonical JSON without its `zh` keys: a text now writes `en` only. A Python script without application code derives it; the same script first reproduces the old value.
- File digests of the HTML test: `cab7aa6b83e5d674`, `04d804299a9c60d5`, `b7c89981207e7c82`, `5983a5d1e8208e5c`.
- `docs/spike/PDF-DEVICE-FIXTURE.md` gets the new semantic digest and its byte count, and names the old value, which the recorded device acceptance used.

## Order
- Last card of `plans/report-language.md`. T3-REPORT-EXPORT-CORE needs it.

## Size estimate
A prototype changes 102 lines: the product and debug files 29, the test files 70 and the document 3.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
