---
name: verify-restore
description: Project verify skill for the page Restore of the Android app (feature/restore) and for a restore from the request to the text after the next start, driven on an emulator from the page Backup. Use when a card changes a covered file or asks for ui-verify on that page.
---
# verify-restore

## Coverage
Under `android/app/src/main/kotlin/nz/myinspection/app/`: every file in `feature/restore/`, and `platform/composition/RestoreComposition.kt` and `RestoreSwapTask.kt`. Under `scripts/`: `ui-verify-restore.ps1`, the flow, and `ui-verify-steps.ps1`, its steps, which verify-backup covers too. A change of a step needs each flow that calls it.
`AppHost.kt`, `AppNavigation.kt`, `MainActivity.kt` and the driver `scripts/ui-verify-android.ps1` stay under verify-main-screen, and `feature/backup/` under verify-backup.

Sync commit: `368d4af88ec24adc373f67b085a70819e6cd76d1`

## Launch, Drive and Cleanup
As verify-main-screen, each under its name: the build command, a new `$out` outside every worktree, exit codes, checks, `Negative`, `Mark`, the device rules and the job. The driver boots the emulator itself.
The app must hold a photo. IF the flow stops with `the app holds no photo`, THEN run part 3 and part 9 of the main-screen flow first.
Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-restore.ps1` with a limit of at least 30 min.
IF the app has a folder `kept` or `kept.part`, or `Download` has a file `restore-flow*`, THEN the flow stops before its first tap and its first change. Before it makes a backup, it stops the app, copies the folders `shared_prefs`, `databases`, `files` and `no_backup` of the app to `kept.part`, runs `sync`, compares the sha256 of each file, puts the mark `.four` in the folder, gives it the name `kept`, and runs `sync` again. At the end, also after a failure, it stops the app, puts the files back, runs `sync`, compares them with the first state, and deletes `kept` only if all are equal. In `Download` it deletes only `restore-flow.mibk` and the backup with the name that the picker offered. Each other new file stays. The flow ends with an error if a file of the app or a name in `Download` is not as before.
**IF the flow does not see the data that a restore must leave, THEN it puts nothing back and deletes nothing.** It saves `logcat.txt`, `no-backup.txt`, `data-wanted.txt` and `data-found.txt` in `$out`: one line for each row, with its table and the SQL literal and the bytes of each column in hex. That can be a loss of data: do only steps 1 to 3 below, and report. Do the same after a run that was killed, because a restore can have been confirmed.
**The driver opens the app before a flow can look for `kept`. So nobody starts a run, of any flow, before the copies of step 3 exist.**
`kept` is always whole. `kept.part` can be half a copy and is never a source. IF `kept` is not there, THEN put nothing back: the first files are in place, and after step 3 `kept.part` can be deleted. A `kept` with the mark `.whole` belongs to verify-backup: use the steps of that skill. A `kept` with neither mark: copy nothing back, delete nothing, and report. To put files back by hand, do each step only if the one before it passed:
1. Start the emulator without the driver: `emulator -avd Pixel_6 -no-window -no-snapshot -no-boot-anim -no-audio -port 5580`, until `adb -s emulator-5580 shell getprop sys.boot_completed` prints 1. Each adb call names this serial.
2. Stop the app: `am force-stop nz.myinspection.app`, until `pidof nz.myinspection.app` prints nothing.
3. Copy the four folders and `kept` out of the emulator, into a new folder outside every worktree: `cmd /c "adb -s emulator-5580 exec-out run-as nz.myinspection.app tar -cf - shared_prefs databases files no_backup kept > copy.tar"`. Write the sha256 of each file on the emulator to `sums.txt` there: `run-as nz.myinspection.app sh -c 'find shared_prefs databases files no_backup kept -type f -exec sha256sum {} +'`. Unpack `copy.tar` in that folder and run `sha256sum -c sums.txt` of Git Bash: it must print OK for each file, because `tar` can accept a copy that is cut. After a killed run one of the four can be missing. Copy `kept.part` in the same way if it is there.
4. Copy from `kept`: `run-as nz.myinspection.app sh -c '[ -e kept/.four ] && rm -rf shared_prefs databases files no_backup && cp -a kept/* .'`, then `sync`.
5. Compare the sha256 of each file with the one in `kept`: `run-as nz.myinspection.app sh -c 'cd kept && find * -type f -exec sha256sum {} + | (cd .. && sha256sum -c -)'` prints OK for each file and exits 0.
6. Only if all are equal: `run-as nz.myinspection.app sh -c 'mv kept kept.part && sync && rm -r kept.part'`, then `sync`.
7. Only then end the emulator: `adb -s emulator-5580 emu kill`. Without `sync` it can lose the files. After a killed run `restore-flow.mibk` and one new backup can be left in `Download`. Delete that backup only if its name has the time of the killed run.

## Flows
One run through the real navigation of the app. Only a debug build has the row Backup. The flow also reads the secure flag of the window, because the pictures of the page Restore and of its questions are black.
- Enter a word in the form of the page Backup, tap `Restore encrypted backup`, cancel the question, tap again and discard the word. Close the picker of Android: `leave-asked`, `leave-kept`, `leave-discarded`, `left`.
- Choose a file that is no backup, show the password, leave the app and come back, answer the question of Back both ways, and check the file: `file`, `shown`, `hidden`, `question`, `kept`, `discarded`, `empty`, `refused`. `negative` asserts the two lines of the refusal in the wrong order and must fail.
- Choose the file again, delete it, check it, and go Back: `again`, `gone`, `closed`.
- Make a backup. Then add a property, delete one photo file and change one setting. Check the backup with a wrong and with the right password, cancel, leave for a backup and come back, and type the word in small and in capital letters: `wrong`, `good`, `effects`, `cancelled`, `ask`, `later`, `word`, `ready`.
- Put one file too many beside the unpacked photos and restore: the app must go back to its data, `kept-old`. Then restore the backup as it is: `restored`, `list`. After each restore the flow reads that the process ended, each row of each table but the receipts, each photo that a record names, the setting, and the mark and the end of the restore before and after OK. End state: the app is stopped, with its first data.

## Not covered
Done once by hand in T5-RESTORE-PAGE-CHOOSE and T5-RESTORE-PAGE-CONFIRM: a device without a picker, a shown password in the overview of the apps, a new activity, a damaged file, a backup that runs, a backup that failed, a backup made before the restore, a check that the user leaves, too little space, two taps, a start by a job of Android, a report after a restore, dark mode and the largest font. Also not covered: Back while the app asks for the restore, a power cut right after a restore, a large backup, a provider that does not answer, a release build, API levels other than 35, and a physical phone.
