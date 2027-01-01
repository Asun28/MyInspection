---
id: T2-CAP2-APP-CAMERA-PERMISSION
title: A release can ask for the camera, and a device without a camera can still install the app
status: merged
depends_on: [T2-CAP2-UI-CAMERA-TAKE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/AndroidManifest.xml
  - android/app/src/debug/AndroidManifest.xml
  - android/app/build.gradle.kts
  - specs/tasks/T2-CAP2-APP-CAMERA-PERMISSION.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'permission.CAMERA\\|hardware.camera' e6b7e4c79 -- android (2027-01-01): in the manifests the permission and android.hardware.camera.any stand only in the one of debug. verifyDebugBackupManifest and verifyReleaseBackupManifest already read the merged manifests, and :app:check runs both."
requirements:
  - R1. The merged manifest of the debug and of the release variant shall hold the permission android.permission.CAMERA.
  - R2. The merged manifest of both variants shall hold the feature android.hardware.camera with android:required="false".
  - R3. IF a merged manifest lacks one of the two, THEN its manifest check in :app:check shall fail and name what is missing.
forbid:
  - A change to a check that the manifest task already makes, or to another permission
  - A permission question that no tap started
non_goals:
  - "The microphone, and photos in the gallery: the app reads neither"
  - "The page that asks for the permission: T2-CAP2-UI-CAMERA-TAKE"
acceptance:
  - "A1 [R1][R2][R3] :app:verifyDebugBackupManifest and :app:verifyReleaseBackupManifest pass on the merged manifests (dod)."
  - "A2 [R1][R2] The diff moves the permission from the debug manifest to the main one, and android.hardware.camera takes the place of android.hardware.camera.any (reviewer-verified against the diff)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds only the new check in build.gradle.kts, and the check fails on a merged manifest."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:verifyDebugBackupManifest :app:verifyReleaseBackupManifest :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Both merged manifests hold the permission and the optional camera, lint reports no error and the debug app is built. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 60
hygiene: Mutants, each must fail the command - the permission is gone from the main manifest; the feature line is gone; the feature is required; the feature is android.hardware.camera.any
doc_sync: None after merge.
---

# T2-CAP2-APP-CAMERA-PERMISSION

## Deliverable
The camera page works in a release (issue #706, screen fix 3).

## Why
Only the debug manifest holds the permission `CAMERA`. In a release Android would refuse each question for it without a dialog, so the page would only say that the permission is off.
A new permission of a release is a decision of the owner. The owner allowed it on 2027-01-01. The question was whether release builds may use the camera, and the answer was "3 allow".

## Facts
- `aapt2 dump badging` of build-tools 35.0.0, on a small manifest with the permission (drafter, 2026-12-29): without a feature line, and with `android.hardware.camera.any` alone, the output says that the app needs `android.hardware.camera`. With `android.hardware.camera` and `android:required="false"` it does not.
- The page shows its buttons only on a device with `android.hardware.camera`, which is a rear camera (`CaptureScreen.kt`).
- The CI build runs lint, so the `dod_command` runs `:app:lintDebug` too.
- The app has no permission `INTERNET`, so a photo stays on the device.

## Device check
None. The permission dialog is the one of part 9 of the flow, which ran for T2-CAP2-UI-CAMERA-TAKE.

## Order
- After T2-CAP2-UI-CAMERA-TAKE, so that no release asks for a permission that no page uses. It merges before the first release with the camera.
- It shares no file with the other cards of the camera set.

## Size estimate
A prototype changes 11 lines: the main manifest 3, the debug manifest 2, `build.gradle.kts` 6.
Checked by the drafter, 2026-12-29: one Gradle run of the two manifest checks and of assembleDebug passes. With only the new check it exits 1: the debug manifest lacks the feature line, and the release manifest lacks both. Each mutant of the hygiene line exits 1 for both variants.
The budget of 60 leaves room for a review repair. IF the count goes above it, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, both manifest checks pass, lint reports no error, and the debug app is built.
