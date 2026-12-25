---
id: T3-REPORT-SIGNATURE-LINES
title: The tenant report ends with a block that landlord and tenant fill in by hand - name, signature and date, each with a line
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContentProjector.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportWording.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/HtmlClass.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheet.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-SIGNATURE-LINES.md
plan_ref: plans/report-look.md
sweep: "On dc7a1815, git grep for Tenant agreement and TenantAgreementBlock: the text stands in ReportContentProjector.kt and ReportHtmlRenderer.kt, ReportComposer.kt draws it, and five test files of core/report name it. No document names the printed text."
requirements:
  - R1. The tenant report shall end with the heading "Agreement and signatures", the sentence "Sign only if you agree with this report." and six fields - Landlord name, Landlord signature, Date signed, Tenant name, Tenant signature, Date signed.
  - R2. The PDF shall draw a line of 40 underscores beside each field, on the baseline of its label, with 6 mm of free room above it. The HTML shall draw a line in the full width below each field.
  - R3. The heading and the fields shall come from ReportWording in both formats.
  - R4. The PDF shall keep the disclaimer and the whole block together on the last page.
  - R5. The landlord report shall have no such block, and its semantic fingerprint shall stay as it is.
forbid:
  - A signature, a name or a date that the app fills in, asks for or stores
  - A sentence that states a legal effect of the signature
  - A new type of a layout block or of a PDF operation, or a change to a frozen path
  - A change to a test other than those that the acceptance list names
non_goals:
  - "The words of the disclaimer, and labels of other parts of the report: later cards of plans/report-look.md"
  - "A line for comments of the tenant, and fields for a second tenant"
acceptance:
  - "A1 [R1][R2][R3] ReportComposerGoldenTest, closing tail pins exact disclaimer supplement and audience-specific blocks - the block holds the texts of R1 and six lines in the language EN. Each line stands 60 mm from the left on the baseline of its label, and the rows are 10 mm apart (dod)."
  - "A2 [R1][R2][R3][R5] ReportHtmlRendererTest, landlord-only text the projection removed is absent from the tenant document at byte level - the tenant document holds the heading and the six fields in order, and the landlord document holds none (dod)."
  - "A3 [R1][R5] ReportContentProjectorTest - the sentence of the tenant report and its fingerprint are those of section Digests, and the fingerprint of the landlord report has not changed (dod)."
  - "A4 [R2] ReportHtmlRendererTest and ReportHtmlStreamTest pass with the style hash and the four digests of section Digests (dod)."
  - "A5 [R4] ReportComposerPaginationTest, tenant disclaimer and agreement move as one final-page tail at the residual boundary - passes, and only a comment in it loses the number 48 mm (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the five test files. The tests of A1 to A4 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: every test of the report packages passes, ReportComposerGoldenTest, ReportHtmlRendererTest and ReportContentProjectorTest among them. Without the change of the six main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - no field for the landlord (A1, A2); the PDF draws no line (A1); the line is not in the language EN (A1); no room above a line (A1); the line covers its label (A1); the line has its own baseline (A1); the HTML has no field (A2); the landlord report has the block too (A1, A2); the old text stays (A1, A3); the HTML draws no line (A4)
doc_sync: None after merge.
---

# T3-REPORT-SIGNATURE-LINES

## Deliverable
The last page of the tenant PDF, its lines shortened here. The HTML has the same texts, with a line below each field.

```
Agreement and signatures
Sign only if you agree with this report.

Landlord name       ____________
Landlord signature  ____________
Date signed         ____________
Tenant name         ____________
Tenant signature    ____________
Date signed         ____________
```

## Why
Today both formats print the words "Tenant agreement / signature" and nothing else: no line, no name, no date and no place for the landlord.

## Decisions
- The block is for a pen on a printed copy. `docs/inspection-app-requirements.md` line 14 says that the tenant signs nothing in the app, and that stays.
- Both parties sign, as `docs/research/synthesis.md` line 51 records for the official form MB_TEN0004.
- The owner approved the texts on 2026-12-25 (`plans/report-look.md`).
- The line is text, because the PDF program draws only text and pictures. The run is EN: the bundled font of the other languages has no underscore. It takes the metrics of its label, because the writer centres the ink of each text by itself.

## Digests
Made from the old documents by text replacement. IF the merged stylesheet differs from the prototype, THEN the lane derives them again and records them in Attempt evidence.

| Value | Without the phone card T3-REPORT-HTML-PHONE-ITEMS | After it |
|---|---|---|
| style | `taKaC28blSQd/rbJJVX4ZC5QfJrfKGUQEtfuIExvlXw=` | `boSm5vPmXAQb9Ct0WIhq2JXBs+0NWuKjDNFeoXH/nJ8=` |
| case 0 | e579ea205da36681 | 1baf8a3b8866f4f2 |
| case 1 | c8c50ad2c7b11d5d | fc9987578639de3a |
| case 2 | 293a2d3c6f617bed | 3f8bd5b958d3e428 |
| case 3 | 4b9d370cfbf9c563 | aafec0c11efbf3d0 |

The tenant fingerprint is `d702fc37269e3c5b399116b4a8f3c7be1fb2ecc2c2a668b3d5a9df382f83fe8a` in both.

## Not proven
The Android PDF writer was not run, and no page was printed.

## Order
It waits for no card and does not run beside T3-REPORT-HTML-PHONE-ITEMS. It merges before the first screen that exports a report, because it changes the tenant fingerprint, which is part of the file name.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin compiler and TestNG, without Gradle, after the prototype of T3-REPORT-HTML-PHONE-ITEMS.
- RED: 6 tests failed on their assertions, 185 passed.
- GREEN: 191 of 191 passed.
- Mutants: each of the 10 fails its named test.
- Not run: the `dod_command` with Gradle, and the e2e tests.

## Size estimate
A prototype changes 67 lines by `git diff --numstat`: 30 in the six main files, 37 in the five test files.
IF a review repair takes the count above the budget of 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.
