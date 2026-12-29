---
id: T3-REPORT-HAND-OFF
title: Open and Share have an intent with a temporary read grant, core verifies the report again before each one, and the user hears why no app opened
status: merged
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
