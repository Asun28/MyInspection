---
id: T5-BACKUP-PAGE
title: In a debug build, Settings opens the page Backup with the last verified backup, the latest attempt and what a backup holds
status: todo
depends_on: [T5-BACKUP-COMPOSITION, T5-BACKUP-PAGE-FACTS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T5-BACKUP-PAGE.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'BACKUP_SETTINGS\\|SETTINGS_ROOT\\|QUALITY_SETTINGS' on 858f30478: BACKUP_SETTINGS stands only in context/DESIGN.md and in plans and cards. AppHost.kt gives Settings its one row, FieldLedgerNavigationBarTest reads the title of the quality page, and part 1 of the flow opens it. No code of the app asks whether it is a debug build."
requirements:
  - R1. WHILE the app is a debug build, Settings shall show the row Backup above Photo quality. In a release build it shall show no such row.
  - R2. WHEN the user taps the row, the app shall open the page Backup without the navigation bar, and Back shall return to Settings.
  - R3. The page shall always show the two rows Last verified backup and Latest attempt with the lines of BackupHealth, and what a backup holds and leaves out.
  - R4. WHEN a backup starts or ends, the page shall read the last verified backup again and shall keep the old lines until the answer.
  - R5. WHEN the first line of the latest attempt changes, Android shall announce it politely, and not each byte.
  - R6. IF the read fails, THEN the page shall offer Try again for that read.
forbid:
  - A start of a backup, a password field or a file picker
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The row Backup in a release: T5-BACKUP-IN-RELEASE, after a restore works in the app"
  - "Set up backup, Back up now and the recovery buttons: the cards Password form and Action of the plan"
  - "The older backup that holds archived photos: the card of its query in plans/backup-restore.md"
  - "The other rows of Settings, their icons and their trailing sign"
acceptance:
  - "A1 [R1][R2] FieldLedgerNavigationBarTest, Settings opens the page Backup without a bar, and only in a debug build (dod)."
  - "A2 [R1] AppHost asks FLAG_DEBUGGABLE of the installed app, and only settingsPages decides on the row (reviewer-verified against the diff)."
  - "A3 [R2][R3] Attempt evidence holds part 1 of the flow on the candidate APK: exit 0, every row Met, with the new rows backup and left-backup (reviewer-verified against the diff)."
  - "A4 [R3] Attempt evidence holds the rows of section Device check, each Met (reviewer-verified against the diff)."
  - "A5 [R4][R5][R6] The read has the keys tries and whether a phase is there. Only the first line of the latest attempt is a live region. Try again counts tries up (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, the page BACKUP_SETTINGS with an empty title and the navigation bar, and a settingsPages that never names it. The new test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.feature.backup.*" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of both packages pass and the debug app is built. The DoD drives no composable, A3 to A5 cover that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - a release shows the row; only a release shows the row; the page shows the navigation bar; the page has the title of another page
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T5-BACKUP-PAGE

## Before the start
The new texts of the table were decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner.

## Deliverable
The page `BACKUP_SETTINGS` of `context/DESIGN.md`, for a debug build. It shows facts and starts nothing.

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
- **The state NOT_CONFIGURED is not in this card.** The design has it with `Set up backup`. A manual backup keeps no folder and no password, so this debug page says `No verified backup yet`, as the state READY does. The owner decides on that state before T5-BACKUP-IN-RELEASE.
- The design puts `Choose destination` with a folder picker on this page. The owner ruled that a manual backup writes one document (point 5). So this row waits for the automatic backup.
- The page shows no byte count. The design asks for the phase.

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Run part 1 of the flow, with `-Ready 'Properties'`, on the APK of the `dod_command`, as `.claude/skills/verify-main-screen/SKILL.md` describes. Record the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.
3. Then do these rows by hand on the same emulator, with `-s` in each adb call and the captures outside every checkout.

| Row | Steps | Met when |
|---|---|---|
| interrupted | Force-stop the app. Write `shared_prefs/latest_backup_attempt.xml` with `run-as`: the strings `started_at_ms` 1798531500000, `document_name` a.mibk, `outcome` INTERRUPTED, `unfinished` true and `files_stay` false. Open the page | Latest attempt shows `The backup was interrupted`, its start in the time zone of the device, and the text of the unfinished file with `a.mibk`. The other row stays `No verified backup yet` |
| large | The same page at font scale 2.0 | The page scrolls to `Backups are encrypted`, and no text is cut |

After: font scale 1.0, force-stop, and delete that one file.

The drafter ran no emulator, so the changed rows of the flow are untested. The lane may correct a step or a wait of the flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and the flow script only. By the exemption in `CLAUDE.md` the lane runs selftest gates 1 and 7, not the full selftest.

## Not proven
- No row with a verified backup on a device. The tests of BackupHealth show its lines. The card Action makes one.
- No release build ran. A1 and A2 show the rule.

## Order
After T5-BACKUP-COMPOSITION and T5-BACKUP-PAGE-FACTS. It changes `AppHost.kt`, `AppNavigation.kt`, the flow and the skill. So it runs beside none of T3-REPORT-PAGE, T3-REPORT-PAGE-OPEN-SHARE, T3-REPORT-PAGE-SAVE, T2-CAP2-UI-CAMERA-TAKE and T2-CAP2-UI-CAMERA-RETAKE, in either order.
The prototype lies on the draft of T3-REPORT-PAGE and uses nothing of it.

## Drafting evidence
Runs of 2026-12-29 on 858f30478 with the drafts of the cards before it, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A6: the new test failed on an assertion. The older test of the root pages failed too, because the stub shows the bar.
- GREEN, the prototype: the 13 tests of the package `navigation` passed.
- Mutants: 4 of 4 failed A1, and the unchanged control passed.
- The flow parses, and the 7 cases of `scripts/ui-verify-main-screen-checks.ps1` pass.
- Gradle, one run on the prototypes of all backup cards up to T5-BACKUP-PAGE and the draft of T3-REPORT-PAGE, on 858f30478: exit code 0. 85 tests of the app and 4 of core passed, and the debug app was built.

## Size estimate
A prototype changes 70 lines by `git diff --numstat`, added/deleted: `BackupScreen.kt` 33/0, `BackupTexts.kt` 6/0, `AppHost.kt` 6/4, `AppNavigation.kt` 4/0, `FieldLedgerNavigationBarTest.kt` 7/0, the flow 3/1, the skill 3/3.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of both packages passes.
