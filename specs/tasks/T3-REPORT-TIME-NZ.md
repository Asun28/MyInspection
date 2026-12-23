---
id: T3-REPORT-TIME-NZ
title: The PDF plan and the HTML report print each time in New Zealand time with its offset
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportTime.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-TIME-NZ.md
sweep: "git grep on 043542c2 for time formatters and zones in the product code of android/: only ReportComposer.kt and ReportHtmlRenderer.kt print UTC. git grep for the printed UTC texts in the tests: the four test files of allow_paths."
requirements:
  - R1. The report composer and the HTML renderer shall print each time as uuuu-MM-ddTHH:mm:ss in Pacific/Auckland with its offset, independent of the locale, through one shared function.
  - R2. The change shall alter only the printed times of the HTML report.
forbid:
  - A change to a stored value, a snapshot or a data hash
non_goals:
  - "The export workflow and its screens (T3-REPORT-EXPORT-CORE, T3-REPORT-EXPORT-UI)"
  - "The wording of the labels, and a second date format"
acceptance:
  - "A1 [R1] ReportComposerGoldenTest - the cover reads ROUTINE · 2025-08-16T12:00:00+12, and for 1797883200000 it reads ROUTINE · 2026-12-22T09:00:00+13 (dod)."
  - "A2 [R1] ReportComposerLayoutContractTest - the thumbnail, panorama and appendix captions hold their exact texts with +12 (dod)."
  - "A3 [R1] ReportHtmlRendererTest - the scheduled time, the finalized time and a caption hold their exact texts with +12, and the scheduled time 1797883200000 reads 2026-12-22T09:00:00+13 (dod)."
  - "A4 [R2] ReportHtmlStreamTest - render and renderTo give the four new digests (dod). In a run outside the repository each printed time is turned back into its UTC text, and the four HTML texts have the digests of the base; Attempt evidence holds that output."
  - "A5 RED first - with the changed tests on the base of this card, the DoD exits 1 and the messages show the UTC texts; Attempt evidence holds the exit code and the messages."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*"
dod_exit: 0
dod_assert: The composed PDF plan and the HTML report print New Zealand time with +12 in winter and +13 in summer, and the HTML digests match. With the changed tests on base the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the zone is UTC (A1, A3); the offset is always +12 (A1, A3); the offset is always +13 (A1, A2, A3); the offset is not printed (A1, A2, A3)
doc_sync: None after merge.
---

# T3-REPORT-TIME-NZ

## Deliverable
A report states the New Zealand date and time of the visit, as the notice does (issue #758).

## Owner ruling
On 2026-12-23 (about 08:06Z) the owner ruled: the reports print New Zealand time in place of UTC. The question named the form `2026-12-22T09:00:00+13`.
The ruling replaces the words "fixed UTC" in point 6 of T3-REPORT-COMPOSER-R3-CLOSURE. It covers the cover time, "Scheduled", "Finalized" and the photo captions.
The rest of point 6 stays: ISO-8601 text, independent of the locale, no raw epoch number. No stored value changes.

**For the reviewer of the candidate:** treat the replaced point as the owner's ruling, not as a regression. A finding that asks for UTC in these texts contradicts the ruling.

## Expected values that change
Each old timestamp is the UTC text of an instant. The new one names the same instant in New Zealand time.

| Test | Old | New |
|---|---|---|
| ReportComposerGoldenTest, cover | `2025-08-16T00:00:00Z` | `2025-08-16T12:00:00+12` |
| ReportComposerLayoutContractTest, thumbnail, appendix and long caption | `2025-08-16T00:10:00Z` | `2025-08-16T12:10:00+12` |
| ReportComposerLayoutContractTest, panorama and room caption | `2025-08-16T00:13:20Z` | `2025-08-16T12:13:20+12` |
| ReportHtmlRendererTest, scheduled | `2025-08-16T00:00:00Z` | `2025-08-16T12:00:00+12` |
| ReportHtmlRendererTest, finalized | `2025-08-16T02:00:00Z` | `2025-08-16T14:00:00+12` |
| ReportHtmlRendererTest, photo caption | `2025-08-16T00:10:00Z` | `2025-08-16T12:10:00+12` |
| ReportHtmlRendererTest, escaped caption | `2025-08-16T00:16:40Z` | `2025-08-16T12:16:40+12` |
| ReportHtmlStreamTest, case 0 | `5f4323765c98ac81` | `16b92dbe61de7428` |
| ReportHtmlStreamTest, case 1 | `d717a6b36e4a4c43` | `d29fbb064f661471` |
| ReportHtmlStreamTest, case 2 | `1bd9b939d02bb77a` | `e68d6260b8c13504` |
| ReportHtmlStreamTest, case 3 | `04c2c33527846e9f` | `c50e9fa3b3fcf739` |

The digests change because the HTML holds the printed times. A4 proves that nothing else changed.
Two assertions are new: 1797883200000 reads `2026-12-22T09:00:00+13` on the PDF cover and in the HTML.

## Design notes
- `ReportTime.kt` holds `reportTime`. It replaces both copies of `isoUtc`, which this card removes.
- The offset has two digits (`+13`), so a caption is two characters longer than in UTC. In the test layout it still takes three lines.

## Order
- It merges before T3-REPORT-EXPORT-CORE, which depends on it, because an exported file does not change later.

## Size estimate
The prototype on 043542c2 changes 75 lines by `git diff --numstat`: 39 in the three source files, 36 in the four test files.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of `core.report` passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223095106-53ea1f), on base 5ab15e5f. The RED and GREEN runs are the `dod_command` with `--rerun`, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED (A5) at 2b0f2860: the changed tests on the base code | DoD exit 1 in 211 s, 401 tests, 6 failed, 0 skipped, no compile error |
| GREEN, the code of 1a1f2d82 | DoD exit 0 in 93 s, 401 tests, 0 failed, 0 skipped |

The messages of the RED run hold the UTC texts:

| Failed test | Message |
| --- | --- |
| ReportComposerGoldenTest, cover | the drawn cover holds `ROUTINE · 2025-08-16T00:00:00Z` |
| ReportComposerLayoutContractTest, `photo captions render reference, source and a fixed ISO-8601 instant` | expected `1.2.1 · camera · 2025-08-16T12:10:00+12` but found `1.2.1 · camera · 2025-08-16T00:10:00Z` |
| ReportComposerLayoutContractTest, two tests of the measure requests | the request with the `+12` caption is absent |
| ReportHtmlRendererTest, identity timestamps | the HTML holds `<dd>2025-08-16T00:00:00Z</dd>`, `<dd>2025-08-16T02:00:00Z</dd>` and `camera · 2025-08-16T00:10:00Z` |
| ReportHtmlStreamTest, case 0 | expected `16b92dbe61de7428` but found `5f4323765c98ac81` |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | ReportComposerGoldenTest `the cover draws labelled totals and ISO-8601 times rather than epoch milliseconds` | pass |
| A2 | ReportComposerLayoutContractTest `photo captions render reference, source and a fixed ISO-8601 instant` | pass |
| A3 | ReportHtmlRendererTest `identity timestamps are spelled as the composer spells them` | pass |
| A4 | ReportHtmlStreamTest `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`, and the run below | pass, 4 of 4 digests EQUAL |
| A5 | The row RED and its messages | exit 1 |
| Size | 43 added and 35 deleted lines outside this card file, of 120 | pass |

A4, the run outside the repository. A probe wrote the four HTML texts of the candidate. A Python script turned each printed time back into UTC with the printed offset only, and hashed the result:

```
case 0: digest 16b92dbe61de7428, 5 times turned back, digest 5f4323765c98ac81, base 5f4323765c98ac81, EQUAL
case 1: digest d29fbb064f661471, 4 times turned back, digest d717a6b36e4a4c43, base d717a6b36e4a4c43, EQUAL
case 2: digest e68d6260b8c13504, 4 times turned back, digest 1bd9b939d02bb77a, base 1bd9b939d02bb77a, EQUAL
case 3: digest c50e9fa3b3fcf739, 4 times turned back, digest 04c2c33527846e9f, base 04c2c33527846e9f, EQUAL
```

Daylight saving. The same probe printed 280512 instants, each half hour from 2020 to 2035. Each text names its own instant, and no text occurs twice. Without the offset, 32 local times occur twice.

| Change | UTC | Printed |
| --- | --- | --- |
| April 2026, the hour that occurs twice, first time | `2026-04-04T13:30:00Z` | `2026-04-05T02:30:00+13` |
| the same hour, second time | `2026-04-04T14:30:00Z` | `2026-04-05T02:30:00+12` |
| September 2026, before the change | `2026-09-26T13:30:00Z` | `2026-09-27T01:30:00+12` |
| at the change; no text has the hour 02 of that day | `2026-09-26T14:00:00Z` | `2026-09-27T03:00:00+13` |

Locale (R1). The probe ran again with the default locale `ar-EG-u-ca-buddhist-nu-arab` and the default zone America/New_York. The digests and all results above are the same.

Mutants of `ReportTime.kt`, each alone. A script compiled the mutated file with the Kotlin 2.4.10 compiler and ran the four changed test classes against the classes of the GREEN run, without Gradle. The unchanged file passed the same runner first: 59 tests, 0 failed. No mutant had a compile error.

| Mutant | Tests failed | Failing items |
| --- | --- | --- |
| M1 the zone is UTC | 6 | A1, A2, A3, A4 |
| M2 the offset is always +12 | 2 | A1, A3, on the summer time `2026-12-22T08:00:00+12` |
| M3 the offset is always +13 | 6 | A1, A2, A3, A4 |
| M4 the offset is not printed | 6 | A1, A2, A3, A4 |

Guard sweep: the change adds no guard (no bound, condition, filter or early return).

No PDF file was rendered and no device was used: the tests read the composed plan and the HTML text.
