---
id: T3-REPORT-HTML-ENGLISH
title: The HTML report prints each fixed text in English only
status: merged
depends_on: [T3-REPORT-PDF-ENGLISH-LINES]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/HtmlClass.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheet.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlFixtures.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheetTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/RemediationLabelsTest.kt
  - specs/tasks/T3-REPORT-HTML-ENGLISH.md
sweep: a search for text-zh, TEXT_ZH and the Chinese headings over android/ found three product files and three test files; the whole report test suite added the digests of ReportHtmlStreamTest, and the fixture gets a Chinese free text
plan_ref: plans/report-language.md
requirements:
  - R1. ReportHtmlRenderer shall print the English text of each fixed text in one span with lang en, and no translation of it.
  - R2. ReportHtmlRenderer shall print free text as before, with an empty lang.
  - R3. The stylesheet and HtmlClass shall hold no rule and no class for a Chinese text.
forbid:
  - A change to the content security policy, the escaping or the picture budget
  - A new expected digest that was read from a failing test instead of derived from the old bytes
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "The Chinese texts in the content and in its fingerprint (T3-REPORT-CONTENT-ENGLISH)"
  - "A new look of the report: the weight of the English text stays"
  - "A rename of bilingual"
acceptance:
  - "A1 [R1][R2] ReportHtmlRendererTest - for each audience an imported report has no Chinese character outside the spans of free text, and its Chinese supplement stands in a span with an empty lang (dod)."
  - "A2 [R3] ReportHtmlRendererTest and ReportHtmlStylesheetTest - the emitted and the declared classes are the same set, and the policy holds the literal digest of the new stylesheet (dod)."
  - "A3 [R1][R2] ReportHtmlStreamTest - the four file digests equal the files of the old renderer over the new fixture, without the Chinese spans, without the two style rules and with the new style digest. A script that imports no application code derives them; Attempt evidence holds its output (dod)."
  - "A4 RED first - the test commit changes only the tests and the fixture. The DoD exits 1, and the tests of A1 and A3 fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.content.*"
dod_exit: 0
dod_assert: every test of the two packages passes. With the old renderer the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the renderer prints the Chinese text instead (A1); it prints both (A1); the span has no lang (A1); a style rule for Chinese stays (A2); the class for Chinese stays declared (A2)
doc_sync: None after merge.
---

# T3-REPORT-HTML-ENGLISH

## Deliverable
`bilingual` in `ReportHtmlRenderer.kt` prints one English span. The class `text-zh` and its two style rules go.

## Why
The HTML prints both texts of each pair in two spans. The ruling of 2026-12-24 allows English only.

## Design notes
- The headings keep their Chinese text in the code as an argument that nothing prints, so a later language has its place there.
- Values of the prototype: style digest `6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=`, file digests `8f9a7c475a4d8408`, `974863af9f8430e3`, `6f1b30324b9d1216`, `6b0df9165d50b1c6`. They hold for the new fixture, whose supplement reads `Follow-up inspection requested. 需要复查`. That text changes the fingerprint in the file, so the old renderer must first run over the new fixture.
- The stylesheet had one print rule that kept both spans of a pair on one page. With one span it selects nothing.

## Order
- After T3-REPORT-PDF-ENGLISH-LINES. T3-REPORT-CONTENT-ENGLISH comes next.

## Size estimate
A prototype changes 53 lines: three product files 13 and five test files 40.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the html and content packages passes.
