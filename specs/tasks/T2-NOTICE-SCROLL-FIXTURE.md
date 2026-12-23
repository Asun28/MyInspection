---
id: T2-NOTICE-SCROLL-FIXTURE
title: One debug-only Notice scenario is taller than the Pixel_6 screen, so Review inspection time starts below it, and the release APK holds none of it
status: todo
depends_on: [T2-NOTICE-VERIFY-FIXTURES, T0-UI-VERIFY-ORDER-COUNT, T0-UI-VERIFY-XPATH-LITERAL]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeScrollVerification.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - plans/schedule-notice-ui-verification.md
  - specs/tasks/T2-NOTICE-SCROLL-FIXTURE.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The host index shall list Notice scroll after the four Schedule scenarios and before the four Notice scenarios of T2-NOTICE-VERIFY-FIXTURES.
  - R2. Notice scroll shall render NoticeComposeScreen with noticeScrollState and the actions of noticeActions.
  - R3. noticeScrollState shall equal the state of Notice recorded, with each ComplianceReasonKey once as its reasons.
  - R4. WHEN the driver opens Notice scroll on the headless Pixel_6 emulator at font scale 1, its dump shall hold no node of Review inspection time.
  - R5. WHEN the flow then swipes up once inside the scenario box, Review inspection time shall be seen once, and its tap shall report Review inspection time.
  - R6. No action shall send a notice, record a delivery, write a file or write the clipboard. The release APK shall hold no class of nz.myinspection.app.verification.
  - R7. The Order of work of the plan shall name this card after T0-UI-VERIFY-ORDER-COUNT and before card 5, and its Files that change shall list the files of this card.
forbid:
  - A change under android/app/src/main/, android/core/, android/gradle/, scripts/, .claude/, .github/ or docs/, a change to the debug manifest, a build file, NoticeVerification.kt, ScheduleVerification.kt, their tests, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to NoticeComposeScreen, NoticeComposeUi, NoticeService, the copy helpers, a scenario of cards 3 and 4, or the driver
  - A new dependency or version; a database, a file write, a clipboard write, a share intent, a notification or a network call in a fixture
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, a change to a device setting, or any use of the physical phone RFCW50M8MXA
  - Committing a capture, the device check flow or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
  - Real property, tenant or account data
non_goals:
  - "The verify-notice skill and flow, which check the scroll among the other Notice scenarios: T2-NOTICE-UI-VERIFY"
  - "A driver check for a node off screen; on API 35 the dump lists no node wholly outside the scenario box, as section Facts states"
  - "Other font scales, screen sizes and API levels, and a physical phone"
  - "A presenter, the DRAFT and COPIED states, the delivery form, and production navigation, which stays with T2-CAPTURE-UI"
acceptance:
  - "A1 [R1] NoticeScrollVerificationTest - the host index is Host check, the four Schedule scenarios, Notice scroll and the four Notice scenarios, in this order (dod)."
  - "A2 [R3] NoticeScrollVerificationTest - Notice scroll is RECORDED and failed, holds the eight reason keys once each, and equals Notice recorded apart from its reasons (dod)."
  - "A3 [R1] NoticeVerificationTest and ScheduleVerificationTest still pass, so the Schedule scenarios stay first and the four Notice scenarios stay last (dod)."
  - "A4 [R6] The DoD builds the release APK. Its dex files hold MainActivity and no class of nz.myinspection.app.verification (dod)."
  - "A5 [R7] The DoD reads the Order of work of the plan: it names the eight cards of issue 656 in their order, this card sixth (dod)."
  - "A6 [R2][R6] Notice scroll calls NoticeComposeScreen with noticeScrollState and noticeActions(report). Its Copy boundary stays unacknowledged, so Copy notice stays disabled (reviewer-verified against the diff)."
  - "A7 [R4][R5] Attempt evidence holds one driver run of the flow of section Device check on the candidate debug APK: exit 0, the rows scroll-before, scroll-after, scroll-tap and video Met (reviewer-verified against the diff)."
  - "A8 RED first - with NoticeScrollVerificationTest on the base of this card, the DoD exits 1 at :app:compileDebugUnitTestKotlin with Unresolved reference 'noticeScrollState'; the exit code and that error line are in Attempt evidence."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest" :app:assembleRelease && node -e "const fs=require('fs'),zl=require('zlib'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const b='android/app/build/outputs/apk/release/',m=b+'output-metadata.json';if(!fs.existsSync(m))f('missing '+m);const e=JSON.parse(fs.readFileSync(m,'utf8')).elements||[];if(e.length!==1||!e[0].outputFile||!fs.existsSync(b+e[0].outputFile))f('expected one release APK in '+m);const z=fs.readFileSync(b+e[0].outputFile),x=[],end=z.lastIndexOf(Buffer.from([80,75,5,6]));if(end<0)f('no zip directory in the release APK');let q=z.readUInt32LE(end+16);for(let i=z.readUInt16LE(end+10);i>0;i--){const k=z.readUInt16LE(q+10),cs=z.readUInt32LE(q+20),nl=z.readUInt16LE(q+28),n=z.toString('utf8',q+46,q+46+nl),lo=z.readUInt32LE(q+42);q+=46+nl+z.readUInt16LE(q+30)+z.readUInt16LE(q+32);if(!(/^classes[0-9]*[.]dex/.test(n)&&n.endsWith('.dex')))continue;const s=lo+30+z.readUInt16LE(lo+26)+z.readUInt16LE(lo+28),d=z.subarray(s,s+cs);x.push(k===8?zl.inflateRawSync(d):d)}const has=t=>x.some(d=>d.includes(Buffer.from(t)));if(!has('Lnz/myinspection/app/MainActivity;'))f('the release dex search does not find MainActivity, so it cannot show an absence');if(has('Lnz/myinspection/app/verification/'))f('the release APK holds a class of the package nz.myinspection.app.verification');const pl='plans/schedule-notice-ui-verification.md';if(!fs.existsSync(pl))f('missing '+pl);const ow=(fs.readFileSync(pl,'utf8').split('## Order of work')[1]||'').split('## ')[0];let at=-1;for(const c of ['T0-UI-VERIFY-DRIVER','T0-UI-VERIFY-HOST','T4-SCHEDULE-VERIFY-FIXTURES','T2-NOTICE-VERIFY-FIXTURES','T0-UI-VERIFY-ORDER-COUNT','T2-NOTICE-SCROLL-FIXTURE','T4-SCHEDULE-UI-VERIFY','T2-NOTICE-UI-VERIFY']){const i=ow.indexOf(c+':');if(i<=at)f('Order of work does not name '+c+': after the cards before it');at=i}console.log('[DOD-PASS] NoticeScrollVerificationTest, NoticeVerificationTest and ScheduleVerificationTest pass; the release APK holds MainActivity and no class of nz.myinspection.app.verification; the plan orders eight cards')"
dod_exit: 0
dod_assert: Gradle runs NoticeScrollVerificationTest, NoticeVerificationTest and ScheduleVerificationTest and builds :app:assembleRelease. The node check then prints [DOD-PASS] only when these hold. A dex file of the release APK holds MainActivity, and none holds a class of nz.myinspection.app.verification. The Order of work of the plan names the eight cards in their order. On base the DoD exits 1 at :app:compileDebugUnitTestKotlin. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1, with the named test failing or its own [DOD-FAIL] line. Mutants and the test each must fail - the index lists Notice scroll last, drops it, or lists it before the Schedule scenarios (A1); the state keeps the one reason of Notice recorded, has four reasons, is BLOCKED, starts from Notice valid, or drops the entered time (A2); a class of the verification package in src/main (A4, [DOD-FAIL] the release APK holds a class); the release dex control searches a missing class (A4, [DOD-FAIL] the release dex search does not find MainActivity); the plan puts this card after card 5 (A5, [DOD-FAIL] Order of work).
sweep: "git grep on the drafting base for noticeScroll, Notice scroll and NoticeScrollVerification finds no hit. aidlc cards impact names T0-UI-VERIFY-HOST, T4-SCHEDULE-VERIFY-FIXTURES and T2-NOTICE-VERIFY-FIXTURES for UiVerificationActivity.kt, and T0-UI-VERIFY-HOST and T0-UI-VERIFY-ORDER-COUNT for the plan. T4-SCHEDULE-UI-VERIFY covers UiVerificationActivity.kt; see section Order."
doc_sync: None after merge. This card updates plans/schedule-notice-ui-verification.md itself.
---

# T2-NOTICE-SCROLL-FIXTURE

## Deliverable
The debug host lists one more Notice scenario, `Notice scroll`, between the Schedule scenarios and the four Notice scenarios.
- It runs the real `NoticeComposeScreen` on the state of `Notice recorded`, with all eight reasons instead of one.
- On the headless Pixel_6 emulator at font scale 1, the screen is taller than the scenario box. `Review inspection time` starts below it.
- One swipe up brings `Review inspection time` on screen. Its tap reports on the line `Last event:`.
- Every action only reports its name. Copy notice stays disabled, and no action sends a notice.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
Item 6 of Codex's design asks the Notice flow of card 6, T2-NOTICE-UI-VERIFY, to check scrolling to relevant content.
Every scenario of T2-NOTICE-VERIFY-FIXTURES fits the Pixel_6 screen, so a swipe there moves nothing.
On 2026-12-20 the owner asked Codex for solutions to all open issues. Its answer M9 chose option C: this separate fixture, with no change to a registered card.

## Facts read on the drafting base
The drafting base is bfe3d25b with the prototypes of cards 1 to 4 and of T0-UI-VERIFY-ORDER-COUNT applied.
- `NoticeComposeScreen` scrolls with `verticalScroll`. It draws the title, the status banner, the check line and one item per reason.
- Then it draws the correction text, `Review inspection time`, the preview, the Copy boundary and `Copy notice`.
- It focuses the correction button when the status is BLOCKED, which can scroll the screen. For RECORDED it focuses the status banner, at the top.
- `noticeStates` and `noticeActions` of T2-NOTICE-VERIFY-FIXTURES are internal. `Notice recorded` holds NOTICE_TOO_SHORT, the entered time and the suggestion from the real helpers.
- The index test of ScheduleVerificationTest reads the first five names. The index test of NoticeVerificationTest reads the last four.
- On API 35, the uiautomator dump lists no Compose node wholly outside the scenario box. It lists a node partly inside with its bounds cut to the box.
- The driver check `no:<text>` holds when no node text starts with `<text>`. `seen:<text>` holds when that node lies inside the window and clear of the bars.
- With all eight reasons, Review inspection time starts more than 800 px below the bottom of the Pixel_6 screen.
- A 400 ms `input swipe` moved the content 1104 or 1136 px, and once, on a loaded host, about 630 px. That run left the button off screen.
- One drag in three `input motionevent` calls, DOWN at y 2200, MOVE to y 600 and UP, moved it 1579 px in each of three probes.

## Design
- `noticeScrollState` copies the `Notice recorded` state of `noticeStates` and sets its reasons to `ComplianceReasonKey.entries`.
- `noticeScrollScenario` is `Notice scroll`. It calls `NoticeComposeScreen(noticeScrollState, noticeActions(it))`.
- The `scenarios` line of `UiVerificationActivity.kt` puts `noticeScrollScenario` between `scheduleScenarios` and `noticeScenarios`.
- The plan names this card in Files that change, Order of work and Proof.

## Device check (A7)
1. Before the run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`, exit 0.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. Pick `$out`, a new capture directory outside every worktree.
4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Look at both screenshots. scroll-before shows the reasons and no correction button. scroll-after shows `Review inspection time`.
6. Record in Attempt evidence the serial, API level, APK sha256, each row line, the video row, the exit code and the adb state before and after.
7. IF scroll-before is Not Met because the dump holds `Review inspection time`, THEN the lane stops and asks the owner. Do not replace `no` with `off`.

```powershell
# Device check of T2-NOTICE-SCROLL-FIXTURE. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Notice scroll'; Row 'scroll-before' 'has:Last event: Opened Notice scroll', 'has:Compliance check: Fail', 'no:Review inspection time'
Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2; Row 'scroll-after' 'has:Last event: Opened Notice scroll', 'once:Review inspection time', 'seen:Review inspection time', 'no:Entered inspection time', 'no:First available date'
Mark 'scroll-tap'; Tap 'Review inspection time'; Row 'scroll-tap' 'has:Last event: Review inspection time'
```

## Order
M9 orders the cards T2-NOTICE-VERIFY-FIXTURES, T0-UI-VERIFY-ORDER-COUNT, this card, T4-SCHEDULE-UI-VERIFY, then T2-NOTICE-UI-VERIFY.
- This card depends on T2-NOTICE-VERIFY-FIXTURES for `noticeStates`, `noticeActions` and the `scenarios` line. That card depends on cards 2 and 3.
- It depends on T0-UI-VERIFY-ORDER-COUNT, which changes the plan before this card does. The device check uses its `once` check.
- T4-SCHEDULE-UI-VERIFY covers `UiVerificationActivity.kt` and does not depend on this card. The orchestrator dispatches this card first.
- IF T4-SCHEDULE-UI-VERIFY merged before this card ships, THEN its Sync commit no longer covers the index. The lane stops before ship and asks the owner.
- T2-NOTICE-UI-VERIFY depends on this card and drives `Notice scroll` in its flow.

## Drafting evidence
The drafting base is 574a9dea: master bfe3d25b with the prototypes of cards 1 to 4 and T0-UI-VERIFY-ORDER-COUNT. The candidate is 9e69be9c.
- RED: on the base with the test alone, the DoD exited 1 after 75 s. :app:compileDebugUnitTestKotlin failed with Unresolved reference 'noticeScrollState'.
- GREEN: the DoD passed in 34 s. NoticeScrollVerificationTest ran 2 tests, NoticeVerificationTest 4 and ScheduleVerificationTest 4, with 0 failures.
- Mutants: all 11 of `hygiene` made the DoD exit 1, the 8 test mutants with the named test failing. An unchanged rewrite passed.
- Device check: emulator-5580, API 35, debug APK sha256 5b24a6e1c5a43d94f66ed89e0823c6483fe28cbea93ae4f9a9828cc9e337d10e. The flow above exited 0 after 214 s, the boot taking 78 s.
- The rows scroll-before, scroll-after, scroll-tap and video were Met. The video lasted 28 s; the scroll-tap mark came at 20.4 s.
- Before the drag the dump held no Review inspection time. After it the button had bounds [105,1644][483,1697].
- scroll-before.png shows the reasons and no button. scroll-after.png shows the button and Notice preview.

## Size estimate
The prototype changes 47 lines against the drafting base: 15 in NoticeScrollVerification.kt, 4 in UiVerificationActivity.kt, 24 in the test and 4 in the plan.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. Keep Attempt evidence to at most 25 appended lines.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe.
  Gradle runs offline without a daemon and with the Kotlin compiler in process, so it leaves no process.
  The `node -e` payload holds no `"`, `%`, `$`, backtick or backslash. It reads the release APK named by its `output-metadata.json`.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
One debug-only Notice scenario, `Notice scroll`, is taller than the Pixel_6 screen, so its correction button starts below the box.

### Why / Intent
GitHub issue 656. Card 6, T2-NOTICE-UI-VERIFY, needs a Notice scenario that a swipe must scroll.

### How / Behaviour
The scenario reuses the `Notice recorded` state and actions of T2-NOTICE-VERIFY-FIXTURES, with all eight reasons. RECORDED focuses the top of the screen, so nothing scrolls on open.

### System impact
Debug sources, one debug unit test and the plan only. No main source, manifest, dependency, workflow or script changes.

### Security
The fixture holds made-up names and text. No action sends a notice, writes the clipboard, records a delivery or writes a file.

### Tests and review
NoticeScrollVerificationTest pins the state and the index. The DoD checks the release APK and the plan. One emulator run shows the swipe. R3 reviews the candidate.

### Risk
Low. The change is in debug sources, and the DoD checks that the release APK holds none of them.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
The plan names this card, its files and its proof.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | NoticeScrollVerificationTest `the host index puts Notice scroll between the Schedule scenarios and the four Notice scenarios` | pass; mutants M1, M2, M3 fail it |
| A2 | NoticeScrollVerificationTest `Notice scroll is Notice recorded with each reason key once` | pass; M4 to M8 fail it |
| A3 | NoticeVerificationTest and ScheduleVerificationTest in the DoD, with `--rerun` | pass, 5 and 5 tests |
| A4 | DoD on b4ce3db8: exit 0, `[DOD-PASS]` with `the release APK holds MainActivity and no class of nz.myinspection.app.verification` | pass; M9, M10 print their [DOD-FAIL] line |
| A5 | The same DoD run: `the plan orders eight cards` | pass; M11 prints its [DOD-FAIL] line |
| A6 | `noticeScrollScenario` calls `NoticeComposeScreen(noticeScrollState, noticeActions(it))`; `shareBoundaryAcknowledged` keeps its default false, which disables Copy notice | reviewer-verified |
| A7 | One driver run of the flow of Device check on the debug APK of b4ce3db8, below | exit 0, 4 rows Met |
| A8 | RED on bfb80f7a + test (d0a005c3): DoD exit 1 at :app:compileDebugUnitTestKotlin, `NoticeScrollVerificationTest.kt:20:56 Unresolved reference 'noticeScrollState'.` | met |
- Behavioural RED: `noticeScrollState` stubbed as Notice recorded, index unchanged; DoD exit 1, 12 tests completed, the 2 new ones failed: `expected [8] but found [1]`, and an index without Notice scroll.
- Mutants M1-M11 of `hygiene`, in order, one at a time, each restored by SHA-256: each DoD exit 1 with the named test failing or its [DOD-FAIL] line. The unchanged files passed.
- Guard sweep: the change adds no guard.
- Device: emulator-5580, API 35, APK sha256 749a015e3308997b48e4b49569aabf8e148d49e38d2a5d4366b74e9ed474c8af (built and installed), boot 56 s, exit 0 after 130 s, `job: 0 left`.
- Row scroll-before: `no:Review inspection time=True`, both `has` True, Met; scroll-before.png sha256 87cdde8a51c9f204221c13fda859f70f7df114b3adda8fb2946df531188393a6.
- Row scroll-after: `once:Review inspection time=True`, `seen:Review inspection time=True`, `has` and both `no` True, Met; scroll-after.png sha256 8b87d849c0b8b784960139ad948d01d1c118e65e065dfe19eed9fdf1914c1ce4.
- Row scroll-tap: `has:Last event: Review inspection time=True`, Met; scroll-tap.png sha256 874fd89a75e44ee5961808ab734352a535669aa3e0faf95d93aec2331abf04d2.
- Row video: 24.9 s, the scroll-tap mark at 17.5 s, Met; video.mp4 sha256 f25b1711080acec62f7fa9c672edb3d3d64727bacc76a5450c3ae52adfddcd60.
- Screenshots read: scroll-before shows six reasons and no correction button; scroll-after shows Review inspection time and Notice preview.
- adb state: before and after the run, no listener on 5037, 5580 or 5581 and no adb, emulator or qemu process.
