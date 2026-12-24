---
id: T3-REPORT-TEXT-TYPE
title: ReportText holds a fixed text of a report in English, with optional translations by language tag
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportTextTest.kt
  - specs/tasks/T3-REPORT-TEXT-TYPE.md
plan_ref: plans/report-language.md
requirements:
  - R1. ReportText shall hold a required English text and any number of translations, each under its language tag. A later change to the given map shall not reach them.
  - R2. IF a text has no translation for a tag, THEN ReportText shall give the English text for it.
  - R3. IF the English text, a translation or a tag is blank, or a translation has the tag en, THEN ReportText shall refuse the value.
  - R4. Each report that has English and Chinese texts shall keep its printed texts and its semantic fingerprint.
forbid:
  - A change to a printed text, a layout number or a fingerprint literal
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "What a report prints: the next cards of the plan"
  - "A language picker, a translation file or a list of languages"
  - "A rename of BilingualText at its call sites"
acceptance:
  - "A1 [R1][R2] ReportTextTest - Lounge without a translation, and with only a Maori one, gives Lounge for zh (dod)."
  - "A2 [R1] ReportTextTest - the pair Lounge, 客厅 holds one translation under zh, a text with two translations gives the asked one, and a change to the given map changes nothing (dod)."
  - "A3 [R3] ReportTextTest - a blank English text, a blank translation, a blank tag and the tag en are each refused (dod)."
  - "A4 [R4] ReportContentProjectorTest - the two fingerprint literals pass unchanged (dod)."
  - "A5 RED first - the test commit holds a stub of ReportText beside the unchanged BilingualText: it keeps no translation, gives an empty text and refuses nothing. The DoD exits 1, and the four tests of ReportTextTest fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.Report*" --tests "nz.myinspection.core.report.content.*" --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest" --tests "nz.myinspection.app.export.pdf.PdfDeviceFixtureTest"
dod_exit: 0
dod_assert: ReportTextTest and every other report test pass, with no other test file changed. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a missing translation throws (A1); it gives an empty text (A1); another translation stands in for it (A1); the pair stores the Chinese text under another tag (A2); the given map is kept (A2); two texts with other translations are equal (A2); each of the four refusals goes (A3); the short form zh gives English (A4)
doc_sync: None after merge.
---

# T3-REPORT-TEXT-TYPE

## Deliverable
`ReportText(en, translations)` in `ReportModel.kt`. `BilingualText` becomes another name for it.

## Why
The owner ruled on 2026-12-24 that a report prints English only and that the design takes other languages later. `BilingualText` refuses a text without Chinese, and a third language would change each of its call sites.

## Design notes
- `typealias BilingualText = ReportText` and a second constructor `(en, zh)` keep the call sites, more than 100, as they are. New code writes `ReportText`.
- `text(tag)` gives the translation or the English text. `zh` stays as a short form of `text("zh")` until its last reader goes in T3-REPORT-CONTENT-ENGLISH.
- The type is a class and not a data class, because it copies the given map. It defines `equals`, `hashCode` and `toString`; nothing uses `copy` of the pair.
- `toJson` in `ReportContentProjector.kt` stays as it is: it writes `en` and `zh`.

## Order
- First card of `plans/report-language.md`. T3-REPORT-PDF-ENGLISH-TEXTS and T3-REPORT-WORDING need it.

## Size estimate
A prototype changes 67 lines: `ReportModel.kt` 28 and `ReportTextTest.kt` 39.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named report test passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportTextTest`: `English stands in for a missing translation` | Pass. Mutants M1 to M3 fail it. |
| A2 | `ReportTextTest`: `a translation stands under its language tag beside the others` and `a later change to the given translations does not reach the text` | Pass. Mutants M4 to M7, M12 and M13 fail one or both. |
| A3 | `ReportTextTest`: `a blank text, a blank tag and a second English text are refused` | Pass. Mutants M8 to M11 fail it. |
| A4 | `ReportContentProjectorTest`: `golden fingerprints and named mutations cover the complete semantic contract`, with its file unchanged | Pass. Mutant M14 fails it on the first fingerprint literal. |
| A5 | The `dod_command` on the test commit fa7fcb5e, which holds the stub beside the unchanged `BilingualText` | Exit 1, 178 core tests, 4 failed. They are the four tests of `ReportTextTest`, each on an assertion; the messages are below. |

Messages of the RED run:
- `English stands in for a missing translation`: `expected [Lounge] but found []`
- `a translation stands under its language tag beside the others`: `expected [{zh=客厅}] but found [{}]`
- `a later change to the given translations does not reach the text`: `expected [客厅] but found []`
- `a blank text, a blank tag and a second English text are refused`: `Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully`

The `dod_command` with the implementation (6be2c66c): exit 0, 178 core tests and 13 app tests, 0 failed. One app test is skipped by its own rule: `real80 approved input reproduces the frozen digests` runs only when `MYINSPECTION_REAL80_DIR` is set. No other test file changed.

Mutants M1 to M13 ran in one Gradle run beside an unchanged copy that passed. M14 ran alone, because the test that catches it reaches the type through `ReportContentProjector`. Each one failed a named test on its item:
- A1: M1 a missing translation throws; M2 it gives an empty text; M3 another translation stands in for it.
- A2: M4 the pair stores the Chinese text under another tag; M5 the given map is kept; M6 equality ignores the translations; M7 equality ignores the English text; M12 the held map accepts a change; M13 equal texts have different hash codes.
- A3: M8 a blank English text is accepted; M9 a blank tag is accepted; M10 the tag `en` is accepted; M11 a blank translation is accepted.
- A4: M14 the short form `zh` gives the English text.

Changed lines without the card file: 67 (`ReportModel.kt` 23 added and 2 deleted, `ReportTextTest.kt` 42 added). The budget is 120.
