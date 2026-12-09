---
id: T1-APP-ASSET-DEVICE-PROBE
title: A debug probe runs the production composition on the Samsung phone and shows the APK templates and phrases load through AssetManager
status: todo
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
  - R4. The run shall use made-up data on the phone with serial RFCW50M8MXA only, shall keep every capture outside every worktree and out of git, shall not uninstall the app or clear its data, and shall end with every process it started stopped by pid and named.
forbid:
  - Any change under android/app/src/main or android/core, or to build.gradle.kts
  - Real property, tenant or account data; adb uninstall, pm clear, or any adb call that does not name serial RFCW50M8MXA
  - Committing a screenshot, a logcat capture or an APK; writing a screenshot, a logcat capture or a kept evidence APK inside any worktree (the ignored Gradle build output under android/app/build that the DoD writes is allowed)
non_goals:
  - Production navigation and screens (T2-CAPTURE-UI)
  - The emulator, other phones and the release APK
acceptance:
  - "A1 [R1][R2] On the SM-A346E (serial RFCW50M8MXA, API 33), with the debug APK built from the candidate commit, `adb -s RFCW50M8MXA shell am start -n nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity` logs a TEMPLATE-PROBE line that reports catalog Ready, 83 Routine v1 items and 92 Routine v2 items read back, 66 phrases, a Routine inspection started with the catalog id, and an unchanged template id and row count on the second compose. Attempt evidence holds that line with the logcat prefix removed, the APK sha256, the command, the device serial and API level, and the sha256 of the logcat capture (dod arm 3 checks the line). Old A3, clause - production AssetManager load, empty database starts Routine v2, history v1 readable, phrases available."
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
Samsung SM-A346E, adb serial RFCW50M8MXA, API 33, adb at C:\Android\platform-tools\adb.exe. Install with
`adb -s RFCW50M8MXA install -r` (no uninstall). Keep logcat captures and screenshots in a directory outside the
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
