---
id: T3-REPORT-SIGNATURE-LINES
title: The tenant report ends with a block that landlord and tenant fill in by hand - name, signature and date, each with a line
status: todo
depends_on: [T3-REPORT-HTML-PHONE-ITEMS]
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
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheetTest.kt
  - specs/tasks/T3-REPORT-SIGNATURE-LINES.md
plan_ref: plans/report-look.md
sweep: "On dc7a1815, git grep for Tenant agreement and TenantAgreementBlock: the text stands in ReportContentProjector.kt and ReportHtmlRenderer.kt, ReportComposer.kt draws it, and five test files of core/report name it. No document names the printed text."
requirements:
  - R1. The tenant report shall end with the heading "Agreement and signatures", the sentence "Sign only if you agree with this report." and six fields - Landlord name, Landlord signature, Date signed, Tenant name, Tenant signature, Date signed.
  - R2. The PDF shall draw a line of 40 underscores beside each field, on the baseline of its label, with 6 mm of free room above it. The HTML shall draw a line in the full width below each field, with 2rem of free room above the field.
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
  - "A1 [R1][R2][R3] ReportComposerGoldenTest, closing tail pins exact disclaimer supplement and audience-specific blocks - the block holds the texts of R1 and six lines in the language EN. Each line stands 60 mm from the left. It has the metrics of its label, although the measurer of the test gives underscores other glyph bounds. The rows are 10 mm apart with the body lines of 4 mm of the test, and 12 mm with those of 6 mm of ReportTypography.DEFAULT (dod)."
  - "A2 [R1][R2][R3][R5] ReportHtmlRendererTest, landlord-only text the projection removed is absent from the tenant document at byte level - the tenant document holds the heading and the six fields in order, and the landlord document holds none (dod)."
  - "A3 [R1][R5] ReportContentProjectorTest - the sentence of the tenant report and its fingerprint are those of section Digests, and the fingerprint of the landlord report has not changed (dod)."
  - "A4 [R2] ReportHtmlStylesheetTest, each field of the signature block has a line to write on - new, it reads border-bottom and padding-top of .signature-field. ReportHtmlRendererTest and ReportHtmlStreamTest pass with the style hash and the four digests of section Digests, or with those that the lane derived by its steps (dod)."
  - "A5 [R4] ReportComposerPaginationTest, tenant disclaimer and agreement move as one final-page tail at the residual boundary - passes, and only a comment in it loses the number 48 mm (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the six test files. The tests of A1 to A4 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: every test of the report packages passes, ReportComposerGoldenTest, ReportHtmlRendererTest and ReportContentProjectorTest among them. Without the change of the six main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - no field for the landlord (A1, A2); the PDF draws no line (A1); the line is not in the language EN (A1); no room above a line (A1); a fixed distance of 10 mm between the rows (A1); the line covers its label (A1); the line has its own baseline (A1); the HTML has no field (A2); the landlord report has the block too (A1, A2); the old text stays (A1, A3); the HTML draws no line (A4, in ReportHtmlStylesheetTest); the HTML has no room above a field (A4, in ReportHtmlStylesheetTest)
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
- The block is for a pen on a printed copy. `docs/inspection-app-requirements.md` line 14 says that the tenant is no user of the app and signs nothing. This card reads that as "signs nothing in the app". The app still asks for no signature and stores none.
- Both parties sign, as `docs/research/synthesis.md` line 51 records for the official form MB_TEN0004.
- The owner approved the texts on 2026-12-25 (`plans/report-look.md`).
- The line is text, because the PDF program draws only text and pictures. The run is EN: the bundled font of the other languages has no underscore. It takes the metrics of its label, because the writer centres the ink of each text by itself.
- The distance between the rows is one body line and 6 mm. A fixed distance would take the room for the pen away when the type gets larger.

## Markup and style
The end of the closing section of the tenant document. The other five fields follow the first in the order of R1, each in a line of its own.

```html
<h3><span class="text-en" lang="en">Agreement and signatures</span></h3>
<p class="tenant-agreement"><span class="text-en" lang="en">Sign only if you agree with this report.</span></p>
<p class="signature-field"><span class="text-en" lang="en">Landlord name</span></p>
```

The new rule stands in `ReportHtmlStylesheet.kt` right after the rule for `DISCLAIMER` and `TENANT_AGREEMENT`. The constant `SIGNATURE_FIELD` stands after `TENANT_AGREEMENT` in `HtmlClass`.

```
        .${HtmlClass.SIGNATURE_FIELD.cssName} { border-bottom: 1px solid var(--ink); margin: 0; padding-top: 2rem; break-inside: avoid; }
```

## Digests
Made from the old documents by text replacement, without application code.

| Value | After T3-REPORT-HTML-PHONE-ITEMS | New |
|---|---|---|
| style | `Hd0w4K9+6VdVvO2R0sEx9rIFHyJ4zW2QfNr1qlpoIzk=` | `9WhAlrwhZKflVGozRfBAjA4Gaj2jDZdFfFkWszG07h0=` |
| case 0 | 36fe43019176c810 | ed692f1455898c26 |
| case 1 | 7f7fcbacf890b672 | 227da093f2e4833b |
| case 2 | 00f5428c8c1a37d4 | f3b00390746f4bc1 |
| case 3 | 59072f48a6fb4f11 | 74a878dd8722d19b |

The tenant fingerprint is `d702fc37269e3c5b399116b4a8f3c7be1fb2ecc2c2a668b3d5a9df382f83fe8a`.
The document of case 1 has another fixture and holds its own fingerprint: `59d00d0fee3404935fa2c4a131a5f1720767735bcd5a37a64f1dbd28aff09119` becomes `ce4c4a0cc2bcd17b2b509017ee798444652c243958340e4594d834710b751f5a`. Each fingerprint is the SHA-256 of the canonical content text, in which only the sentence changes.
The style hash and the digests hold for the exact text of section Markup and style, and for the values of the middle column.
IF the lane writes the rule or the markup differently, or IF the merged stylesheet has another hash than the middle column, THEN the lane derives the values again with the four steps in `T3-REPORT-HTML-STATUS-WIDTH.md`, never from a failing test, and records them in Attempt evidence. The replacements of step 2 are then the stylesheet, the heading, the sentence with its fields and the tenant fingerprint.

## Not proven
The Android PDF writer was not run, and no page was printed.

## Order
It waits for T3-REPORT-HTML-PHONE-ITEMS, which changes four of its files. It merges before the first screen that exports a report, because it changes the tenant fingerprint, which is part of the file name.

## Drafting evidence
Runs of 2026-12-25 on c947137c, after the prototype of T3-REPORT-HTML-PHONE-ITEMS. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG, on all test classes of the report packages except the database readers.
- RED, the tests alone: 7 tests failed on their assertions, 185 passed.
- GREEN, the prototype: 192 of 192 passed. The four documents and both fingerprint texts that the prototype writes are equal to the derived ones, byte for byte.
- Mutants: each of the 12 mutants of `hygiene` fails its named test, and both control runs are green.
- `dod_command` with Gradle on the prototype: exit code 0, 448 tests with the e2e tests, 0 failed, 0 skipped.

## Size estimate
A prototype changes 78 lines by `git diff --numstat`: 30 in the six main files, 48 in the six test files.
IF a review repair takes the count above the budget of 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.

## Attempt evidence
Runs of 2026-12-25 on base f7fc11180. The test commit is 90765dfa4 and the code commit a255b8c3f.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`, closing tail pins exact disclaimer supplement and audience-specific blocks | passes; mutants M1 to M7, M9, M10 and G1 fail it |
| A2 | `ReportHtmlRendererTest`, landlord-only text the projection removed is absent from the tenant document at byte level | passes; mutants M1, M8 and M9 fail it |
| A3 | `ReportContentProjectorTest`, the sentence and both fingerprints | passes; mutants M9 and M10 fail it |
| A4 | `ReportHtmlStylesheetTest`, each field of the signature block has a line to write on; `ReportHtmlRendererTest` and `ReportHtmlStreamTest` with the new values of section Digests | pass; mutants M11 and M12 fail the first |
| A5 | `ReportComposerPaginationTest`, tenant disclaimer and agreement move as one final-page tail at the residual boundary; only its comment changed | passes |
| A6 | the `dod_command` on 90765dfa4, which changes only the six test files | exit code 1, 443 core tests, 7 failed on assertions, the tests of A1 to A4 |
| dod | the `dod_command` on a255b8c3f | exit code 0, 443 core tests and 6 e2e tests, 0 failed, 0 skipped |

Digests: the lane of T3-REPORT-HTML-PHONE-ITEMS derived the new values of section Digests by text replacement, without application code. The stylesheet of a255b8c3f equals that derived text.

Mutants, each unchanged control green, all killed:
- M1 no field for the landlord; M2 the PDF draws no line; M3 the line is not EN; M4 no room above a line; M5 a fixed distance of 10 mm between the rows; M6 the line covers its label.
- M7 the line has its own baseline; M8 the HTML has no field; M9 the landlord report has the block too; M10 the old text stays; M11 the HTML draws no line; M12 no room above a field in the HTML.
- G1, not in `hygiene`: the line stands one row below its label.

Guards: the change adds no condition and no bound. The audience check in the projector existed before; M9 removes it.

Pictures that were looked at:
- Headless Chrome with `routine-tenant.html`, the merged style and the markup of this card, at 390 px, at 360 px with text at 200 percent, and printed. Each field has a line in the full width, and no text is cut. The printed block stands on one page.
- The last PDF page of the test fixture, drawn on a computer from the real render program and the real text measurer with the font Arial. The six lines are 86 mm long, stand beside their labels and share their baseline.
