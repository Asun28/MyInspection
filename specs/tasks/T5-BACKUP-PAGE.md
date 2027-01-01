---
id: T5-BACKUP-PAGE
title: In a debug build, Settings opens the page Backup with the last verified backup, the latest attempt and what a backup holds
status: merged
depends_on: [T5-BACKUP-COMPOSITION, T5-BACKUP-PAGE-FACTS, T3-REPORT-PAGE-OPEN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-backup.ps1
  - .claude/skills/verify-backup/SKILL.md
  - docs/DELIVERY-CHAINS.md
  - specs/tasks/T5-BACKUP-PAGE.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'BACKUP_SETTINGS\\|SETTINGS_ROOT\\|QUALITY_SETTINGS' on bda6c96f6: BACKUP_SETTINGS stands only in context/DESIGN.md, docs/UI-UX-ELEMENTS.md, plans and cards. AppHost.kt gives Settings its one row, FieldLedgerNavigationBarTest reads the title of the quality page, and part 1 of the main-screen flow opens it. No code of the app asks whether it is a debug build. git grep -n 'verify-backup': no hit. Selftest gate 9j compares the folders of .claude/skills with the list in docs/DELIVERY-CHAINS.md."
requirements:
  - R1. WHILE the app is a debug build, Settings shall show the row Backup above Photo quality. In a release build it shall show no such row.
  - R2. WHEN the user taps the row, the app shall open the page Backup without the navigation bar, and Back shall return to Settings.
  - R3. The page shall always show the two rows Last verified backup and Latest attempt with the lines of BackupHealth, and what a backup holds and leaves out.
  - R4. WHEN a backup starts or ends, the page shall read the last verified backup again and shall keep the old lines until the answer.
  - R5. WHEN the first line of the latest attempt changes, Android shall announce it politely, and not each byte.
  - R6. IF the read fails, THEN the page shall offer Try again for that read.
  - R7. The skill verify-backup shall drive the page with a flow of its own, from the row on Settings to the page and Back, through the navigation of the app. docs/DELIVERY-CHAINS.md shall name the skill.
  - R8. AppHost shall give the feature Backup its two services in one entry. All other wiring shall be in feature/backup.
  - R9. WHEN the flow ends, also with an error, it shall leave the preference files of the app and the font scale as they were before its first change. IF one differs, THEN the flow shall stop with an error.
forbid:
  - A start of a backup, a password field or a file picker
  - A change to scripts/ui-verify-main-screen.ps1, to scripts/ui-verify-android.ps1 or to another skill, except the Sync commit that doc_sync names
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The row Backup in a release: T5-BACKUP-IN-RELEASE, after a restore works in the app"
  - "Set up backup, Back up now and the recovery buttons: the cards Password form and Action of the plan"
  - "The older backup that holds archived photos: the card of its query in plans/backup-restore.md"
  - "The other rows of Settings, their icons and their trailing sign"
  - "The password form and the action in the flow: T5-BACKUP-ENTRY-FORM and T5-BACKUP-ACTION add their rows"
acceptance:
  - "A1 [R1][R2] FieldLedgerNavigationBarTest, Settings opens the page Backup without a bar, and only in a debug build (dod)."
  - "A2 [R1] AppHost asks FLAG_DEBUGGABLE of the installed app, and only settingsPages decides on the row (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R7][R9] Attempt evidence holds one run of the backup flow on the candidate APK: exit 0, and the rows settings, backup, negative, left-backup and video Met. With exit 0 the flow found the preference files and the font scale as before (reviewer-verified against the diff)."
  - "A4 [R3][R9] The checks of the rows interrupted, large, large-end and returned are Met on the candidate APK, in the flow or by hand as section Way out allows. Attempt evidence holds them with their pictures (reviewer-verified against the diff)."
  - "A5 [R1][R2] Attempt evidence holds one run of the parts 1 to 8 of the main-screen flow on the candidate APK, each with exit 0 (reviewer-verified against the diff)."
  - "A6 [R4][R5][R6] The read has the keys tries and whether a phase is there. Only the first line of the latest attempt is a live region. Try again counts tries up (reviewer-verified against the diff)."
  - "A7 [R7][R8][R9] The skill has Coverage, Launch, Drive, Cleanup, Flows and Not covered, and its Coverage names every file of feature/backup and the flow. The flow copies the preference files and reads the font scale before its first change. In a finally, with the app stopped, it puts back each one also when the other fails, and then compares. AppHost names one composable and two services of the feature (reviewer-verified against the diff)."
  - "A8 [R7] The full selftest passes on the candidate, and gate 9j counts the new skill. Attempt evidence holds the command and the result lines."
  - "A9 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, the page BACKUP_SETTINGS with an empty title and the navigation bar, and a settingsPages that never names it. The new test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.feature.backup.*" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of both packages pass and the debug app is built. The DoD drives no composable, A3 to A6 cover that. With the test commit of A9 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - a release shows the row; only a release shows the row; the page shows the navigation bar; the page has the title of another page
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md and of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that each skill still describes the merged code.
---

# T5-BACKUP-PAGE

## Before the start
The new texts of the table were decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner.

## Deliverable
The page `BACKUP_SETTINGS` of `context/DESIGN.md`, for a debug build. It shows facts and starts nothing.
The skill `verify-backup` with its flow `scripts/ui-verify-backup.ps1`. T5-BACKUP-ENTRY-FORM and T5-BACKUP-ACTION add their rows to it, so they can run beside the cards of the report page.

## Texts
| Where | Text | Source |
|---|---|---|
| Row on Settings, title of the page | Backup | design |
| Headings | Last verified backup, Latest attempt | design |
| Heading of the content | What a backup holds | new |
| Content | Includes all app data and media | design |
| Content | Settings and report PDFs are not in the backup | new. The owner ruled that the page says it (`plans/backup-page.md`, point 7) |
| Content | Backups are encrypted | design |

## Decisions
- **Only a debug build has the row.** The owner ruled that no release shows the page before a restore works in the app (`plans/backup-page.md`, point 1). `context/DESIGN.md` has the row and says nothing about builds. So this card changes no page contract, and T5-BACKUP-IN-RELEASE removes the condition.
- The flag comes from the installed app. The build has no BuildConfig, and one flag is no reason to turn it on.
- No other row or route leads to the page.
- **One entry in `AppHost.kt`.** `BackupScreen(services.backupRun, services.backupStatus)` gets the two services, and the feature does the rest. So the two later cards change neither `AppHost.kt` nor `AppNavigation.kt`.
- **The flow is not a part of the main-screen flow.** It starts `MainActivity` and goes to the page as the user does. It uses no fixture and no debug host.
- `AppHost.kt` and `AppNavigation.kt` stay under verify-main-screen. This card changes both, so it runs the parts 1 to 8 once.
- **The flow leaves the emulator as it was.** It deletes the record of the latest attempt, writes one of an interrupted attempt, and sets the font scale. Before its first change it copies the folder `shared_prefs` of the app to the folder `kept` of the app and reads the font scale.
- At the end, also after an error, the flow stops the app, puts the folder and the font scale back, and compares both with the first state. Each command gets a second try after an error, and an error of one command stops no other one. Then the flow deletes `kept`.
- If the comparison fails, `kept` stays, and the next run stops before it changes anything. The skill says how to put the files back by hand.
- **The state NOT_CONFIGURED is not in this card.** The design has it with `Set up backup`. A manual backup keeps no folder and no password, so this debug page says `No verified backup yet`, as the state READY does. The owner decides on that state before T5-BACKUP-IN-RELEASE.
- The design puts `Choose destination` with a folder picker on this page. The owner ruled that a manual backup writes one document (point 5). So this row waits for the automatic backup.
- The page shows no byte count. The design asks for the phase.

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Commit the page, the flow, the skill and the name in `docs/DELIVERY-CHAINS.md`. This is the run commit. Build the APK with the `dod_command`.
3. Run the backup flow as `.claude/skills/verify-backup/SKILL.md` describes, with `-Ready 'Properties'`. Record the serial, the API level, the APK sha256, each output row and the exit code.
4. Look at each picture. In `large` and `large-end`, at font scale 2, no text is cut.
5. Run the parts 1 to 8 of the main-screen flow in order, as `.claude/skills/verify-main-screen/SKILL.md` describes, on the same APK. They took about 50 minutes on this computer.
6. In a later commit, set the Sync commit of verify-backup to the run commit. No covered file changes after it.
7. Run the full selftest on the candidate, `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`, about 2 hours. The exemption in `CLAUDE.md` names only the main-screen flow. Gates 1 and 7 alone are not enough here.

| Row of the backup flow | What it shows |
|---|---|
| settings | Backup stands above Photo quality, with the navigation bar |
| backup | The two rows with `No verified backup yet` and `No record of a backup attempt`, the content below, and no navigation bar |
| negative | The latest attempt above the last verified backup, which must be false |
| left-backup, returned | System Back leads to Settings with its bar, the second time at font scale 2 |
| interrupted | `The backup was interrupted`, its start in the time zone of the device, and the text of the unfinished file with `a.mibk`. The other row stays `No verified backup yet` |
| large, large-end | At font scale 2 the page scrolls to `Backups are encrypted` |

The drafter ran no emulator. The flow ran on a simulated app only. The lane may correct a step or a wait of the flow. It does not drop a row or weaken a check, except as the next section says.

## Way out
IF a review repair takes the count above 120, THEN the lane may move the rows of the interrupted attempt and of font scale 2 out of the flow and do them by hand, with the same pictures and checks as evidence. By hand the same rule holds: keep the preference files and read the font scale before the first change, put both back with the app stopped, and compare. Attempt evidence holds both states. Nothing else may go. The flow then ends with the row left-backup, which gets the `Mark`, and the skill names both under Not covered.
IF the count is still above 120, THEN the lane stops before ship and reports.

## Not proven
- No row with a verified backup on a device. The tests of BackupHealth show its lines. The card Action makes one.
- No release build ran. A1 and A2 show the rule.
- No failed read on a device. A6 reads the code of Try again.
- The commands that copy, put back and compare the files ran in a shell of the drafter's computer, not with the tools of Android. The lane looks at the first run before it relies on them.

## Order
After T5-BACKUP-COMPOSITION, T5-BACKUP-PAGE-FACTS and T3-REPORT-PAGE-OPEN, and before T3-REPORT-SHEET.
It changes `AppHost.kt` and `AppNavigation.kt`. So it runs beside none of T3-REPORT-PAGE-OPEN, T3-REPORT-SHEET, T3-REPORT-SHEET-SAVE, T3-REPORT-PAGE-ROW, T2-CAP2-UI-CAMERA-TAKE, T2-CAP2-UI-CAMERA-RETAKE and T5-RESTORE-PAGE-CHOOSE.
A card that adds a skill of its own also changes the list in `docs/DELIVERY-CHAINS.md`.
The prototype lies on the branch of T3-REPORT-PAGE-OPEN at c97d83229 and uses nothing of it.

## Drafting evidence
Runs of 2026-12-30 on bda6c96f6 with the branch of T3-REPORT-PAGE-OPEN at c97d83229, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A9: the new test failed on an assertion. The older test of the root pages failed too, because the stub shows the bar.
- GREEN, the prototype: the 13 tests of the package `navigation` passed.
- Mutants: 4 of 4 failed A1, and the unchanged control passed.
- The flow parses, and PSScriptAnalyzer finds nothing in it.
- The flow ran with the functions of the driver on a simulated app: its eight rows were Met. Five wrong versions of that app each failed it: no row Backup, the two rows in the other order, a failed read, no way back, and a page that does not scroll.
- The simulated device has real files, and the commands of the flow ran on them in a shell. The preference files and the font scale at the end were those of the start in each of these cases: an attempt before, no attempt and no font scale before, an error in the middle, an error in the first command after the copy, and one error in each command of the cleanup.
- When the command for the files or for the font scale failed each time, the other one was put back, the flow stopped with an error, and `kept` held the first files.
- Selftest gate 9 passed on the prototype. Its check 9j read 28 skills, verify-backup with them.
- Gradle, the `dod_command` on this prototype through the queue: exit code 0 after 558 s. 12 classes with 44 tests passed, none was skipped, and the debug app was built. The flow and the skill changed after that run, and no Kotlin file did.

## Size estimate
A prototype changes 110 lines by `git diff --numstat`, added/deleted: `BackupScreen.kt` 38/0, `BackupTexts.kt` 6/0, `AppHost.kt` 4/4, `AppNavigation.kt` 4/0, `FieldLedgerNavigationBarTest.kt` 7/0, the flow 20/0, the skill 25/0, `docs/DELIVERY-CHAINS.md` 1/1.

The budget of 120 is the stop limit of the owner. The card file does not count. Section Way out says what a lane may do above it.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of both packages passes.
