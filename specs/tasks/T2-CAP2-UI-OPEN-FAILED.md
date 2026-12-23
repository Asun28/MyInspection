---
id: T2-CAP2-UI-OPEN-FAILED
title: AppRoot shows that the records could not be opened, with Try again, when SQLite fails at the start, instead of a crash
status: todo
depends_on: [T2-CAP2-DB-KEEP-DAMAGED-FILE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriver.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriverTest.kt
  - specs/tasks/T2-CAP2-UI-OPEN-FAILED.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'AppComposition\\.\\|appDatabaseDriver(\\|SQLiteException' 401e7378 -- android (2026-12-24): MainActivity and PhotoOrphanCleanupWorker compose through forProcess. Only the worker handles an SQLiteException. The debug template probe opens and closes a driver of its own."
requirements:
  - R1. IF an SQLiteException ends the composition, THEN AppRoot shall show the state Couldn’t open your records with Try again, and no host.
  - R2. WHEN the user taps Try again, AppRoot shall compose once more, and show the host after a composition that succeeds.
  - R3. IF an error that is not an SQLiteException ends the composition, THEN AppRoot shall pass it on, so that the app ends as before.
  - R4. IF a composition with the app context fails, THEN AppComposition shall close the driver that it opened and throw the same error.
  - R5. The state shall say that the error did not delete any records, and tell the user not to clear the app’s data or uninstall the app.
forbid:
  - A change to a frozen path, to context/DESIGN.md, to MainActivity.kt or to AppHost.kt, or a new dependency
  - A repeated attempt without a tap on Try again or a new activity
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Repair, copy or export of a damaged file, and a text for each cause"
  - "An error after a composition that succeeded: the property list and the property form have their own states"
  - "The database of WorkManager (section Limits)"
  - "An indicator while an attempt runs. The screen stays blank, as at the first start."
acceptance:
  - "A1 [R1][R2] AppRootTest - an SQLiteException and four of its subclasses give the state NotOpened, and the next attempt that succeeds gives the host with its services (dod)."
  - "A2 [R3] AppRootTest - an IllegalStateException, and an android.database.SQLException that is no SQLiteException, leave openRoot as the same object (dod)."
  - "A3 [R4] AppDatabaseDriverTest - after a failure the opened driver gets one close, and the caller gets the same error. IF close throws an exception or an Error, THEN that is the suppressed one of the first error. With no opened driver nothing is closed. After a success the driver stays open (dod)."
  - "A4 [R4] AppComposition.compose(context) opens its driver only through closingOnFailure. AppCompositionTest and PhotoOrphanCleanupWiringTest pass unchanged (dod, and reviewer-verified against the diff)."
  - "A5 [R1][R2][R5] AppRoot calls openRoot once for each value of attempt, on Dispatchers.IO. Only the onClick of Try again changes attempt. AppRoot draws the two texts of section Text for NotOpened. The maintenance state keeps its text (reviewer-verified against the diff)."
  - "A6 [R1][R2][R5] Attempt evidence holds the one run of section Device check, by the copy of the driver, on the candidate APK: exit 0, every row Met, equal sha256 values, no new failed open without a tap, at least one after the first tap, the same process, no crash, and Success of pm clear at the end (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the tests, NotOpened, an openRoot that returns Opening, and a closingOnFailure that does not close. It compiles, and A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest" --tests "nz.myinspection.app.platform.composition.AppDatabaseDriverTest" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --continue
dod_exit: 0
dod_assert: AppRootTest passes - SQLite errors give NotOpened, a later success gives the host, and another error leaves openRoot. AppDatabaseDriverTest passes - a failed composition closes its driver. The two unchanged classes pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - openRoot catches nothing, or only SQLiteDatabaseCorruptException (A1); it returns Maintenance (A1); it catches Exception, RuntimeException or android.database.SQLException (A2); a failure closes no driver (A3); a success closes the driver (A3); the error is replaced (A3); an exception or an Error of close replaces the error, or is lost (A3); the helper opens a driver before the composition asks for one (A3)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-OPEN-FAILED

## Deliverable
A start whose database does not open shows a message with `Try again` (follow-up of issue #773).
New: `RootState.NotOpened`, `openRoot` in `AppRoot.kt` and `closingOnFailure` in `AppDatabaseDriver.kt`. `MaintenanceScreen` becomes `ClosedScreen`, which draws both closed states.

## Why
T2-CAP2-DB-KEEP-DAMAGED-FILE keeps a damaged file, but the app then crashes at each start.
A user who sees only a crash can clear the app’s data or uninstall the app. Both delete the file.

## Text
Decided under the owner’s delegation, the owner can change it:
- `Couldn’t open your records`
- `This error did not delete any records. Don’t clear the app’s data or uninstall the app: that deletes the records on this device.`
- `Try again`

The text names no file, because a new installation on a full disk reaches the state without one.

## First read of the database at a start
- **Composition.** `templates(assets)` reads the packaged assets, then runs the first transaction. It opens the file, and it migrates it when needed. Nothing catches its error today. IF an asset cannot be read, THEN no transaction runs, and the property list or the worker reads first.
- **Property list.** It reads after the composition. `readProperties` turns an exception into the state `Failed`.
- **Cleanup worker.** It composes through `forProcess` too, and catches every error. R4 also closes the driver of its failed attempt.

## Proof of the drafter
A JVM program called `AppComposition.compose(context)` and `openRoot` of the prototype on real files of schema v8, with androidx.sqlite 2.6.2 and SQLDelight 2.3.2.
The Android classes were stubs, written after the API 37 source. Each case ran two attempts, then a third one on the good file.

| File | Exception of both attempts | Connections left open |
| --- | --- | --- |
| Header damaged, or the page of `template_version` | `SQLiteDatabaseCorruptException` | 0 |
| `user_version` 99, as from a newer app | `SQLiteException`, "Can't downgrade database" | 0 |
| Migration 7 to 8 fails, because its table exists | `SQLiteException` | 0 |
| SQLite page limit reached, in the migration or in a new file | `SQLiteFullException` | 0 |
| A directory at the path of the file | `SQLiteCantOpenDatabaseException` | 0 |

- Each file that existed stayed byte-equal. The third attempt gave the host with the stored property and one connection.
- Control without the close: the damaged `template_version` page left one more connection open at each attempt. There the open succeeds, and only the query fails.

## Limits
- The page limit of SQLite stands for a full disk. A real full disk can also give `SQLiteDiskIOException` or `SQLiteCantOpenDatabaseException`; both are subclasses of `SQLiteException`.
- WorkManager 2.11.2 has a database of its own. When that one keeps failing, its class file shows an `IllegalStateException`, which can still end the app.
- A damaged value that SQLite reads without an error can end the app with another exception type (R3).
- No JVM test reaches a composable in this module. A5 and A6 cover the wiring of `AppRoot`, and A4 covers `compose(context)`.
- The device check damages the header only.

## Device check
1. Take the emulator turn of the machine. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner.
2. Build: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Make a copy of the driver outside every worktree that clears the app before its first start. The second line stops when the driver no longer has the text:

```powershell
$s = Get-Content -Raw scripts\ui-verify-android.ps1; $a = 'Dev shell am force-stop nz.myinspection.app; Dev shell am start'
if ([regex]::Matches($s, [regex]::Escape($a)).Count -ne 1) { throw 'the driver changed' }
Set-Content -NoNewline -LiteralPath '<copy of the driver>' -Value $s.Replace($a, $a.Replace('am force-stop', 'pm clear'))
```

4. Write this flow to a file outside every worktree:

```powershell
$pkg = 'nz.myinspection.app'; $data = 'databases/myinspection.db'; $shut = "seen:Couldn$([char]0x2019)t open your records", 'seen:This error did not delete any records', 'seen:Try again', 'no:Properties'
function AsApp([string]$c) { "$(Dev shell "run-as $pkg sh -c '$c'")" }
function FailedOpens { @(Dev logcat -d -v raw -s SQLiteDatabase:E | Where-Object { $_ -match 'Failed to open database .*myinspection\.db' }).Count }
try {
    Row 'opened' 'seen:Properties', 'no:Try again'
    Dev shell am force-stop $pkg
    AsApp "cp $data cache/good.db && dd if=/dev/zero of=$data bs=1 count=100 conv=notrunc" | Out-Null
    $kept = AsApp "sha256sum $data"; Dev logcat -c; Dev shell am start -W -n "$pkg/.MainActivity" | Out-Null; $proc = "$(Dev shell pidof $pkg)"
    Start-Sleep 10; Row 'damaged' $shut; $first = FailedOpens; Start-Sleep 10; $idle = FailedOpens
    Tap 'Try again'; Start-Sleep 3; $again = FailedOpens; Row 'still-damaged' $shut
    "failed opens: $first at the start, $idle after 10 s without a tap, $again after Try again"; if ($first -lt 1 -or $idle -ne $first -or $again -le $idle) { $script:bad++ }
    $now = AsApp "sha256sum $data"; "damaged file: before $kept, after $now"; if (-not $kept -or $now -ne $kept) { $script:bad++ }
    AsApp "cp cache/good.db $data" | Out-Null
    Mark 'repaired'; Tap 'Try again'; Start-Sleep 3; Row 'repaired' 'seen:Properties', 'no:Try again'
    $now = "$(Dev shell pidof $pkg)"; $crash = "$(Dev logcat -b crash -d -v raw)" -match [regex]::Escape($pkg); "process $proc, then $now; crash: $crash"
    if (-not $proc -or $now -ne $proc -or $crash) { $script:bad++ }
} finally { Dev shell pm clear $pkg }
```

5. Run `pwsh -NoProfile -File <copy of the driver> -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow <the flow file>`.
6. Record in Attempt evidence the API level, the APK sha256, each output row and the exit code. Look at each picture.

The flow counts the line `Failed to open database` that `SQLiteDatabase.open` logs in the API 37 source. API 35 was not read.
The flow damages and then clears the data of `nz.myinspection.app` on the shared AVD `Pixel_6`, `emulator-5580`. This card permits both clears for this one app on this emulator, also after a failed row.
The lane gives up the emulator turn only after `pm clear` printed `Success`. IF a run is stopped before that, THEN the next run on this AVD is the copy of the driver, also when another session frees the turn. The committed driver keeps the damaged file and fails, because the start page does not appear.
Do not add `-read-only` to the emulator. The writable images of `Pixel_6` hold the internal snapshot `default_boot` of 2026-09-25. By the emulator source (`drive-share.cpp`, branch `emu-36-1-release`), a first start with that flag sets the real data, SD card and key images back to that snapshot. The installed version 37.1.11 was not run with it.
The drafter parsed the flow and did not run it. The lane may correct a step. It does not drop a row or weaken a check.

## Order
- T2-CAP2-UI-CAPTURE-ROOMS also changes `AppComposition.kt`, but other lines. T5-BACKUP-IO and T5-PROPERTY-RESTORE-INTEGRATION allow all of `platform/composition`, and T6-TEMPLATES-REST allows its tests. T7-SMOKE-POLISH allows the whole main source set. This card does not run in parallel with these five. The later card takes master first.
- Apart from T7-SMOKE-POLISH, no open card allows `AppRoot.kt`, and none allows `AppRootTest.kt`. This card leaves `AppHost.kt` to the property page cards.

## Size estimate
The prototype changes 94 lines: `AppRoot.kt` 23, `AppComposition.kt` 7, `AppDatabaseDriver.kt` 12, `AppRootTest.kt` 30, `AppDatabaseDriverTest.kt` 22.
The owner limit is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
RED commit `15976c8a`, GREEN commit `45efa421`. Later commits change only this card file.
T1 is `an SQLite error shows that the records did not open, and the next attempt that opens shows the host`. T2 is `an error that is not from SQLite ends the attempt`.
T3 is `a failed composition closes the driver that it opened once and keeps its error, and closes nothing when it opened none`. T4 is `an exception or an Error of the close is suppressed in the first error`. T5 is `a composition that succeeds keeps its driver open`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | T1 in AppRootTest | pass |
| A2 | T2 in AppRootTest | pass |
| A3 | T3, T4 and T5 in AppDatabaseDriverTest | pass |
| A4 | The diff: `compose(context)` calls `appDatabaseDriver` only in the first argument of `closingOnFailure`. AppCompositionTest (5 tests) and PhotoOrphanCleanupWiringTest (2 tests) are unchanged and pass | pass |
| A5 | The diff of `AppRoot.kt`, and the pictures of the device check | pass |
| A6 | Section Device check run | pass |
| A7 | DoD on `15976c8a`: exit 1, `14 tests completed, 4 failed`. T1: `expected [NotOpened] but found [Opening]`. T2: `Expected an exception of class java.lang.RuntimeException to be thrown, but was completed successfully with the result: <Opening>`. T3: `expected [[close]] but found [[]]`. T4: `expected [java.lang.IllegalStateException] but found [null]`. T5 passes there, because the stub closes nothing. An earlier start had a quoting error of the lane, and Gradle ran no task | pass |
| DoD | On `45efa421`: exit 0. AppRootTest 4, AppCompositionTest 5, AppDatabaseDriverTest 5, PhotoOrphanCleanupWiringTest 2, no failure, error or skip | pass |
| Size | 103 changed lines outside this file: 91 added, 12 deleted. Budget 120 | pass |

### Guards and hygiene
One Gradle run on `45efa421`: both unchanged copies green, 16 of 16 mutants killed.

| Mutant | Killed by |
| --- | --- |
| `openRoot` catches nothing, or only `SQLiteDatabaseCorruptException` | T1 |
| `openRoot` returns `Maintenance` | T1 |
| `openRoot` catches `Exception`, `RuntimeException` or `android.database.SQLException` | T2 |
| A failure closes no driver | T3, T4 |
| A failure closes the driver twice | T3 |
| Only an `Exception` of the composition closes the driver | T3 |
| The helper opens a driver before the composition asks for one | T3 |
| The error is replaced | T3, T4 |
| An error of `close` replaces the first error, for each type, for an `Exception` only and for an `Error` only | T4 |
| An error of `close` is lost | T4 |
| A success closes the driver | T5 |

### Device check run
One run of the copy of the driver on `emulator-5580`, 2026-12-23T14:16Z to 14:19Z: exit 0, API 35, APK of `45efa421`, sha256 `4e227e4bfa989678fcdad42a2c304a062f24dfb5e117465148f99ed4438b170e`. The flow of step 4 ran unchanged.

| Row | Checks | Observed | Picture | Result |
| --- | --- | --- | --- | --- |
| opened | seen:Properties, no:Try again | seen:Properties=True, no:Try again=True | opened.png sha256 `54f2af309731bda95fd185f5cb25c92430bc1ef58b7c90a9ede62679af7e8057` | Met |
| damaged | seen:Couldn't open your records, seen:This error did not delete any records, seen:Try again, no:Properties | seen:Couldn't open your records=True, seen:This error did not delete any records=True, seen:Try again=True, no:Properties=True | damaged.png sha256 `38e40c183430965f21cfe2f2585e04fdb5c50f17b8de7b3dd562b0cecc6bdd45` | Met |
| still-damaged | seen:Couldn't open your records, seen:This error did not delete any records, seen:Try again, no:Properties | seen:Couldn't open your records=True, seen:This error did not delete any records=True, seen:Try again=True, no:Properties=True | still-damaged.png sha256 `2c96f96b283bba0c59cabc24e5e77e521f95047066af5fae137e593aab9a064c` | Met |
| repaired | seen:Properties, no:Try again | seen:Properties=True, no:Try again=True | repaired.png sha256 `201d173693fd8129e40100c27c8f37f8f989fdfef75caa668e6fce527dca5489` | Met |
| video | finished file that lasts to the repaired tap (53.2 s) | 70.1 s, recorder at repaired alive, at the end gone, error:  | video.mp4 sha256 `27e2e4c4d5ddcd0e988c263835bfbcf0c45d30ef776d64faca28fe2ec8f7bea7` | Met |

- Failed opens: 2 at the start, 2 after 10 s without a tap, 4 after `Try again`. One attempt logs two lines.
- Damaged file: sha256 `09e098fed8310e44ef8c65c8386b5e676f42fee3df1123e4c40d1a543cbb22c8` before and after.
- Process 3262, then 3262. Crash: False. `pm clear` printed `Success` at the end. The last line of the job is `job: 0 left`.
- The lane looked at the four pictures: both failed states show the title, the text and `Try again` below the status bar, and the other two show Properties.

The check of `verify-main-screen` ran after it on the same APK with the committed driver and flow: exit 0, 12 of 12 rows Met.
