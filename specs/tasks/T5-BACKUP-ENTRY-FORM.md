---
id: T5-BACKUP-ENTRY-FORM
title: Back up now opens two password fields in a secure window, which hide when the app leaves the screen and are empty after the page closes
status: merged
depends_on: [T5-BACKUP-PAGE, T5-BACKUP-PASSWORD]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupEntryForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupPassword.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupPasswordTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - .claude/skills/verify-backup/SKILL.md
  - specs/tasks/T5-BACKUP-ENTRY-FORM.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'BackupPasswordForm\\|FLAG_SECURE\\|SecureTextField\\|SECURE_WINDOW' -- android/app/src/main on c955be365: only BackupPassword.kt, startBackup in BackupDestination.kt and SensitiveSurfacePolicy.kt. No page of the app has a password field or sets the window flag. Only AppHost.kt of T5-BACKUP-PAGE calls BackupScreen, with two arguments, and the third one of this card has a default."
requirements:
  - R1. WHEN the user taps Back up now, the page shall show two password fields, the sentence on recovery and Show. WHILE a backup runs, it shall show neither the button nor the fields.
  - R2. WHILE the fields show, the window shall be secure. After them it shall not be secure.
  - R3. WHEN the app leaves the screen, both entries shall be hidden again.
  - R4. WHEN the user leaves the page, or Android makes the activity again, both entries shall be empty.
  - R5. The user shall be able to paste into both fields, and Show and Hide shall change both together.
  - R6. IF the user leaves a filled second field, THEN the page shall say below the second field that a filled first entry differs, or below an empty first field Enter a password.
  - R7. WHILE one of the two entries is not empty, Back shall ask first, and the page shall close only after Discard password. WHILE both are empty, Back shall close the page at once.
  - R8. The question shall show no entry, and its window shall be secure.
  - R9. BackupScreen shall take an optional action onRestore. WHEN it is given, the last line of the page shall be the button Restore encrypted backup. WHILE no entry is filled, a tap shall call it at once. WHILE one is filled, a tap shall ask the question of R7 and call it only after Discard password. No build gives it before T5-RESTORE-PAGE-CHOOSE.
forbid:
  - An entry in a Saver, a route argument, a log, a preference or a semantics text of its own
  - A picker, or a start of a backup
  - A change to AppHost.kt, AppNavigation.kt, a file under scripts/ or another skill
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The button Choose destination, the picker and the start: T5-BACKUP-ACTION"
  - "A rule on the length of the password: a ruling of the plan, point 2"
  - "The page Restore, its password field, and the caller that gives onRestore: T5-RESTORE-PAGE-CHOOSE"
  - "The new rows in scripts/ui-verify-backup.ps1: T5-BACKUP-RESTORE-FLOW"
acceptance:
  - "A1 [R1][R6] BackupTextsTest, the form says what is wrong and that nobody recovers the password (dod)."
  - "A2 [R1][R2][R3][R4][R6][R7][R8] Attempt evidence holds one run on the candidate APK with the flow of this card, started from the lane folder: exit 0, every row Met, with the new rows form, form-shown, form-hidden, form-again, form-empty, form-question, form-kept and form-left, and with its checks of the secure window. It holds the sha256 of the script, and the comparison that shows only added lines against the merged scripts/ui-verify-backup.ps1 (reviewer-verified against the diff)."
  - "A3 [R2][R5] Attempt evidence holds the rows recents, paste and large of section Device check, each Met (reviewer-verified against the diff)."
  - "A4 [R1][R3][R4][R6] The form lives in remember, and no Saver or route names it. Its effect clears it and the window flag on dispose, and the pause of the activity hides the entries. While the run has a phase, BackupScreen composes neither the button nor the form. Enter a password stands at the first field and The two passwords are different at the second, and neither shows before the user left a filled second field (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests and the constants, BackupTexts.problem gives an empty text, and asksBeforeExit is always false. The tests of A1 and A7 fail on an assertion."
  - "A6 scripts/selftest.ps1 -Only 1,7 passes on the candidate. Attempt evidence holds the command and the result lines."
  - "A7 [R7] BackupPasswordTest, Back asks while one entry is not empty (dod)."
  - "A8 [R9] The parameter onRestore has the default null, the text of its button is RestoreTexts.OPEN, and the button is the last line of BackupScreen (reviewer-verified against the diff). The tap reads form.asksBeforeExit, which the test of A7 covers. onRestore is called in two places only: in the tap while both entries are empty, and after Discard password, which empties the form first. Cancel calls nothing and keeps the entries. The device rows leave-asked, leave-kept and leave-discarded are in T5-RESTORE-PAGE-CHOOSE."
  - "A9 StoragePlacesTest passes without a change, so the form adds no class that asks Android for a place to keep data (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the package feature.backup and StoragePlacesTest pass, lint reports no error and the debug app is built. The DoD drives no composable, A2 to A4 cover that. With the test commit of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants - must fail A1 - the two problems are swapped; both fields have one label; the sentence on recovery is gone; the sentence on the loss is gone. Must fail A7 - Back reads only the first entry; only the second; asks only with both; always asks
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T5-BACKUP-ENTRY-FORM

## Deliverable
`BackupEntryForm.kt`, the two fields on the page Backup over the `BackupPasswordForm` of T5-BACKUP-PASSWORD. Only a debug build has the page. The form starts nothing yet: T5-BACKUP-ACTION adds its button.
`BackupScreen` also gets the place for the button of the page Restore. No user sees it before T5-RESTORE-PAGE-CHOOSE.

## The data of the user
This card starts no backup and no restore, and it writes no file, no preference and no row. So no step of it can change the data of the user. What the user can lose is the typed password. R7 and R9 ask before Back and before Restore. A new activity, for example after a rotation, and the end of the process empty the form without a question, because Android can write a saved entry to the disk. A9 and the first line of `forbid` hold this.

## Texts
The new ones were decided on 2026-12-29 and on 2027-01-01 (decision D2, 2.8) under the delegation of the owner. IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

| Where | Text | Source |
|---|---|---|
| Button | Back up now | design |
| Above the fields | There is no password recovery | design |
| Labels | Backup password; Repeat the password | new |
| Button | Show, Hide | design |
| Below the first field | Enter a password | new. It appears when the user leaves a filled second field while the first is empty. T5-BACKUP-ACTION also shows it at its button |
| Below the second field | The two passwords are different | new |
| Question before Back | Discard the password? | new, in the form of Add property |
| Below the question | The password that you entered on this page will be lost. | new, in the form of Add property |
| Buttons of the question | Cancel; Discard password | Cancel as on Add property; the other is new |

## Decisions
- **The entries hide at the pause of the activity, not at its stop.** After a stop Compose draws no new frame, so the first frame after the return could show them.
- **The secure flag stands only while the fields show.** `SensitiveSurfacePolicy` says so for the surface `BACKUP_PASSWORD`. The rest of the page stays free for a screenshot.
- The fields are `OutlinedSecureTextField` of Material 3, as T5-BACKUP-PASSWORD decided. They allow paste and refuse copy. Show makes the text visible, and the keyboard still gets the type of a password.
- **The page keeps no sign of an open form.** After a new activity the user sees `Back up now` again and starts with empty fields.
- The two constants of the labels are not called after the password. `scripts/check-secrets.ps1` reads such a name with a text behind it as a secret (L353).
- **Back asks before it throws an entry away.** `context/DESIGN.md` asks for that under `Overlay dismissal and interception`, for an unsaved task payload. The page uses `FieldLedgerAlertDialog`, as `PropertyCreateScreen` and `InspectionSetupScreen` do. Those two ask about answers. This page has none, so its question names the password. With two empty entries it leaves at once. The design names this question for a full-screen task. This page is a detail page, and the card uses it there because a typed entry is an unsaved payload.
- **`asksBeforeExit` of `BackupPasswordForm` decides it**, without a page, as `PropertyExit` does. While a backup runs, the page shows no form, so there is nothing to ask.
- **The app has no Back in a toolbar.** `AppHost` shows the title of a page as a text, and the system Back is the one way back. The form handles it with a `BackHandler` that is on while the rule says so. After Discard password the form is empty, its handler is off, and the form sends Back once more, which `AppHost` handles. So neither `AppHost.kt` nor `AppNavigation.kt` changes. A later Back in a toolbar that uses the same dispatcher gets the same question.
- **The window of the question is secure too.** A dialog of Compose takes the flag from the window below it. The question names no entry.
- A closed form is an empty form. There is no second button to cancel.
- **The place for Restore is made here**, because T5-BACKUP-ACTION and T5-RESTORE-PAGE-CHOOSE then change different files. Until CHOOSE is merged, no user sees the button. IF the reviewer asks for the removal of this place and does not accept the reason, THEN the lane removes it with R9 and A8, and CHOOSE runs after T5-BACKUP-ACTION. That is decision D15 of 2027-01-01, 3.2.
- **The new rows of the flow are not in the repository yet** (decision D15 of 2027-01-01, 3.1). A card that changes `scripts/ui-verify-backup.ps1` needs the full selftest, and four cards in a row would each change it. So each of them runs its rows from the lane folder, and T5-BACKUP-RESTORE-FLOW brings all rows with one full selftest. Until then the repository has no repeatable flow for the form.

## Rows that wait for T5-BACKUP-RESTORE-FLOW
| New row | What it shows |
|---|---|
| form | The sentence on recovery above the two fields, Show, and a secure window. The page before it is not secure |
| form-shown | Show makes both entries visible. After the second field the page says that they are different |
| form-hidden | After Home and the return both entries are hidden |
| form-again, form-empty | After a new activity the form is closed. The next form is empty, also after Show |
| form-question | With an entry, Back shows the question. It shows no entry, and each window of the app is secure |
| form-kept | After Cancel the entry is still there. Then Back and Discard password lead to Settings, which is not secure |
| form-left | The next form is empty, and Back leaves it at once |

## Device check
On the emulator only, with the two words of the script as the only entries.
1. Take the emulator lock of the orchestrating session. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of that session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Commit the code and the skill. This is the run commit. Build the APK with the `dod_command`.
3. Make the flow of this card: copy the merged `scripts/ui-verify-backup.ps1` to the lane folder and add the lines of the prototype (`flow.diff`) to the copy. The new functions stand before the line that sets `$app`, and the new rows stand in its `try`, after the row `left-backup`. `High`, `Reach` and `Halt` stay as merged, and a new way to scroll gets a name of its own. No merged line changes, so this run also shows that the merged flow still passes.
4. Run it as `.claude/skills/verify-backup/SKILL.md` describes, with `-Ready 'Properties'` and with `-Flow` on the copy. Record the sha256 of the copy, the serial, the API level, the APK sha256, each output row and the exit code. The pictures of the rows with the form are black, and that is the secure window. Look at the others.
5. The driver ends its emulator with the flow. Start the same emulator again on port 5580, and do the rows of the next table by hand, with `-s` in each adb call and the captures outside every checkout. Start it with its window, without `-no-window`. For `paste` and `large`, take the capture from that window on the computer, because an adb capture of a secure window is black. IF that is not possible, THEN stop and report.
6. In a later commit, set the Sync commit of verify-backup to the run commit. No covered file changes after it.
7. Run `pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7` on the candidate. The only meta-layer change of this card is in `.claude/skills/verify-backup/SKILL.md`, so the exemption in `CLAUDE.md` (section CI) holds, and no full selftest is necessary. IF a file under `scripts/` changes after all, THEN it does not hold, and the lane stops and reports.

By hand:

| Row | Steps | Met when |
|---|---|---|
| recents | Open the form, type, tap Show, open the overview of the apps, take a capture | The card of the app shows no entry |
| paste | Type `maple` in the field Address of Add property, select and copy it. Open the form and paste it into both fields | Both fields hold it after Show. A long press on an entry offers no copy |
| large | The form at font scale 2.0, with the keyboard open | The page scrolls to both fields and to Show. No text is cut |

Before the first row by hand read the font scale. After the last row, also after an error, stop the app, put the font scale back and compare it. Attempt evidence holds both values. These rows save nothing in the app.
The flow of T5-BACKUP-PAGE keeps the preference files and the font scale and puts them back, also after an error. The new rows change only the font scale.
A run types only `maple` and `mapel`, never a password that a person uses. So the dumps and the rows hold no secret. A run by hand uses the same two words.

What the lane does when a row fails:
- The cause is in the code of this card: repair it within `allow_paths` and the budget, commit, and run the whole flow and the rows by hand again.
- The cause is a step or a wait of the new lines: correct it in the copy, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker.
- A system dialog of the emulator lies over the app: that is no pass. Run the flow again.
- A merged line of the flow fails, or the cause is in another file: stop and report.

`Secure` reads the flags of the window from `dumpsys window windows`. The lane checks first that it answers true with the form and false without. IF a dump gives no text for a shown password field, THEN the flow stops at `Enter`, A2 is not met, and the lane stops and reports.

## Not proven
- Nothing here is shown for a physical phone.
- What a keyboard keeps of a typed password. The field asks for the type of a password, and the keyboard decides.
- A pasted password stays in the clipboard of the phone.
- What an autofill service does with an entry. Compose marks both fields as a password for Android autofill, so a service that the user turned on can receive the entries and can offer to fill or save them. This card does not change that, and no run shows it.
- No run shows the page while a backup runs, because nothing starts one from the page yet. A4 covers it by reading.

## Order
After T5-BACKUP-PAGE, because it changes `BackupScreen.kt`, `BackupTexts.kt` and the skill of that card.
It runs before T5-BACKUP-ACTION, which changes `BackupEntryForm.kt`, `BackupScreen.kt` and `BackupTexts.kt`, and before T5-RESTORE-PAGE-CHOOSE, which gives `onRestore`. Those two can then run beside each other.
It can run beside T5-RESTORE-COMPOSITION, T5-RESTORE-END, T3-REPORT-SHEET-SHARE and T2-CAP2-DB-BEGIN-GUARD, which share no file with it. The emulator takes one card at a time.

## Drafting evidence
Nothing of this card was compiled or run on master. The prototype applies on c955be365, which holds T5-BACKUP-PAGE (`git apply --check`, 2027-01-01).
Runs of 2026-12-30 on bda6c96f6 with the prototype of T5-BACKUP-PAGE, with the Kotlin 2.4.10 compiler and TestNG, without Gradle:
- RED and 3 of 3 mutants of A1: the test fails on an assertion, and the unchanged control passes.
- The flow ran with the functions of the driver on a simulated app, without the rows form-question and form-kept: each row was Met, with and without a keyboard on the screen. Five wrong versions of that app each failed it.
Without a run on file: the question before Back (R7, R8, A7, its rows and its mutants), R9 with its button, and lint. The report of the drafter says that the two new tests fail in the RED form and that 8 of 8 mutants fail, but the files hold only the runs above. So the lane takes RED and all eight mutants itself.

## Size estimate
The prototype changes 89 lines by `git diff --numstat`, added/deleted.
- Main source, 73: `BackupEntryForm.kt` 46/0, `BackupTexts.kt` 13/0, `BackupScreen.kt` 10/1, `BackupPassword.kt` 3/0.
- Tests, 13: `BackupTextsTest.kt` 8/0, `BackupPasswordTest.kt` 5/0.
- Skill, 3: one new line 1/0, and the Sync commit 1/1.

The flow of the lane folder has 15 added lines. They do not count here, because they are not in the candidate. They count in T5-BACKUP-RESTORE-FLOW.
The budget of 120 is the stop limit of the owner. The card file does not count. 31 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the package `feature.backup` and StoragePlacesTest pass, lint reports no error and the debug app is built.
