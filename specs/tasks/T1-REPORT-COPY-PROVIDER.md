---
id: T1-REPORT-COPY-PROVIDER
title: A copy of a report has a link that only an app with a grant can read, with a readable name in place of the random one
status: merged
depends_on: [T1-VERIFIED-REPORT-STAGING]
parallelizable_with: []
allow_paths:
  - android/app/src/main/AndroidManifest.xml
  - android/app/src/main/res/xml/report_copies.xml
  - android/app/build.gradle.kts
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportLinks.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportLinksTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/ReportExportProbeActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T1-REPORT-COPY-PROVIDER.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n -i 'FileProvider\\|<provider' on 60cf71687, android: no provider of the app and no use of the class. The merged manifest holds one provider, of androidx.startup. androidx.core comes with Compose, and the debug build already uses it. No path is frozen."
requirements:
  - R1. WHEN the app asks for a link to a verified report, ReportLinks shall make a new copy through ReportCopies and give the content URI of that copy.
  - R2. IF the stored report changed or is gone, THEN ReportLinks shall give no link.
  - R3. The provider shall share the folder reports/export/copies of the private files and no other place.
  - R4. IF an app without a grant for a link reads it, THEN Android shall refuse.
  - R5. An app that reads a link shall see the given name, the type application/pdf and the size, and no path of the app.
  - R6. The file name for other apps shall hold the type of the inspection, its New Zealand day and the reader of the report, and no address and no name of a person.
  - R7. IF the merged manifest declares another provider, or this one exported, without grants or with another list of paths, THEN the manifest check of the app shall fail.
forbid:
  - An exported provider, a second path in report_copies.xml, a file URI or a lasting grant
  - A new dependency or a new permission
  - A function that takes a file or a path in place of a VerifiedReportArtifact
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The intents of Open and Share, and the grant for the chosen app (T3-REPORT-HAND-OFF, T3-REPORT-PAGE-OPEN-SHARE)"
  - "HTML reports, notices, backups and diagnostics"
acceptance:
  - "A1 [R3] ReportLinksTest, the provider shares the folder of the copies and nothing else - ReportCopies makes a real copy, and its folder is the only entry of report_copies.xml (dod)."
  - "A2 [R6] ReportLinksTest, the name for the other app has the type, the New Zealand day and the reader - at a time whose UTC day is the day before (dod)."
  - "A3 [R7] verifyDebugBackupManifest and verifyReleaseBackupManifest read the merged manifest and compare its providers with the whole expected list (dod). Attempt evidence holds the failing run for each manifest mutant of hygiene."
  - "A4 [R1][R3][R4][R5] Attempt evidence holds the rows of section Device check, each Met with its output (reviewer-verified against the diff)."
  - "A5 [R1][R2] ReportLinks takes a VerifiedReportArtifact, passes it to ReportCopies and returns null when that gives null (reviewer-verified against the diff)."
  - "A6 StoragePlacesTest passes with one new line in PLACES, for ReportLinks, in the group that Android deletes with the data of the app (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, an empty list of paths and a file name that is the title only. Both tests of ReportLinksTest fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:verifyDebugBackupManifest :app:verifyReleaseBackupManifest :app:assembleDebug
dod_exit: 0
dod_assert: ReportLinksTest, the other tests of the package and StoragePlacesTest pass, the manifest check passes for both builds, and the debug app with its probe is built. The DoD reads no URI; A4 covers that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - the folder reports/, the whole private folder, a second path and a root-path in report_copies.xml (A1, four mutants); the day in UTC (A2); no reader in the name (A2); no type in the name (A2); an exported provider, no grants, another list of paths and a second provider in the main manifest (A3, four mutants, each with the message of the check)
doc_sync: None after merge.
---

# T1-REPORT-COPY-PROVIDER

## Deliverable
`ReportLinks.link(artifact, name)` gives a content URI of a fresh copy of a report, for another app. No page uses it yet.
`plans/report-export-core.md` says where each point of T1-SHARE-SCREEN-PRIVACY goes.

## Decisions
- The provider is `FileProvider` of androidx.core 1.16.0. It refuses to start when it is exported or gives no grants.
- The name of a copy is a random UUID, so a link tells nothing about other copies.
- The readable name is a part of the link (`displayName`), and the provider returns it to the reading app. It holds no address, because every app that gets the file shows it (ADR-0006, section 2).
- The manifest check compares the whole list of providers. A library that adds one fails the build, and a person then decides.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call. Captures go outside every checkout.
Before: `am force-stop nz.myinspection.app` and `logcat -c`. Start: `am start -n nz.myinspection.app/.platform.composition.ReportExportProbeActivity`. Wait at most three minutes for the REPORT-PROBE line.

| Row | Met when |
|---|---|
| link | The line has `_link=content://nz.myinspection.app.reports/copies/<a random UUID>.pdf?displayName=Probe%20report.pdf` |
| seen | The line has `_type=application/pdf` and `_seen=[_display_name=Probe report.pdf, _size=B]`, with the B of `_bytes=B` |
| refused | `content read --uri '<the link>'` and `content query --uri '<the link>'` from the shell, which has no grant, each give a SecurityException and no byte of the PDF |

After: `am force-stop`, then `run-as nz.myinspection.app rm -r cache/probe-report`.
The provider keeps the folder of the probe until the process ends. So stop the app before another check.

## Order
- It waits for T1-VERIFIED-REPORT-STAGING and shares no file with T3-REPORT-PAGE.
- T5-RESTORE-SWAP and T5-ERASURE-RUN also change `StoragePlacesTest.kt`. Do not run it beside one of them.

## Not proven
The drafter ran no emulator. That another app opens the link with a grant is the device check of T3-REPORT-PAGE-OPEN-SHARE.

## Drafting evidence
Runs of 2026-12-29 on 60cf71687 with the draft of T1-VERIFIED-REPORT-STAGING and T3-REPORT-PAGE.
- GREEN, in Gradle: the two tests of ReportLinksTest and StoragePlacesTest, the manifest check of both builds and the debug build passed (exit 0).
- RED, with the Kotlin compiler and TestNG: both tests of ReportLinksTest failed on their assertions.
- Mutants: the four of the XML file and the three of the name failed. The unchanged control passed.
- The provider check ran as a program on the merged debug manifest. The manifest passed, and the four changed copies of hygiene failed.

## Size estimate
A prototype changes 83 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
