---
id: T1-APP-ASSET-DEVICE-PROBE
title: A debug probe runs the production composition on the Samsung phone and shows the APK templates and phrases load through AssetManager
status: merged
depends_on: [T1-APP-COMPOSITION-ANDROID, T1-APP-TEMPLATE-ASSETS]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/app/src/debug/AndroidManifest.xml
  - specs/tasks/T1-APP-ASSET-DEVICE-PROBE.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. WHEN adb starts the probe, the probe shall compose through AppComposition with the production AssetTemplateSource and a probe-only database name, and shall never open the production database.
  - R2. WHEN the composition is Ready, the probe shall start one Routine inspection with the catalog id for a made-up property, read Routine v1 and v2 back, compose a second time on the same probe database, and log one line with the fixed tag TEMPLATE-PROBE.
  - R3. WHEN the probe finishes, the probe shall delete its probe database.
  - R4. The run shall use made-up data on the phone of the owner only, shall keep every capture outside every worktree and out of git, shall not uninstall the app or clear its data, and shall end with every process it started stopped by pid and named.
forbid:
  - Any change under android/app/src/main or android/core, or to build.gradle.kts
  - Real property, tenant or account data; adb uninstall, pm clear, or any adb call that does not name the serial of the owner's phone
  - Committing a screenshot, a logcat capture or an APK; writing a screenshot, a logcat capture or a kept evidence APK inside any worktree (the ignored Gradle build output under android/app/build that the DoD writes is allowed)
non_goals:
  - Production navigation and screens (T2-CAPTURE-UI)
  - The emulator, other phones and the release APK
acceptance:
  - "A1 [R1][R2] On the SM-A346E (serial of the owner's phone, API 33), with the debug APK built from the candidate commit, `adb -s <the owner's phone> shell am start -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity` logs a TEMPLATE-PROBE line that reports catalog Ready, 83 Routine v1 items and 92 Routine v2 items read back, 66 phrases, a Routine inspection started with the catalog id, and an unchanged template id and row count on the second compose. Attempt evidence holds that line with the logcat prefix removed, the APK sha256, the command, the device serial and API level, and the sha256 of the logcat capture (dod arm 3 checks the line). Old A3, clause - production AssetManager load, empty database starts Routine v2, history v1 readable, phrases available."
  - "A2 [R1][R3] The probe uses a database name that starts with probe- and deletes it before it finishes; it is in src/debug only and is exported with android.permission.DUMP like the existing probes (reviewer-verified against the diff)."
  - "A3 [R4] Attempt evidence names the capture directory outside the repository, each process the run started with its name, pid and the check that shows it is gone, and `git ls-files` lists no capture or APK (reviewer-verified against the diff)."
  - "A4 RED first - on base the DoD exits 1 because the probe source file does not exist; the exit code is in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug && findstr /m /l /c:TEMPLATE-PROBE android\app\src\debug\kotlin\nz\myinspection\app\platform\composition\TemplateAssetProbeActivity.kt && findstr /b /l /c:TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true specs\tasks\T1-APP-ASSET-DEVICE-PROBE.md
dod_exit: 0
dod_assert: the debug APK builds, the probe source names the TEMPLATE-PROBE tag, and a line of the card starts with the full TEMPLATE-PROBE result (catalog Ready, 83 and 92 items, 66 phrases, a started Routine, an unchanged second run). On base it exits 1 because the probe source does not exist. The DoD runs no device; A1 is the device evidence. Every arm is a native command joined by &&, so it behaves the same under the scaffold pwsh runner and under the platform shell that shipPath github uses.
review_gate: codex {verdict:pass}
budget: 100
hygiene: one device mutant in a scratch build, never committed - serve routine-v2.json under another asset name through the probe source; the probe must log catalog=Unavailable with MISSING for routine-v2.json, recorded in Attempt evidence
doc_sync: TASK-BOARD row; at R5 the old card T1-APP-BOUNDARY-ASSEMBLY closes with this card
---

# T1-APP-ASSET-DEVICE-PROBE

## Deliverable
A debug-only `TemplateAssetProbeActivity` and its manifest entry. Started by adb, it composes the app against a
probe database through the production asset source, starts one Routine inspection for a made-up property, reads
both Routine versions back, composes again, deletes the probe database, and logs one line in this form:
`TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true`. The line has no spaces so that findstr in the DoD can match it under both shells.

## Why
Last of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old A3 asks for
the production AssetManager load, which no JVM test can run (no Robolectric, no instrumented tests). The probe
pattern follows `AppStorageProbeActivity` and `LocalSecretBoxProbeActivity`.

## Device
Samsung SM-A346E, the owner's phone, API 33, adb at C:\Android\platform-tools\adb.exe. Install with
`adb -s <the owner's phone> install -r` (no uninstall). Keep logcat captures and screenshots in a directory outside the
repository and every worktree.

## Design notes
- The probe calls the port-based compose overload of T1-APP-COMPOSITION-ANDROID with its own database factory, so it
  holds the probe driver. It closes that driver before the second compose and again before it deletes the probe
  database.
- New comments and messages are in English.

## Size estimate
Probe activity about 50 lines (compose twice, made-up property row, createInspection, read-back counts, log line,
delete database, driver closes); manifest entry 2 lines. Attempt evidence about 20 lines. Total about 75; budget 100.
The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug && findstr /m /l /c:TEMPLATE-PROBE android\app\src\debug\kotlin\nz\myinspection\app\platform\composition\TemplateAssetProbeActivity.kt && findstr /b /l /c:TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true specs\tasks\T1-APP-ASSET-DEVICE-PROBE.md
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
A debug-only `TemplateAssetProbeActivity` in `src/debug` and its manifest entry. It is exported with `android.permission.DUMP`, like the existing probes.
### Why / Intent
Old A3 of T1-APP-BOUNDARY-ASSEMBLY asks for the production AssetManager load. No JVM test can run it, so the probe runs it on the Samsung phone.
### How / Behaviour
adb starts the probe. It composes through the port-based `AppComposition.compose` with `AssetTemplateSource(assets)` on the database `probe-template-assets.db`. It adds a made-up property, starts one Routine inspection with the catalog id and reads Routine v1 and v2 back. It closes the driver, composes again and compares the template id and row count. It closes the driver and deletes the probe database, also after a close failure. A probe file left behind replaces the result with `cleanup=ProbeDatabaseRemains`. It logs one TEMPLATE-PROBE line.
### System impact
Debug APK only. No change under `src/main`, `android/core` or Gradle files. The probe never opens the production database.
### Security
The activity needs `android.permission.DUMP`, so only adb or the system can start it. The probe uses made-up data and logs counts only.
### Tests and review
The DoD builds the debug APK and checks the source tag and the device line in this card. The device run and two device mutants are in Attempt evidence. R3 decisions 1 to 3 found gaps in cleanup and process evidence; this candidate repairs them with one fully tracked run.
### Risk
Low. The code is debug-only and has no caller in the app.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-ASSET-DEVICE-PROBE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
Device line of the candidate run, logcat prefix removed:
TEMPLATE-PROBE_catalog=Ready_v1Items=83_v2Items=92_phrases=66_routineStarted=true_secondRunUnchanged=true

Acceptance run: one tracked run by `scripts\run.ps1` in `C:\Users\Admin\AppData\Local\Temp\claude\s\788118187628\scratchpad\mi-T1-APP-ASSET-DEVICE-PROBE\`, outside the repository and every worktree. It replaces the earlier runs. Captures: `captures\tracked-run\` (`run-log.txt` sha256 51fbb045693b2e4ef6ee35140002914ad6e8839eeebe682e9bd893c3eb58c815, `process-inventory.csv`, subfolders `candidate`, `mutant-cleanup`, `mutant-missing`).

| Item | Proof | Result |
| --- | --- | --- |
| A1 | Samsung SM-A346E, serial of the owner's phone, API 33 (`candidate\model.txt`, `candidate\api.txt`). Debug APK built from a clean tree at 59ffe09b; the probe code is that of 0adc2d30, and later commits change only this card. APK sha256 b7e3df84199246b1e26229026e71e36dd6b643b92c93f3e667cc945ea709eed6; installed with `install -r`. Command: `adb -s <the owner's phone> shell am start -W -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity` (Status: ok). Line above. Logcat capture `candidate\logcat.txt` sha256 69037a2cd5ad935a28872785ce987d1b6f36d83297ddf2538f2589a8f62916f3; no FATAL or AndroidRuntime line | pass |
| A2 | Database name `probe-template-assets.db`. `deleteDatabase` runs before the probe and in a `finally` after the driver close, so a close failure still deletes. Any file whose name starts with the probe name afterwards replaces the line with `cleanup=ProbeDatabaseRemains`. `run-as nz.myinspection.app ls -la databases`: `candidate\databases-before.txt` and `databases-after.txt` list no file. So the probe deletes its database and opens no production database. Source in `src/debug` only; manifest entry exported with `android.permission.DUMP` | pass |
| A3 | The runner is one `powershell.exe` (pid 35732). It starts each process with `Start-Process`, waits for its exit, and polls its descendants every 300 ms. `process-inventory.csv` (sha256 011fbd78618a56ea9cee81451af8f0e037138060d4528b54fc9191cdf3387f10) lists all 52 processes with name, pid, parent and creation time: 4 `cmd.exe` (20504, 2788, 33772, 10248), 8 `java.exe` (launchers 7648, 8476, 31956, 32248; daemons 25204, 31560, 9536, 20712), 4 `conhost.exe` (15568, 22948, 25976, 8132) and 36 `adb.exe` clients, one for each command in `run-log.txt`. At the end the runner checks each pid with its creation time through `Win32_Process`: all 52 are gone. `tasklist /FI "PID eq 35732"` then finds no task. An earlier runner, pid 24244, parsed no step and started nothing; it is gone too. Phone: app processes 27186, 27357 and 27535 were stopped with `adb -s <the owner's phone> shell run-as nz.myinspection.app kill <pid>`; `ps -p <pid>` then exits 1 with no row (`app-pid-check-<pid>.txt`). Each device shell command ends before its `adb.exe` client exits. No adb logcat stream ran (`logcat -d` only). The adb server (pid 32160, started 09:17, before this run) is not this run's process. The DoD and `aidlc card attempt` runs after this commit use the same runner; their inventory is `captures\tracked-attempt\process-inventory.csv`. `git ls-files` lists no capture or APK | pass |
| A4 | RED on base 9e50de5e: DoD exit 1, `FINDSTR: Cannot open android\app\src\debug\kotlin\nz\myinspection\app\platform\composition\TemplateAssetProbeActivity.kt`. The tracked run repeats it on a `git archive` copy of the base outside the worktree: exit 1, same message (`err-1.txt`) | pass |
| Hygiene | Device mutant in an uncommitted build: requests for `routine-v2.json` go to `routine-v2-moved.json` in the probe source. APK sha256 c40c6bf2...; device line `TEMPLATE-PROBE_catalog=Unavailable_asset=routine-v2.json_problem=MISSING`; capture `mutant-missing\logcat.txt` sha256 59197275...; source restored after the build, sha256 c1542ee1... matches the commit | pass |
| Guards | Cleanup check: `deleteDatabase` in the `finally` replaced by `Unit` (uncommitted build, APK sha256 571ace86...). Device line `TEMPLATE-PROBE_cleanup=ProbeDatabaseRemains`; `mutant-cleanup\databases-after.txt` lists `probe-template-assets.db` and its journal; capture `mutant-cleanup\logcat.txt` sha256 ff5571d0.... `Unavailable` early return: the MISSING mutant line proves the branch. `routineStarted` and `secondRunUnchanged` comparisons loosened to `true`: equivalent on the healthy device run; no JVM test runs the probe | pass |
| Repair paths | F2 repair hunk, each failure path: probe throws, line `error=<class>`, then close and delete still run (reasoned; no device input throws). Driver close throws, line `closeError=<class>`, delete still runs in `finally` (reasoned; no device input throws). Delete leaves the file, journal or WAL, line `cleanup=ProbeDatabaseRemains` (Guards row). Close and delete both succeed, the probe result stays (A1). F1 repair: A3 row. Repro of F2: `aidlc review repro` with `findstr` for the cleanup check (reviewed exit 1, current exit 0), text-level only | pass |
| Size | 76 added lines, 0 deleted, outside this card; budget 100 | pass |
