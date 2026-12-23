---
id: T5-CLEAR-CONTACT-TOKEN
title: The clear-contact dialog takes the fixed word CLEAR, explains a mismatch, uses the error colors and ignores a tap outside it
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/ClearContactConfirmation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/retention/ClearContactConfirmationTest.kt
  - android/core/src/main/kotlin/nz/myinspection/core/retention/TenancyRetentionStatus.kt
  - context/DESIGN.md
  - specs/tasks/T5-CLEAR-CONTACT-TOKEN.md
sweep: "git grep on ae26ed2f for tenantName, type-to-confirm and RetentionSettingsScreen under android/, docs/, specs/ and context/. The confirmation word is computed at RetentionSettingsScreen.kt:116 only. The KDoc of TenancyRetentionStatus.kt:21-22 says that tenantName is carried for the confirmation, so this card changes it. DESIGN.md:1781 holds the match rule. DESIGN.md:1945 names the type-to-confirm dialog and stays true. The archived card T5-RETENTION records the old word and stays as history."
diagnosis:
  root_cause: "The dialog takes the word to type from the data of the tenancy: the tenant name, or the full tenancy id when the name is blank. It compares by plain equality and has no mismatch state. So a trailing space or a changed letter leaves the button disabled with no reason."
  same_class: "RetentionSettingsScreen.kt is the only type-to-confirm dialog in the app. RESTORE and ERASE have no screen yet; T5-LOCAL-DATA-ERASURE and the restore cards own them."
requirements:
  - R1. The dialog shall enable its confirm button only while the typed text, without the spaces around it, equals CLEAR in capital letters.
  - R2. WHILE the typed text is neither blank nor a match, the dialog shall show one fixed line under the field, which holds neither the typed text nor the tenant name.
  - R3. The dialog title shall name the tenancy by its tenant name, or by the first 8 characters of the tenancy id when the name is missing or blank.
  - R4. The field shall ask the keyboard for capital letters with autocorrect off.
  - R5. The confirm button shall use the colors error and onError of the Material color scheme.
  - R6. WHEN the user taps outside the dialog, the dialog shall stay open with the typed text unchanged.
  - R7. The confirmation-input row of context/DESIGN.md shall state that the word for contact clearing is CLEAR and that spaces around it are ignored.
  - R8. WHEN Android recreates the screen from its saved state, the open dialog and its typed text shall return for the same tenancy only.
forbid:
  - A change to ContactRetentionService, to a frozen path, or to a line of context/DESIGN.md other than the confirmation-input row
  - A new dependency
non_goals:
  - "The state while core clears and after a rejection: T5-CLEAR-CONTACT-RESULT. Until that card, a confirm still closes the dialog at once."
  - "The debug scenario of this screen: T5-CLEAR-CONTACT-FIXTURE. The settings page that opens this screen: the card that wires the page."
  - "Focus on Cancel at open, and focus back to the trigger at close. The trigger belongs to the page; the card that wires it owns the focus order."
  - "The match rule of RESTORE and ERASE. Their tasks ask for the exact word, and this card leaves that rule unchanged."
acceptance:
  - "A1 [R1] ClearContactConfirmationTest - an empty and a blank text read EMPTY. CLEAR reads MATCHED, also with a space before or after it. CLEA, clear, CL EAR, CLEAR all and a tenant name read MISMATCH (dod)."
  - "A2 [R2] ClearContactConfirmationTest - MISMATCH gives the line The text does not match. Type CLEAR in capital letters. EMPTY and MATCHED give no line (dod)."
  - "A3 [R3] ClearContactConfirmationTest - the label is the tenant name, or Tenancy 0198c0de for a missing and for a blank name (dod)."
  - "A4 [R1][R2][R3] The dialog enables the confirm from confirmationState, shows mismatchText as the supporting text of the field with isError, and puts tenancyLabel in its title. The instruction names CLEAR and no tenant (reviewer-verified against the diff)."
  - "A5 [R4][R5][R6] The field sets KeyboardCapitalization.Characters and autoCorrectEnabled = false. The confirm sets error and onError. The dialog sets dismissOnClickOutside = false (reviewer-verified against the diff)."
  - "A6 [R7] The confirmation-input row of context/DESIGN.md states the word and the rule on spaces for contact clearing only (reviewer-verified against the diff)."
  - "A7 [R8] The id of the tenancy whose dialog is open and the typed text are held with rememberSaveable, and the dialog is keyed by that id. The screen saves no other field of the tenancy, tenantName included (reviewer-verified against the diff)."
  - "A8 RED first - with the new test and stubs that hold the old rules, the DoD exits 1 on the assertions of A1, A2 and A3. Attempt evidence holds the exit code and the three test names."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.retention.ClearContactConfirmationTest"
dod_exit: 0
dod_assert: The three tests of ClearContactConfirmationTest pass, and the main debug sources compile, RetentionSettingsScreen included. CLEAR with spaces around it matches, every other text is empty or a mismatch, a mismatch has one fixed line, and a tenancy without a name has a short label.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no trim, case ignored, empty read as a mismatch, inner spaces ignored, a prefix accepted (A1, five mutants); the line shown for an empty field, no line for a mismatch (A2, two mutants); a blank name kept, the full tenancy id in the label (A3, two mutants)
doc_sync: None after merge. This card changes context/DESIGN.md itself.
---

# T5-CLEAR-CONTACT-TOKEN

## Deliverable
The user types `CLEAR` to clear contact info, and a wrong entry shows why the button stays disabled (issue #708, option A, item 1).
- New: `ClearContactConfirmation.kt` with `CLEAR_CONTACT_TOKEN`, `confirmationState`, `mismatchText` and `tenancyLabel`, and `ClearContactConfirmationTest`.
- Changed: the dialog of `RetentionSettingsScreen.kt`, one KDoc sentence of `TenancyRetentionStatus.kt` and one table row of `context/DESIGN.md`.
- The confirm button gets the error colors, and a tap outside the dialog does nothing (issue #708, fact 4).

This is card 1 of 3 for issue #708. T5-CLEAR-CONTACT-RESULT and T5-CLEAR-CONTACT-FIXTURE follow.

## Why
Issue #708, facts 1, 2 and 4. The cited code lines are unchanged on ae26ed2f; DESIGN.md:1758 is now line 1781, and 1719 is now 1742.
- `RetentionSettingsScreen.kt:116` takes the tenant name as the word to type, or the full UUIDv7 when the name is blank. The row shows 8 characters of that id.
- Line 132 enables the button on plain equality. Line 128 has no error state and no text.
- `context/DESIGN.md:1781` names the variant `CLEAR` and asks for an error "without repeating sensitive data". Line 127 prints the tenant name.
- `context/DESIGN.md:1742` asks for error colors on a destructive confirm and says "background tap never dismisses". Lines 119 and 132 do neither.

No page opens this screen, so no user is affected today. The fix must merge before the card that wires the settings page.

## Decision
The owner ruled in session on 2026-12-22 (comment on issue #708): "the confirmation token is the fixed word CLEAR (option A)".

## Design notes
- `confirmationState(typed, token)` trims the typed text, then compares it case-sensitively. The states are those of `confirmation-input`: EMPTY, MISMATCH and MATCHED.
- `clear` stays a mismatch: the contract asks for a case-sensitive match. The line under the field asks for capital letters, and the keyboard opens with them.
- The line shows from the first letter, because `C` is a mismatch until the word is complete. The issue defines `CLEA` as MISMATCH.
- `tenancyLabel` also names the row, so the row and the dialog title use the same name. A blank name in a row now reads `Tenancy` and the short id.
- The DESIGN.md sentence names contact clearing only. T5-LOCAL-DATA-ERASURE asks for the exact input `ERASE`.
- The saved state holds the tenancy id and the typed text. Android can write a saved state to disk, so the screen does not save the `tenantName` of the row. The dialog reads it from the row again. The typed text is saved as typed, also when the user types a name.
- `key(pendingPurge)` keeps saved text out of the dialog of another tenancy. Without it, a restore can find the first row cleared and leave its saved `CLEAR` unread. The next dialog then opens with a match and an enabled confirm.
- `KeyboardOptions` has `autoCorrectEnabled` in the pinned foundation 1.11.4. The older `autoCorrect` is deprecated there.
- No JVM test reaches Compose in this module. A4 and A5 are read in the diff, and the main sources compile in the DoD.

## Conflicts
- This card changes one line of `context/DESIGN.md`, the `confirmation-input` row at line 1781. T0-CONTRAST-CI-CONTRACT merged as 828618d7, and this card is measured on top of it.
- T1-CONTRAST-ON-PRIVACY-SLOT, T4-DESIGN-PAIR-USAGE-DUTIES, T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW (all open) also list `context/DESIGN.md`. None changes that row, but none runs in parallel with this card.
- T2-NOTICE-TOUCH-SIZE (todo, issue #707) changes one import and the row action of `RetentionSettingsScreen.kt`. Either order works, one after the other. The two prototypes conflict only at the import after `androidx.compose.ui.unit.dp`, and the later card keeps both imports.
- IF T2-NOTICE-TOUCH-SIZE merged first, THEN this card leaves its row action `FieldLedgerPrimaryButton` as it is.

## Size estimate
A prototype on ae26ed2f changes 116 lines by `git diff --numstat`, 93 added and 23 deleted.
Production: 24 in `ClearContactConfirmation.kt`, 54 in `RetentionSettingsScreen.kt`, 4 in `TenancyRetentionStatus.kt`. DESIGN.md: 2. Test: 32.
The budget of 120 is the stop limit of issue #708. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- RED: with the three tests and stubs that hold the old rules, the DoD exited 1 and all three tests failed on assertions.
- Green: the DoD exited 0 in 69 s, with 3 tests passed.
- All 9 mutants of `hygiene` failed their named test. An unmutated rewrite passed.
- RED and the mutants ran on e81f3981, before the screen held its saved state. The test and `ClearContactConfirmation.kt` are the same since then. Green ran on ae26ed2f with the final screen.
- A JVM probe composed a dialog with and without the key. Without it, `CLEAR` saved for tenancy a came back in the dialog of tenancy b. With it, b was empty and a kept its text.
- With the prototype of T2-NOTICE-TOUCH-SIZE merged first, the DoD of this card and the source check of that card passed.
- On the prototype, `check-context.py`, `check-contrast.py`, the `test_context*.py` tests and `check-secrets.ps1` passed.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the three tests of `ClearContactConfirmationTest` pass.

## Attempt evidence
Tests and mutants ran on 2026-12-23 in the card worktree, Windows 11. Each test run used `--rerun`, so no result came from the build cache.
"Diff" means that no test proves the item: the reviewer reads it in the diff.

| Item | Test or command | Result |
|---|---|---|
| A1 | `only the exact word matches, and spaces around it are ignored` | Pass. The test also has `Clear` as a mismatch, and `CLEAR` with a space on both sides as a match. |
| A2 | `only a mismatch shows the one fixed line` | Pass. |
| A3 | `the label is the tenant name, or a short tenancy id when the name is missing or blank` | Pass. |
| A4 | Diff, `PurgeConfirmDialog` | The confirm, the supporting text and `isError` read `confirmationState`. The title holds `tenancyLabel`. |
| A5 | Diff, `PurgeConfirmDialog` | The keyboard options, the error colors and `dismissOnClickOutside = false` are set. Back and Cancel only close the dialog: only the confirm button calls `onPurge`. |
| A6 | Diff, `context/DESIGN.md`; `python -B scripts/check-contrast.py`; `python -B scripts/check-context.py` | One row changed. 0 contrast findings, 0 context violations. |
| A7 | Diff, `RetentionSettingsScreen` | `rememberSaveable` holds the tenancy id and the typed text only. `key(pendingPurge)` wraps the dialog. |
| A8 | The DoD on a2901751, with stubs that hold the old rules | Exit 1. The three tests above each failed on their assertion. |

Mutants on db22fd86, each killed by the named test. The unmutated rewrite passed, and 10 of 10 entries ran.
- A1: no trim, case ignored, empty read as a mismatch, inner spaces ignored, a prefix accepted.
- A2: the line shown for an empty field, no line for a mismatch.
- A3: a blank name kept, the full tenancy id in the label.
