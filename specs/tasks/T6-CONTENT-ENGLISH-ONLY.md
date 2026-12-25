---
id: T6-CONTENT-ENGLISH-ONLY
title: A template item and a phrase without a Chinese text pass their loaders and a report, and the English text stays required
status: todo
depends_on: [T3-REPORT-ROOMS-READ]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/template/TemplateLoader.kt
  - android/core/src/main/kotlin/nz/myinspection/core/phrase/PhraseLoader.kt
  - android/core/src/main/kotlin/nz/myinspection/core/phrase/Phrase.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportRooms.kt
  - android/core/src/test/kotlin/nz/myinspection/core/template/TemplateLoaderTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/template/TemplateStoreTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/phrase/PhraseLoaderTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/content/RoutineContextV2Test.kt
  - android/core/src/test/kotlin/nz/myinspection/core/content/RoutineContentTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/phrase/PhraseLibraryContentTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportRoomsTest.kt
  - specs/tasks/T6-CONTENT-ENGLISH-ONLY.md
plan_ref: plans/report-language.md
sweep: "On 414f77fa, git grep for textZh, text_zh and .zh under android/core/src/main and android/app/src/main: two checks refuse a blank Chinese text, TemplateLoader.kt and PhraseLoader.kt. TemplateStore.kt stores and reads the text as it is. ImportPlanner.kt compares it with the item names of a DOCX report. DocxReportExtractor.kt records no blank text, so a blank Chinese text matches no name. ReportRooms.kt gives text_zh to ReportText, which refuses a blank translation. GoldenEvidenceCoreHarness.kt of the e2e tests does the same with routine-v2, whose locked content has every Chinese text, so it needs no change."
requirements:
  - R1. WHEN a template item has a blank Chinese text or no key textZh, TemplateLoader shall accept it, and TemplateStore shall store and read a blank text.
  - R2. WHEN a phrase has a blank Chinese text or no key zh, PhraseLoader shall accept it.
  - R3. WHEN an item of an inspection has a blank Chinese text, ReportRooms shall return its label with the English text alone.
  - R4. IF the English text of an item or a phrase is blank, THEN its loader shall refuse the file and name the item or the phrase, as before.
  - R5. The loaders shall refuse a misspelt key, for example textZH, as before.
forbid:
  - A change under data/templates/ or android/core/src/main/sqldelight/, to Template.kt or to another frozen path
  - The removal of a Chinese text that exists. The bytes of routine-v1.json, routine-v2.json and phrases-v1.json give their content hashes
  - A change to the tenant notice or to the reminder. Both keep two languages
  - A change to a test other than those that `Changed assertions` names
non_goals:
  - "New templates, phrases or repair texts: T6-TEMPLATES-REST, T6-HHC and T7-REMEDIATION"
  - "A rename or a removal of the columns text_zh and zh. They hold an empty text"
acceptance:
  - "A1 [R1] TemplateStoreTest, an item without Chinese text is accepted, stored and read back without it - one template with a blank text in one item and without the key in another (dod)."
  - "A2 [R2] PhraseLoaderTest, a phrase without Chinese text is accepted - for a blank text and for a missing key (dod)."
  - "A3 [R3] ReportRoomsTest, an item without Chinese text is read with its English name. The test of T3-REPORT-ROOMS-READ that reads a stored Chinese text passes without a change (dod)."
  - "A4 [R4] TemplateLoaderTest, RoutineContextV2Test and PhraseLoaderTest - a blank or missing English text is refused with the name of the item or the phrase, also beside a blank Chinese text (dod)."
  - "A5 [R5] The tests for a misspelt key pass. PhraseLibraryContentTest - no phrase of phrases-v1.json has a blank Chinese text after the load. The digests of RoutineContentTest and RoutineContextV2Test, which hold each Chinese text, do not change (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the seven test files. Five tests fail on an assertion: those of A1, A2 and A3, `every defect is reported in one pass, in template order`, and `a blank required field is rejected and the error names the phrase by position`."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.template.*" --tests "nz.myinspection.core.phrase.*" --tests "nz.myinspection.core.content.*" --tests "nz.myinspection.core.report.exporting.ReportRoomsTest"
dod_exit: 0
dod_assert: The template, phrase and content tests and ReportRoomsTest pass - a blank Chinese text is accepted and a blank English text is refused. Without the change of the three classes the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a blank Chinese text of an item is refused (A1); a blank Chinese text of a phrase is refused (A2); a blank English text of an item is accepted (A4); a blank English text of a phrase is accepted (A4); the English text of an item or of a phrase is checked only beside a Chinese text, two mutants (A4); a phrase needs the key zh (A2); a report item takes a blank Chinese text as a translation (A3); a report item loses its Chinese text (A3); the loader drops the Chinese text of the first phrase (A5)
doc_sync: None after merge.
---

# T6-CONTENT-ENGLISH-ONLY

## Deliverable
Two checks go, one in each loader. The reader of the report items passes a Chinese text on only if it is not blank. New content can then come in English only.

## Why
The owner ruled on 2026-12-24: new templates, phrases and repair texts of the app need no Chinese. Tenant notices and reminders stay in both languages.
Today the two loaders refuse a file without the Chinese text, so T6-TEMPLATES-REST and T6-HHC could not follow the ruling. The repair texts have no loader yet. T7-REMEDIATION makes it.

## Decisions
- The fields `textZh` and `zh` stay optional. So a later language card and the import of an old report still find the Chinese texts that exist.
- The columns `text_zh` and `zh` are NOT NULL. They accept an empty text, so the frozen schema needs no change.
- `ReportText` refuses a blank translation, and T3-REPORT-ROOMS-READ gives it the stored Chinese text as it is. So this card changes that line.

## Changed assertions
The ruling changes the requirement behind the first five assertions. The sixth keeps for the stored phrases what the loader checked until now. No other assertion changes. The comment of `routine-v1 json passes full engine validation` in RoutineContentTest also says now that the loader checks the English texts.
| Test | Before | After |
|---|---|---|
| TemplateLoaderTest, a blank required field is rejected and the error names the item and the field | an item without the key textZh is refused | an item without the key textEn is refused |
| TemplateLoaderTest, every defect is reported in one pass, in template order | names the blank textZh | the item has both texts blank, and the list names only textEn |
| RoutineContextV2Test, the test of the duplicated ids | GEN-SUMMARY-01 with a blank textZh is refused | GEN-SUMMARY-01 with a blank textEn is refused |
| PhraseLoaderTest, a blank required field is rejected and the error names the phrase by position | a blank zh is refused | a blank and a missing en beside a blank zh are refused. The blank zh alone moves to the test of A2, where it is accepted |
| PhraseLoaderTest, a single phrase with every kind of defect reports them in the documented intra-entry order | the list holds the blank zh | the phrase has a Chinese text, and the list holds the other five defects |
| PhraseLibraryContentTest, phrases-v1 json passes full engine validation | the loader refuses a blank zh | the test itself asserts that no stored phrase has a blank zh |

## Text outside of this card
- The registration of this card changed three lines of `data/templates/README.md` (delegated ruling of 2026-12-24). That file is not in `FrozenPaths` of `scripts/_config.ps1`. Its line on `textZh` names this card, because the loader accepts a missing Chinese text only when this card has merged.
- `Template.kt`, line 41, a comment with the example `textZh is blank`, is in `FrozenPaths`. It waits for the next version review of the owner.
- No byte changes under `android/core/src/main/sqldelight/` or in the three JSON files of `data/templates/`.

## Order
Before T6-TEMPLATES-REST and T6-HHC. Their texts and the text of T7-REMEDIATION still ask for both languages. `aidlc cards validate` refuses the form of these three cards, and the card ratchet blocks each change that leaves such a card invalid. So this registration does not touch them. `plans/report-language.md` says what their rewrite changes.
T3-REPORT-ROOMS-READ, which made `ReportRooms.kt` and its test, has merged. No other open card names one of the eleven files.

## Not proven
A template without Chinese texts in the app on a phone. No screen of the app reads the Chinese text.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle, on e20396ef with the two files of commit 73a3db18 of T3-REPORT-ROOMS-READ. That card has merged with the same two files, and the prototype applies to 414f77fa. They ran seven test classes.
- RED, the tests alone: five tests failed on an assertion, and 82 passed.
- GREEN, the prototype: 87 of 87 passed.
- Mutants: 10 of 10 failed a named test, and the unchanged control passed.
- Not run: the `dod_command` with Gradle.

## Size estimate
A prototype changes 81 lines by `git diff --numstat`, added/deleted: `TemplateLoader.kt` 2/3, `PhraseLoader.kt` 0/1, `Phrase.kt` 2/1, `ReportRooms.kt` 1/1, `TemplateLoaderTest.kt` 7/8, `TemplateStoreTest.kt` 12/0, `PhraseLoaderTest.kt` 13/5, `RoutineContextV2Test.kt` 6/6, `RoutineContentTest.kt` 1/1, `PhraseLibraryContentTest.kt` 2/2, `ReportRoomsTest.kt` 7/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the named packages passes.

## Attempt evidence
Runs of 2026-12-24 on Windows with the command of `dod_command`, its quotes left out because no argument holds a space. The test commits are 649060f5, which changes the seven test files, and 567dcdbb, which adds a text of one space to the test of A3. The change is 666c6ed0. Later commits change only this card file. The loop runs the exact `dod_command` on the candidate.

| Item | Proof | Result |
|---|---|---|
| A1 | `TemplateStoreTest`: `an item without Chinese text is accepted, stored and read back without it` | Pass. Mutant M1 fails it. |
| A2 | `PhraseLoaderTest`: `a phrase without Chinese text is accepted` | Pass. Mutants M2 and M5 fail it. |
| A3 | `ReportRoomsTest`: `an item without Chinese text is read with its English name`, for an empty text and for one space; `rooms, items and photos come in template order with their names, and a room without an item and a photo is left out`, unchanged, for a stored Chinese text | Pass. Mutants M6 and M11 fail the first test, and M7 fails the second. |
| A4 | `TemplateLoaderTest`: `a blank required field is rejected and the error names the item and the field` and `every defect is reported in one pass, in template order`; `RoutineContextV2Test`: `existing loader rejects duplicated IDs and a missing English text in v2`; `PhraseLoaderTest`: `a blank required field is rejected and the error names the phrase by position` | Pass. Mutant M3 fails the first three, M9 the second, and M4 and M8 the fourth. |
| A5 | `an unknown field is rejected rather than silently ignored` in `TemplateLoaderTest` and in `PhraseLoaderTest`; `PhraseLibraryContentTest`: `phrases-v1 json passes full engine validation`; the digests of `RoutineContentTest` and `RoutineContextV2Test`, unchanged | Pass. Mutant M10 fails the test of `PhraseLibraryContentTest`. |
| A6 | The command on 649060f5 and again on 567dcdbb | Exit 1 each: 112 tests, 5 failed, the five that A6 names, each on an assertion. |
| DoD | The command on 666c6ed0 | Exit 0: 112 tests, 0 failed, 0 skipped. |
| Size | `git diff --numstat` from the base 1c8b0af7, this card file not counted | 55 added and 28 deleted, 83 lines. The budget is 120. |

Messages of the RED run on 567dcdbb (`java.lang.AssertionError`):
- A1: `expected [[]] but found [[KIT-BENCH-01: textZh is blank, KIT-BENCH-02: textZh is blank]]`
- A2: `expected [[]] but found [[phrase[0]: zh is blank]]`
- A3: `did not expect to find [(KIT-BENCH-01, {})] but found [null]`
- `every defect is reported in one pass, in template order`: `expected [[KIT-BENCH-01: textEn is blank, ...`
- `a blank required field is rejected and the error names the phrase by position`: `expected [[phrase[0]: en is blank]] but found [[phrase[0]: en is blank, phrase[0]: zh is blank]]`

Mutants on 666c6ed0, in a second worktree. The control passed with 112 tests, and the worktree was clean after the runs. A run held at most one mutant for each of the template, phrase and report packages, and each mutant is judged by the failed tests of its own package.
- `TemplateLoader.kt`: M1 a blank Chinese text is refused. M3 a blank English text is accepted. M9 the English text is checked only beside a Chinese text.
- `PhraseLoader.kt`: M2, M4 and M8 are the same three changes. M10 the Chinese text of the first phrase is dropped.
- `Phrase.kt`: M5 the key `zh` is required.
- `ReportRooms.kt`: M6 a blank Chinese text is a translation. M7 each Chinese text is lost. M11 the one guard that the change adds, `isNotBlank`, is loosened to `isNotEmpty`.
