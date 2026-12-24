---
id: T5-BACKUP-PASSWORD
title: Two equal entries give a new backup password to one run, the form then holds nothing of it, and the end of the run overwrites it
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupPassword.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupPasswordTest.kt
  - specs/tasks/T5-BACKUP-PASSWORD.md
plan_ref: plans/backup-page.md
sweep: "git grep on a9b84ab3 under android/app/src (2026-12-24): nothing uses TextFieldState or a secure text field, and the folder feature/backup does not exist. The archive code takes the password as a CharArray and refuses an empty one."
requirements:
  - R1. WHILE the first entry is empty, problem shall be EMPTY, and WHILE it holds text that differs from the second entry, problem shall be DIFFERENT.
  - R2. IF there is a problem, THEN take shall return null and leave both entries as they are.
  - R3. WHEN take runs with two equal entries that are not empty, it shall empty the form and return their exact characters in a RunPassword.
  - R4. WHEN take or clear has emptied the form, both entries shall be hidden, and no text or character array that the form reaches shall hold a part of the password, the undo history included.
  - R5. WHEN a run ends inside use, with a result or with an error, RunPassword shall overwrite each character of the array that it gave to the run.
  - R6. IF a caller asks a closed RunPassword for its characters, THEN it shall throw IllegalStateException.
  - R7. The form and RunPassword shall print nothing, show no character of the password in their text form, and be neither Serializable nor Parcelable.
forbid:
  - The password as a String in BackupPassword.kt, a log or print call there, or a Saver for the form
  - "A rule for the length or the strength of a password: the owner ruled on 2026-12-24 that only an empty password is refused"
  - A new dependency, a composable, or a change to a frozen path
non_goals:
  - "The two fields, their words, Show and Hide, the secure window, and hiding the entries when the app goes to the background: the password form card of the plan"
  - "The saved password of the automatic backup: T5-BACKUP-IO"
  - "The one entry of a restore, which needs no second entry: the Restore page"
acceptance:
  - "A1 [R1][R2] BackupPasswordTest - two empty entries, an empty first entry, an empty second entry, another case and a missing last space each give their problem and no password, and both entries stay (dod)."
  - "A2 [R3] BackupPasswordTest - two equal entries give their exact characters, the space at the end included, and so does a password of spaces only (dod)."
  - "A3 [R4] BackupPasswordTest - after take and after clear, a walk through the fields that the form reaches, those of Compose included, finds no text and no character array with one of the three marked characters of the password. Before that it finds them behind each of the two entries. The form is empty and hidden (dod)."
  - "A4 [R5][R6] BackupPasswordTest - inside use the run reads the password. After a result and after an IOException, the array that the run held is all zero, the error comes through, and a second request for the characters fails (dod)."
  - "A5 [R7] BackupPasswordTest - one full run prints nothing to stdout or stderr. The text forms hold no marked character of the password, and both classes are neither Serializable nor Parcelable. A call of android.util.Log fails each test that reaches it, because the unit tests of :app have no stub for it (dod). BackupPassword.kt holds no log, no print and no Saver (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and the two classes with their final signatures: problem is null, take returns a RunPassword with a copy of the first entry, and clear and close do nothing. Three of the four tests fail on an assertion: the one of A1 and A2, the one of A3 and the one of A4. The test of A5 passes there, so only its mutants prove it."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.BackupPasswordTest"
dod_exit: 0
dod_assert: BackupPasswordTest passes - equal entries give the password once, the form then holds nothing of it, the array of the run is overwritten after a result and after an error, and no output or text form shows it.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an empty first entry counts as different (A1); a different second entry is accepted (A1); case is ignored (A1); spaces at the ends are ignored (A1); take ignores the problem (A1); take empties the form in spite of a problem (A1); take leaves the entries (A3); clear leaves the undo history (A3); clear empties one entry (A3); the entries stay revealed (A3); close overwrites nothing (A4); the run gets a copy (A4); a closed password is given again (A4); a password of spaces only is refused (A2); close prints the password to stdout (A5); it prints to stderr (A5); it prints the length (A5); RunPassword shows the password or its first character as text (A5); the form shows it as text (A5); the form is Serializable (A5); close logs the password (A4, A5)
doc_sync: None after merge.
---

# T5-BACKUP-PASSWORD

## Deliverable
The state behind the password form of the Backup page, without a composable.
New: `BackupPassword.kt` with `BackupPasswordForm`, `PasswordProblem` and `RunPassword`, and `BackupPasswordTest.kt`. Nothing is replaced.

## Why
ADR-0006, section 3: the password is not written to a disk, a log or a notification, and it is cleared after use as far as possible. Nobody can recover a password. So the form asks for it twice, and a run must never encrypt with a wrong or an overwritten one.

## How each test proves its rule
| Rule | Proof |
|---|---|
| Never logged | A5 records what a full run prints to stdout and stderr. A log call throws in the unit tests. The review checks the source for a log, a print and a text form |
| Never in the saved state | A5 proves one part: neither class can go into a Bundle as it is. A Saver could still write the text of a field, and Compose has one for `TextFieldState`. So the password form card proves the rest: `remember` only, no Saver and no route argument, and empty entries after the activity was made again |
| Not longer than the run | A3 for the form, A4 for the array of the run, after a result and after an error. The run card proves its own part: it enters `use` at once, it makes no copy, and it closes the password after a cancel and after a refused start |

## Design notes
- `clearText` alone is not enough. A trial with Compose foundation 1.11.4 showed that `undoState.undo()` then brings the password back. So `clear` also deletes the undo history. That call needs the opt-in `ExperimentalFoundationApi`.
- The walk of A3 found the password in 10 of the 83 objects that a filled form reaches, and in none after both steps. Records of the Compose state and static fields are among them. The walk does not open a Java collection or reference, and with Compose 1.11.4 the form reaches none.
- `take` empties the form before it makes the array. If that step throws, no array is left behind.
- `take` moves the password, so the page cannot start two runs with one entry. The page calls it when the user has chosen the document and the run starts.
- A closed `RunPassword` refuses its characters. Without that rule, a second run would encrypt a backup with characters that the user does not know.
- The entries are compared as they are. The format brings a password to the Unicode form NFC, so two entries that only differ in that form are refused here, and the user types again.
- `OutlinedSecureTextField` of Material 3 1.4.0 takes a `TextFieldState`, so the page can use the two states of the form as they are.

## What no test proves
- The characters of a text field are Kotlin strings. After `clear` nothing in the form reaches them, but they stay in memory until the garbage collector frees them. The composed fields and the keyboard are not part of this card.
- A Compose snapshot that another part of the app holds open can keep an older record of a field. No code of the app opens one.
- `TextFieldState.toString()` shows its text. So no caller may print a field, and no error may name one.
- `close` overwrites the array itself and each reference to it. A copy that a caller makes stays. The review of the run card checks that.
- `deriveKeyAndVerifier` in the frozen format makes a `String` of the password during a run. This card does not change it.
- A password that the user pastes stays in the clipboard of the phone.

## Order
- It can start now. T2-CAPTURE-UI and T7-SMOKE-POLISH list folders that hold its files, so it runs beside neither. No other open card lists them.
- The password form card of `plans/backup-page.md` follows it.

## Size estimate
A prototype on a9b84ab3 adds 115 lines: `BackupPassword.kt` 53 and `BackupPasswordTest.kt` 62.
The budget is the owner limit of 2026-12-22: 120 lines by `git diff --numstat`, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, on a9b84ab3 with this prototype, in a JVM run outside Gradle with the library versions of the app: the four tests pass, and each mutant of `hygiene` fails the test that it names. The stub of A6 fails three tests on an assertion. One Gradle run of the `dod_command` exited 0 with four tests, before the review changed the order in `take` and made the checks of the test stricter. No field and no keyboard took part.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the four tests of `BackupPasswordTest` pass.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `two equal entries give a password, and without them the entries stay`, its loop over the refused pairs | Pass |
| A2 | `two equal entries give a password, and without them the entries stay`, its last line | Pass |
| A3 | `after a run took the password, and after a cancel, no object behind the form holds it` | Pass |
| A4 | `the characters are overwritten after a result and after an error, and there is no second run` | Pass |
| A5 | `no print, no text form and no saved state holds the password`, and the diff for the source rule | Pass; the source rule is for the reviewer |
| A6 | The `dod_command` on the test commit eb168e7c, with the two classes as stubs | Exit 1, 4 tests, 3 failed on an assertion |

The first test commit fc2a7b58 gave the same three failures. The secret check then took a field with the name `password` for a secret, so the field is now `entered`, and the RED ran again on the final names.

The three assertions of A6:
- A1 and A2: `expected [[EMPTY, null, , ]] but found [[null, RunPassword@3d8bbcdc, , ]]`.
- A3: `expected [[0, EMPTY, false]] but found [[10, null, true]]`.
- A4: the array after `use` was `ΩЖ漢 ` and not four zero characters.

`clear` hides the entries before it empties them. So an error in that step leaves no entry in view.

A trial test, not committed, typed the password one character at a time through the edit function that the keyboard uses. It also opened Java collections.
- After `clearText` alone, `canUndo` was true, two places held the text, and `undo()` gave the password back.
- After `take` and after `clear`, no place held a marked character, and undo and redo were both impossible.

Mutants, 26 in one Gradle run with an unchanged copy that passed. Each one failed the test of its item:
- A1: an empty first entry is DIFFERENT; a different second entry is accepted; case is ignored; spaces at the ends are ignored; `take` ignores the problem; `take` empties the form in spite of a problem.
- A2: a password of spaces only is refused.
- A3: `take` leaves the entries; the undo history stays in both entries, or in the second one; `clear` empties only the first or only the second entry; the entries stay revealed.
- A4: `close` overwrites nothing, or all but the last character; the run gets a copy; a closed password is given again.
- A5: `close` prints the password to stdout, prints it to stderr, or prints its length; `RunPassword` shows the password or its first character as text; the form shows it as text; the form or `RunPassword` is Serializable.
- A4 and A5: `close` logs the password.

Changed lines by `git diff --numstat`: 118, all added (`BackupPassword.kt` 53, `BackupPasswordTest.kt` 65). The budget is 120.
