---
id: T1-APK-OFFLINE-VERIFY
title: The build refuses a merged manifest with a network permission, its own network rules or a new component that other apps can start
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/build.gradle.kts
  - docs/SECURITY.md
  - specs/tasks/T1-APK-OFFLINE-VERIFY.md
sweep: "On 92359bd4f, git grep for forbiddenPermissions, permissionTags and declaredForbidden finds android/app/build.gradle.kts only. Outside specs/tasks, READ_MEDIA_IMAGES stands in that file and in the record docs/DELIVERY-LOG.md. No tracked file sets networkSecurityConfig. .github/workflows/ci.yml:188 runs `gradlew build`, which runs `:app:check` and so both manifest checks."
requirements:
  - R1. IF a direct child of a merged manifest whose element name starts with `uses-permission` names a permission outside the list of R2, THEN the manifest check of that variant shall fail and name the element and the permission.
  - R2. The list of allowed permissions shall hold exactly the eight permissions of section Facts, and INTERNET is not one of them.
  - R3. IF the application element of a merged manifest sets networkSecurityConfig of the Android namespace, under any prefix, THEN the manifest check shall fail and name the value.
  - R4. IF a merged activity, activity-alias, service or receiver lacks android:exported="false", needs neither DUMP nor BIND_JOB_SERVICE, and is not on the list of its variant, THEN the manifest check shall fail and name it.
  - R5. The list of open components shall hold MainActivity, PlatformSpikeActivity and PreviewActivity for the variant debug, and MainActivity alone for each other variant.
  - R6. IF a copy of the merged manifest with one added entry of A2 or A3 does not give that entry as its only problem, THEN the manifest check shall fail and name each such entry.
  - R7. Section 2.1 of docs/SECURITY.md shall make the statements (a) to (f) of A5.
  - R8. The debug APK shall stay the same, byte for byte.
forbid:
  - A new dependency, plugin or script, or a change under scripts/ or .github/
  - A change to an AndroidManifest.xml
  - A change to what another check of the manifest task accepts or refuses
non_goals:
  - "`<queries>`, `<permission>` declarations and android:sharedUserId. The check ignores them"
  - "The content of a network security config. The check refuses the attribute, whatever the file says"
  - "Providers. The check of T1-REPORT-COPY-PROVIDER in the same task compares their whole list"
  - "An observation of the running app. T7-SMOKE-POLISH A1 and the release drill of docs/SECURITY.md hold it"
acceptance:
  - "A1 [R1][R3][R4] `:app:verifyDebugBackupManifest` and `:app:verifyReleaseBackupManifest` pass on the real merged manifests (dod)."
  - "A2 [R1][R3][R4][R6] Both tasks refuse a copy with each of these entries alone: uses-permission INTERNET; uses-permission-sdk-23 READ_MEDIA_IMAGES; an activity with exported true; an activity-alias with exported @bool/other; a service without exported; an exported receiver with another permission; a networkSecurityConfig; a networkSecurityConfig under another prefix than android: (dod)."
  - "A3 [R4][R5][R6] The release task also refuses a copy with PlatformSpikeActivity and a copy with PreviewActivity. A variant that is not named debug gets the strict list (dod; the variant rule is reviewer-verified against the diff)."
  - "A4 [R2] The permission list equals the table of section Facts. The new check takes the place of forbiddenPermissions, permissionTags and declaredForbidden, which are gone, and it still refuses READ_MEDIA_IMAGES and READ_EXTERNAL_STORAGE (reviewer-verified against the diff)."
  - "A5 [R7] The text names both tasks and their file, and says: (a) a permission outside the list fails, and INTERNET is outside; (b) a networkSecurityConfig fails; (c) an activity, alias, service or receiver without android:exported=\"false\" fails, with its exceptions; (d) `:app:check` runs both tasks; (e) the card that introduces INTERNET changes the list and meets the conditions of the line above; (f) the gate does not show what the app sends (reviewer-verified against the diff)."
  - "A6 RED first: one DoD run on the test commit exits 1, and Attempt evidence holds it. In that commit `offlineProblems` returns an empty list. Both tasks fail on the assertion of R6, which names eight entries for debug and ten for release."
  - "A7 [R8] Attempt evidence holds the sha256 of app-debug.apk from `:app:assembleDebug` in the card worktree, first on the base and then, without a clean, on the candidate. The two are equal. Then no part of the skill verify-main-screen is due. IF they differ, THEN parts 1 to 8 are due before the ship (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:verifyDebugBackupManifest :app:verifyReleaseBackupManifest
dod_exit: 0
dod_assert: Both merged manifests pass their check, and both tasks refuse each copy of A2 and A3. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 100
hygiene: R4 mutants - in `offlineProblems` and its lists: INTERNET on the list; only the tag uses-permission; no networkSecurityConfig line; only the prefix android:; only exported true counts; any permission closes a component; each of the four tags gone; the debug list for release; the strict list for debug; no BIND_JOB_SERVICE. In the manifest: INTERNET; READ_EXTERNAL_STORAGE with maxSdkVersion; a networkSecurityConfig; an exported service; INTERNET, the config and the service under another prefix. Each fails a manifest task
doc_sync: None after merge. The candidate holds the text.
---

# T1-APK-OFFLINE-VERIFY

## Deliverable
A build fails when a library or an edit adds a permission, a network security config, or a component that other apps can start.

## Why
Issue #992. The app has no INTERNET permission, and docs/SECURITY.md 2.1 promises work without a network. A library can add a permission or an exported component through the manifest merge, and today no check sees that.
The present check knows two refused permissions, READ_MEDIA_IMAGES and READ_EXTERNAL_STORAGE. It passes INTERNET.
Ruling D43 of 2027-01-01 puts the check into the manifest tasks that exist.

## Facts
- `verify<Variant>BackupManifest` reads `SingleArtifact.MERGED_MANIFEST` of its own variant. Gradle makes that file, or finds it up to date, in the same run, and a missing file fails the build. So no result of another variant or of an older build can count (A2 of the issue).
- In a debug build, that file and the manifest that Gradle puts into the APK have the same bytes.
- The manifest merge keeps another prefix for the Android namespace. So the check reads the attributes by namespace, and the parser of the task gets `isNamespaceAware`.
- The eight permissions of the merged manifests, debug and release:

| Permission | From |
|---|---|
| POST_NOTIFICATIONS, FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC, WAKE_LOCK, CAMERA | the app |
| ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED | androidx.work |
| nz.myinspection.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION | androidx.core, level signature |

- ACCESS_NETWORK_STATE reads the state of the network. It opens no connection.
- Android ignores usesCleartextTraffic from API 24 when a network security config is present (Android documentation of the application element). The minimum API of the app is 26, so the present check of usesCleartextTraffic is not enough.
- Components that other apps can start without a permission: MainActivity in both variants. In debug also PlatformSpikeActivity and PreviewActivity of androidx.compose.ui.tooling.
- The other exported components need DUMP (debug probes, two receivers of androidx) or BIND_JOB_SERVICE (the job service of androidx.work). docs/SECURITY.md section 2.2 says the same of the storage probe.

## Decisions
- **A list of allowed entries, not of refused ones.** A new permission needs a decision and one line here.
- **The check tests itself in the build.** The real manifests meet the contract, so they cannot show that the check refuses something. Each run adds one refused entry to a copy of the real merged text.
- **The debug list is for the name `debug` only.** A new variant gets the strict list.
- **No network security config, not even a strict one.** The app makes no request now. The card that brings INTERNET decides on both.
- **The PR closes issue #992.** It says that A3 of the issue, no hidden network use at run time, is not verified, and that T7-SMOKE-POLISH A1 and the release drill of docs/SECURITY.md hold it.

## Not proven
- What the app sends at run time (A3 of the issue, which accepts "not verified"). The manifest is no proof of it.
- The release APK. The check reads its merged manifest, as the other checks of this task do.
- A component that is opened at run time by `registerReceiver`.
- Traffic of another app that gets an intent or a file of this app. docs/SECURITY.md 2.1 allows a cloud provider behind SAF.

## Order
Free. It shares `android/app/build.gradle.kts` with T1-APP-BOUNDARY-ASSEMBLY, T1-SHARE-SCREEN-PRIVACY, T6-TEMPLATES-REST and T7-LOCAL-HEALTH-RELEASE, which are all todo, and `docs/SECURITY.md` with T5-ERASURE-DOCS, also todo.
A later card that adds a permission needs `android/app/build.gradle.kts` in its allow_paths: the remote suggestions of T7 (INTERNET) and T2-AUDIO-EVIDENCE (RECORD_AUDIO) do not have it yet.

## Drafting evidence
Runs of 2027-01-01 with Gradle on 37099bfe3.
- GREEN, the `dod_command` on the prototype: exit code 0.
- RED, the form of A6: exit code 1. Both tasks failed with "The offline check does not refuse", and named 8 entries for debug and 10 for release.
- Mutants: the 20 of `hygiene` ran in 6 builds, grouped so that each one has a message of its own. Each was named in a failed task.
- APK: on 33d172e90 `:app:assembleDebug` gave the sha256 13fc5b80...c06c8 without the prototype and with it. The second build found `:app:packageDebug` up to date, so each input of the APK was the same.
- A first prototype read only names with the prefix android:. It passed a networkSecurityConfig under another prefix, so R3 and the last copy of A2 cover that form.

## Size estimate
A prototype changes 56 lines by `git diff --numstat`, added/deleted: `build.gradle.kts` 41/14, `docs/SECURITY.md` 1/0.
IF a review repair takes the count above 100, THEN the lane stops before ship and reports a split: the components (R4, R5) become a card of their own.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0.

## Attempt evidence
Test commit c3c2c4b1e, candidate code 611d4959b, base ebbb97e17. All builds ran in the card worktree, without a clean, in the order of this section.

| Item | Proof | Result |
|---|---|---|
| A1 | The `dod_command` on 611d4959b | Exit 0. Both tasks pass on their merged manifest |
| A2 | The same run. Each task checks its eight copies | No copy is missed. Groups 1, 2 and 4 below show that each copy can fail |
| A3 | The same run, and the line `val open` of the diff | The release task refuses both activities. Group 2 shows that they can fail. Only the name `debug` opens the longer list |
| A4 | The diff, and both merged manifests read after a last run of the `dod_command` (exit 0), which followed the mutants | The list and each manifest hold the same eight permissions. The three old names are gone. Manifest run 1 refuses READ_EXTERNAL_STORAGE, and a copy of A2 holds READ_MEDIA_IMAGES |
| A5 | The new line of `docs/SECURITY.md` 2.1 | Holds (a) to (f) |
| A6 | The `dod_command` on c3c2c4b1e, where `offlineProblems` returns an empty list | Exit 1. Both tasks fail with "The offline check does not refuse": 8 entries for debug, 10 for release |
| A7 | sha256 of `app-debug.apk` after `:app:assembleDebug` | Base ebbb97e17 and candidate 611d4959b: 13fc5b8020875d26ee8849196a8a60d156dad6cd815383020431541b3b5c06c8. The candidate build did not write the file again, so Gradle found each input of the APK unchanged. No part of verify-main-screen is due |

Mutants on 611d4959b. Each run ended with exit code 1 in both tasks, and the worktree was clean after the last one.

| Run | Change | The message names |
|---|---|---|
| 1 | INTERNET on the list; only the tag uses-permission; no networkSecurityConfig line; none of the four tags | each copy of A2 and A3 |
| 2 | only exported true counts; any permission closes; the debug list for release | alias and service; receiver; the two debug activities, in release only |
| 3 | the strict list for debug; neither DUMP nor BIND_JOB_SERVICE | the two debug activities, in debug only; SystemJobService and the components behind DUMP |
| 4 | only the prefix android: | networkSecurityConfig @xml/prefix alone |
| 5 | no `isNamespaceAware` | each permission and component of the real manifest |
| Manifest 1 | INTERNET; READ_EXTERNAL_STORAGE with maxSdkVersion; a networkSecurityConfig; an exported service | all four |
| Manifest 2 | INTERNET, the config and the service under another prefix | all three |

Runs 1 and 2 change several conditions at once. Each copy holds one entry, and one condition decides about it, so each name belongs to one change.
No copy shows it when the line that checks the real manifest is gone. Runs 3 and 5 and the two manifest runs fail on that line.
The prototype let an empty networkSecurityConfig pass. The candidate refuses the attribute with any value. No copy holds an empty one.
