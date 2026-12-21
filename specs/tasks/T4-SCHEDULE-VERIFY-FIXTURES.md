---
id: T4-SCHEDULE-VERIFY-FIXTURES
title: Four debug-only Schedule scenarios run ScheduleScreen through the real SchedulePresenter with fake ports, and the release APK holds none of them
status: todo
depends_on: [T0-UI-VERIFY-HOST]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/ScheduleVerification.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/ScheduleVerificationTest.kt
  - specs/tasks/T4-SCHEDULE-VERIFY-FIXTURES.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The host index shall list Schedule list, Schedule empty, Schedule permission and Schedule retry, in this order, right after Host check.
  - R2. Each Schedule scenario shall render ScheduleScreen from the state of a real SchedulePresenter at API 35, at FixtureClock.now in FixtureClock.zone.
  - R3. WHEN a fixture action calls the presenter, the fixture shall publish the presenter state afterwards, so that the screen redraws.
  - R4. WHEN a row is tapped, the route port shall report Route <propertyId> <type>, and the fixture shall settle the route, so that the next tap routes again.
  - R5. The Schedule list scenario shall load three made-up rows - one due 5 days after FixtureClock.now, one first inspection and one one-off.
  - R6. The Schedule empty scenario shall load no row.
  - R7. WHILE the permission port refuses, the Schedule permission scenario shall show the blocked banner beside the three rows, and its recovery shall report Notification settings.
  - R8. The Schedule retry scenario shall ask for the reminder of the due row. Its registration port shall fail the first two attempts permanently, admit the third and report each attempt.
  - R9. WHEN Retry is tapped, the fixture shall call SchedulePresenter.onRetry.
  - R10. No fake port shall register work, post a notification, open settings or write a file. The release APK shall hold no class of nz.myinspection.app.verification.
  - R11. FixtureClock in UiVerificationActivity.kt shall hold the one fixed instant 2026-12-21T21:00:00Z and the zone Pacific/Auckland of every fixture.
forbid:
  - A change under android/app/src/main/, android/core/, android/gradle/, scripts/, .claude/, .github/ or plans/, a change to the debug manifest, a build file, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to ScheduleScreen, SchedulePresenter, ScheduleReducer or the copy they show
  - A new dependency or version; a database, a file write, WorkManager, ReminderScheduler, a notification, a settings intent or a network call in a fixture
  - Real property, tenant or account data
non_goals:
  - "The verify-schedule skill and flow that drive these scenarios on the emulator: card 5, T4-SCHEDULE-UI-VERIFY"
  - "The Notice scenarios: card 4, T2-NOTICE-VERIFY-FIXTURES"
  - "A filter, loading or scroll-restore scenario"
  - "A JVM, Robolectric or instrumented test of a composable; ScheduleVerificationTest drives the fixture class, and card 5 drives the screens"
  - "Production navigation to the Schedule screen, which stays with T2-CAPTURE-UI"
acceptance:
  - "A1 [R1] ScheduleVerificationTest - the first five names of the host index are Host check, Schedule list, Schedule empty, Schedule permission and Schedule retry (dod)."
  - "A2 [R3][R4][R5] ScheduleVerificationTest - after start the published screen holds three rows. Taps on two rows report Route sample-b ANNUAL, then Route sample-c INGOING (dod)."
  - "A3 [R6] ScheduleVerificationTest - the empty scenario publishes NoContentEmpty (dod)."
  - "A4 [R7] ScheduleVerificationTest - with the permission refused, the published state has the blocked banner and three rows. Open settings reports Notification settings (dod)."
  - "A5 [R3][R8][R9] ScheduleVerificationTest - the failure banner shows after start and after the first Retry, with the rows kept. The second Retry clears it. The reports are Registration 1 failed, Registration 2 failed, Registration 3 admitted (dod)."
  - "A6 [R10] The DoD builds the release APK. Its dex files hold MainActivity and no class of nz.myinspection.app.verification (dod)."
  - "A7 [R2][R10][R11] ScheduleScenario passes FixtureClock.now, FixtureClock.zone and the fixture's event, retry and openSettings to ScheduleScreen. Each fake port only reports (reviewer-verified against the diff)."
  - "A8 RED first - with ScheduleVerificationTest on the base of this card, the DoD exits 1 at :app:compileDebugUnitTestKotlin with Unresolved reference; the exit code and the first error line are in Attempt evidence."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.ScheduleVerificationTest" :app:assembleRelease && node -e "const fs=require('fs'),zl=require('zlib'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const b='android/app/build/outputs/apk/release/',m=b+'output-metadata.json';if(!fs.existsSync(m))f('missing '+m);const e=JSON.parse(fs.readFileSync(m,'utf8')).elements||[];if(e.length!==1||!e[0].outputFile||!fs.existsSync(b+e[0].outputFile))f('expected one release APK in '+m);const z=fs.readFileSync(b+e[0].outputFile),x=[],end=z.lastIndexOf(Buffer.from([80,75,5,6]));if(end<0)f('no zip directory in the release APK');let q=z.readUInt32LE(end+16);for(let i=z.readUInt16LE(end+10);i>0;i--){const k=z.readUInt16LE(q+10),cs=z.readUInt32LE(q+20),nl=z.readUInt16LE(q+28),n=z.toString('utf8',q+46,q+46+nl),lo=z.readUInt32LE(q+42);q+=46+nl+z.readUInt16LE(q+30)+z.readUInt16LE(q+32);if(!(/^classes[0-9]*[.]dex/.test(n)&&n.endsWith('.dex')))continue;const s=lo+30+z.readUInt16LE(lo+26)+z.readUInt16LE(lo+28),d=z.subarray(s,s+cs);x.push(k===8?zl.inflateRawSync(d):d)}const has=t=>x.some(d=>d.includes(Buffer.from(t)));if(!has('Lnz/myinspection/app/MainActivity;'))f('the release dex search does not find MainActivity, so it cannot show an absence');if(has('Lnz/myinspection/app/verification/'))f('the release APK holds a class of the package nz.myinspection.app.verification');console.log('[DOD-PASS] ScheduleVerificationTest passes; the release APK holds MainActivity and no class of nz.myinspection.app.verification')"
dod_exit: 0
dod_assert: Gradle runs ScheduleVerificationTest and builds :app:assembleRelease. The node check then prints [DOD-PASS] only when a dex file of the release APK holds MainActivity and none holds a class of nz.myinspection.app.verification. On base the DoD exits 1 at :app:compileDebugUnitTestKotlin. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1, with the named test failing or its own [DOD-FAIL] line. Mutants and the test each must fail - retry does not publish (A5); retry skips the presenter (A5); one failure fewer (A5); the route port reports nothing (A2); the route never settles (A2); the permission port ignores its value (A4); open settings skips the presenter (A4); start ignores the rows it is given (A3); the index drops the Schedule scenarios (A1); a class of the verification package in src/main (A6, [DOD-FAIL] the release APK holds a class); the release dex control searches a missing class (A6, [DOD-FAIL] the release dex search does not find MainActivity).
sweep: "git grep on d5898472 for ScheduleVerification, FixtureClock and app/verification finds hits only in specs/tasks/T0-UI-VERIFY-HOST.md. The todo card T2-GHOST-EDGE-OVERLAY lists android/app/src/debug/ but names no file of the verification package. aidlc cards impact names T0-UI-VERIFY-HOST for UiVerificationActivity.kt and no card for the other files."
doc_sync: None after merge. plans/schedule-notice-ui-verification.md already names this card and ScheduleVerification.kt.
---

# T4-SCHEDULE-VERIFY-FIXTURES

## Deliverable
The debug host of T0-UI-VERIFY-HOST lists four Schedule scenarios. Each runs the real `ScheduleScreen` and `SchedulePresenter` on made-up rows.
- `Schedule list`: three rows. A row tap reports its route on the line `Last event:`.
- `Schedule empty`: no row, so the screen shows its empty message and `Add a property`.
- `Schedule permission`: the permission port refuses, so the blocked banner shows beside the rows.
- `Schedule retry`: the first two registrations fail and the third is admitted. Each Retry goes through the presenter.
- `FixtureClock` in `UiVerificationActivity.kt` holds the one fixed instant and zone of every fixture.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner asked Codex to design the solution on 2026-12-20 (issue comment 7882380834). This card is card 3 of its six.
Card 5, T4-SCHEDULE-UI-VERIFY, drives these scenarios on the emulator. It checks that banners precede rows, that Retry keeps the rows and that a tap routes.

## Facts read on d5898472
- `ScheduleScreen` takes the state, the instant, the zone and four callbacks. It draws the failure banner, the permission banner, then the content.
- `SchedulePresenter` takes the SDK level and four ports as constructor values. Its `state` is a plain property, not Compose state.
- At API 33 and above, `onResume` and each registration read the permission port first. A refusal sets `BLOCKED`, which shows the banner `Reminders are turned off`.
- A `PERMANENT_FAILURE` settlement sets `reminderFailed`, which shows `That reminder did not go through` and `Retry registering this reminder`. An admission clears it.
- `onRetry` replays the settled submission. A row tap sets `navigating`, which ignores the next tap until `RouteSettled`.
- The registration waiter may run inside `register`, so the presenter state is final when the call returns.
- The `:app` tests run under TestNG with one instance per class. A test source set `src/testDebug` sees the debug classes and runs in `:app:testDebugUnitTest` only.
- A drafting run of the prototype on emulator-5580 opened each Schedule scenario. Its rows for routes, the empty state, the permission banner and Retry were all Met.

## Design
- `ScheduleFixture` is a plain class. It holds a `SchedulePresenter` at API 35 with four fake ports, and a `publish` callback.
- Each fixture action calls the presenter and then passes `presenter.state` to `publish`.
- The route port reports `Route <propertyId> <type>`. The fixture then dispatches `RouteSettled`, because it has no destination.
- The registration port counts attempts. Attempts up to `failures` settle with `ENQUEUE_SUBMIT_FATAL`, later ones with `CALLBACK_CONFIRMED_ADMISSION`. Each attempt reports `Registration <n> failed` or `Registration <n> admitted`.
- The settings port reports `Notification settings`. `Add a property` reports its name.
- `ScheduleScenario` keeps the published state in `mutableStateOf` and starts the fixture in a `LaunchedEffect`. So the first report is not a state write during composition.
- `FixtureClock` is an object, not two top-level values, so `ScheduleVerification.kt` and `UiVerificationActivity.kt` have no initialisation cycle.
- `scenarios` becomes `internal`, so that the test can read the index.

## Size estimate
The prototype on d5898472, with the prototypes of cards 1 and 2 applied, changes 133 lines.
They are 72 in ScheduleVerification.kt, 10 in UiVerificationActivity.kt and 51 in ScheduleVerificationTest.kt.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. That leaves 17 lines for the run edits of this file.
Keep Attempt evidence to at most 12 appended lines: the RED line, the DoD line, the mutant results in at most 6 lines, and the run facts.
That leaves 5 lines for other edits of this file, such as the status.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe.
  Gradle runs offline without a daemon and with the Kotlin compiler in process, so it leaves no process.
  The `node -e` payload holds no `"`, `%`, `$`, backtick or backslash. It reads the release APK named by its `output-metadata.json`.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
Four debug-only Schedule scenarios in the verification host run `ScheduleScreen` through the real `SchedulePresenter` with fake ports.

### Why / Intent
GitHub issue 656, card 3 of 6. Card 5 drives these scenarios on the emulator.

### How / Behaviour
`ScheduleFixture` calls the presenter and republishes its state after each action. Fake ports report each route, registration and settings call to the host line `Last event:`.

### System impact
Debug sources and one debug unit test only. No main source, manifest, dependency, workflow or script changes.

### Security
The fixtures hold made-up rows. No fake port registers work, posts a notification, opens settings or writes a file.

### Tests and review
ScheduleVerificationTest drives each scenario through the fixture. The DoD also checks that the release APK holds no class of the verification package. R3 reviews the candidate.

### Risk
Low. The change is in debug sources, and the DoD checks that the release APK holds none of them.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
None. `plans/schedule-notice-ui-verification.md` already names this card.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A8 | DoD with the test only, commit `3b2babdd` on base `77f4d2f0` | exit 1 at `:app:compileDebugUnitTestKotlin`: `ScheduleVerificationTest.kt:21:23 Unresolved reference 'scheduleFixtures'.` |
| A8 behavioural | DoD on stubs: index without the Schedule scenarios, each action publishes `ScheduleReducer.initial()` | exit 1, 5 of 5 tests fail, for example `expected [NoContentEmpty] but found [Loading]` |
| A1-A6 | DoD on the candidate | exit 0, `[DOD-PASS] ScheduleVerificationTest passes; the release APK holds MainActivity and no class of nz.myinspection.app.verification` |
| A7 | `ScheduleScenario` and the four fake ports in the diff | for the reviewer |
| hygiene | 11 mutants of field `hygiene`, one at a time, each file restored by SHA-256 | 11 killed, each DoD exit 1: M1-M3 the retry test, M4-M5 the list test, M6-M7 the permission test, M8 the empty test, M9 the index test, M10 and M11 their own `[DOD-FAIL]` line |
| guards | `++attempts <= failures` loosened to `<` | DoD exit 1, the retry test fails. `if (presenter.state.navigating)` loosened to always: equivalent, because `RouteSettled` on a state that is not navigating changes nothing |
