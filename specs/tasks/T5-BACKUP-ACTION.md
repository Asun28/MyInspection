---
id: T5-BACKUP-ACTION
title: In a debug build, the user chooses a destination, and the page shows the phases of the backup and its result with one next step
status: todo
depends_on: [T5-BACKUP-ENTRY-FORM, T5-BACKUP-DESTINATION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupDestination.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupEntryForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupDestinationTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupHealthTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T5-BACKUP-ACTION.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'backupRun\\|BackupRun(\\|CreateDocument\\|takePersistableUriPermission' -- android/app/src on 7a260afc5: no page calls BackupRun.start, only the probe of T5-BACKUP-FIRST-FILE will. SkeletonScreen has the one picker for a new document. Only the debug class SafProbe keeps the right to an address."
requirements:
  - R1. WHEN the user taps Choose destination with two equal entries, the app shall open the picker of Android for one new document, with the file name of T5-BACKUP-DESTINATION.
  - R2. IF an entry is missing or the entries differ, THEN the page shall say so below that field and open no picker.
  - R3. WHEN the picker gives a document, the app shall start one backup in it and close the form. The backup shall go on when the user leaves the page or the app.
  - R4. IF no backup starts, THEN the page shall show the reason of T5-BACKUP-DESTINATION, name the new file, and keep the form open.
  - R5. WHILE a backup runs, the page shall show its phase and no action for a backup. After its end it shall show the result and one such action, which is the recovery of BackupTexts after a failure. The button Try again of T5-BACKUP-PAGE, which reads the last backup again after a failed read, is no action for a backup and stays as that card has it.
  - R6. WHEN the user closes the picker without a document, both entries shall stay, hidden.
  - R7. IF Android has no app that makes a new file, THEN the page shall say so and stay open with both entries.
forbid:
  - A delete or a rename of a document by the app
  - A start of a second backup, a cancel, or a start without a tap of the user
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The evidence with a USB drive, a cloud provider, a full drive and a removed access: T5-BACKUP-DEVICE-ROUND"
  - "The row Backup in a release: T5-BACKUP-IN-RELEASE"
  - "The folder of an automatic backup: T5-BACKUP-IO"
acceptance:
  - "A1 [R5] BackupHealthTest, the page has one action for a backup, and none while a backup runs (dod)."
  - "A2 [R3] StoragePlacesTest: BackupDestinationKt keeps the right to the chosen document, and no other new class keeps data (dod)."
  - "A3 [R1][R2][R3][R5] Attempt evidence holds part 1 of the flow on the candidate APK: exit 0, every row Met, with the new rows form-asked and verified (reviewer-verified against the diff)."
  - "A4 [R3][R4][R6][R7] Attempt evidence holds the rows of section Device check, each Met (reviewer-verified against the diff)."
  - "A5 [R3][R4] The page starts a backup only through startBackup, with the document of the answer. The read of its name runs off the main thread (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the constant CHOOSE, an action of BackupHealth that is always null, and NO_PICKER with an empty text. The tests of A1 and A7 fail on an assertion, and StoragePlacesTest fails because its new line has no place in the code."
  - "A7 [R7] BackupDestinationTest, a start gives the password once, and each refusal has its reason and its text: the missing app has its own text (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" --tests "nz.myinspection.app.navigation.*" :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the command passes and the debug app is built. The DoD drives no composable and no picker, A3 to A5 cover that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an action while a backup runs; the action after a failure is not its recovery; no action after a verified backup; no action before the first backup (A1); the missing app has the text of another refusal (A7)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T5-BACKUP-ACTION

## Deliverable
The first backup that a user starts, in a debug build: password, picker, phases, result. The code for the run, the texts and the refusals exists. This card connects them.

## Texts
`Choose destination`, `Back up now`, `Try again` and `Choose another folder` are texts of `context/DESIGN.md`.
One text is new: `No backup started. Android found no app that can make a new file`. It was decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner.

## Decisions
- **The password comes first, then the picker.** That is the order of `context/DESIGN.md`. The entries stay in the form while the picker is open, hidden, and the window of the form is secure.
- **The button Choose destination opens a picker for one new document.** The design names a folder picker there. The owner ruled that a manual backup writes one document (`plans/backup-page.md`, point 5).
- **The app keeps the right to the document.** The answer of a picker gives a right that can end with the activity. A backup reads its file again after the write, maybe when the user has closed the app. So the app asks Android to keep the right. A provider need not offer that, and the backup then starts all the same.
- The app does not give the right back. Android keeps 512 of them for each app and drops the oldest (`UriGrantsManagerService.java`, Android 14).
- **IF Android made the activity again while the picker was open, THEN the entries are gone.** The answer still arrives. The page opens the empty form, says that no backup started, and names the empty file.
- **IF a start is refused just after an end, THEN the page says that no backup started.** It never shows a phase for it, because only the state of the run gives a phase.
- After a failure the one button has the text of the recovery. It opens the form, because the password is gone after each run.
- **A missing picker does not end the app.** Android then throws at the launch. The page says so, and the entries stay.
- The type of the document is `application/octet-stream`. With it Android adds no other ending to the name (`FileUtils.splitFileName`).

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Run part 1 of the flow, with `-Ready 'Properties'`, on the APK of the `dod_command`, as `.claude/skills/verify-main-screen/SKILL.md` describes. Record the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture. The rows with the form are black.
3. Then do these rows by hand on the same emulator, with `-s` in each adb call and the captures outside every checkout.

| Row | Steps | Met when |
|---|---|---|
| no document | Fill the form, open the picker, go Back | The form is open, the entries are hidden, and Show brings them back. The latest attempt did not change |
| app folder | Make the folder `Android/media/nz.myinspection.app` and choose it in the picker. IF the picker does not offer it, THEN record that | The page says that no backup started and why, and names the file. The entries stay. The file has 0 bytes |
| new activity | Open the picker, set font scale 1.3 with adb, save | The page says that no backup started and asks for the password. The file has 0 bytes |
| no picker | Disable the picker of Android (`pm disable-user` for its package), fill the form and tap `Choose destination`. Enable it again | The page says that Android found no app. The app runs on, and the entries stay |
| leave | Start a backup with the test photos of the emulator, then swipe the app out of the overview at once | After a new start the page shows a verified backup with the time of this one, or an attempt that it calls interrupted. Record which one, and whether the read after the write was refused |
| again | After a verified backup, make a second one | Two files are there. The page shows the time of the second one |

After: font scale 1.0, delete the files of this check, force-stop.

The drafter ran no emulator, so the new steps of the flow are untested. The step after `Choose destination` taps the button `android:id/button1` of the picker. The lane may correct a step or a wait of the flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and the flow script only. By the exemption in `CLAUDE.md` the lane runs selftest gates 1 and 7, not the full selftest.

## Not proven
- No real provider except the storage of the emulator. T5-BACKUP-DEVICE-ROUND takes that evidence.
- That Android ends the right to a document with the activity. The row leave shows what happens with the kept right.
- A restore of this file on a device. T5-BACKUP-IN-RELEASE needs it.

## Order
After T5-BACKUP-ENTRY-FORM and T5-BACKUP-DESTINATION. It changes `AppHost.kt`, the flow, the skill and `StoragePlacesTest.kt`. So it runs beside none of T3-REPORT-PAGE, T3-REPORT-PAGE-OPEN-SHARE, T3-REPORT-PAGE-SAVE, T2-CAP2-UI-CAMERA-TAKE and T2-CAP2-UI-CAMERA-RETAKE.
The change to `AppHost.kt` is one call. The prototype lies on the draft of T3-REPORT-PAGE and uses nothing of it.

## Drafting evidence
Runs of 2026-12-29 on 858f30478 with the drafts of the backup cards before it, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A6: the tests of A1 and A7 failed on an assertion. StoragePlacesTest, run with the finished code and without the new line, failed and named the class.
- GREEN, the prototype: the tests of the package `feature.backup` that it changes and StoragePlacesTest passed.
- Mutants: 5 of 5 failed the test that the front matter names, and the unchanged control passed.
- The flow parses.
- Gradle, the `dod_command` and the tests of `platform.composition`, on this final prototype with the open backup cards before it and the draft of T3-REPORT-PAGE, on 011625095: exit code 0. 65 tests passed, and the debug app was built.

## Size estimate
A prototype changes 83 lines by `git diff --numstat`, added/deleted: `BackupScreen.kt` 26/3, `BackupDestination.kt` 12/1, `BackupEntryForm.kt` 4/2, `BackupHealth.kt` 3/0, `BackupTexts.kt` 2/0, `AppHost.kt` 2/1, `BackupDestinationTest.kt` 1/1, `BackupHealthTest.kt` 7/0, `BackupTextsTest.kt` 2/2, `StoragePlacesTest.kt` 1/0, the flow 6/3, the skill 2/2.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the command passes.
