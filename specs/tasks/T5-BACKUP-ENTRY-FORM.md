---
id: T5-BACKUP-ENTRY-FORM
title: Back up now opens two password fields in a secure window, which hide when the app leaves the screen and are empty after the page closes
status: todo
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

## Attempt evidence
Run commit `74cb399e3868c227174b8346e18da5d72e5a6ec0`. It holds the code and the skill. Emulator Pixel_6, serial emulator-5580, API 35. Only `maple` and `mapel` were typed.

| Item | Proof | Result |
|---|---|---|
| A1 | BackupTextsTest in the DoD; mutants M1 to M4 each fail it | pass |
| A2 | Flow run `flow-2a` below, script sha256 `02a0b22a5c1b6f964f2e4ed827ef0bff620fce60382b168aed609d9270f2dda7` | exit 0, every row Met |
| A3 | Rows recents, paste and large below | each Met |
| A4 | BackupEntryForm.kt and BackupScreen.kt | for the reviewer |
| A5 | DoD on the test commit `484c19ad3` | exit 1, 34 tests, 2 failed |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7` | exit 0, lines below |
| A7 | BackupPasswordTest in the DoD; mutants M5 to M8 each fail it | pass |
| A8 | BackupScreen.kt | for the reviewer |
| A9 | StoragePlacesTest in the DoD, file unchanged | pass |

### RED (A5)
The two new tests failed on their assertion: `expected [[Enter a password, The two passwords are different]] but found [[, ]]` and `expected [[false, true, true, true]] but found [[false, false, false, false]]`. The other 32 tests passed.

### Mutants
One Gradle run on `561d87551`. The two source files and the two test files are the same on the run commit. The unchanged copies passed.
M1 problems swapped, M2 one label for both fields, M3 no sentence on recovery, M4 no sentence on the loss, M5 only the first entry, M6 only the second, M7 only with both, M8 always: each was killed by one test.

### What the first device run found
The first run, on `561d87551`, had the row form-hidden Not Met, and the row recents by hand was Not Met. Both causes are handled:
- **form-hidden: the check was wrong, the app was right.** Compose gives the plain text of a password field to a dump also while the field shows dots. So `no:maple` could not pass after the return, and `seen:maple` did not prove that an entry is visible. The new function `Drawn` takes a picture from the console of the emulator, which also shows a secure window, and reads if both entries are drawn as letters or as dots. The row now checks that both entries are still there and drawn as dots, and form-shown also checks that they are drawn as letters. Tried in both states, `Drawn` accepted the right one and refused the other.
- **recents: the app was wrong.** The overview of Android shows the page live and does not pause the activity, so a shown entry stayed readable. The form now also hides the entries when its window loses the focus. The question before Back takes the focus too, so after Cancel the entries are hidden. The row form-kept therefore expects Show in place of Hide.

### Flow run (A2)
Run `flow-2a`, 2027-01-01T14:28:04Z to 2027-01-01T14:34:15Z, driver exit 0, APK sha256 `b00f37a36ded2c27abda13bbf7eb99581b4c32f6d3dfb2cf963a6e873f90fbb7`, last line of the driver `job: 0 left`.
The script is the merged `scripts/ui-verify-backup.ps1` (sha256 `60b5b46d691b9cde5c59388949fd29e3e6bdc48d8d577a6f2748f4e099ad784e`) with 16 added lines. A comparison shows no changed and no removed line. Adb pictures of the rows with the form are black, which is the secure window.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `3365e741f3976a47c960105dc77344f462e6a0726c6355cf604b5edff015117b` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `47cebcd9bd7acd75732adcde6cedf21213c571085afd54d781aaa54f286e4653` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `5078cd9af43367eec6f67ec37d4d8bf11e7f6c6744f6622b585cc12fef0cf435` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `ebdf87f255d74f0eecefca2db4ff786dc02dda8b83b859e1311f6e621000b68a` | Met |
| form | seen:There is no password recovery, above:There is no password recovery|Backup password, above:Backup password|Repeat the password, above:Repeat the password|Show, seen:Show, no:Back up now, no:Enter a password, no:The two passwords | seen:There is no password recovery=True, above:There is no password recovery|Backup password=True, above:Backup password|Repeat the password=True, above:Repeat the password|Show=True, seen:Show=True, no:Back up now=True, no:Enter a password=True, no:The two passwords=True | form.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-shown | seen:maple, above:maple|mapel, above:Repeat the password|The two passwords are different, above:The two passwords are different|Hide, seen:Hide, no:Enter a password | seen:maple=True, above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, above:The two passwords are different|Hide=True, seen:Hide=True, no:Enter a password=True | form-shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-hidden | above:maple|mapel, above:Repeat the password|The two passwords are different, seen:Show, no:Hide | above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, seen:Show=True, no:Hide=True | form-hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-again | seen:Back up now, no:Backup password, no:maple | seen:Back up now=True, no:Backup password=True, no:maple=True | form-again.png sha256 `8f2947a7c733396f5970078cd4ea10f4b63af7324be4cf7033f6b166b34e9e88` | Met |
| form-empty | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel, no:The two passwords | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True, no:The two passwords=True | form-empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-question | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | form-question.png sha256 `69c964fd8d175f18fb1f8ae351a57bbef47e66596d73a9aab64f4144ca8fdc4e` | Met |
| form-kept | seen:maple, seen:Show, no:Hide, no:Discard | seen:maple=True, seen:Show=True, no:Hide=True, no:Discard=True | form-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-left | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True | form-left.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| interrupted | above:Last verified backup|No verified backup yet, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|No verified backup yet=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `d6f13bb9d88febeac14951e95a85f3d1593be4f0f4ca30a894f9308e4593dedf` | Met |
| large | seen:Backup, above:Last verified backup|No verified backup yet | seen:Backup=True, above:Last verified backup|No verified backup yet=True | large.png sha256 `9e8496c07d26e62f8306cae1d33ae31d508412edae4de2b62003ab133c515926` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `3c802446c5f66746f8e0fa7cf5cfb193863d8db27958989b5ea959b78cab18c8` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `360eb9b1bd52d94c044ceb1a0860e09f817efee3555d75aa2f7ac713eaab4d2d` | Met |
| video | finished file that lasts to the returned tap (262.9 s) | 273.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `41e2b33c1c8b03283c9f27853387a067a245e6b3f75dc03804ce8709af40aa09` | Met |

Checks between the rows, in their order:
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the two entries are drawn as letters, 44 and 44 px high, drawn-letters.png sha256 12655aa9a01ac1faf2f598ec4b3c7e283893b3e3e9d4deacfc5f3ace37142136
- the two entries are drawn as dots, 9 and 9 px high, drawn-dots.png sha256 22b80b02d75df37153ffbd067a56ca9f94b2e7a7ddb6706a22a9a2ba0036bae1
- secure windows of the app: 0 of 1
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 0 of 1

### Rows by hand (A3)
Same APK, with the window of the emulator. The font scale was 1.0 before the first row and 1.0 after the last. Nothing was saved in the app.

| Row | Observed | Capture of the window | Result |
|---|---|---|---|
| recents | With `maple` shown, the overview was opened. Its card shows five dots and Show. After Home and the overview again, the card is blank | hand-2a/recents.png sha256 `971139422296cd451153e9bab77a52d090367a8b745a7cb2cd1d948f09dadd56`; hand-2a/recents-after-home.png sha256 `7910d5d2782e9626df86b45d8b8458a2bc8b5d15efce8c5688359c806118b202` | Met |
| paste | `maple` was copied in the field Address and pasted into both fields with the menu. After Show both are drawn as letters. A long press on each entry offers Paste and Read aloud, and no Copy or Cut | hand-2a/paste-shown.png sha256 `965487df21de45ac38031eb1420e3c5521fbed7a3174fb30321f044c07e0a8e2`; hand-2a/paste-long-press-0.png sha256 `bfcd91153acc646287394ff7dae0e6a52277dec757ba6986b8d735408a6a77a4`; hand-2a/paste-long-press-1.png sha256 `2f6c7fbc406d3757fe40a779f9aba8af96179be3d6c565b1dab105dec8a57ab0` | Met |
| large | Font scale 2.0 with the keyboard open. The page scrolls to both fields, to the problem and to Show. Each is whole | hand-2b/large-second.png sha256 `ce0992fd5570747b1bf2218fd594b290e2b068fe512472534d92996ff7c45f61`; hand-2b/large-show.png sha256 `a2b8c92ec4982b1f5f5eba6c99b0346aca64b0e26274776f985e62cdd2e4aa68`; hand-2b/large-shown-second.png sha256 `4b091f01838059603f3405141c56a5d643134fa4a56de7237cf74516fcb23a76` | Met |

### Selftest (A6)
- `[GATE-RESULT] 1 PASS 220.1s`
- `[GATE-RESULT] 7 PASS 56.3s`
- `[SELFTEST-ONLY-PASS] gates=1,7`
- `exit 0 74cb399e3868c227174b8346e18da5d72e5a6ec0 2027-01-01T14:33:00Z`

### Seen on the emulator and not part of this card
- An accessibility service that the user turned on can read an entry also while it is hidden, because Compose gives it the text. Compose marks the field as a password.
- The menu of a long press also offers Read aloud, and for a hidden entry Translate. No run shows what a tap gives to the app behind them.
