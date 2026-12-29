---
id: T3-REPORT-SAVE-DOCUMENT
title: A verified report goes into the document that the user chose, the app reads it back, and each failure has its own text
status: merged
depends_on: [T1-VERIFIED-REPORT-STAGING]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportSaving.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportSavingTest.kt
  - specs/tasks/T3-REPORT-SAVE-DOCUMENT.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'DocumentStore\\|DocumentAccess\\|openOutputStream' on 60cf71687, android: DocumentStore and DocumentAccess of the backup write an empty document, name each failure and read the document back. SkeletonScreen.kt writes a demo PDF without a check. No code saves a report."
requirements:
  - R1. WHEN the app saves a verified report into a document, it shall write the whole report, close the document, open it again and compare its size and SHA-256 with the receipt.
  - R2. IF the stored report changed or is gone, or the app cannot copy it, THEN the app shall not open the document.
  - R3. IF the document has content, THEN the app shall not change it.
  - R4. IF the write or the read back fails, or other bytes come back, THEN the text shall name the reason and say that the file may hold a part of the report.
  - R5. The app shall not delete the document, and it shall delete its private copy after each try.
  - R6. The text of a success shall say only that Android took the whole report for the file.
forbid:
  - A second writer for documents beside DocumentStore
  - A deletion or a rename of a document of the user
  - A text that says that the report was sent, delivered, received or backed up
  - A change to the backup code, to a frozen path or to core, or a new dependency
non_goals:
  - "The file picker, the button and the ContentResolver (T3-REPORT-PAGE-SAVE)"
  - "To overwrite a file that has content. The backup refuses it too"
  - "To go on with a save after Android ended the process"
acceptance:
  - "A1 [R1][R5][R6] ReportSavingTest, the document gets the whole report and is read back - the read is the last call on the document, and the app keeps the report and no copy (dod)."
  - "A2 [R3][R4] ReportSavingTest, each failure of the document has its text, and the user hears of a file that may hold a part - full at the write and at the close, no access, a failed read back, no stream, and a file with content (dod)."
  - "A3 [R1][R4] ReportSavingTest, a provider that keeps only a part or other bytes is found - a part, no byte, and other bytes of the same size (dod)."
  - "A4 [R2] ReportSavingTest, a report that changed, is gone or has no copy never reaches the document (dod)."
  - "A5 [R6] No text of ReportSaving claims a delivery, a receipt by a person or a backup (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a save that gives an empty text and does nothing. The four tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: The four tests of ReportSavingTest pass, and the tests of both packages pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportSavingTest - no read back; only the size compared; the private copy stays; the stored report deleted; no word on a part; a word on a part also without a write; the reason of the provider lost; a changed report that reads as a failed copy
doc_sync: None after merge.
---

# T3-REPORT-SAVE-DOCUMENT

## Deliverable
`ReportSaver.save(artifact, uri)` writes a report into a document and gives the text for the user. No page uses it yet.

## Decisions
- A text says only what the app knows. The text for a file with content tells the user to choose a new file name. No text names a cause that the app did not find.
- `DocumentStore` of the backup does the work on the document: it looks for content, writes, closes, reads back and names the failure. This card adds only the report and the texts.
- The report goes through `ReportCopies`, because its path is internal to core. The copy also has the bytes of the receipt before the document is opened.
- The app never deletes a document. The owner decided that for backups on 2026-12-24 (ADR-0006), and the same reason holds here: the user chose the file.
- `context/DESIGN.md` says that a success means no storage. A cloud provider can upload later. So the text says what Android took.
- `context/DESIGN.md` does not hold these texts. All of them stand in `ReportSaving`, so a ruling changes one place.

## Order
It waits for T1-VERIFIED-REPORT-STAGING and shares no file with another open card.

## Not proven
A real provider. The device check of T3-REPORT-PAGE-SAVE writes through the Files app of Android.

## Drafting evidence
Runs of 2026-12-29 on 60cf71687 with the draft of T1-VERIFIED-REPORT-STAGING, with the Kotlin compiler and TestNG.
- GREEN: the four tests pass. They also pass in Gradle, in the stack of all five prototypes of this plan step (exit 0, 40 tests).
- RED: with the stub of A6 the four tests failed on their assertions.
- Mutants: 8 of 8 failed. The unchanged control passed.

## Size estimate
A prototype changes 99 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
