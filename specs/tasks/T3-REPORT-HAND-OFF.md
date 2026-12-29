---
id: T3-REPORT-HAND-OFF
title: Open and Share have an intent with a temporary read grant, core verifies the report again before each one, and the user hears why no app opened
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportHandOff.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportHandOffTest.kt
  - specs/tasks/T3-REPORT-HAND-OFF.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ACTION_SEND\\|ACTION_VIEW\\|createChooser\\|FLAG_GRANT' on 60cf71687, android: no use. The notices give their text to other apps through the clipboard only. exportPdf gives AlreadyThere for a stored report after it compared the file with the receipt."
requirements:
  - R1. WHEN the user hands a report over, the app shall ask core for the report again and use only an artifact that core gives in this answer.
  - R2. The intent for Open shall carry the link and the type application/pdf, and a read grant for the app that opens it.
  - R3. The intent for Share shall carry the same link in the share sheet of Android, with a read grant and no subject or text.
  - R4. IF core gives no report, the copy fails or no app can take the link, THEN the user shall get a text for that case.
  - R5. IF the user left the page before the copy is ready, THEN no other app shall open.
forbid:
  - A write grant, a lasting grant, a prefix grant or a file URI
  - The address, a name of a person or a note in an intent
  - A text that says that a report was sent, delivered or received
  - A query for the installed apps, a new permission or a new dependency
non_goals:
  - "The page with its buttons and the boundary callout (T3-REPORT-PAGE-OPEN-SHARE)"
  - "The link and the provider (T1-REPORT-COPY-PROVIDER)"
  - "To know which app the user chose, or what it did with the report"
acceptance:
  - "A1 [R1] ReportHandOffTest, only a report that core verified again leaves the app - a stored and a new report count, another answer does not, and core is asked for the same inspection, audience and Medium quality (dod)."
  - "A2 [R4][R5] ReportHandOffTest, the user hears why no other app got the report - no report, a failed copy and no app each have a text. A page that is gone gives no text and starts nothing (dod)."
  - "A3 [R2][R3] Both intents add FLAG_GRANT_READ_URI_PERMISSION and no other grant flag. Share also sets the clip data, which carries the grant through the chooser (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, and functions that always give null. Both tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*"
dod_exit: 0
dod_assert: The two tests of ReportHandOffTest and the other tests of the package pass. The DoD makes no intent, because android.jar has only stubs; A3 covers that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportHandOffTest - a new report does not count; another audience; no app gives no text; a changed report gives no text; a failed copy reads as a changed report; a page that is gone gets a text
doc_sync: None after merge.
---

# T3-REPORT-HAND-OFF

## Deliverable
`HandOff` with the intents of Open and Share, `ReportExports.verified` and `handOff`. No page uses them yet.

## Decisions
- A text says only what the app knows. The app asked core again and got no verified report: the text does not say that the report changed or is gone, because core can also refuse for another reason. A text names the next step where one is known.
- The page keeps no artifact. Each hand-off asks core again, which compares the stored file with its receipt. So it also works in a new process.
- The app starts the intent and catches the answer that no app exists. So it needs no `queries` in the manifest and no list of apps.
- Android ends a grant when the app that got it closes. The copy goes after a day (T1-VERIFIED-REPORT-STAGING).
- With the clip data the share sheet can read the name and show it to the user before the choice.
- `context/DESIGN.md` does not hold the three texts and the labels `Open PDF` and `Share PDF`. They stand in one file.

## Order
It waits for no card and shares no file with another open card.

## Not proven
The intents. The device check of T3-REPORT-PAGE-OPEN-SHARE uses both.

## Drafting evidence
Runs of 2026-12-29 on 60cf71687, with the Kotlin compiler and TestNG. The file compiled against API 35.
- GREEN: both tests pass. They also pass in Gradle, in the stack of all five prototypes of this plan step (exit 0, 40 tests).
- RED: with the stub of A4 both tests failed on their assertions.
- Mutants: 6 of 6 failed. The unchanged control passed.

## Size estimate
A prototype changes 67 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## PR summary
### What
The code for Open and Share of a report PDF. It has the two intents with a temporary read grant, a new check of the report by core, and a text for each case in which no app opens.
No page uses it yet.

### Why / Intent
T3-REPORT-PAGE-OPEN-SHARE needs one place that decides what may leave the app and what the user hears.
The option not taken is a report that the page keeps. Its file can change after the check, and a new process does not have it.

### How / Behaviour
`ReportExports.verified` asks core for the report and returns an artifact only for a new or a stored verified report.
`handOff` gets a link, checks that the user is still on the page, and starts the other app. An error becomes a text and does not end the app.
`HandOff.intent` makes the intent. Open has the link as its data. Share has it in the clip data too, and Android copies the clip data and the read flag to the share sheet.

### System impact
Nothing calls the new code yet.
CLI/API/state compatibility: no stored data, manifest or existing signature changes.
Performance and resource lifetime: each hand-off reads the report file again. A copy that no app opens stays until a later copy deletes it after a day (T1-VERIFIED-REPORT-STAGING).
Concurrency and locking: `handOff` runs in the scope of the page. When the scope ends, no app opens.

### Security
Permissions and trust boundaries: a read grant for one link, to the app that the user chooses. No write, lasting or prefix grant, and no new permission.
Untrusted input: Not applicable: no input from another app is read.
Secrets and personal data: the intents hold no address, name or note. The code logs nothing.
Dependency changes: Not applicable: no package changes.

### Tests and review
Two new tests in `ReportHandOffTest`.
Failure cases: each refusal of core, a failed copy, a full memory, no app for a PDF, an app that Android may not open, and a user who left the page.
Evidence and verification limits: the `dod_command` ended with exit code 0. The table "Attempt evidence" of the card holds the failing run and the mutants. Not verified: the intents. `android.jar` has only stubs, so the device check of T3-REPORT-PAGE-OPEN-SHARE covers them.

### Risk
Low: nothing calls the code.
Failure and detection: a wrong intent shows in the device check of the page card.
Rollback and state recovery: revert the commit. No data changes.

### Ownership
Card T3-REPORT-HAND-OFF, goal g-20261229074146-5c7f47, plan `plans/report-export-core.md`.

### Docs
None. `context/DESIGN.md` does not hold the four texts and the two labels; the owner reads them in the report of this card.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportHandOffTest`: `only a report that core verified again leaves the app` | Pass. It holds all nine answers of core. M1, M2, G1 and G2 fail it. |
| A2 | `ReportHandOffTest`: `the user hears why no other app got the report` | Pass. M3 to M6, G3 and G4 fail it. |
| A3 | `HandOff.intent` in the diff | Both intents add `FLAG_GRANT_READ_URI_PERMISSION` and no other grant flag. Share sets the clip data. |
| A4 | The `dod_command` on the test commit 39c7e2505 | Exit 1, 4 tests, 2 failed: the two new tests, each on an assertion. |

The `dod_command` with `--rerun` on the implementation f4af06f15: exit 0, 4 tests, 0 failed.

Mutants of f4af06f15 in one Gradle run. The unchanged copy passed.
- M1 to M6 are the mutants of the `hygiene` line in its order. For M4, core gives no report and the user gets no text. For M6, the check that the user is still on the page is gone.
- G1 a stored report does not count. G2 another quality.
- G3 only an `Exception` is caught, so an `OutOfMemoryError` ends the app. G4 a `SecurityException` of the start ends the app.

The grant, read in the sources of Android API 37 (`android/content/Intent.java`):
- Open: `FLAG_GRANT_READ_URI_PERMISSION` covers "the URI in the Intent's data and any URIs specified in its ClipData". The link is the data.
- Share: the flag does not cover `EXTRA_STREAM`. `createChooser` copies the clip data and the grant flags of the inner intent to the chooser, and the inner intent keeps its own.

The three texts of the prototype are gone. The new texts name no cause that the app does not know. A fourth text covers an app that Android found but did not open.

Size by `git diff --numstat`, the card file not counted: 94 lines, main file 51 and test file 43.
