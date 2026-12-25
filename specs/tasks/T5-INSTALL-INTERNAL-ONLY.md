---
id: T5-INSTALL-INTERNAL-ONLY
title: The manifest keeps the app on the internal storage, off an SD card or USB drive that is used as internal storage
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/AndroidManifest.xml
  - android/app/build.gradle.kts
  - plans/backup-restore.md
  - docs/adr/0006-offline-security-backup-hardening.md
  - specs/tasks/T5-INSTALL-INTERNAL-ONLY.md
plan_ref: plans/backup-restore.md
sweep: "On 63b0cf8a1, git grep -i installLocation finds no hit in a tracked file. The debug manifest sets no attribute on its manifest element. `verifyDebugBackupManifest` and `verifyReleaseBackupManifest` in android/app/build.gradle.kts already read the merged manifest, and `:app:check` runs both."
requirements:
  - R1. The merged manifest of the debug and of the release variant shall set android:installLocation to internalOnly.
  - R2. IF a merged manifest holds another value or none, THEN its manifest check in `:app:check` shall fail and name the value.
  - R3. The Risks section of plans/backup-restore.md and section 4 of ADR-0006 shall say what the attribute does, what limit remains, and that the owner accepted that limit on 2026-12-25.
forbid:
  - A change to a check that the manifest task already makes, to the debug manifest, or under android/core
  - A check of the volume in the app, or a refusal of a restore on such a volume (not chosen by the owner)
  - Text that calls the restore safe on each volume
non_goals:
  - "A repair of a restore on a volume without a journal. The owner accepted that limit"
  - "The move of an app that is on such a volume already. No release exists, so no user has one"
acceptance:
  - "A1 [R1][R2] `:app:verifyDebugBackupManifest` and `:app:verifyReleaseBackupManifest` pass on the real merged manifests (dod)."
  - "A2 [R1] The built debug APK: `aapt2 dump badging` prints exactly one line that starts with install-location, and it names internalOnly (dod)."
  - "A3 [R3] The two texts agree with section Facts of this card (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds only the new check in build.gradle.kts, and `:app:verifyDebugBackupManifest` or `:app:verifyReleaseBackupManifest` fails on it. The aapt2 step alone also exits 1 on the APK of that commit."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:verifyDebugBackupManifest :app:verifyReleaseBackupManifest :app:assembleDebug && node -e "const cp=require('child_process'),path=require('path');const tool=path.join(process.env.ANDROID_HOME,'build-tools/35.0.0/aapt2.exe'),apk='android/app/build/outputs/apk/debug/app-debug.apk';const found=cp.execFileSync(tool,['dump','badging',apk],{encoding:'utf8',maxBuffer:1e8}).split(/\r?\n/).filter(l=>l.startsWith('install-location'));if(found.join('\n')!=='install-location:\'internalOnly\''){console.log('[DOD-FAIL] the APK says ['+found.join(', ')+'], not internalOnly');process.exit(1)}console.log('[DOD-PASS] '+found[0])"
dod_exit: 0
dod_assert: Both merged manifests pass their check, and the last line of the output is [DOD-PASS] with install-location internalOnly from the built APK. With the test commit of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 60
hygiene: R4 mutants - the attribute is gone (A1, A2); its value is auto (A1, A2); its value is preferExternal (A1); it stands on the application element (A1); the new check in build.gradle.kts accepts auto, with auto in the manifest (A2)
doc_sync: None after merge. The candidate holds the two texts.
---

# T5-INSTALL-INTERNAL-ONLY

## Deliverable
One attribute in the manifest, a lasting check of it, and the record of the limit that stays.

## Why
A restore is safe only on a file system that writes a rename whole. Android 8.0 formats an SD card or USB drive that becomes internal storage as ext4 without a journal. There a power cut in a restore can lose old data or mix it with new data.
The ruling: the owner, 2026-12-25, in the orchestrating session, "yes to all" to this recommendation: "Keep the app in internal storage, so Android can't move it to an SD card. This also means accepting a known restore limit on SD cards and USB drives used as internal storage."

## Facts
- Sources of Android 8.0 and 14, `resolveInstallVolume`: with `internalOnly` the install goes to the internal storage or fails for lack of space. Without the attribute a new app goes to the volume with the most free space, if the installer passes the manifest value on.
- The Android documentation calls `internalOnly` the default. The sources do not agree for such a volume, so the manifest says it.
- The developer option "Force allow apps on external" switches the attribute off. An app that is on such a volume in spite of the manifest keeps the limit.
- The database and the photos of the app are in its private data folder (`PhotoRuntimeStorage`: `filesDir/media`). Android keeps that folder on the volume of the app.

## Decisions
- **What a user gets.** The internal storage is the limit for photos. With too little internal space the install fails.
- **Before the first release.** Android refuses an update to `internalOnly` for an app that is on such a volume. No user has one yet.
- **The limit stands in the plan and in the ADR.** The plan holds the facts. ADR-0006 forbids a mix of old and new data, so a ruling that departs from it stands there too, as a dated line, like the ruling of 2026-12-24 on unfinished documents (62e46591f).
- **The check stands in the manifest task that exists.** `aapt2` runs once, in the DoD. The task runs in `:app:check` for each later change.

## Not proven
- An install on a device with a virtual disk that is formatted as internal storage. The card does not need it: it would test the installer of Android, the choice rests on the sources of 8.0 and 14, and the APK check proves all that this repository controls. The run is worth one line in the device checks before the first release.
- A phone maker can change the installer.
- The release APK is not built. Its merged manifest is checked.

## Order
Free. It shares `plans/backup-restore.md` with each card that edits that plan.

## Drafting evidence
Runs of 2026-12-25 with Gradle on 63b0cf8a1.
- RED, the test commit of A4: both manifest checks failed with "android:installLocation is '', not 'internalOnly'", and the aapt2 step on that APK exited 1 with no install-location line.
- GREEN, the `dod_command`: exit code 0 and `[DOD-PASS] install-location:'internalOnly'`.
- Mutants: 5 of 5 failed as section hygiene says, and the unchanged control passed.

## Size estimate
A prototype changes 18 lines by `git diff --numstat`, added/deleted: `AndroidManifest.xml` 4/1, `build.gradle.kts` 6/0, `plans/backup-restore.md` 3/3, ADR-0006 1/0.
IF a review repair takes the count above 60, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the node step prints `[DOD-PASS]`.
