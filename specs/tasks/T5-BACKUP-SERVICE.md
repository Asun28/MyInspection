---
id: T5-BACKUP-SERVICE
title: A foreground service keeps a backup running when the user leaves the app or the screen goes off
status: todo
depends_on: [T5-BACKUP-TEXTS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/AndroidManifest.xml
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupService.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupServiceTest.kt
  - android/app/src/debug/AndroidManifest.xml
  - android/app/src/debug/kotlin/nz/myinspection/app/feature/backup/BackupServiceProbeActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-BACKUP-SERVICE.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, the main manifest declares one permission, POST_NOTIFICATIONS, and no service. The merged release manifest already holds WAKE_LOCK and FOREGROUND_SERVICE from WorkManager, and no INTERNET. ReminderWorker.kt makes the one notification of the app."
requirements:
  - R1. WHILE the work of BackupService.during runs, the app shall hold a partial wake lock for at most six hours. Once Android delivered the start, the app shall also have a foreground service of the type dataSync, unless Android refuses it or its time is over.
  - R2. WHEN the work ends, also by an exception, during shall ask Android to stop the service, release the wake lock, and pass on the exception of the work only.
  - R3. IF one of these steps throws a RuntimeException, THEN during shall still do every other step and the work. Without a wake lock the work runs too.
  - R4. IF the time of the service is over, or Android starts it while no work runs in the process, THEN the service shall stop itself.
  - R5. The notification shall hold the title of BackupTexts, a progress without a number and no value of the run. A tap shall open the app.
  - R6. IF the user refused notifications, THEN the service shall run without one in the drawer, and this code shall not ask for the permission.
  - R7. The merged release manifest shall declare BackupService with the type dataSync and not exported, and shall hold no INTERNET permission and no probe.
  - R8. The table PLACES of StoragePlacesTest shall hold one line for BackupService, in the group that Android deletes with the data of the app. No other line of that file shall change.
forbid:
  - A new dependency, or a call of WorkManager
  - The permission INTERNET, or an exemption from the battery optimization
  - A name, an address, a path or a number of the run in the notification, the intent or the log. The one log line of the service is a fixed text
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK inside a checkout, a worktree or a _local folder. The ignored Gradle output is allowed
non_goals:
  - "The call of during around the backup: the card Composition of the plan"
  - "A notification of the result. The row Latest attempt shows it"
  - "The question for the notification permission. context/DESIGN.md asks it only for the schedule"
  - "The automatic backup"
acceptance:
  - "A1 [R2][R3] BackupServiceTest, the work runs once between all steps, also if Android refuses each step or the work fails - with an IllegalStateException and a SecurityException from each step, and the exception of the work comes back as the same object (dod)."
  - "A2 [R7] The node check of the DoD reads the merged release manifest (dod)."
  - "A3 [R1][R2][R4][R5][R6] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output or its capture (reviewer-verified against the diff)."
  - "A4 [R5] BackupService.kt builds the notification from BackupTexts and holds no other text for the user. The intent of the tap is explicit and immutable (reviewer-verified against the diff)."
  - "A5 [R4] onStartCommand calls startForeground only while work runs in this process, and else stopSelf with its startId. A refused startForeground does the same. onTimeout calls stopSelf. during creates the wake lock and the intents only inside the steps of between (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a BackupService whose between runs the work only. The test fails on an assertion."
  - "A7 [R8] StoragePlacesTest passes with one new line in PLACES, for BackupService (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:verifyReleaseBackupManifest && node -e "const fs=require('fs'),q=String.fromCharCode(34),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const p='android/app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml';if(!fs.existsSync(p))f('missing '+p);const x=fs.readFileSync(p,'utf8'),has=(t,n,v)=>t.includes(' android:'+n+'='+q+v+q);const s=(x.replace(/\s+/g,' ').match(/<service [^>]*>/g)||[]).filter(t=>has(t,'name','nz.myinspection.app.feature.backup.BackupService'));if(s.length!==1)f('expected one BackupService, found '+s.length);if(!has(s[0],'foregroundServiceType','dataSync'))f('BackupService is not of the type dataSync only');if(!has(s[0],'exported','false'))f('BackupService is exported');const u=(x.replace(/\s+/g,' ').match(/<uses-permission[^>]*>/g)||[]).join('');for(const n of ['FOREGROUND_SERVICE','FOREGROUND_SERVICE_DATA_SYNC','WAKE_LOCK'])if(!has(u,'name','android.permission.'+n))f('missing permission '+n);if(has(u,'name','android.permission.INTERNET'))f('the app asks for INTERNET');if(x.includes('BackupServiceProbeActivity'))f('the release holds the probe');console.log('[DOD-PASS] BackupService')"
dod_exit: 0
dod_assert: BackupServiceTest and StoragePlacesTest pass, the manifest gate of the app passes, and the node check prints [DOD-PASS] for one BackupService of the type dataSync only that is not exported, three permissions, no INTERNET and no probe. The run starts no device. With the stub of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - a refused step stops the work (A1); a SecurityException stops the work (A1); failed work leaves the service (A1); the service never stops (A1); the work starts first (A1); the exception of the work is swallowed (A1); another type, a second type beside dataSync, an exported service, no FOREGROUND_SERVICE_DATA_SYNC, an added INTERNET permission, the probe in the main manifest (A2, six mutants with their own [DOD-FAIL] line)
doc_sync: None after merge.
---

# T5-BACKUP-SERVICE

## Deliverable
`BackupService` with `BackupService.during(context, work)`, its lines in the manifest, and a debug probe for the device check. No backup uses it yet.

## Why
The owner ruled (`plans/backup-page.md`, point 4): a backup goes on when the user leaves the app, with an Android foreground service. Without one, Android can end or freeze the process in the background.

## Decisions
- **Type.** `dataSync` is the type that Android names for backup and restore. Android 14 and later ask for `FOREGROUND_SERVICE_DATA_SYNC`. Both permissions are given at install, without a question.
- **Time limit.** From Android 15 on, this type has six hours in 24 hours. The time starts again when the user opens the app. At the limit Android calls `onTimeout`, and a service that stays then ends the app. After the stop the work loses its protection, and Android can freeze or end the process.
- **Start.** `during` uses `startService`, and `startForeground` follows in `onStartCommand`. `startForegroundService` would end the app if a short backup stops the service before that call. The app is on the screen when a backup starts, so `startService` is allowed.
- **Wake lock.** A foreground service does not keep the processor awake when the screen is off. The lock ends with the work, and after six hours at the latest.
- **Order.** Android stops a service at the first stop, however often it was started. So two calls of `during` must not overlap. `OneRun` starts a new run only after `during` returned.
- **A late start.** If the process ends before Android delivered the start, Android can start the service again in a new process. No work runs there, so the service stops itself. It names its `startId`, so it stops nothing that a later start asked for.
- **Notification.** A channel of low importance, so no sound. Android can show the notification up to 10 s late, so a short backup shows none.
- **Refused notifications.** The service runs all the same. On Android 13 and later the user sees the app under the active apps of the quick settings. Stop ends the whole app there, and T5-BACKUP-RUN-RECORD then reports an interrupted backup.
- **Network.** The app has no INTERNET permission, and this card adds none. WorkManager already adds ACCESS_NETWORK_STATE. A provider of a cloud does its transfer in its own process.
- The service knows nothing of the backup. `during` runs the work on the thread that calls it.

## Device check
On the emulator emulator-5580 (API 35), with the debug APK of the candidate, and `-s` in each adb call. The probe writes one log line each second under the tag BACKUP-SERVICE-PROBE. Captures go to the folder `ui-verify/T5-BACKUP-SERVICE/<run>/` outside every checkout.
Each row begins with `am force-stop nz.myinspection.app`, a cleared log, and the start: `am start -n nz.myinspection.app/.feature.backup.BackupServiceProbeActivity --ei seconds 90`. "Leave" means: Home, wait 10 s, `am kill nz.myinspection.app`, then `input keyevent KEYCODE_SLEEP`.
"Protected" means, at second 5 or later: `dumpsys activity services nz.myinspection.app` lists BackupService with isForeground=true, and `dumpsys power` lists the lock MyInspection:backup.

| Row | Steps | Met when |
|---|---|---|
| leave | Notifications granted. Read the state, leave, read it again | Protected both times. The log reaches second 90 and the line end with the first pid. After it, neither the service nor the lock is listed |
| control | Start with `--ez bare true`, read the state, leave | Never protected. The pid is gone after `am kill`, and the log stops before second 90 |
| notification | Wait 15 s, open the drawer, tap | A capture shows Backup in progress and no other text of the run. The tap opens the app |
| refused | `pm revoke` of POST_NOTIFICATIONS before the start. Wait 15 s, open the drawer, leave | A capture shows no question and no notification of the app. Protected, and the log reaches the line end with the first pid |
| limit | Read `device_config get activity_manager data_sync_fgs_timeout_duration`, put 20000, start, read the state, Home, wait 40 s | Protected first. After the wait the log holds the line The time of the service is over from the first pid, and no line did not stop within its timeout. The service is not listed, and the first pid is alive |

After the row limit, put the value back that was read, or delete it if it was null. Do that also after a failed row.
The probe log may stop in the row limit after the service ended, because Android may freeze the app then.

## Not proven
- No real backup runs in the check. The card Action of the plan does that.
- A phone of a maker can end apps in its own way. This check shows Android on the emulator only.

## Order
After T5-BACKUP-TEXTS. The card Composition of the plan calls `during`.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` passed in Gradle only on the form before the last repair.
- RED, the stub of A6: the one test failed on an assertion.
- GREEN, the prototype: it passed. The service and the probe compiled against API 35.
- Mutants of A1: 6 of 6 failed it, and the unchanged control passed.
- The node check passed on the merged release manifest of the prototype. Ten changed copies failed, each with its own line.
- The device check was not run.

## Size estimate
A prototype changes 101 lines by `git diff --numstat`, added/deleted: `BackupService.kt` 60/0, `BackupServiceTest.kt` 16/0, the main manifest 5/0, `BackupServiceProbeActivity.kt` 18/0, the debug manifest 2/0. The amendment of 2026-12-24 adds StoragePlacesTest.kt 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the package passes, and the node check prints [DOD-PASS] BackupService.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupServiceTest` in the `dod_command` with `--rerun` on 1374e16e | Exit 0, 16 tests of the package, 0 failed, 0 skipped. Mutants M1 to M7 fail the test. |
| A2 | The node check in the same run | `[DOD-PASS] BackupService`. Six changed manifests fail it, listed below. |
| A3 | The device check below, with the debug APK of 1374e16e | All five rows Met. |
| A4 | `BackupService.kt` in the diff, for the reviewer | The channel and the title come from `BackupTexts`. The file sets no other text on the notification. The tap has an explicit intent for `MainActivity` with `FLAG_IMMUTABLE`. |
| A5 | `BackupService.kt` in the diff, for the reviewer | `working` guards `startForeground`. The other branch and the `catch` call `stopSelf(startId)`. `onTimeout` calls `stopSelf()`. `during` makes the lock and both intents inside the lambdas for `between`. The trace in Guards without a mutant shows the branch without work on a device. |
| A6 | The `dod_command` on the test commit d28f0576 | Exit 1, 16 tests, 1 failed: `BackupServiceTest`, `java.lang.AssertionError: expected [[before 0, before 1, work, after 0, after 1]] but found [[work]]`. |
| A7 | `StoragePlacesTest` in the `dod_command` with `--rerun` on 0a62688e | Exit 0, 17 tests, 0 failed, 0 skipped. Without the line, the test failed on 2026-12-24: `new place, add its line and check that the erasure reaches it: app/feature/backup/BackupService startForeground`. |

### Device check
One run on 2026-12-24 from 13:39 to 13:48 UTC, on emulator-5580 with API 35. The APK of 1374e16e has the sha256 `6e13f26df54a48f68cd3b4e5b8f9e4dc178e1831fe0d2a3233e015244ca22fd4`. The installed file had the same hash.
The command output and the captures are in `ui-verify/T5-BACKUP-SERVICE/rows1/`, outside every checkout.

The five rows were not repeated on the APK of 0a62688e. `git diff --stat 1374e16e 0a62688e -- android` lists four source files and three test files of `core/report` and `StoragePlacesTest.kt`. The same command for `android/app/src/main` and `android/app/src/debug` lists nothing.

| Row | Observed | Verdict |
|---|---|---|
| leave | Second 6: `isForeground=true`, `types=0x00000001`, `PARTIAL_WAKE_LOCK 'MyInspection:backup'`, pid 3389. After Home, `am kill` at second 17 and sleep (`mWakefulness=Asleep`): the same service state, lock and pid. The log reached `second 90 of 90` and `end` from pid 3389. Then neither the service nor the lock was listed | Met |
| control | Pid 4039. No service and no lock at second 9 and after leaving. After `am kill`, `pidof` was empty, and the last line was `second 24 of 90` | Met |
| notification | The drawer shows `Backup in progress` with a moving bar and no other text of the app: `notification-drawer.png`, sha256 `6ee41ae887ca3c986ccd898145c90b8b4a66aca8b0a7682f595cdac8bd628744`. After the tap: `topResumedActivity` is `nz.myinspection.app/.MainActivity`, `notification-tap.png`, sha256 `c2fcdcbe1cb60e987a57452c06156a24e9122e125c3178ddeb27aaffdd1b0c9a` | Met |
| refused | `POST_NOTIFICATIONS: granted=false`. No question: `refused-no-question.png`, sha256 `cb6362ef81fa267a8f69c5ecf7748c04767110cfc0f7181cd5cb3e01361d2cfc`. No notification of the app: `refused-drawer.png`, sha256 `ad95b30746e2bd00c7692f997587de748140090844830b35de7b976e55a4656b`. Protected at second 5 and after leaving. The log reached `end` from the first pid, 4740 | Met |
| limit | The value was `null`, then 20000. Protected at second 5. Android wrote `FGS (dataSync) timed out`, then pid 5007 wrote `The time of the service is over.` No line `did not stop within its timeout`. After the wait the service was not listed, and pid 5007 was alive. The value was deleted again and read `null` | Met |

### Main screen
The skill `verify-main-screen` covers `AndroidManifest.xml`. Runs on emulator-5580 with API 35. Not every part ended with exit 0: the computer was at full load, so parts 1 to 3 lasted longer than the 180 s of the recorder. Their video row is Unverified, and the driver ended with exit 2.

| Part | APK | Screen rows | Video row | Capture folder |
|---|---|---|---|---|
| 1 | 0a62688e | 15 of 15 Met | Unverified: 176.1 s of 397 s | `q1` |
| 2 | 1374e16e | 12 of 12 Met | Unverified: 179.9 s of 261.4 s | `main2` |
| 3 | 0a62688e | 5 of 5 Met | Unverified: 178.7 s of 291.9 s | `s3` |
| 4 | 0a62688e | 3 of 3 Met | Met, exit 0 | `q4` |

The APK of 0a62688e has the sha256 `15602870c97ff9d26ea661ab9b178e183eb784f375a491f3cfeceb3876b54680`. One start of part 2 and one of part 3 on it ended before the first row, because the emulator did not boot in 180 s.

### Mutants
Mutants of `BackupService.kt` on 1374e16e, all in one Gradle run, each in a copy of its own. The unchanged copy passed. Each mutant failed `BackupServiceTest` on an assertion:
- M1 a refused step stops the work.
- M2 a SecurityException stops the work.
- M3 failed work leaves the service.
- M4 the service never stops.
- M5 the work starts first.
- M6 the exception of the work is swallowed.
- M7 an IllegalStateException stops the work.

The node check ran on changed copies of the merged release manifest of 1374e16e. The unchanged copy passed. Each changed copy ended with exit 1 and its own line:
- Another type, and a second type beside dataSync: `BackupService is not of the type dataSync only`.
- An exported service: `BackupService is exported`.
- No permission for the type: `missing permission FOREGROUND_SERVICE_DATA_SYNC`.
- An added INTERNET permission: `the app asks for INTERNET`.
- The probe in the manifest: `the release holds the probe`.

### Guards without a mutant
- `if (working)`: no JVM test reaches it. On the APK of 0a62688e, root started the service while the app was open and no work ran. A method trace of the app process (`am profile`) holds `BackupService.onStartCommand`, `Service.stopSelf(I)` and `Service.onDestroy`, and no `startForeground`. The service was not listed 5 s later, the process lived on, and the log holds no crash. `late3/late.trace`, sha256 `a7fae3827a247a1bde1ef676a87d2a32ef7cb967322de6c9d9eafa195e9805f3`.
- The `catch` around `startForeground`: no run made Android refuse that call. The reviewer reads it in the diff (A5).

Size by `git diff --numstat`, the card file not counted: 108 lines added, 0 deleted.
