---
name: verify-backup
description: Project verify skill for the page Backup of the Android app (feature/backup), driven on an emulator from the row on Settings. Use when a card changes a covered file or asks for ui-verify on that page.
---
# verify-backup

## Coverage
Under `android/app/src/main/kotlin/nz/myinspection/app/feature/backup/`: every file. Under `scripts/`: `ui-verify-backup.ps1`, the flow.
`AppHost.kt` and `AppNavigation.kt`, which open the page, and the driver `scripts/ui-verify-android.ps1` stay under verify-main-screen.

Sync commit: `74cb399e3868c227174b8346e18da5d72e5a6ec0`

## Launch, Drive and Cleanup
As verify-main-screen, each under its name: the build command, a new `$out` outside every worktree, exit codes, checks, `Negative`, `Mark`, the device rules and the job. The driver boots the emulator itself.
Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-backup.ps1` with a limit of at least 10 min.
Before its first change the flow stops the app, waits until no process of it is left, copies the folder `shared_prefs` of the app to its folder `kept`, and reads the font scale. At the end, also after a failure, it does the same, puts the files back, compares them and the font scale with the first state, and deletes `kept`. It puts the font scale back in every case. It stops with an error if one differs, if the app still runs, in which case it changes no file, or if `kept` is there at the start. Then put back by hand what the error names. For the files, when `pidof nz.myinspection.app` prints nothing: `run-as nz.myinspection.app sh -c 'rm -rf shared_prefs && cp -a kept/* . && rm -r kept'`.

## Flows
One run through the real navigation of the app. Only a debug build has the row Backup.
- Delete the record of the latest attempt, start the app, open Settings and then Backup, and go Back with the system key. The rows `settings`, `backup` and `left-backup` assert each state. `negative` asserts the latest attempt above the last verified backup and must fail.
- Write the record of an interrupted attempt, start the app, open Backup, set the font scale to 2, scroll until the last line has its full height, and go Back. The rows `interrupted`, `large`, `large-end` and `returned` assert each state. End state: Settings at font scale 2, and after the cleanup the app is stopped.
Look at each picture as well: the dump lists nodes that another view covers, and it does not show that a text is cut.

## Not covered
A verified backup, the phases of a run, a failed read, what TalkBack announces, a release build, API levels other than 35, and a physical phone.
Of the password form: the rows `form`, `form-shown`, `form-hidden`, `form-again`, `form-empty`, `form-question`, `form-kept` and `form-left` wait for T5-BACKUP-RESTORE-FLOW. Until then one run of them is in the Attempt evidence of `specs/tasks/T5-BACKUP-ENTRY-FORM.md` at the squash merge commit of that card; the closing commit removes that section. No card plans a row for the form in the overview of the apps, a paste into it, or the form at font scale 2; that card did these by hand.
