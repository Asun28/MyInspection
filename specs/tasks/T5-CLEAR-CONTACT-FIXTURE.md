---
id: T5-CLEAR-CONTACT-FIXTURE
title: One debug-only scenario opens the retention screen with a clear that succeeds and a clear that core rejects, and the release APK holds none of it
status: todo
depends_on: [T5-CLEAR-CONTACT-RESULT, T2-NOTICE-SCROLL-FIXTURE, T0-UI-VERIFY-HOST-THEME]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/RetentionVerification.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/RetentionVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - specs/tasks/T5-CLEAR-CONTACT-FIXTURE.md
sweep: "git grep on ae26ed2f for scenarios and RetentionSettingsScreen under android/app/src. Three tests read the host index: ScheduleVerificationTest its first five names, NoticeVerificationTest its last four, and NoticeScrollVerificationTest, which T2-NOTICE-SCROLL-FIXTURE adds, the whole list."
requirements:
  - R1. The host index shall list Retention clear after the four Schedule scenarios and before Notice scroll.
  - R2. Retention clear shall render RetentionSettingsScreen on two made-up tenancies past their retention window, one with a tenant name and one without.
  - R3. WHEN the user confirms a clear of the named tenancy, the scenario shall stay in progress for 15 s, then set its row to PURGED and the state to Idle.
  - R4. WHEN the user confirms a clear of the tenancy without a name, the scenario shall stay in progress for 15 s, then fail with RetentionPeriodNotElapsed and change no row.
  - R5. The scenario shall report the start and the end of each clear to the host line Last event.
  - R6. WHEN Android recreates the Activity, the scenario shall keep a cleared row, the last result and a running clear with its end time, and shall end each clear once.
  - R7. The scenario shall open no database, file or network. The release APK shall hold no class of nz.myinspection.app.verification.
forbid:
  - A change under android/app/src/main/ or android/core/, to the debug manifest or a build file, or to ScheduleVerification.kt, NoticeVerification.kt or NoticeScrollVerification.kt
  - A change to NoticeScrollVerificationTest other than the name Retention clear in the expected index
  - A new dependency; real property, tenant or account data
non_goals:
  - "The device check of the dialog: a tap outside it, the typed word, the running clear, the rejection and a rotation. It needs the emulator and gets its own verify card."
  - "The code that calls ContactRetentionService, and navigation to this screen: the card that wires the settings page"
  - "A JVM, Robolectric or instrumented test of a composable"
acceptance:
  - "A1 [R1] NoticeScrollVerificationTest - in the host index, Retention clear stands directly after the four Schedule scenarios and directly before Notice scroll. Every other entry stays as on the base (dod)."
  - "A2 [R2][R3][R5] RetentionVerificationTest - a clear of sample-a is InProgress until it ends. Then its row is PURGED without a name, the other row is unchanged, the state is Idle, and both reports are present (dod)."
  - "A3 [R2][R4][R5] RetentionVerificationTest - a clear of sample-b ends as Failed with RetentionPeriodNotElapsed. No row changes, and both reports are present (dod)."
  - "A4 [R6] RetentionVerificationTest - a fixture built from the saved run of a running clear is InProgress, has the rest of the 15 s left, and ends that clear once. A third fixture reads the row as PURGED (dod)."
  - "A5 [R7] The DoD builds the release APK. Its dex files hold MainActivity and no class of nz.myinspection.app.verification (dod)."
  - "A6 [R1] ScheduleVerificationTest, NoticeVerificationTest and the other test of NoticeScrollVerificationTest pass unchanged in the same Gradle run (dod)."
  - "A7 [R2][R3][R4][R6] The scenario holds its run with rememberSaveable, passes the rows and the state of the fixture to RetentionSettingsScreen, and ends a running clear at its end time (reviewer-verified against the diff)."
  - "A8 [R7] The scenario and its fixture call no database, file or network API (reviewer-verified against the diff)."
  - "A9 RED first - with the tests, a fixture whose finish ends no clear and that forgets the end time, and no index entry, the DoD exits 1 on the assertions of A1 to A4. Attempt evidence holds the exit code and the test names."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.RetentionVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest" :app:assembleRelease && node -e "const fs=require('fs'),zl=require('zlib'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const b='android/app/build/outputs/apk/release/',m=b+'output-metadata.json';if(!fs.existsSync(m))f('missing '+m);const e=JSON.parse(fs.readFileSync(m,'utf8')).elements||[];if(e.length!==1||!e[0].outputFile||!fs.existsSync(b+e[0].outputFile))f('expected one release APK in '+m);const z=fs.readFileSync(b+e[0].outputFile),x=[],end=z.lastIndexOf(Buffer.from([80,75,5,6]));if(end<0)f('no zip directory in the release APK');let q=z.readUInt32LE(end+16);for(let i=z.readUInt16LE(end+10);i>0;i--){const k=z.readUInt16LE(q+10),cs=z.readUInt32LE(q+20),nl=z.readUInt16LE(q+28),n=z.toString('utf8',q+46,q+46+nl),lo=z.readUInt32LE(q+42);q+=46+nl+z.readUInt16LE(q+30)+z.readUInt16LE(q+32);if(!(/^classes[0-9]*[.]dex/.test(n)&&n.endsWith('.dex')))continue;const s=lo+30+z.readUInt16LE(lo+26)+z.readUInt16LE(lo+28),d=z.subarray(s,s+cs);x.push(k===8?zl.inflateRawSync(d):d)}const has=t=>x.some(d=>d.includes(Buffer.from(t)));if(!has('Lnz/myinspection/app/MainActivity;'))f('the release dex search does not find MainActivity, so it cannot show an absence');if(has('Lnz/myinspection/app/verification/'))f('the release APK holds a class of the package nz.myinspection.app.verification');console.log('[DOD-PASS] the four verification test classes pass; the release APK holds MainActivity and no class of nz.myinspection.app.verification')"
dod_exit: 0
dod_assert: Gradle runs the four verification test classes and builds :app:assembleRelease. The node check then prints [DOD-PASS] only when a dex file of the release APK holds MainActivity and none holds a class of nz.myinspection.app.verification. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - the index drops Retention clear, or lists it after Notice scroll (A1, two mutants); start leaves the state Idle, finish clears no row, finish clears both rows (A2, three mutants); finish rejects nothing, the rejection is AlreadyPurged, a rejected clear clears a row (A3, three mutants); a restored clear waits 15 s again, a clear ends twice (A4, two mutants); a class of the verification package in src/main (A5, [DOD-FAIL] the release APK holds a class)
doc_sync: None after merge.
---

# T5-CLEAR-CONTACT-FIXTURE

## Deliverable
The debug host opens the retention screen, so a device check can drive its dialog (issue #708, option A, item 3).
- New: `RetentionVerification.kt` with `RetentionFixture` and the scenario `Retention clear`, and `RetentionVerificationTest`.
- Changed: the `scenarios` line and two comments of `UiVerificationActivity.kt`, and the expected index of `NoticeScrollVerificationTest`.

This is card 3 of 3 for issue #708.

## Why
Issue #708: "The screen has no caller and no debug fixture, so nothing here was seen on a device."
On ae26ed2f, `git grep` finds `RetentionSettingsScreen(` only at its definition.
Cards 1 and 2 leave their Compose lines to the reviewer: the error colors, the tap outside the dialog, the blocked Back and the keyboard options. A device check needs a way to open the screen.

## Design notes
- `sample-a` has the name `Sample Tenant`, and its clear succeeds. `sample-b` has no name, so its dialog title shows the short id, and its clear is rejected.
- `start` sets `InProgress` and the end time, and `finish` ends the clear. The JVM test calls both with a fixed clock, so it needs no timer.
- `RetentionRun` is the whole state, and `rememberSaveable` keeps it. After a rotation the scenario waits only for the rest of the 15 s.
- The end time uses `SystemClock.elapsedRealtime`, which runs on when Android recreates the Activity or its process.
- The scenario calls `finish` 15 s after the start. One driver step took 4 to 8 s on this host (T4-SCHEDULE-UI-VERIFY, Facts), so a step can read the running clear.
- The fixture holds the contract of the caller that T5-CLEAR-CONTACT-RESULT states: the row and `Idle` change together, and a rotation keeps the running clear.
- `RetentionPeriodNotElapsed` stands for the four rejections. PurgeUiStateTest checks the text of each.

## Order
- T0-UI-VERIFY-HOST-THEME (todo) runs first. It changes the theme line and the imports of `UiVerificationActivity.kt`.
- T2-NOTICE-SCROLL-FIXTURE (todo) runs first. Its A1 requires the exact index without `Retention clear`, so this card updates that test after it.
- T2-NOTICE-MISSING-INPUT (todo, issue #707) adds `Notice center` and `Notice copied` to the same index and test, after `Notice scroll`. Either order works, one after the other. The later card keeps the entries of the earlier one.
- The two prototypes conflict only in the expected index of `NoticeScrollVerificationTest`. Both orders end in the same files, and the DoD of this card passed on them.
- T4-SCHEDULE-UI-VERIFY and T2-NOTICE-UI-VERIFY (both todo) cover `UiVerificationActivity.kt` with a Sync commit, so this card merges before them. The registration commit adds it to the `depends_on` of T4-SCHEDULE-UI-VERIFY, on which T2-NOTICE-UI-VERIFY depends.
- IF one of them merged before this card ships, THEN its Sync commit no longer covers the index. The lane stops before ship and reports.

## Size estimate
A prototype on the prototypes of T5-CLEAR-CONTACT-RESULT and T2-NOTICE-SCROLL-FIXTURE changes 116 lines by `git diff --numstat`, 111 added and 5 deleted.
The budget of 120 is the stop limit of issue #708. The card file does not count.

## Drafting evidence
- RED: the DoD exited 1. The index test and the three tests of RetentionVerificationTest failed on assertions, and the other 11 tests passed.
- RED and the mutants ran before card 1 keyed its dialog. The fixture, its test and the host are the same since then. Green ran on ae26ed2f.
- Green: the DoD exited 0 in 81 s, with 15 tests passed and `[DOD-PASS]`.
- All 11 mutants of `hygiene` failed as named. An unmutated rewrite passed.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root. The `node -e` part is the release check of T2-NOTICE-VERIFY-FIXTURES.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
TestNG runs all tests on one instance of the test class. The first tests shared a report list, so two of them failed on the finished fixture. Commit 137e901a gives each test its own run and weakens no assertion. The RED was then repeated.

| Item | Proof | Result |
|---|---|---|
| A1 | NoticeScrollVerificationTest, `the host index puts Notice scroll between...` | pass; both index mutants fail this test |
| A2 | RetentionVerificationTest, `a clear of the named tenancy runs, then clears only its row` | pass; start leaves Idle, clears no row and clears both rows each fail it |
| A3 | RetentionVerificationTest, `a clear of the tenancy without a name runs, then is rejected and changes no row` | pass; rejects nothing, AlreadyPurged and a rejected clear that clears a row each fail it |
| A4 | RetentionVerificationTest, `a recreated fixture waits for the rest of a running clear and ends it once` | pass; waits 15 s again and ends twice each fail it |
| A5 | the `node` check of the DoD | [DOD-PASS]; with a class of the package in src/main: exit 1, [DOD-FAIL] the release APK holds a class |
| A6 | ScheduleVerificationTest (5), NoticeVerificationTest (6), the other test of NoticeScrollVerificationTest | pass, unchanged |
| A7 | read in `retentionScenario`: rememberSaveable holds the run, the screen gets `fixture.rows` and `fixture.purge`, the LaunchedEffect waits for `remainingMs` and calls `finish` | for the reviewer |
| A8 | read in the imports and the body of `RetentionVerification.kt`: no database, file or network API | for the reviewer |
| A9 | the DoD on the stub of 586ead9a, with the tests of 586ead9a and again with those of 137e901a | exit 1 both times; the test of A1 and the three tests of RetentionVerificationTest fail on assertions |

- DoD on 137e901a, run twice, the second time with `--rerun`: exit 0, 16 tests, 0 failed, [DOD-PASS].
- All mutants of one Gradle run failed with a green control. Three more than `hygiene` names also failed: the cleared row keeps its name, 14 s in place of 15 s, and a tenancy inside its retention window.
- Guards: the early return of `finish` (ends twice), the row filter (clears both rows) and the rejected id (rejects nothing) each have a mutant above.
- Changed lines by `git diff --numstat` without the card file: 119 of 120.
- No device and no emulator ran.
