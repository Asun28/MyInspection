---
id: T3-REPORT-HTML-ENGLISH
title: The HTML report prints each fixed text in English only
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportHtmlRendererTest`: `an imported report prints Chinese only in the free text that the user typed` and `template text is tagged as English and free text is not given a guessed language` | Pass. Mutants M1, M2 and M4 fail the first test; M1, M3 and M4 fail the second. |
| A2 | `ReportHtmlRendererTest`: `the classes the renderer emits and the classes HtmlClass declares are the same set` and `the document denies network, navigation and active content by policy, not just by omission`; `ReportHtmlStylesheetTest`: `stylesheet selectors enum and real renderer branches have two-way parity` | Pass. Mutants M5, M6 and M7 fail the parity test. |
| A3 | `ReportHtmlStreamTest`: `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`, and the derivation below | Pass. The files of the new renderer equal the derived files byte for byte. |
| A4 | The `dod_command` on the test commit ececff48. It and its parent 9e5e0b2c change only the four test files and the fixture | Exit 1, 65 tests, 6 failed, each on an assertion. The messages are below. |

Messages of the RED run, shortened (`...`):
- `ReportHtmlRendererTest`
  - `an imported report prints Chinese only in the free text that the user typed`: `LANDLORD expected [[]] but found [[巡检类型, 计划时间, 定稿时间, 租约编号, 模板, 受众, 评级词表, ...`
  - `the document denies network, navigation and active content by policy, not just by omission`: `Expected the char sequence to contain the substring. ...`
  - `a figure whose evidence cannot be read keeps its number, caption and place in the reading order`: `Expected value to be false.`
- `ReportHtmlStreamTest`
  - `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`: `case 0 expected [[8f9a7c475a4d8408, 8f9a7c475a4d8408]] but found [[46cc9c2480100012, 46cc9c2480100012]]`
- `RemediationLabelsTest`
  - `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats`: `expected [[<span class="text-en" lang="en">Bedroom 1 · Carpet</span>]] but found [[<span class="text-en" lang="en">Bedroom 1 · Carpet</span> ...`
  - `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits`: `expected [[<span class="text-en" lang="en">Bedroom &lt;2&gt; ...`

Derivation of the digests, before any new expectation ran. The renderer of master 82a93c50 wrote its four files over the new fixture. This Node script, which imports no application code, read them:
```js
import fs from 'node:fs'; import { createHash } from 'node:crypto';
const dir = process.argv[2], out = process.argv[3]; fs.mkdirSync(out, { recursive: true });
const sha = (s, e) => createHash('sha256').update(s, 'utf8').digest(e);
const once = (s, a, b) => { if (s.split(a).length !== 2) throw Error(`${s.split(a).length - 1} times: ${a}`); return s.replace(a, () => b); };
for (let i = 0; i < 4; i++) {
  let html = fs.readFileSync(`${dir}/case${i}.html`, 'utf8'); const old = sha(html, 'hex').slice(0, 16);
  const css = html.match(/<style>([\s\S]*?)<\/style>/)[1]; const oldStyle = sha(css, 'base64');
  let next = once(css, '.text-zh { color: var(--muted); }\n', '');
  next = once(next, '  /* Inline spans cannot prevent a page break; keep their existing block parent together. */\n', '');
  next = once(next, '  *:has(> .text-en + .text-zh) { break-inside: avoid; }\n', '');
  html = once(once(html, css, next), `'sha256-${oldStyle}'`, `'sha256-${sha(next, 'base64')}'`);
  const span = / <span class="text-zh" lang="zh">[^<]*<\/span>/g; const spans = html.match(span).length; html = html.replace(span, '');
  if (html.includes('text-zh')) throw Error('a trace of text-zh is left');
  fs.writeFileSync(`${out}/case${i}.html`, html);
  console.log(`case ${i}: old file ${old}, old style ${oldStyle}; ${spans} Chinese spans and 2 style rules removed; new style ${sha(next, 'base64')}, new file ${sha(html, 'hex').slice(0, 16)}`);
}
```
Its output:
```text
case 0: old file 46cc9c2480100012, old style MZ05nAH8fuT4Lu/aytsoYjjVidAd+aWJAu13gI6D6/c=; 55 Chinese spans and 2 style rules removed; new style 6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=, new file 8f9a7c475a4d8408
case 1: old file f97349c4498f6d0d, old style MZ05nAH8fuT4Lu/aytsoYjjVidAd+aWJAu13gI6D6/c=; 44 Chinese spans and 2 style rules removed; new style 6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=, new file 974863af9f8430e3
case 2: old file adc290b25ccb3827, old style MZ05nAH8fuT4Lu/aytsoYjjVidAd+aWJAu13gI6D6/c=; 50 Chinese spans and 2 style rules removed; new style 6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=, new file 6f1b30324b9d1216
case 3: old file 0a67f3498570e443, old style MZ05nAH8fuT4Lu/aytsoYjjVidAd+aWJAu13gI6D6/c=; 49 Chinese spans and 2 style rules removed; new style 6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=, new file 6b0df9165d50b1c6
```

The `dod_command` with the implementation (858988c6): exit 0, 65 tests, 0 failed, 0 skipped. That run had another wording of one comment.

Mutants ran in one Gradle run beside unchanged copies that passed:
- M1 the renderer prints the Chinese text instead: 10 of 36 tests fail.
- M2 the renderer prints both texts: 7 of 36.
- M3 the English span has no lang: 4 of 36.
- M4 the span of free text has no lang: 3 of 36.
- M5 the colour rule for Chinese stays: 2 of 30.
- M6 the print rule for Chinese stays: 2 of 30.
- M7 the class for Chinese stays declared: 2 of 30.

The change adds no guard.

Look at the page: headless Edge drew the imported landlord file before and after. No element became empty and no gap stands where the Chinese text stood. One side effect: the Status column of the item table is narrower, so `GOOD` and `POOR` take 2 lines on a report 768 or 1000 px wide (1 before) and 4 lines at 360 or 412 px (2 before). At 1280 px and in print they take one line. A3 fixes the stylesheet, so issue 813 holds this.

Changed lines without the card file: 59 (three product files 13, five test files 46). The budget is 120.
