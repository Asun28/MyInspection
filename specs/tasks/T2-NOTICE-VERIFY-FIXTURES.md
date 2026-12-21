---
id: T2-NOTICE-VERIFY-FIXTURES
title: Four debug-only Notice scenarios run NoticeComposeScreen with the real entered-time and suggestion copy, blocked and not blocked, and the release APK holds none of them
status: todo
depends_on: [T0-UI-VERIFY-HOST, T4-SCHEDULE-VERIFY-FIXTURES]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - specs/tasks/T2-NOTICE-VERIFY-FIXTURES.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The host index shall end with Notice blocked, Notice two reasons, Notice valid and Notice recorded, in this order.
  - R2. Each Notice scenario shall render NoticeComposeScreen with one fixed NoticeComposeUi and the actions of noticeActions.
  - R3. The fixtures shall build each entered time with noticeEnteredTimeText and each suggestion with noticeSuggestionText, from a NoticeGeneration.Blocked at FixtureClock.now in FixtureClock.zone.
  - R4. Notice blocked shall be BLOCKED with the one reason NOTICE_TOO_SHORT, entered 30 hours after FixtureClock.now, and a suggestion one day later.
  - R5. Notice two reasons shall be BLOCKED with NOTICE_TOO_SHORT and OUTSIDE_VISIT_WINDOW, entered 34 hours after FixtureClock.now, and no suggestion.
  - R6. Notice valid shall be VALID with a passed check, and Notice recorded shall be RECORDED with a failed check. Both shall carry the entered time and the suggestion of Notice blocked.
  - R7. WHEN an action of noticeActions is called, it shall report its name. onCopy shall return null, so that the screen writes no clipboard.
  - R8. No action shall send a notice, record a delivery or write a file. The release APK shall hold no class of nz.myinspection.app.verification.
forbid:
  - A change under android/app/src/main/, android/core/, android/gradle/, scripts/, .claude/, .github/ or plans/, a change to the debug manifest, a build file, ScheduleVerification.kt, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to NoticeComposeScreen, NoticeComposeUi, NoticeService or the copy helpers
  - A new dependency or version; a database, a file write, a clipboard write, a share intent, a notification or a network call in a fixture
  - Real property, tenant or account data
non_goals:
  - "The verify-notice skill and flow that drive these scenarios on the emulator: card 6, T2-NOTICE-UI-VERIFY"
  - "A presenter that maps a NoticeGeneration result to NoticeComposeUi, or the Notice center list"
  - "DRAFT and COPIED scenarios, and a delivery form that records"
  - "A JVM, Robolectric or instrumented test of a composable; NoticeVerificationTest reads the fixture states and actions, and card 6 drives the screens"
  - "Production navigation to the Notice screens, which stays with T2-CAPTURE-UI"
acceptance:
  - "A1 [R1] NoticeVerificationTest - the last four names of the host index are Notice blocked, Notice two reasons, Notice valid and Notice recorded (dod)."
  - "A2 [R3][R4] NoticeVerificationTest - Notice blocked is BLOCKED with NOTICE_TOO_SHORT only. Its English entered time is Entered inspection time: 23 Dec 2026, 16:00. Its suggestion names 24 Dec 2026, 16:00 (dod)."
  - "A3 [R3][R5] NoticeVerificationTest - Notice two reasons has both reasons, the entered time 23 Dec 2026, 20:00 and no suggestion (dod)."
  - "A4 [R6] NoticeVerificationTest - Notice valid is VALID and passed, Notice recorded is RECORDED and failed, and both carry the entered time and suggestion of A2 (dod)."
  - "A5 [R7][R8] NoticeVerificationTest - onCorrectSchedule, onCopy and onRecordDelivery report Review inspection time, Copy notice and Record delivery, and onCopy returns null (dod)."
  - "A6 [R8] The DoD builds the release APK. Its dex files hold MainActivity and no class of nz.myinspection.app.verification (dod)."
  - "A7 [R2][R8] Each Notice scenario calls NoticeComposeScreen with its state and noticeActions(report). Each action only reports (reviewer-verified against the diff)."
  - "A8 RED first - with NoticeVerificationTest on the base of this card, the DoD exits 1 at :app:compileDebugUnitTestKotlin with Unresolved reference; the exit code and the first error line are in Attempt evidence."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest" :app:assembleRelease && node -e "const fs=require('fs'),zl=require('zlib'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const b='android/app/build/outputs/apk/release/',m=b+'output-metadata.json';if(!fs.existsSync(m))f('missing '+m);const e=JSON.parse(fs.readFileSync(m,'utf8')).elements||[];if(e.length!==1||!e[0].outputFile||!fs.existsSync(b+e[0].outputFile))f('expected one release APK in '+m);const z=fs.readFileSync(b+e[0].outputFile),x=[],end=z.lastIndexOf(Buffer.from([80,75,5,6]));if(end<0)f('no zip directory in the release APK');let q=z.readUInt32LE(end+16);for(let i=z.readUInt16LE(end+10);i>0;i--){const k=z.readUInt16LE(q+10),cs=z.readUInt32LE(q+20),nl=z.readUInt16LE(q+28),n=z.toString('utf8',q+46,q+46+nl),lo=z.readUInt32LE(q+42);q+=46+nl+z.readUInt16LE(q+30)+z.readUInt16LE(q+32);if(!(/^classes[0-9]*[.]dex/.test(n)&&n.endsWith('.dex')))continue;const s=lo+30+z.readUInt16LE(lo+26)+z.readUInt16LE(lo+28),d=z.subarray(s,s+cs);x.push(k===8?zl.inflateRawSync(d):d)}const has=t=>x.some(d=>d.includes(Buffer.from(t)));if(!has('Lnz/myinspection/app/MainActivity;'))f('the release dex search does not find MainActivity, so it cannot show an absence');if(has('Lnz/myinspection/app/verification/'))f('the release APK holds a class of the package nz.myinspection.app.verification');console.log('[DOD-PASS] NoticeVerificationTest and ScheduleVerificationTest pass; the release APK holds MainActivity and no class of nz.myinspection.app.verification')"
dod_exit: 0
dod_assert: Gradle runs NoticeVerificationTest and ScheduleVerificationTest and builds :app:assembleRelease. The node check then prints [DOD-PASS] only when a dex file of the release APK holds MainActivity and none holds a class of nz.myinspection.app.verification. On base the DoD exits 1 at :app:compileDebugUnitTestKotlin. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1, with the named test failing or its own [DOD-FAIL] line. Mutants and the test each must fail - the index drops the Notice scenarios (A1); the entered time in UTC (A2); no suggestion (A2); the two-reason block gets a suggestion (A3); a failed state drops its reasons (A2); only BLOCKED carries the entered time (A4); Notice valid is COPIED (A4); Copy returns a notice (A5); the correction reports nothing (A5); Record delivery reports nothing (A5); a class of the verification package in src/main (A6, [DOD-FAIL] the release APK holds a class); the release dex control searches a missing class (A6, [DOD-FAIL] the release dex search does not find MainActivity).
sweep: "git grep on d5898472 for NoticeVerification, noticeActions and noticeScenarios finds no hit; the plan of T0-UI-VERIFY-HOST names NoticeVerification.kt. The todo card T2-GHOST-EDGE-OVERLAY lists android/app/src/debug/ but names no file of the verification package. aidlc cards impact names T0-UI-VERIFY-HOST and T4-SCHEDULE-VERIFY-FIXTURES, and no other open card, for UiVerificationActivity.kt."
doc_sync: None after merge. plans/schedule-notice-ui-verification.md already names this card and NoticeVerification.kt.
---

# T2-NOTICE-VERIFY-FIXTURES

## Deliverable
The debug host of T0-UI-VERIFY-HOST lists four Notice scenarios after the Schedule ones. Each runs the real `NoticeComposeScreen` on one fixed state.
- `Notice blocked`: short notice only, so the panel holds one reason, the entered time and a suggestion.
- `Notice two reasons`: two reasons, so the panel holds the entered time once and no suggestion.
- `Notice valid` and `Notice recorded`: not blocked, but each state carries the same entered time and suggestion. The screen must hide both.
- Every action reports its name on the line `Last event:`. Copy returns no notice, and Record delivery records nothing.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner asked Codex to design the solution on 2026-12-20 (issue comment 7882380834). This card is card 4 of its six.
Card 6, T2-NOTICE-UI-VERIFY, drives these scenarios on the emulator. It checks the order reasons, entered time, suggestion, and that both fields hide outside BLOCKED (T2-NOTICE-BLOCK-ENTERED-TIME, issue 627).

## Facts read on d5898472
- `NoticeComposeScreen(state, actions)` is stateless. It shows `enteredTime` and `suggestion` only while the status is BLOCKED.
- It shows `Review inspection time` while the status is BLOCKED or the check failed. So Notice recorded shows the correction but hides both fields.
- The Copy button writes the clipboard only when `onCopy` returns a `NoticeCopy`. It stays disabled until the share boundary is acknowledged.
- `NoticeGeneration.Blocked`, `noticeEnteredTimeText` and `noticeSuggestionText` are public in `:core`. They format `d MMM uuuu, HH:mm` in the given zone.
- NoticeService gives a suggestion only when NOTICE_TOO_SHORT is the only reason.
- `FixtureClock.now` of T4-SCHEDULE-VERIFY-FIXTURES is 2026-12-21T21:00:00Z, 22 December 10:00 in Auckland.
- A drafting run of the prototype on emulator-5580 opened each Notice scenario. Its rows for the blocked panel, the correction, two reasons, valid and recorded were all Met.

## Design
- `shortNotice` and `twoReasons` are `NoticeGeneration.Blocked` values at fixed offsets from `FixtureClock.now`.
- `noticeState(status, block, passed)` builds a `NoticeComposeUi` with made-up names. Its `enteredTime` and `suggestion` come from the two helpers, whatever the status.
- A failed state carries the reasons of its block; a passed state carries none. Only a non-BLOCKED state carries a notice text.
- `noticeActions(report)` gives every callback a report of its name. `onCopy` reports and returns null.
- `noticeStates` pairs each scenario name with its state. `noticeScenarios` maps them to `UiVerificationScenario` values.
- The `scenarios` line of `UiVerificationActivity.kt` appends `noticeScenarios` after `scheduleScenarios`. This card depends on T4-SCHEDULE-VERIFY-FIXTURES, which changes the same line.

## Size estimate
The prototype on d5898472, with the prototypes of cards 1, 2 and 3 applied, changes 106 lines.
They are 53 in NoticeVerification.kt, 2 in UiVerificationActivity.kt and 51 in NoticeVerificationTest.kt.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. That leaves 44 lines for the run edits of this file.
Keep Attempt evidence to at most 14 appended lines: the RED line, the DoD line, the mutant results in at most 7 lines, and the run facts.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe.
  Gradle runs offline without a daemon and with the Kotlin compiler in process, so it leaves no process.
  The `node -e` payload holds no `"`, `%`, `$`, backtick or backslash. It reads the release APK named by its `output-metadata.json`.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
Four debug-only Notice scenarios in the verification host run `NoticeComposeScreen` with the real entered-time and suggestion copy.

### Why / Intent
GitHub issue 656, card 4 of 6. Card 6 drives these scenarios on the emulator.

### How / Behaviour
Two blocked states show the copy; two other states carry the same copy, which the screen must hide. Every action reports to the host line `Last event:`.

### System impact
Debug sources and one debug unit test only. No main source, manifest, dependency, workflow or script changes.

### Security
The fixtures hold made-up names and text. No action sends a notice, writes the clipboard, records a delivery or writes a file.

### Tests and review
NoticeVerificationTest reads each fixture state and action. The DoD also checks that the release APK holds no class of the verification package. R3 reviews the candidate.

### Risk
Low. The change is in debug sources, and the DoD checks that the release APK holds none of them.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
None. `plans/schedule-notice-ui-verification.md` already names this card.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | NoticeVerificationTest `the host index ends with the four Notice scenarios` | pass; mutant M1 fails it |
| A2 | NoticeVerificationTest `Notice blocked has short notice only, ...` | pass; M2, M3, M5 fail it |
| A3 | NoticeVerificationTest `Notice two reasons has both reasons, ...` | pass; M4 fails it |
| A4 | NoticeVerificationTest `Notice valid passes, Notice recorded fails, ...` | pass; M6, M7 fail it |
| A5 | NoticeVerificationTest `each action only reports its name and Copy returns no notice` | pass; M8, M9, M10 fail it |
| A6 | DoD on 0db4bb44: exit 0, `[DOD-PASS] NoticeVerificationTest and ScheduleVerificationTest pass; the release APK holds MainActivity and no class of nz.myinspection.app.verification` | pass; M11, M12 print their [DOD-FAIL] line |
| A7 | `noticeScenarios` in NoticeVerification.kt calls `NoticeComposeScreen(state, noticeActions(report))` | reviewer-verified |
| A8 | RED on 640d3e9d + test (25c189b8): DoD exit 1 at :app:compileDebugUnitTestKotlin, first error `NoticeVerificationTest.kt:13:27 Unresolved reference 'noticeStates'.` | met |
- Behavioural RED: the new API stubbed with DRAFT states, silent actions and no scenarios; NoticeVerificationTest exit 1, 5 tests completed, 5 failed on assertions.
- Mutants M1-M12 of `hygiene`, in order, one at a time, each restored by SHA-256: each DoD exit 1 with the named test failing or its [DOD-FAIL] line.
- Guard sweep: `if (passed) emptyList() else block.reasonKeys` loosened by M5, which fails A2. `fullText` empty when BLOCKED is equivalent: the screen shows the preview only in VALID, COPIED or RECORDED.
