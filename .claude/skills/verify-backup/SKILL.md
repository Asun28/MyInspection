---
name: verify-backup
description: Project verify skill for the page Backup of the Android app (feature/backup), driven on an emulator from the row on Settings. Use when a card changes a covered file or asks for ui-verify on that page.
---
# verify-backup

## Coverage
Under `android/app/src/main/kotlin/nz/myinspection/app/feature/backup/`: every file. Under `scripts/`: `ui-verify-backup.ps1`, the flow, and `ui-verify-steps.ps1`, its steps, which verify-restore covers too. A change of a step needs each flow that calls it.
`AppHost.kt` and `AppNavigation.kt`, which open the page, and the driver `scripts/ui-verify-android.ps1` stay under verify-main-screen.

Sync commit: `59dd848ef1f0b59282598efd8a4fff3e1fc561ca`

## Launch, Drive and Cleanup
As verify-main-screen, each under its name: the build command, a new `$out` outside every worktree, exit codes, checks, `Negative`, `Mark`, the device rules and the job. The driver boots the emulator itself.
Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-backup.ps1` with a limit of at least 20 min.
Before its first change the flow stops the app, waits until no process of it is left, copies the folders `shared_prefs` and `databases` of the app to its folder `kept.part`, runs `sync`, compares the sha256 of each file, puts the mark `.whole` in the folder, gives it the name `kept`, runs `sync` again, and reads the font scale and the sha256 of each file in `Download`. At the end, also after a failure, it does the same, puts the files back, runs `sync`, compares them and the font scale with the first state, and deletes `kept` only if all are equal. In `Download` it deletes only the file with the name that the picker offered for its backup. Each other new file stays and is an error. It puts the font scale back in every case. It stops with an error if one differs, if the app still runs, in which case it changes no file, or if `kept` or `kept.part` is there at the start. Then put back by hand what the error names. After a killed run, the font scale and one new backup in `Download` can be left too. Delete that file only if its name has the time of the killed run. `kept.part` can be half a copy: never copy from it. If `kept` is not there, the files of the app are as before; delete `kept.part`. A `kept` with the file `.four` belongs to verify-restore: use the steps of that skill. A `kept` with neither file comes from an older version of the flow and can lack `databases`: copy nothing, delete nothing and report it. If `kept/.whole` is there, each step only if the one before it passed:
1. Stop the app: `am force-stop nz.myinspection.app`, until `pidof nz.myinspection.app` prints nothing.
2. Copy from `kept`: `run-as nz.myinspection.app sh -c '[ -e kept/.whole ] && rm -rf shared_prefs databases && cp -a kept/* .'`, then `sync`.
3. Compare the sha256 of each file with the one in `kept`: `run-as nz.myinspection.app sh -c 'cd kept && find * -type f -exec sha256sum {} + | (cd .. && sha256sum -c -)'` prints OK for each file and exits 0.
4. Only if all are equal: `run-as nz.myinspection.app sh -c 'mv kept kept.part && sync && rm -r kept.part'`, then `sync`. End the emulator only after that: without `sync` it can lose the files.

## Flows
One run through the real navigation of the app. Only a debug build has the row Backup.
- Delete the record of the latest attempt, start the app, open Settings and then Backup, and go Back with the system key. The rows `settings`, `backup` and `left-backup` assert each state. `negative` asserts the latest attempt above the last verified backup and must fail.
- Open the password form, show, hide and lose the entries, and answer the question of Back: `form`, `form-shown`, `form-hidden`, `form-again`, `form-empty`, `form-question`, `form-kept`, `form-left`. Then make one backup through the picker of Android: `form-asked`, `verified`. The flow also checks which windows are secure, and that the database holds one more verified backup.
- Write the record of an interrupted attempt, start the app, open Backup, set the font scale to 2, scroll until the last line has its full height, and go Back. The rows `interrupted`, `interrupted-action`, `large`, `large-keep`, `large-end`, `large-restore` and `returned` assert each state. End state: Settings at font scale 2, and after the cleanup the app is stopped.
Look at each picture as well, but those of the form are black, because its window is secure. `drawn-letters.png` and `drawn-dots.png` come from the console of the emulator and show the entries: the dump lists nodes that another view covers, and it does not show that a text is cut.

## Not covered
The phases of a run, a failed read, what TalkBack announces, a release build, API levels other than 35, and a physical phone.
Done once by hand, and no card plans a row: the form in the overview of the apps, a paste into it and the form at font scale 2 (T5-BACKUP-ENTRY-FORM); a file with content, a refused folder, no picker and a picker without a choice (T5-BACKUP-ACTION). The section Attempt evidence of each card, at its squash merge commit, holds them.
