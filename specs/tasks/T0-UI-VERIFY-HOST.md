---
id: T0-UI-VERIFY-HOST
title: A debug-only UiVerificationActivity hosts one verification scenario at a time, and the release APK holds none of it
status: todo
depends_on: [T0-UI-VERIFY-DRIVER]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/debug/AndroidManifest.xml
  - plans/schedule-notice-ui-verification.md
  - specs/tasks/T0-UI-VERIFY-HOST.md
requirements:
  - R1. The debug source set shall hold UiVerificationActivity in the package nz.myinspection.app.verification, and the debug manifest shall declare it exported under android.permission.DUMP with no child element.
  - R2. The release APK shall hold no class of the package nz.myinspection.app.verification and no declaration of UiVerificationActivity.
  - R3. WHEN adb shell starts nz.myinspection.app/.verification.UiVerificationActivity, the host shall show the title UI verification, the line Last event: none and one button per scenario.
  - R4. WHEN a scenario button is tapped, the host shall show that scenario in a box of bounded height, a Back button and the line Last event: Opened <name>.
  - R5. WHEN a scenario passes a text to its report callback, the host shall show the line Last event: <text>.
  - R6. WHEN the Back button or system Back is pressed in a scenario, the host shall show the index and the line Last event: Back from <name>.
  - R7. WHEN system Back is pressed on the index, the activity shall close.
  - R8. The host shall pad its content by the safe drawing insets, so that no system bar covers the title, a button or the last row of a scenario.
  - R9. The scenario Host check shall be a lazy list of 40 buttons, Host row 1 to Host row 40, and each button shall report its own text.
  - R10. plans/schedule-notice-ui-verification.md shall name the six cards of issue 656 in the design order and shall state the host contract that cards 3 to 6 use.
  - R11. The device runs shall use the headless Pixel_6 AVD as emulator-5580 through scripts/ui-verify-android.ps1, keep captures outside every worktree, and stop each process they start by pid.
forbid:
  - A change under android/app/src/main/, android/core/, android/gradle/, scripts/, .claude/, .github/, another card or CLAUDE.md, a change to android/app/build.gradle.kts, or any change to the AIDLC repository
  - A new dependency or version; a database, a file write, WorkManager, a notification or a network call in the host
  - A Schedule or Notice scenario, a launcher intent filter, or a link to the host from MainActivity or SkeletonScreen
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture, an APK or the host flow file, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "The Schedule and Notice scenarios, their fixed instant and their verify skills: cards 3 to 6 of the plan"
  - "Production navigation to the Schedule and Notice screens, which stays with T2-CAPTURE-UI"
  - "A JVM, Robolectric or instrumented test of the host composable; the DoD reads the built APKs and the device run drives the host"
  - "A verify skill for the host itself; verify-schedule and verify-notice of cards 5 and 6 cover it"
  - "API levels other than 35 and a physical phone"
acceptance:
  - "A1 [R1][R2] The DoD builds the debug and release APKs. The debug APK holds the class and the manifest declaration of UiVerificationActivity. The release APK holds MainActivity, no class of nz.myinspection.app.verification and no declaration of the host (dod)."
  - "A2 [R1][R6][R8] The DoD reads the debug manifest: the declaration is exported, takes android.permission.DUMP and has no child element. UiVerificationActivity.kt calls .safeDrawingPadding() and BackHandler( (dod)."
  - "A3 [R10] The DoD finds the six card ids in the Order of work of the plan, in the design order (dod). The Host contract states the start command, the -Ready text, the report line, Back, the bounded box and the fixture rules (reviewer-verified against the diff)."
  - "A4 [R3][R4][R5][R6][R7][R8][R9] Attempt evidence holds the host flow run of section Device run on the candidate APK: exit 0, and the rows index, visible, open, report, negative, bottom, system-back, back-button, closed and video Met, each with its capture sha256 (reviewer-verified against the diff)."
  - "A5 [R5] Attempt evidence holds the same flow on a mutant APK whose host drops each report: exit 2 and the row report Not Met (reviewer-verified against the diff)."
  - "A6 [R11] Attempt evidence names the serial, API level, capture directory, flow file sha256, the adb server state before and after each run, and the processes each run ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A7 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] the debug APK holds no class nz.myinspection.app.verification.UiVerificationActivity; the exit code and the line are in Attempt evidence."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug :app:assembleRelease && node -e "const fs=require('fs'),zl=require('zlib'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const apk=v=>{const b='android/app/build/outputs/apk/'+v+'/',m=b+'output-metadata.json';if(!fs.existsSync(m))f('missing '+m);const e=JSON.parse(fs.readFileSync(m,'utf8')).elements||[];if(e.length!==1||!e[0].outputFile)f('expected one APK in '+m);if(!fs.existsSync(b+e[0].outputFile))f('missing '+b+e[0].outputFile);return b+e[0].outputFile};const read=p=>{const z=fs.readFileSync(p),o={},e=z.lastIndexOf(Buffer.from([80,75,5,6]));if(e<0)f('no zip directory in '+p);let q=z.readUInt32LE(e+16);for(let i=z.readUInt16LE(e+10);i>0;i--){const m=z.readUInt16LE(q+10),cs=z.readUInt32LE(q+20),nl=z.readUInt16LE(q+28),n=z.toString('utf8',q+46,q+46+nl),lo=z.readUInt32LE(q+42);q+=46+nl+z.readUInt16LE(q+30)+z.readUInt16LE(q+32);if(n!=='AndroidManifest.xml'&&!(/^classes[0-9]*[.]dex/.test(n)&&n.endsWith('.dex')))continue;const s=lo+30+z.readUInt16LE(lo+26)+z.readUInt16LE(lo+28),d=z.subarray(s,s+cs);o[n]=m===8?zl.inflateRawSync(d):d}if(!o['AndroidManifest.xml']||!o['classes.dex'])f(p+' holds no manifest or no classes.dex');return o};const dex=(o,t)=>Object.keys(o).some(n=>n!=='AndroidManifest.xml'&&o[n].includes(Buffer.from(t))),man=(o,t)=>o['AndroidManifest.xml'].includes(Buffer.from(t,'utf16le'))||o['AndroidManifest.xml'].includes(Buffer.from(t));const A='nz.myinspection.app.verification.UiVerificationActivity',P='Lnz/myinspection/app/verification/',d=read(apk('debug')),r=read(apk('release'));if(!dex(d,P+'UiVerificationActivity;'))f('the debug APK holds no class '+A);if(!man(d,A))f('the debug APK manifest does not declare '+A);if(!dex(r,'Lnz/myinspection/app/MainActivity;'))f('the release dex search does not find MainActivity, so it cannot show an absence');if(!man(r,'nz.myinspection.app.MainActivity'))f('the release manifest search does not find MainActivity, so it cannot show an absence');if(dex(r,P))f('the release APK holds a class of the package nz.myinspection.app.verification');if(man(r,'UiVerificationActivity'))f('the release APK manifest names UiVerificationActivity');const a=(fs.readFileSync('android/app/src/debug/AndroidManifest.xml','utf8').match(/<activity[^>]*android:name=.[.]verification[.]UiVerificationActivity.[^>]*>/)||[])[0];if(!a)f('the debug manifest declares no .verification.UiVerificationActivity');for(const [t,k] of [['android:exported=.true.','exported=true'],['android:permission=.android[.]permission[.]DUMP.','android.permission.DUMP']])if(!new RegExp(t).test(a))f('the declaration lacks '+k);if(!a.endsWith('/>'))f('the declaration has child elements, such as an intent filter');const sp='android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt',s=fs.readFileSync(sp,'utf8');for(const t of ['.safeDrawingPadding()','BackHandler('])if(!s.includes(t))f(sp+' does not call '+t);const pl='plans/schedule-notice-ui-verification.md';if(!fs.existsSync(pl))f('missing '+pl);const ow=(fs.readFileSync(pl,'utf8').split('## Order of work')[1]||'').split('## ')[0];let at=-1;for(const c of ['T0-UI-VERIFY-DRIVER','T0-UI-VERIFY-HOST','T4-SCHEDULE-VERIFY-FIXTURES','T2-NOTICE-VERIFY-FIXTURES','T4-SCHEDULE-UI-VERIFY','T2-NOTICE-UI-VERIFY']){const i=ow.indexOf(c+':');if(i<=at)f('Order of work does not name '+c+': after the cards before it');at=i}console.log('[DOD-PASS] the debug APK declares and holds UiVerificationActivity, exported under DUMP with no intent filter; the release APK holds no class of nz.myinspection.app.verification and no declaration; the host pads by the safe drawing insets and handles Back; the plan orders the six cards')"
dod_exit: 0
dod_assert: Gradle builds :app:assembleDebug and :app:assembleRelease, then the node check prints [DOD-PASS] only when all of these hold. A dex file of the debug APK holds the class UiVerificationActivity, and its manifest declares it. The release APK holds MainActivity in a dex file and in its manifest. No dex file of the release APK holds a class of nz.myinspection.app.verification, and its manifest does not name UiVerificationActivity. The debug manifest declares the activity exported, under android.permission.DUMP, with no child element. UiVerificationActivity.kt calls .safeDrawingPadding() and BackHandler(. The Order of work of the plan names the six cards in order. On base the check exits 1 with [DOD-FAIL] the debug APK holds no class nz.myinspection.app.verification.UiVerificationActivity. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1 with its own [DOD-FAIL] line. Product mutants - move UiVerificationActivity.kt to src/main and its declaration to the main manifest; declare the host in a new src/release/AndroidManifest.xml while the class stays debug-only; drop the declaration; drop the DUMP permission; set exported to false; add a launcher intent filter; drop .safeDrawingPadding(); drop the BackHandler line; swap cards 3 and 4 in the Order of work. Check mutants - the release dex control searches a MainActivity descriptor that is not there; the release manifest control searches a MainActivity name that is not there. The device mutant of A5 covers the report line.
sweep: "rg over the checkout on c6d5d899 for UiVerificationActivity, app/verification and schedule-notice-ui-verification finds no hit. android/app/src/debug/AndroidManifest.xml is in the allow_paths of merged cards only. aidlc cards impact names no open card for the three files."
doc_sync: None after merge. Cards 3 to 6 name plans/schedule-notice-ui-verification.md as their plan_ref.
---

# T0-UI-VERIFY-HOST

## Deliverable
The debug APK holds a verification host with no launcher entry. A caller needs android.permission.DUMP, which adb shell holds. The release APK holds none of the host.
- `UiVerificationActivity` shows an index with one button per scenario, and one scenario at a time.
- A scenario gets a `report` callback. The line `Last event: <text>` shows the last report.
- The Back button and system Back return to the index. System Back on the index closes the activity.
- The content clears the system bars, and a scenario gets a box of bounded height.
- `plans/schedule-notice-ui-verification.md` orders the six cards of issue 656 and states the host contract.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner asked Codex to design the solution on 2026-12-20 (issue comment 7882380834). That design has six cards in order.
This card is card 2. Cards 3 and 4 add Schedule and Notice scenarios to this host. Cards 5 and 6 drive them with the driver of card 1.

## Facts read on c6d5d899
- `MainActivity.kt` shows only `SkeletonScreen`, inside `safeDrawingPadding()`. No code in `src/main` calls `ScheduleScreen` or `NoticeComposeScreen`.
- The debug manifest declares three probe activities and one receiver, exported under `android.permission.DUMP`. A caller needs that permission, and adb shell holds it.
- The main manifest sets `Theme.MyInspection`, a NoActionBar theme, on `<application>`. A debug activity inherits it.
- `activity-compose` 1.10.0 is a dependency of `:app`. It holds `ComponentActivity`, `setContent` and `BackHandler`.
- The release build type has `isMinifyEnabled = false`. Its dex files hold every main class; debug sources never reach them.
- `ScheduleScreen` draws a `LazyColumn`, and `NoticeComposeScreen` scrolls with `verticalScroll`. Both need a parent of bounded height.
- A dex file holds each class descriptor as ASCII. The binary manifest of an APK holds each component name as UTF-16LE.
- On the debug and release APKs of the main checkout, that byte search finds `AppStorageProbeActivity` in the debug APK only.
- On API 35, uiautomator reported a 24 dp clickable Text at the end of a lazy list as 48 dp tall, past the box bottom. The host fixture therefore uses buttons.

## Design
- `UiVerificationScenario(name, content)` is one screen. `content` is a composable that takes `report: (String) -> Unit`.
- `scenarios` is the list of the index. This card puts only `Host check` in it. Cards 3 and 4 append their lists.
- `Host check` is a `LazyColumn` of 40 buttons. A lazy list fails in a parent of unbounded height, so it shows that the box is bounded.
- `VerificationHost` keeps the open scenario name and the last event in `rememberSaveable`.
- Its column holds the title `UI verification`, the line `Last event: <text>`, a `Back` button while a scenario is open, and a box with `weight(1f)`.
- The box holds the open scenario, or else the index as a `LazyColumn` of buttons.
- The column pads by `safeDrawingPadding()`, as the root of `MainActivity` does. `enableEdgeToEdge()` is not needed: API 35 enforces edge-to-edge.
- `BackHandler` is enabled only while a scenario is open, so system Back on the index closes the activity.
- The debug manifest gains `<activity android:name=".verification.UiVerificationActivity" android:exported="true" android:permission="android.permission.DUMP" />`.

## Device run (A4, A5, A6)
1. Before each run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. The DoD leaves `android\app\build\outputs\apk\debug\app-debug.apk`. Save the flow below as `<out>\host-flow.ps1`, outside every worktree.
3. Candidate run: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <out>\after -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <out>\host-flow.ps1`. It must exit 0.
4. Mutant run: replace `scenario.content { event = it }` with `scenario.content { }`, run `:app:assembleDebug`, and run step 3 with `-Out <out>\mutant`. It must exit 2 with the row `report` Not Met. Restore the file by SHA-256, then rebuild.
5. Look at each screenshot. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.
The host is a new screen, so no before run exists.

```powershell
# Host flow of T0-UI-VERIFY-HOST; scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Row 'index' 'has:UI verification', 'has:Last event: none', 'has:Host check', 'no:Back', 'no:Host row 1'
Row 'visible' 'seen:UI verification', 'seen:Last event: none', 'seen:Host check'; Tap 'Host check'
Row 'open' 'has:Last event: Opened Host check', 'seen:Back', 'seen:Host row 1', 'no:Host check'
Tap 'Host row 2'; Row 'report' 'has:Last event: Host row 2', 'has:Host row 1'; Negative 'no:Host row 1'
foreach ($n in 1..6) { Dev shell input swipe 540 1800 540 700 300 }; Start-Sleep 2; Row 'bottom' 'seen:Host row 40', 'seen:Back'
Dev shell input keyevent 4; Start-Sleep 2; Row 'system-back' 'has:Last event: Back from Host check', 'has:Host check', 'no:Back'
Tap 'Host check'; Mark 'back-button'; Tap 'Back'; Row 'back-button' 'has:Last event: Back from Host check', 'has:Host check', 'no:Host row 1'
Dev shell input keyevent 4; Start-Sleep 2; Row 'closed' 'no:UI verification', 'no:Host check'
```

## Cards 3 to 6 on c6d5d899
Each boundary of the design holds on the code:
- Card 3: `SchedulePresenter` takes its four ports and the SDK level as constructor values, so a debug fixture can drive it with fakes.
  `ScheduleEvent.OccurrencesLoaded` fills the rows. A fake registration port that reports a failure sets `reminderFailed`, which shows the banner and Retry.
  A fake route port can pass the property and the type to `report`.
- Card 4: `NoticeGeneration.Blocked`, `noticeEnteredTimeText` and `noticeSuggestionText` are public in `:core`. A debug fixture builds blocked states with the real copy.
  `NoticeComposeActions.onCorrectSchedule` can pass a text to `report`. The host's `Back from <name>` line makes Back observable.
- Cards 5 and 6: the driver of card 1 takes `-Activity .verification.UiVerificationActivity -Ready 'UI verification'`. A flow sends system Back with `Dev shell input keyevent 4`.
- Cards 3 and 4 each add one file beside `UiVerificationActivity.kt` and change its `scenarios` line. Both list that file in allow_paths, and they run in order.

## Size estimate
The prototype on c6d5d899, with the card 1 prototype applied, changes 116 lines: 69 in the activity, 2 in the debug manifest, 45 in the plan.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. That leaves 34 lines for the run edits of this card file.
Keep Attempt evidence to at most 28 appended lines. That leaves 6 lines for other edits of this file, such as the status.
The 28 lines hold the RED and DoD lines, the mutant results, one row table for the candidate run, one line for the mutant run, and the run facts.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe.
  Gradle runs offline without a daemon and with the Kotlin compiler in process, so it leaves no process.
  The `node -e` payload holds no `"`, `%`, `$`, backtick or backslash. It reads each APK named by its `output-metadata.json` and the zip entries `classes*.dex` and `AndroidManifest.xml`.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
A debug-only `UiVerificationActivity` hosts one verification scenario at a time. A caller needs android.permission.DUMP, and the release APK holds none of it.

### Why / Intent
GitHub issue 656, card 2 of 6. Cards 3 and 4 add Schedule and Notice scenarios to this host; cards 5 and 6 drive them on the emulator.

### How / Behaviour
The index lists one button per scenario. A scenario reports its callbacks to the line `Last event:`. The Back button and system Back return to the index. The content pads by the safe drawing insets.

### System impact
One debug source file, one debug manifest entry and one plan. No main source, dependency, workflow or script changes.

### Security
The activity is exported under `android.permission.DUMP`, as the existing probes are, so a caller needs that permission. It holds made-up text only.

### Tests and review
The DoD builds both APKs and checks the class and the declaration in the debug APK and their absence in the release APK. An emulator run drives the host flow, and a mutant run fails it. R3 reviews the candidate.

### Risk
Low. The release APK is unchanged apart from build metadata.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
`plans/schedule-notice-ui-verification.md` holds the order of the six cards and the host contract.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A7 | `dod_command` on base `8f0a9d26`, Gradle with `--no-build-cache` | exit 1, `[DOD-FAIL] the debug APK holds no class nz.myinspection.app.verification.UiVerificationActivity` |
| A1, A2, A3 | `dod_command` on candidate `a41b188d` | exit 0, `[DOD-PASS] the debug APK declares and holds UiVerificationActivity, ...` |
| A3 | Host contract of the plan | start command, `-Ready` text, report line, Back, bounded box and fixture rules stated |
| A4 | Host flow of section Device run, candidate APK sha256 `59f0fcae82fddcb87f1ebdb50d4cbc8bf3c20f31840c1fb259b91985bb9a5d1a` from `a41b188d` | exit 0; the 10 rows below Met; video 50.5 s against the 39.3 s back-button mark |
| A5 | Same flow, mutant `scenario.content { }`, APK sha256 `3115986c` | exit 2; `report` Not Met (`has:Last event: Host row 2=False`), the other 9 rows Met; file restored by SHA-256, then rebuilt |
| A6 | Run facts below; `git ls-files` on the candidate | no png, mp4 or apk tracked |
| hygiene | 11 mutants of field `hygiene` in the card worktree, one at a time, each file restored by SHA-256, Gradle with `--no-build-cache` | 11 killed, each with its own `[DOD-FAIL]` line; the unchanged files pass |
| guards | Host flow on two loosened guards, one at a time, restored by SHA-256: g1 `BackHandler(enabled = true, ...)`, g2 the Back button without `if (scenario != null)` | g1 exit 2, `closed` Not Met; g2 exit 2, `index` and `system-back` Not Met (`no:Back=False`) |

| Row (all Met) | index | visible | open | report | negative | bottom | system-back | back-button | closed | video |
|---|---|---|---|---|---|---|---|---|---|---|
| capture sha256 | `59a9f09188d99f7e60c2b80e4e1b3da992efe1f0690871c2c927a2e592bdf110` | `59a9f09188d99f7e60c2b80e4e1b3da992efe1f0690871c2c927a2e592bdf110` | `7ab43105620f7a2bb90b468038541a4ff2f9799ff2cb13b6b4f42f505cf62157` | `98838b32829081ac87451460d235a38163bc639808ba6dc242f14be61f987f79` | `7a6a9cd2ac28ad52e1f1be3754cfd9dde01afb0f2485c8b8b1c91f7df6acae0b` | `cae691436ad2047fbce6f3e498253f6a78d810b5af6991fe1d52b9b061a5a29d` | `39c894bfc8fe73745736f201ce3a997747547733d04ec745295db257a29354d3` | `39c894bfc8fe73745736f201ce3a997747547733d04ec745295db257a29354d3` | `9b23835c21090dfedb01c50d3d5f2e5fd966ff8b76ef5695cb5f10cea644dab2` | `de77107a0425a1e295eddaff8d565202cc845dad3a4ce35e6b5ea66d0b274e04` |

Each row is Met. Equal values are equal screens: index and visible, system-back and back-button.
Device: emulator-5580, headless Pixel_6 AVD, API 35, cold boot in 36 s (candidate) and 33 s (mutant).
Flow: `host-flow.ps1`, sha256 `d4e1488d79ad01aed2a99d95941f2c0c926957a522b6ecc7237a03f31939b362`, the code block of section Device run.
Captures: `%TEMP%\claude\s\153027194210\scratchpad\host656\after` and `...\mutant`, outside every worktree.
adb server: nothing listened on 5037, 5580 or 5581 before and after each run.
Candidate run ended adb 18000, emulator 41152, conhost 35468 and 8912, qemu-system-x86_64-headless 24920, crashpad_handler 25728, netsimd 3852; job 0 left.
Mutant run ended adb 21556, emulator 10264, conhost 28584 and 13516, qemu-system-x86_64-headless 44192, crashpad_handler 2644, netsimd 27736; job 0 left.
Guard runs ended adb 41656 and 36204, emulator 36512 and 14712, conhost 10780, 4132, 17620 and 41604, qemu 20552 and 44128, crashpad_handler 9308 and 41676, netsimd 44732 and 26620; job 0 left.
A first candidate run exited 1 before any row: its capture folder did not exist. It ended adb 44208, emulator 11036, conhost 33704 and 15792, qemu 37828, crashpad_handler 38360, netsimd 31612; job 0 left.
