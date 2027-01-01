---
id: T5-BACKUP-PAGE
title: In a debug build, Settings opens the page Backup with the last verified backup, the latest attempt and what a backup holds
status: todo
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

## Attempt evidence
The RED commit is `92fb11baf`. The app code is in `366a422ec`. `f352dde66` changes only the flow and its skill. `953f2c802` merges master: its APK is byte-identical to the one of `366a422ec`. Parts 1 to 8 ran on it.
`bc078fd3d` and `1cb50f6ca` repair the finding of R3 decision 1 in the flow and its skill. `1cb50f6ca` is the run commit of the backup flow and of the full selftest. Each commit after it changes only this card and the Sync commit of verify-backup.
The size is 112 changed lines by `git diff --numstat` against master `da4f57865`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `FieldLedgerNavigationBarTest` in the `dod_command` on `953f2c802`: exit 0, 44 tests in 12 classes, 0 failed, 0 skipped | pass |
| A2 | `AppHost.kt` reads `FLAG_DEBUGGABLE` of `applicationInfo`. Only `settingsPages` names the row | pass |
| A3 | Run `flow-3a` below: the rows settings, backup, negative, left-backup and video | exit 0, every row Met |
| A4 | Run `flow-3a` below: the rows interrupted, large, large-end and returned. The pictures were looked at | Met |
| A5 | Parts 1 to 8 below, on the same APK. They stay valid after the repair, see below | each exit 0, every row Met |
| A6 | `BackupScreen.kt`: the keys of `LaunchedEffect` are `tries` and `shown.phase == null`. `liveRegion` stands on the first line of Latest attempt. Try again runs `tries++` | pass |
| A7 | The six sections and the Coverage of the skill. The flow copies the files and reads the font scale before its first change. Run `probe-1a` and the nine cases of the fake device below show the `finally` | pass |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on `1cb50f6ca` | exit 0, see below |
| A9 | The `dod_command` on `30798c107`, the RED commit with master merged: exit 1, 44 tests, 2 failed | RED |

The two failures of A9, each on its assertion:
- `Settings opens the page Backup without a bar, and only in a debug build`, the new test: `expected [Backup] but found []`.
- `the root pages and the page of a property show the bar, and Add property and the skeleton page do not`, an older test: the stub shows the bar, so its list also holds `BACKUP_SETTINGS`. Section Drafting evidence of this card names this failure, under RED. The test passes again with the page.

Guard sweep of `settingsPages` and of the page, one Gradle run with a green control. The first four are the field hygiene.

| Changed form | `FieldLedgerNavigationBarTest` |
|---|---|
| A release shows the row | fails |
| Only a release shows the row | fails |
| The page shows the navigation bar | fails |
| The page has the title of another page | fails |
| The two rows stand in the other order | fails |

The guards in the composables have no unit test: the flag in `AppHost.kt`, and the condition of Try again in `BackupScreen.kt`. The rows settings and backup show the first one for a debug build. No device run shows the second one.

What the lane changed in the prototype of the flow:
- A copy of the files that fails half way leaves no folder `kept`. The comparison at the end sees upper and lower case.
- The row large-end was Met in the first run `flow-1a` although the edge of the page cut the last line, and the page had not scrolled. The dump gives such a text a smaller height, and `seen` takes it. The flow now scrolls until the line has the height of another text of one line. In `flow-2a` and `flow-3a` the page scrolled, and the line is whole.
In `large` the edge of the page cuts the last line, because the page scrolls. `large-end` shows it whole.

Repair of R3 decision 1, F1. The flow put the files of the app back although the app could still run. `Halt` now stops the app and then reads that no process of it is left. Four places wait for it: before the first change, before each start that changes a file, before the files go back, and before the comparison and the end of `kept`. Without that answer the flow changes no file, keeps `kept` and ends with an error. It puts the font scale back in every case.

`fake.ps1` of the lane runs the flow script on a fake device, without adb. In it a running app goes on writing its files. Flow before the repair: 6 of the 9 cases fail. Flow of `1cb50f6ca`:

| Case | Observed | Result |
|---|---|---|
| No fault | No error. Files and font scale as before, no `kept` | pass |
| An error in the middle | That error. Files and font scale as before, no `kept` | pass |
| The stop fails once at the end | The second try puts the files back. No error | pass |
| The stop fails each time at the end | Error. No file changed, `kept` whole, font scale as before | pass, failed before the repair |
| The stop reports success, and the app still runs at the end | the same | pass, failed before the repair |
| The same after an error in the middle | the same | pass, failed before the repair |
| The app still runs before the second start | the same | pass, failed before the repair |
| The app still runs before the first change | Error. No change and no `kept` | pass, failed before the repair |
| No attempt before, and at the end the app still runs but wrote nothing yet | Error. `kept` stays | pass, failed before the repair |

Guard sweep of the repair, with the unchanged flow as the green control:

| Guard taken away | Failed cases of 9 |
|---|---|
| The look at the process after the stop | 5 |
| The stop before the first change | 1 |
| The stop before a start that changes a file | 7 |
| The stop before the files go back | 8 |
| The stop before the comparison and the end of `kept` | 1 |
| The second try | 1 |

Parts 1 to 8 stay valid for the repaired candidate. Both commands below end with exit 0 and print nothing:
- `git diff --quiet 953f2c802 1cb50f6ca -- android data configs`
- `git diff --quiet 953f2c802 1cb50f6ca -- scripts/ui-verify-android.ps1 scripts/ui-verify-main-screen.ps1`

Lane probe `probe-1a`, on the same APK. It ran the flow of `366a422ec` with a font scale of 1.15 and a stored attempt of another kind:

| Case | Observed | Result |
|---|---|---|
| An error in the middle, at font scale 2 | The flow stops with that error. The files, their modes and the font scale are as before, `kept` is gone, and the app does not run | Met |
| A file that cannot be read | The flow stops before its first change. No `kept` stays | Met |
| A folder `kept` of an earlier run | The flow stops before its first change. `kept` is as it was | Met |
The driver ended with exit 2. In the last two cases the probe also compared the mode of one file, which the probe itself had changed. The hashes and the font scale are equal. At its end the first state was back.

`:app:lintDebug` ends with exit 0 on `953f2c802`.
The full selftest ran on `1cb50f6ca` from 12:31:03Z to 13:08:42Z on 2027-01-01, with TEMP on C:, exit 0. Its result lines:
- `9j [SKILL-CONTRACT] OK (28 skills parse, declare name+description, match their directory or a declared exemption, and equal the trigger-layer index row)`
- `[SELFTEST-PARALLEL]`: the 5 shards ended with exit 0, and together they ran all 17 gates
- `selftest: PASS`

Not proven: a verified backup on the page, a failed read, a release build, a physical phone, a screen reader, and an API level other than 35.

Serial emulator-5580, API 35. The APK of `flow-3a` and the APK of parts 1 to 8 have the same sha256: `7caad7fb72f6883c51e8407532694189f1da6e0781488381f2b547cde0edb7e2`.

Run `flow-3a`, 2027-01-01T12:39:15Z to 2027-01-01T12:42:11Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `872a2ea0f7b28d7f3014cc1ddfb95f600b6dee231e5d236194cd18c3cea2bbbb` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `5063b8091ae4b2962a41deccceaf8b43da82d4a26a77f70fc07971ab673d54f0` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `5063b8091ae4b2962a41deccceaf8b43da82d4a26a77f70fc07971ab673d54f0` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `872a2ea0f7b28d7f3014cc1ddfb95f600b6dee231e5d236194cd18c3cea2bbbb` | Met |
| interrupted | above:Last verified backup|No verified backup yet, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|No verified backup yet=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `2aeeb66bb176ac270eba968458231ea7e6d50094f53bdfe82460c321cad3997f` | Met |
| large | seen:Backup, above:Last verified backup|No verified backup yet | seen:Backup=True, above:Last verified backup|No verified backup yet=True | large.png sha256 `2b227dd0cb54555b431418b5944a9a55cb6bf2849e762bea37b453d6a168b3f1` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `249371a7e4107278b4125a09bacc277f91d766dc402724d57ab6e92790d36aae` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `0d13a1e23010f391a567d974ad228f7c908d24f8cc69140d0d33cc92a66043e6` | Met |
| video | finished file that lasts to the returned tap (78 s) | 84.8 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `5cded27077be751e8638cf7da1803a29be01b4cbca026fd533fa2dc9ba5b87d4` | Met |

Run `part1-1a`, 2027-01-01T11:49:06Z to 2027-01-01T11:53:25Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `5e332264bed8c73f648933aecbdfee0fae87e4d6224e4a3cef4cf0fad4824084` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `7648fb63f38622993d76b5a47476bebbea268f0494b9d5808c4d3b557b71ae43` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `b32773ca2a64f55a762871a3680df69e10b3ba76ab041cd6dc2b1f27423ed8f4` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `4048e7009508d951086e9e04e5d0b1e12a89a7dd2f9fdfb344dac54569ad9642` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `11271e6aa09a3d87ad6d22311c0b2ac2ce185e4b1e9bad8577cf19737201ab28` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `4af4f44fe7c4c813f05e8f42f8f1df3c001da718e12a2748d7da0d607051c5c1` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `11271e6aa09a3d87ad6d22311c0b2ac2ce185e4b1e9bad8577cf19737201ab28` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `f8d5772d19a4bf0ea244509619f07e47368f642425c6e2eac1e066ed563e441c` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `72dc237f0bf786b5729dc72df112cba4673a130f5f5399df3d83fc54b208ffbe` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `2a2204396b46dc7d14fd1844eb678d83b49ed651c8bf64c8476b5ad08b94a845` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `f2785d2c54815e27332e9dd9729362dc85fd98f4c1f8b6bfc5f1553134da35e6` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `7615e9c184cbe9ca1d3a041c59eff924f598a10efc884c139e010b8528a7456b` | Met |
| video | finished file that lasts to the step-3 tap (156.2 s) | 165.9 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `132f4dae4baf44d893c33a712b9b5360b61bae5375156cd7ebf1b735a0a1c1dc` | Met |

Run `part2-1a`, 2027-01-01T11:53:26Z to 2027-01-01T11:58:23Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `d96e596f4de4661977489cef8a7433e67438ee64aa910925995d8d30f0c3149d` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `43d3e8a9443a0478bd0fc34ee2333bbb32c831ad82ea07bad685795d508412f7` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `9fdc79e409d89839b4daf19785a9c6c66869d3d0f4c82d8b10ea977d31a04619` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `9c234443fe1795a334f1bea1e71626a152ea4b3e8b5e37ea25917b50d0ad6a01` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `028c5b59f13cbcfd171079b4df01c50ebd5e879fd8ea1e6477ea007df65373d4` | Met |
| large | seen:1 Rimu Road 348679125, seen:Cancel, seen:Save property | seen:1 Rimu Road 348679125=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `c325a144047c3c8694ef999bf69fc7d9aef5873e2121623c74c07bc6133cf1eb` | Met |
| saved | once:1 Rimu Road 348679125, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348679125=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `1929c1b96d902dee5eb9abb123ab1a6e9d13badea0c7e3cd4b1b94d57dc4ce04` | Met |
| hub | above:Property|1 Rimu Road 348679125, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348679125=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `7c7b62e585223b20d517bd3e0359ff6ba5a442e40f3e924f029fb84189717e84` | Met |
| list | seen:1 Rimu Road 348679125, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348679125=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `15689df46a2af59dc854f88fe9c005821a16d4aee1a2b703c4bf81c1610168d9` | Met |
| schedule-row | seen:1 Rimu Road 348679125, no:Not available in this version, no:Open property | seen:1 Rimu Road 348679125=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `41a477bf3725b963e7dbd225c3824d088fb61b74ad83063e727e8fa37cbf5754` | Met |
| opened | above:Property|1 Rimu Road 348679125, seen:Property, seen:1 Rimu Road 348679125, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348679125=True, seen:Property=True, seen:1 Rimu Road 348679125=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `6e8f75773e1349b88301a30f7a57ef99bbfcc56290cdd9f661e9de363f3ec948` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `238f6226cb2f832793c2d4e66f8b6fc470460118a58b67bd02eb541eaec48739` | Met |
| video | finished file that lasts to the returned tap (172.7 s) | 177.6 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `1f5a0d19cc7fb34ba967c4563088164ec9d035abc18fdb0f109ff033c626ca66` | Met |

Run `part3-1a`, 2027-01-01T11:58:23Z to 2027-01-01T12:02:47Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348678858, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 2, 2027, above:January 2, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348678858=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 2, 2027=True, above:January 2, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `d203791e395a0f3094e4f0da3588f1743c6e8291197d4aac025ec9ea4b87d7ae` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `58d56e2a6116a9ea9acbcf42f3355542255c4050b824bf227ed41858e2023490` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `ddafc4aa89deae3eb2da15e84b5b15f15750780732c49d3c8b19fffda6dd1048` | Met |
| draft | above:Property|1 Rimu Road 348678858, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348678858=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `ce28f674a459abfc732a6aa9a6a3b8978a7c7318b66ba2508073f82c5d817c5e` | Met |
| list | seen:1 Rimu Road 348678858, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348678858=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `ec16f8a1b81d84d7824254851479b766f9e82bdbf222698c5b74560bc367f670` | Met |
| video | finished file that lasts to the list tap (147.1 s) | 176.3 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `be6d930111f879af965ec9ab8ebf98896d9968779d7b63cfb3d00acc9bb9044e` | Met |

Run `part4-1a`, 2027-01-01T12:02:47Z to 2027-01-01T12:06:09Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `7ab28762aa01817b67ac8a5896657f8affda07adc29bc9df36516374d51d9eea` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `8de6ac598ab5934223b0948cc961266f1dc8d7675cfbf860813ea6b6eae369f0` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `609d6938d187f5c56c4ba38a0fb997cfd17fe2d1c8141868a3a18dc1408d74df` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `861adfd66741e05239d271deeb703e931cc12c96da6a14d967c9a66fa44f86ee` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `93acc2e5fa731ede90c5bba9f5de72a8897966de45f531a44d619e6c62a3ca7a` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `fbf886ef7892a9dbced796d5d40c38ef6f19a991c35f5f7bdae4eda6a4a0f6aa` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `e7e95a22bf57ad1acaf357b667dda8e113bb1b8e81486180dca4c59517086568` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `4df1c753980bab31707948f90dd08a1ef8bd8607bfbe1aa1923b4f2d3c80bcac` | Met |
| left | above:Property|1 Rimu Road 348678858, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348678858=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `c3aed64e71eb7d2232e492ff251d05c812f75b4223050c78e0fdc352cfb6a947` | Met |
| video | finished file that lasts to the left tap (125.9 s) | 130.4 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `f9fc20011549cbc9a4f259381d923b8768ae5963f55bf7c394c688b8b0cd4283` | Met |

Run `part5-1a`, 2027-01-01T12:06:09Z to 2027-01-01T12:09:33Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `6cb6ad6581014ca2dda1325aecc74c5af5262b9c10b99919d19469d715da951e` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `42d25ac3a035d3e5cef5596690a4a4a30f782c1c15a7f04016650c56bd9f98e9` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `c17889b509989104a49ea68f06af19adbffd153f19bb30757aa7c0f8090b3925` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `eb07217d069edb0ae2598c3ef71643b6160dfeca58abaea35b81741a5c553815` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `ffac46702f9e78f50c191f84f3829cfcdf11640e37fab91a32a37fb14748682b` | Met |
| end | above:Property|1 Rimu Road 348678858, seen:Continue inspection | above:Property|1 Rimu Road 348678858=True, seen:Continue inspection=True | end.png sha256 `487908aa090881efffbd24e859f072a2149666f3d97b9c7ce1e42697fb252b3c` | Met |
| video | finished file that lasts to the end tap (124.7 s) | 133.2 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `8009c5d3e79dcd8421716ddd3465066daa3911cf1266a96908878f58742d7d3d` | Met |

Run `part6-1a`, 2027-01-01T12:09:33Z to 2027-01-01T12:13:28Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `e9a3b7dcd9be0053aef5142faf5e92a0627fee95fd7801865d5584d50c15bf41` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `28e72160932525bc8f6c6b9f52e9ba9c4874e57779d98f48cb46d5046a21a201` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `b660675b5431dfbf6e702d6c05af92cfefdda27c00262639c8f8d30e47a4a6e7` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `a296d5cd626096fe32b839e63ec718b449bad84f9685640bca4c9fb42bda6d39` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `34f54de04f1fa38c80414e9c43a810cf97b681bd053f186644a97985eb4c2145` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `7bcca8db174524794a7fb2380e78c7fd333dcd7ee8734442284ef25674f90fbb` | Met |
| left | above:Property|1 Rimu Road 348678858, seen:Continue inspection | above:Property|1 Rimu Road 348678858=True, seen:Continue inspection=True | left.png sha256 `77b58e26b2f510fcdfa326cae63d787c332aebf01639f38a3534ecfe10f05761` | Met |
| video | finished file that lasts to the left tap (164.2 s) | 173.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `c7c4ca527632b6155aa090f1c5f0d38414f834fb2dff72c24cde4231b280e2e8` | Met |

Run `part7-1a`, 2027-01-01T12:13:28Z to 2027-01-01T12:19:24Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `879312bdaab31f16f2b734c58b36578ccf779a7e182f8b0c0423690475d2e433` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `51ede34ab8414609a0e51a098e73678d7e653e911b79ca6afdc23127171f60ed` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `879312bdaab31f16f2b734c58b36578ccf779a7e182f8b0c0423690475d2e433` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `6aade2ef58e762b9fb3a8d90f6f4dfbd421dc39f5b5e5263d2eba05ee7bda827` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `b1a74b4ea3be0b5bf1aa235df0ed8ee37c30f2d92f3326c3843c4a84e5daf658` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `fbf35b54225cd79528d10b5a60782ce636cce0350ab8644128bc2ae411257bb0` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `346fddbde2a51037bd16dc9e7eb9baf93a79c5e6b4229c728c7903b48d864381` | Met |
| left | above:Property|1 Rimu Road 348678858, seen:Continue inspection | above:Property|1 Rimu Road 348678858=True, seen:Continue inspection=True | left.png sha256 `31dfc521ac24dcd1cc6fb7cac477e7b02bca6a7c7e2e2e5ce829c311b83f67ee` | Met |
| video | finished file that lasts to the left tap (280.2 s) | 288.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `1ed0836d7a8d8763c133e9a2a52cc1cc02dac75926636e072a320af2d1a239fe` | Met |

Run `part8-1a`, 2027-01-01T12:19:24Z to 2027-01-01T12:23:56Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `00936bae1da698823a246fcbc6e4d72d15e5f87d18c5b4fefe904cc52bfbbb39` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348678858 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348678858 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `c4c38f79198bc442a284fc94ecc601d2f2922d4b362f4e1b7668a0818732a16c` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `79eb39db205c5bb065726dc440e3e2a5028d6bc1d846a0be83144ddbaf1a61e4` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `8eb27a795def45d4ee0e504f6bf655f90a33cebe8fd5b06c0bcd950043e52102` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `dc17964a887ae785de7c6bda1310d1ad4efee08a6f3e8239a522fed841b8f539` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `b994eb0abc9194a6e943f2db768006fbb12038c3b1d09a366921608fcc049146` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `1c90265fa7fb5f8e98c748f2f35990961f6293b83c1b50740f82648b3b8bd60e` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348678858, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348678858=True, no:Report ready=True | open.png sha256 `e2b2b2030549feaa4b980852216e32387e4021b16d29c22a38cb743eebab92d5` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `09d826235af0d7bfd88902aa66f62603d54be29360b95a1b4f29cf7e2d067bcb` | Met |
| property | seen:1 Rimu Road 348678858, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348678858=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `3bc7c6625b9bb3b68dab7dfd67ac6d95ef95b16d2d74f74bc86256a54d063115` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `7c4ea5fb97bc7e39e4cdb5cad2d4367692a4811c4638adda50a4f7506a9962b1` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `99980a42ea7bf7e76ac20aceeb6ab83fe941d3e3494f55531ba442096dc2879f` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `f2151535bbe7ff2b24122acfac8066d2dffe599767553bde3333db63fa105958` | Met |
| video | finished file that lasts to the closed tap (194.5 s) | 203.5 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `c771fdbc09c91cd33d253d530dac7d49ba46f161ed1e14d3319e534c66752078` | Met |
