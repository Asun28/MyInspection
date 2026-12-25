---
id: T5-ERASURE-RULES
title: One file holds the texts of the page Delete all local data, and the rule for when it allows the deletion
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/erasure/ErasureRules.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/erasure/ErasureRulesTest.kt
  - specs/tasks/T5-ERASURE-RULES.md
plan_ref: plans/local-data-erasure.md
sweep: "On d12236e3, no Kotlin file and no resource holds the word ERASE or a text of this page. ClearContactConfirmation.kt has the check of a typed word, which this card uses."
requirements:
  - R1. Before the deletion, the rule shall allow it only when the typed word is ERASE and no backup runs. The user can leave.
  - R2. IF a backup runs, the word does not match, or the last deletion did not start, THEN the message shall say so, in this order.
  - R3. WHILE the deletion runs, the user shall not be able to leave, and no second deletion can start.
  - R4. The file shall hold the texts of section Texts.
  - R5. IF no backup is verified, THEN the lines about the backup shall say that nobody can bring the records back. Else they shall hold the last verified backup and the advice to check it. Both end with the limits of a backup.
forbid:
  - A new framework or resource set for languages
  - A text that says or suggests that a backup brings back settings or report PDFs
non_goals:
  - "The composable and its place in the app: T5-LOCAL-DATA-ERASURE"
  - "The deletion: T5-ERASURE-RUN"
  - "A second language"
acceptance:
  - "A1 [R1][R2] ErasureRulesTest, before the deletion, only the exact word without a running backup allows it, and the user can leave (dod)."
  - "A2 [R3] ErasureRulesTest, while the deletion runs, nobody can leave or start a second one (dod)."
  - "A3 [R4][R5] ErasureRulesTest, the page says what stays, where a backup does not stay, and what no backup brings back (dod)."
  - "A4 [R4] Each text of ErasureTexts equals its row of section Texts (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the texts and an erasureUi that always returns false, false and no message. The tests of A1 and A2 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.*"
dod_exit: 0
dod_assert: ErasureRulesTest passes - the word, a running backup and each step give the result of the requirements. The other tests of the settings pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a running backup does not block (A1); the word is not needed (A1); a running backup, a mismatch or a deletion that did not start gives no reason (A1, three mutants); the user cannot leave before the deletion (A1); the user can leave during the deletion (A2); a second deletion can start during the first (A2); the text about the backups outside is lost (A3); the text about the two folders is lost (A3); the text about the limits of a backup is reversed (A3); the limits are lost (A3); no backup gives no warning (A3); a backup gives no advice to check it (A3)
doc_sync: None after merge.
---

# T5-ERASURE-RULES

## Deliverable
`ErasureTexts`, `ErasureStep`, `erasureUi` and `backupLines` in `feature/settings/erasure`. No page uses them yet.

## Texts
"Design" means `context/DESIGN.md`. "Ruling" means point 4 of `plans/local-data-erasure.md`, 2026-12-25.

| Use | Text | Source |
|---|---|---|
| Deleted | Properties, tenancies, inspections, notices and the schedule | ruling |
| Deleted | Photos and audio stored in MyInspection | ruling |
| Deleted | Reports that MyInspection keeps on this device | ruling |
| Deleted | Settings, reminders and MyInspection's record of your backups. The backup files are not part of this. | ruling |
| Deleted | Any password or key saved in MyInspection | ruling |
| Deleted | Temporary files in MyInspection from imports, backups and restores | ruling |
| Deleted | Everything in the folders Android/media/nz.myinspection.app and Android/data/nz.myinspection.app, also on a memory card. This includes a backup saved there. Move it out first. | ruling |
| Not deleted | Encrypted backups you saved outside MyInspection will not be deleted. | design |
| Not deleted | Other files outside MyInspection will not be deleted: reports you saved or sent, and original photos and documents you imported. | ruling |
| Not deleted | A notice you copied can stay on the clipboard and in the clipboard history of your keyboard. MyInspection does not clear them. | ruling |
| Backup, only without a verified one | No verified backup yet. Without a backup, nobody can bring your records back. | ruling |
| Backup, only with a verified one | Check that you still have the backup file and its password. There is no password recovery. | ruling |
| Backup | A backup holds only the records and photos that were in MyInspection when you made it. It does not hold your settings or report PDFs, so it cannot bring them back. | ruling |
| Warning | You cannot undo this. | ruling |
| Instruction | Type ERASE to confirm. | design, in the form of the page for contacts |
| Mismatch | The text does not match. Type ERASE in capital letters. | the page for contacts |
| Backup runs | A backup is running. Wait until it ends. | ruling |
| Deletion runs | Deleting all local data. MyInspection will close. | ruling |
| Not started | Nothing was deleted, because the deletion could not start. Try again. | ruling |

## Decisions
- `confirmationState` of `feature/settings/retention` checks the word. It ignores spaces around it, because a keyboard suggestion adds one. `context/DESIGN.md` allows that for `CLEAR` only, and T5-ERASURE-DOCS adds `ERASE`.
- A backup that runs blocks the deletion. The deletion ends the app, and the unfinished backup document would stay without a name in the app.
- The sentences of the page are in one object. The labels of its buttons and headings are in the page, as on the other pages. A later language changes both.

## Order
It can start at once, beside T5-ERASURE-PLACES. T5-LOCAL-DATA-ERASURE waits for it.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler and TestNG, without Gradle.
- RED, the stub of A5: 2 of 3 tests failed on an assertion.
- GREEN, the prototype: 3 of 3 passed.
- Mutants: 14 of 14 failed a named test, and the unchanged control passed.
- Gradle: not run on this form. A run of 2026-12-24 passed 126 JVM tests on the earlier form of the cards, before the rulings of 2026-12-25.

## Size estimate
A prototype changes 100 lines by `git diff --numstat`, added/deleted: `ErasureRules.kt` 60/0, `ErasureRulesTest.kt` 40/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
Runs of 2026-12-24 and 2026-12-25 on Windows with the exact `dod_command`. Commit 09bb63f6 holds the tests, the texts and the stub of A5. Commit fc0759db holds the rule.

| Item | Proof | Result |
|---|---|---|
| A1 | `ErasureRulesTest`, before the deletion, in the `dod_command` on fc0759db | pass; mutants 1 to 6, 15 and 16 fail this test |
| A2 | `ErasureRulesTest`, while the deletion runs, same run | pass; mutants 7, 8 and 17 fail this test |
| A3 | `ErasureRulesTest`, what stays and what no backup brings back, same run | pass; mutants 9 to 14 and 18 fail this test |
| A4 | A script read section Texts and `ErasureTexts` of fc0759db and compared each text | 19 of 19 rows equal, in the order of the table, and no constant without a row |
| A5 | `dod_command` on 09bb63f6 | exit 1: 13 tests, 2 failures, 0 errors. The tests of A1 and A2 failed, the test of A3 passed. |
| DoD | `dod_command` on fc0759db | exit 0: 13 tests, 0 failures, 0 errors, 0 skipped |

### Mutants
Each mutant ran in a copy of its own, in two Gradle runs on fc0759db. The unchanged copy passed in both runs. Each mutant failed one test on an assertion. Mutants 1 to 14 are those of `hygiene`, in its order. Mutants 15 to 18 are for the order of the messages and the guards:
- 15: a mismatch comes before a running backup.
- 16: a deletion that did not start comes before a mismatch.
- 17: a running deletion has no branch of its own.
- 18: the check for a verified backup is reversed.

Size by `git diff --numstat`, the card file not counted: 100 lines added, 0 deleted.
