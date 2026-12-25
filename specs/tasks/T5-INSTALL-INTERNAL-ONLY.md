---
id: T5-INSTALL-INTERNAL-ONLY
title: The manifest keeps the app on the internal storage, off an SD card or USB drive that is used as internal storage
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | The `dod_command` on the implementation 85df3b2fa | Exit 0. `:app:verifyDebugBackupManifest` and `:app:verifyReleaseBackupManifest` passed. M1 to M4 fail both. |
| A2 | The same run, `aapt2 dump badging` on its debug APK | `[DOD-PASS] install-location:'internalOnly'`. M1 to M5 fail it. |
| A3 | `plans/backup-restore.md`, Risks, and ADR-0006, section 4 | For the reviewer. Both state the effect of the attribute, the developer option, the limit that remains and the ruling of 2026-12-25. |
| A4 | The `dod_command` on the test commit 2f1da6a88, which holds only the new check | Exit 1, as below. |

### RED
- The `dod_command` on 2f1da6a88: `Execution failed for task ':app:verifyDebugBackupManifest'`, with "The merged manifest must keep the app on the internal storage: android:installLocation is '', not 'internalOnly'".
- Gradle stopped there and built no APK. So `:app:assembleDebug` ran alone on the same commit, exit 0. The aapt2 step alone on that APK: exit 1, `[DOD-FAIL] the APK says [], not internalOnly`.

### Mutants
Runs on 85df3b2fa in two scratch copies: one Gradle run with `--continue` for each mutant, then the aapt2 step. The unchanged control passed both.

| Mutant | Manifest checks (A1) | aapt2 step (A2) |
|---|---|---|
| M1 the attribute is gone | Both fail, value `''` | Fails, no line |
| M2 its value is `auto` | Both fail, value `'auto'` | Fails, `'auto'` |
| M3 its value is `preferExternal` | Both fail, value `'preferExternal'` | Fails, `'preferExternal'` |
| M4 it stands on the `application` element | Both fail, value `''` | Fails, no line |
| M5 the check accepts `auto`, with `auto` in the manifest | Both pass | Fails, `'auto'` |

### Device check
`verify-main-screen` and `verify-schedule` cover `AndroidManifest.xml`, so each of their flows ran once on 2026-12-25, from 10:20 to 10:40 UTC, on emulator-5580 with API 35. No phone was used.
All used the debug APK of 85df3b2fa, sha256 `a532c0334de5bdd0717115694ff47b11bd9f54c508259636db8c783e35242be0`. The driver found the same bytes installed in each run.
main1 to main4 are the four parts of `scripts/ui-verify-main-screen.ps1`. schedule1 is `scripts/ui-verify-schedule.ps1`, and banners1 is `scripts/ui-verify-schedule-banners.ps1`. Each ended with exit code 0 and `job: 0 left`. The files of the skills are unchanged.
The hash is of the picture or the video of the row. Each picture was looked at. The captures are outside every checkout.
The flows show that the app still installs, starts and works. They do not test the choice of a volume.

| Run | Row | sha256 | Verdict |
|---|---|---|---|
| main1 | root | `f510fdcda413c003f5f82e3a8ec98b3b671737d69a67319c631a8c2a0c44a791` | Met |
| main1 | schedule | `75422e4c569ad68b92811154b1baf696a3a8e948ccf465b7d852fed4baf6b8d4` | Met |
| main1 | settings | `61881a8cef9996a24c538170b4655961a949801761c8c9460ebf902cd3731fa6` | Met |
| main1 | quality-Low | `9599fbd911109f11e576aa2262075aa3f27ac60073bc80ea52db75ce0b6c0dd8` | Met |
| main1 | left-Low | `6b38e4d6f5f87dbbb96b2ad94793de4d0bc23a735f02edf13fb616923738d393` | Met |
| main1 | quality-Medium | `d244061fd455a515df55dc926a57e02d87a891947258681019971dde160cb183` | Met |
| main1 | left-Medium | `d6e1c87fd5b35c3ee84590a1b4a3367519d0f75af50a046e2d68422036e67878` | Met |
| main1 | demo | `d65bc9196933d4b00410a0104b2483ad2b189307e06938144edb4683c8b85d76` | Met |
| main1 | back | `ec40e910674a4e244f1bbd5e8b365d2d1557cd9e3346f2c9d80a49092432c061` | Met |
| main1 | base | `48b86042451a2dbe7a6fdaca9e71d0bf53ff53a6f9f78e3b1e7d35b26969935c` | Met |
| main1 | visible | `48b86042451a2dbe7a6fdaca9e71d0bf53ff53a6f9f78e3b1e7d35b26969935c` | Met |
| main1 | step-1 | `434b09f2a64d526cfe4ffea30fe74e183cbd16d86016ddb6b975ede4806320e7` | Met |
| main1 | negative | `434b09f2a64d526cfe4ffea30fe74e183cbd16d86016ddb6b975ede4806320e7` | Met |
| main1 | step-2 | `fd4f2ee217970abd92e6f1d3589f66abd13a8503efebe76f004a18b89acdfffc` | Met |
| main1 | step-3 | `a7d70e2d54612387530168a378449c1a32a98d3b3467273ee613c6ffbd3144ca` | Met |
| main1 | video, 133 s | `dfbd069cb707652c374511303bcc1e3bd643a91dc6b37e2ee7c063870a94fced` | Met |
| main2 | form | `eae6b2c133ac60c9d5085791f5aea1a48745e1e6fca03e489e687798db2a3ec8` | Met |
| main2 | invalid | `e584c188e972b22466d34c9dacda2ebcb474e7fb7ada9790591edb2510b1c20f` | Met |
| main2 | ask | `614bbd4919f530c6611c346934d7196e0c86387cdf51812d27394da8df03a29d` | Met |
| main2 | again | `922045a41ed7e2760645ec5eb961bb2e2353f59a3c246319c16d5eb56dd52e57` | Met |
| main2 | dialog | `ab40c83fb412c136e9410e7790ebf9a3aa226b8d88fb0ef564f4542345c5c286` | Met |
| main2 | large | `a6586a49a96c2bcc709d1ce9799d7e040e2e1610a1f7d3e0876be3b0fa26b9ba` | Met |
| main2 | saved | `1ad28c73952a1c65e1dc63e25ae6c23eeac2fc0f0e1add03d9a69ba2f43dc90c` | Met |
| main2 | hub | `3df846587a2963dd8b7f31be03dc5dd69023ccd71248e52e7fa78e160f545b49` | Met |
| main2 | list | `1ad28c73952a1c65e1dc63e25ae6c23eeac2fc0f0e1add03d9a69ba2f43dc90c` | Met |
| main2 | schedule-row | `ff8810520f2c05c9b129c87134e16d466b202d7ec0574efeb67ed12cc1f36163` | Met |
| main2 | opened | `3df846587a2963dd8b7f31be03dc5dd69023ccd71248e52e7fa78e160f545b49` | Met |
| main2 | returned | `1d99ebb00055f4094a5224aad88cdca3618870785910f7a3634badcafd1a70b7` | Met |
| main2 | video, 146.5 s | `74bc119dfdd04040c1a6ffac565ac57ee8236576bb4482dd3c347de101b6ddeb` | Met |
| main3 | setup | `5bf57b55e4f80497d460b9d6226e9aaa6efd0f763ef89920678d97d64ce8fed6` | Met |
| main3 | leave | `f2296f567aca07b8e08ce01517592e199a1a7518d63ab1d7c9932c6a07aed134` | Met |
| main3 | capture | `08a4b0202b5ee7d80ea0f047e1f0b487d1540b1b8c813820487d1f98f05ac2f3` | Met |
| main3 | draft | `ff0259df1006c21287199e191ecddff1ad1481d9f644d320decaa368002e522d` | Met |
| main3 | list | `2b0d1564fb8ff6e23364f2d78d3c6342b64af6d100c2e243e8787288cd9368d5` | Met |
| main3 | video, 164.2 s | `5cbf1cae400890955bdd1ba692bfcf94c3212a8e4494c5ebb981a14cfbf6da0a` | Met |
| main4 | resume | `e939f473ecc86df5ddb7228ca3eade9f51157e1ffa34076f058d45e6c7066e0f` | Met |
| main4 | room | `77a30a2af2545ed6f94b9c89a9dbd4a185c2c6517b2e8594839b936f354c6fb8` | Met |
| main4 | ok | `96eea6e60dc614f630152094bea9f530ebecdf403d54ba6ea38fca4aecfcc428` | Met |
| main4 | sheet | `31bb5246e51e1ed715ff63c6548294a9cba2876b51489773169f506b3ec66ca0` | Met |
| main4 | closed | `96eea6e60dc614f630152094bea9f530ebecdf403d54ba6ea38fca4aecfcc428` | Met |
| main4 | fair | `f3d193ea09d3d7a065c26cdfded8e7c6bb6d3b80483c50b5fded96dbac8a786d` | Met |
| main4 | kept | `f3d193ea09d3d7a065c26cdfded8e7c6bb6d3b80483c50b5fded96dbac8a786d` | Met |
| main4 | left | `4db9f751dbd3040c0b24619c4b4ebf779030f052d97e5ff51a46f6b7eebd23f0` | Met |
| main4 | video, 111.7 s | `14e3160ffdd6cc6fc166dcc9bc6a25bd4627d2bd3b0bbcfd31762a47d7c91698` | Met |
| schedule1 | list | `8fdaf9655356bbca5f5e3dd1ff7549998edfbb8b5a9961e714f2d8dbd5ef3868` | Met |
| schedule1 | route | `8efcb6e25643e65aa30876c5b3bd07be6d927e39e0c5900f3ea9f7e467cf9f81` | Met |
| schedule1 | route-2 | `d9ad555e356e18eecb1f9f652073d1d13ffe9f1458492719e6f7da2cbcbc4122` | Met |
| schedule1 | back | `f617bd978f8bb3f94b9207d8584da85c480244acdea1df6aa738527a45359f13` | Met |
| schedule1 | empty | `fb03b5d3e3d3067cf750bfa13504954a9c7747ed42a21d58b67c20cd27dbb408` | Met |
| schedule1 | negative | `fb03b5d3e3d3067cf750bfa13504954a9c7747ed42a21d58b67c20cd27dbb408` | Met |
| schedule1 | next | `01757608c3fb8fcfa77c978fb8e103920e563f7a51a888ed59d3be9a48f36f57` | Met |
| schedule1 | system-back | `cf5135cd0e177ed4c18362c6f65367941fb1cda8231e3b70237809cb51310875` | Met |
| schedule1 | video, 50.5 s | `5ce7c8d2092d001c7e524a68664ea7cf70aa5938405377141b50dafcff6e873d` | Met |
| banners1 | permission | `9689bb2cbd1e23fc88bff307ceacc41ceb511e0b1dfe3293df340f26dec5336f` | Met |
| banners1 | settings | `484c38c967d7992c25135126c6bf82160e0364391afd4e3c3b9a1eddf595447b` | Met |
| banners1 | no-retry | `7766e5708843184debca0d3db2ff1c2dac9777980579a76978ff77545ef9bcec` | Met |
| banners1 | retry-1 | `02d195d2ed97fc95cab4a43498b974d1dc0d960ce4b1340420962b4a345c04af` | Met |
| banners1 | retry-2 | `eb7232b0d922293a7bbb46cb9415f3ff588179682376e1daf2a819df69fa8c45` | Met |
| banners1 | negative | `32983f1e6d0369f159b3433a803d3184617b37cb09b63ed3f25def571ab77e46` | Met |
| banners1 | retry-row | `62a8b640cd02fc7cca48816360299fd2979846be95ed61ab18a99bc2760f103b` | Met |
| banners1 | retry-3 | `7fa725b0426b2e6b6c216497d2995571b218160aa92f037ba85ad2e10672fa44` | Met |
| banners1 | video, 60.8 s | `e855bcd7a3cf442bc2511b2cf92edde1bedc1b1b8e40a48909fb25a87bad7781` | Met |

Size by `git diff --numstat`, the card file not counted: 18 lines, `AndroidManifest.xml` 4/1, `build.gradle.kts` 6/0, `plans/backup-restore.md` 3/3, ADR-0006 1/0.
