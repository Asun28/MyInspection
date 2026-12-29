---
id: T5-BACKUP-ENTRY-FORM
title: Back up now opens two password fields in a secure window, which hide when the app leaves the screen and are empty after the page closes
status: todo
depends_on: [T5-BACKUP-PAGE, T5-BACKUP-PASSWORD]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupEntryForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T5-BACKUP-ENTRY-FORM.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'BackupPasswordForm\\|FLAG_SECURE\\|SecureTextField\\|SECURE_WINDOW' -- android/app/src/main on 7a260afc5: only BackupPassword.kt and SensitiveSurfacePolicy.kt. No page of the app has a password field or sets the window flag."
requirements:
  - R1. WHEN the user taps Back up now, the page shall show two password fields, the sentence on recovery and Show. WHILE a backup runs, it shall show neither the button nor the fields.
  - R2. WHILE the fields show, the window shall be secure. After them it shall not be secure.
  - R3. WHEN the app leaves the screen, both entries shall be hidden again.
  - R4. WHEN the user leaves the page, or Android makes the activity again, both entries shall be empty.
  - R5. The user shall be able to paste into both fields, and Show and Hide shall change both together.
  - R6. IF the user leaves a filled second field, and the entries differ, THEN the page shall say so below that field.
forbid:
  - An entry in a Saver, a route argument, a log, a preference or a semantics text of its own
  - A picker, or a start of a backup
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The button Choose destination, the picker and the start: T5-BACKUP-ACTION"
  - "A rule on the length of the password: a ruling of the plan, point 2"
  - "The password field of a restore: T5-RESTORE-PAGE-CHOOSE"
acceptance:
  - "A1 [R1][R6] BackupTextsTest, the form says what is wrong and that nobody recovers the password (dod)."
  - "A2 [R1][R2][R3][R4][R6] Attempt evidence holds part 1 of the flow on the candidate APK: exit 0, every row Met, with the new rows form, form-shown, form-hidden, form-again and form-empty, and with its three checks of the secure window (reviewer-verified against the diff)."
  - "A3 [R2][R5] Attempt evidence holds the rows of section Device check, each Met (reviewer-verified against the diff)."
  - "A4 [R3][R4] The form lives in remember, and no Saver or route names it. Its effect clears it and the window flag on dispose, and the pause of the activity hides the entries (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and the constants, and BackupTexts.problem gives an empty text. The new test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the package feature.backup passes and the debug app is built. The DoD drives no composable, A2 to A4 cover that. With the test commit of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - the two problems are swapped; both fields have one label; the sentence on recovery is gone
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T5-BACKUP-ENTRY-FORM

## Deliverable
`BackupEntryForm.kt`, the two fields on the page Backup over the `BackupPasswordForm` of T5-BACKUP-PASSWORD. Only a debug build has the page. The form starts nothing yet: T5-BACKUP-ACTION adds its button.

## Texts
The new ones were decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner. IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

| Where | Text | Source |
|---|---|---|
| Button | Back up now | design |
| Above the fields | There is no password recovery | design |
| Labels | Backup password; Repeat the password | new |
| Button | Show, Hide | design |
| Below the first field | Enter a password | new. T5-BACKUP-ACTION makes it appear |
| Below the second field | The two passwords are different | new |

## Decisions
- **The entries hide at the pause of the activity, not at its stop.** After a stop Compose draws no new frame, so the first frame after the return could show them.
- **The secure flag stands only while the fields show.** `SensitiveSurfacePolicy` says so for the surface `BACKUP_PASSWORD`. The rest of the page stays free for a screenshot.
- The fields are `OutlinedSecureTextField` of Material 3, as T5-BACKUP-PASSWORD decided. They allow paste and refuse copy. Show makes the text visible, and the keyboard still gets the type of a password.
- **The page keeps no sign of an open form.** After a new activity the user sees `Back up now` again and starts with empty fields.
- The two constants of the labels are not called after the password. `scripts/check-secrets.ps1` reads such a name with a text behind it as a secret (L353).
- A closed form is an empty form. Back leaves the page, and there is no second button to cancel.

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Run part 1 of the flow, with `-Ready 'Properties'`, on the APK of the `dod_command`, as `.claude/skills/verify-main-screen/SKILL.md` describes. Record the serial, the API level, the APK sha256, each output row and the exit code. The pictures of the rows with the form are black, and that is the secure window. Look at the others.
3. Then do these rows by hand on the same emulator, with `-s` in each adb call and the captures outside every checkout.

| Row | Steps | Met when |
|---|---|---|
| recents | Open the form, type, tap Show, open the overview of the apps, take a capture | The card of the app shows no entry |
| paste | Type a word in the field Address of Add property, select and copy it. Open the form and paste it into both fields | Both fields hold it after Show. A long press on an entry offers no copy |
| large | The form at font scale 2.0, with the keyboard open | The page scrolls to both fields and to Show. No text is cut |

After: font scale 1.0 and force-stop.

The drafter ran no emulator, so the new steps of the flow are untested. `Secure` reads the flags of the window from `dumpsys window windows`, and the lane checks first that it answers true with the form and false without. IF a dump gives no text for a shown password field, THEN the lane reads the row by hand. The lane may correct a step or a wait of the flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and the flow script only. By the exemption in `CLAUDE.md` the lane runs selftest gates 1 and 7, not the full selftest.

## Not proven
- What a keyboard keeps of a typed password. The field asks for the type of a password, and the keyboard decides.
- A pasted password stays in the clipboard of the phone.

## Order
After T5-BACKUP-PAGE. It changes the flow and the skill. So it runs beside none of T3-REPORT-PAGE, T3-REPORT-PAGE-OPEN-SHARE, T3-REPORT-PAGE-SAVE, T2-CAP2-UI-CAMERA-TAKE and T2-CAP2-UI-CAMERA-RETAKE. It shares `BackupTexts.kt` with T5-BACKUP-DESTINATION, in either order.

## Drafting evidence
Runs of 2026-12-29 on 858f30478 with the drafts of the backup cards before it, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A5: the new test failed on an assertion.
- GREEN, the prototype: `BackupTextsTest` and `BackupPasswordTest` passed.
- Mutants: 3 of 3 failed A1, and the unchanged control passed.
- The flow parses.
- Gradle, one run on the prototypes of all backup cards up to T5-BACKUP-ACTION and the draft of T3-REPORT-PAGE, on 7a260afc5: exit code 0. 65 tests of the app passed, StoragePlacesTest with them, and the debug app was built.

## Size estimate
A prototype changes 68 lines by `git diff --numstat`, added/deleted: `BackupEntryForm.kt` 36/0, `BackupScreen.kt` 4/0, `BackupTexts.kt` 10/0, `BackupTextsTest.kt` 6/0, the flow 7/1, the skill 2/2.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.
