---
id: T0-MAIN-SCREEN-SEEN-API33
title: The verify-main-screen seen check rejects degenerate node bounds, and a phone run on API 33 shows the main screen clear of the system bars and the keyboard
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T0-MAIN-SCREEN-SEEN-API33.md
requirements:
  - R1. The driver's Rect function shall read signed integers from a node's bounds.
  - R2. IF a found node's bounds have zero or negative width or height, or do not lie inside the bounds of the first node of the same dump, THEN the driver's seen check shall be false.
  - R3. WHEN MainActivity has settled on the phone with serial RFCW50M8MXA (API 33), the title Walking skeleton and the label Address shall each have positive area inside the bounds of the first dump node and overlap no visible status bar or navigation bar frame from dumpsys window of the same run, and the dump shall hold no android:id/action_bar_container node.
  - R4. WHILE the on-screen keyboard is open for the Address field on that phone, the Address field and the Start inspection control shall lie above the top of the visible keyboard frame from dumpsys window of the same run.
  - R5. The phone run shall use made-up data, shall name serial RFCW50M8MXA in every adb call, shall keep every capture outside the repository and every worktree, shall not uninstall the app or clear its data, shall not stop an adb server it did not start, and shall end with every process it started stopped by pid and named.
forbid:
  - A change under android/, scripts/, .github/, .claude/agents/, .claude/hooks/ or CLAUDE.md, or any change to the AIDLC repository; a finding against app code becomes a follow-up issue
  - Moving Theme.MyInspection from the application element to MainActivity (issue 513 item 1; see Decisions)
  - adb uninstall, pm clear, adb kill-server or an adb call without -s; real property, tenant or account data
  - Committing a capture or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "A phone mode for the driver: it boots its own headless emulator, refuses a running adb server and reads the API 34+ InsetsSource format; the phone run of this card is a manual adb sequence"
  - "Re-reading the bars after a rotation or a navigation-mode change (issue 513 item 3; the flow is portrait only)"
  - "API levels other than 33 and 35, and the release APK"
acceptance:
  - "A1 [R1][R2] The node check of the DoD extracts the function lines of the driver block in verify-main-screen, runs Check 'seen:<text>' in pwsh on a crafted dump with a status bar [0,0][1080,100] and a navigation bar [0,2300][1080,2400], and gets True for a clear node and False for a covered, a zero-width, a zero-height, a negative-coordinate, a below-the-root and a height-inverted node; pwsh exits 0 and the whole driver block parses with 0 errors; it prints [DOD-PASS] (dod)."
  - "A2 [R1][R2] The candidate function lines of the driver, replayed in pwsh on the retained API 35 dumps of T0-MAIN-SCREEN-INSETS with the bars of the bars: line of the same run.log (0,0,1080,128 and 0,2337,1080,2400), give True for seen:Walking skeleton, seen:Address, has:Sample wall and on:Export PDF on D:/wt/MyInspection-captures/T0-MAIN-SCREEN-INSETS/after/ui.xml, and False for seen:Walking skeleton on .../before/ui.xml. Attempt evidence holds the output and the sha256 of each dump. The emulator run of the driver is not required, because the driver refuses the adb server that already runs. If a dump is missing, the implementer stops and asks the owner (reviewer-verified against the diff)."
  - "A3 [R3][R4] Phone rows phone-visible (after settle), phone-keyboard (after a tap on Address) and phone-end (after the driver's flow: address, Start inspection, item, the first condition) are each Met. Each row keeps its own dump, dumpsys window output and screenshot, and records the expected state, the observed bounds and frames, and the sha256 of each file. A fresh dump shows each typed string, and the phone-end dump shows enabled=true on the clickable control that holds Export PDF. A Not Met row stops the card for an owner decision, because the fix would be app code (reviewer-verified against the diff)."
  - "A4 [R5] Attempt evidence names the serial, API level, installed APK sha256 (equal to the built APK), the capture directory, the adb server state before and after, and each process the run started with its name, pid and the check that shows it is gone; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A5 [R2] The Drive section states the new seen rule, and Not covered points to this card's phone run (reviewer-verified against the diff)."
  - "A6 RED first - on base the DoD exits 1 with [DOD-FAIL] seen on Zero is True, expected False; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const N=String.fromCharCode(10),D=String.fromCharCode(36),Q=String.fromCharCode(34),A=String.fromCharCode(39),F=String.fromCharCode(96).repeat(3);const t=fs.readFileSync('.claude/skills/verify-main-screen/SKILL.md','utf8').split(String.fromCharCode(13)).join('');const a=t.indexOf(F+'powershell'+N),z=t.indexOf(N+F,a+1);if(a<0||z<0)f('no powershell block in verify-main-screen');const drv=t.slice(a+14,z);const fn=drv.split(N).filter(l=>l.startsWith('function '));if(!fn.some(l=>l.includes('function Check('))||!fn.some(l=>l.includes('function Rect(')))f('the driver defines no Check or Rect function');const dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-seen-')),dp=path.join(dir,'drive.ps1'),hp=path.join(dir,'harness.ps1');const x='<hierarchy><node text=^^ bounds=^[0,0][1080,2400]^><node text=^Ok^ bounds=^[10,200][300,260]^/><node text=^Under^ bounds=^[10,20][300,80]^/><node text=^Zero^ bounds=^[10,200][10,260]^/><node text=^Flat^ bounds=^[10,200][300,200]^/><node text=^Neg^ bounds=^[-10,200][300,260]^/><node text=^Off^ bounds=^[10,2500][300,2560]^/><node text=^Flip^ bounds=^[10,260][300,200]^/></node></hierarchy>'.split('^').join(Q);const W={Ok:'True',Under:'False',Zero:'False',Flat:'False',Neg:'False',Off:'False',Flip:'False'};const h=['~e = ~null','~null = [System.Management.Automation.Language.Parser]::ParseFile('+A+dp+A+', [ref]~null, [ref]~e)',A+'PARSE-ERRORS '+A+' + ~e.Count','~script:sys = @(,[int[]](0,0,1080,100)) + @(,[int[]](0,2300,1080,2400))','~script:ui = [xml]'+A+x+A,'foreach (~c in '+Object.keys(W).map(s=>A+s+A).join(',')+') { '+A+'SEEN '+A+' + ~c + '+A+'='+A+' + (Check ('+A+'seen:'+A+' + ~c)) }'].join(N).split('~').join(D);let r;try{fs.writeFileSync(dp,drv);fs.writeFileSync(hp,fn.join(N)+N+h+N);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8'})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status+(r.error?' '+r.error.message:''));const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());if(!L.includes('PARSE-ERRORS 0'))f('the driver block does not parse: '+L.filter(s=>s.startsWith('PARSE')).join(' '));for(const k of Object.keys(W)){const g=L.find(s=>s.startsWith('SEEN '+k+'='));if(g!=='SEEN '+k+'='+W[k])f('seen on '+k+' is '+(g?g.slice(6+k.length):'missing')+', expected '+W[k])}console.log('[DOD-PASS] seen holds on 7 crafted nodes; the driver parses')"
dod_exit: 0
dod_assert: The node check reads the driver block of verify-main-screen, loads its function lines into pwsh, and on a crafted dump gets seen True for a clear node and False for a node under the status bar, a zero-width node, a zero-height node, a node with a negative left edge, a node below the root bounds and a node whose height is inverted; pwsh exits 0 and the whole driver block parses with 0 errors; prints [DOD-PASS]. On base it exits 1 with [DOD-FAIL] seen on Zero is True, expected False. It runs no device.
review_gate: codex {verdict:pass}
budget: 12
tdd: true
hygiene: R4 mutants in a scratch copy of SKILL.md, each must make the DoD exit 1 - drop the minus sign from the Rect pattern (Neg); drop the positive-width condition (Zero); drop the positive-height condition (Flat, Flip); drop the root-bounds condition (Off); drop the Covered term (Under). Restore the file and compare its SHA-256 with the committed one before the next mutant.
sweep: "verify-main-screen is the only file that defines Rect, Check and Covered; ui-verify (generic) and no other skill call them. aidlc cards impact on 9e50de5e (2026-12-09) lists no test file and one open card that declares .claude/skills/verify-main-screen/SKILL.md: T2-CAPTURE-UI (todo, nine unmet dependencies), which rewrites the screen and the flow; it keeps the seen rule. T1-APP-ASSET-DEVICE-PROBE also installs the debug APK on RFCW50M8MXA, so the two phone runs must not overlap."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md. The Sync commit of verify-main-screen stays, because this card changes no covered file.
---

# T0-MAIN-SCREEN-SEEN-API33

## Deliverable
Two edits to `.claude/skills/verify-main-screen/SKILL.md` and one phone run:
- The driver's `Rect` reads a minus sign, and `seen` is false for a node with zero or negative size or outside the
  first dump node (the window root).
- The Drive text states that rule, and Not covered points to the phone run of this card.
- A manual adb run on the Samsung SM-A346E (API 33) records the main screen clear of the bars and the keyboard.

## Why
GitHub issue 513: four R2 advisories on the merged T0-MAIN-SCREEN-INSETS candidate (#511), left to the owner. The owner
asked on 2026-12-09 to finish open issues through the aidlc loop, decided per card with Codex.

## Decisions on the four items
1. Theme scope: not done. `PlatformSpikeActivity` (debug) pads only by `safeDrawingPadding()`. With the platform
   default theme it gets an action bar again, and on API 35 that bar covers the top of its content: the cause that
   T0-MAIN-SCREEN-INSETS confirmed for the main screen. The probe activities show no UI. Keeping
   `Theme.MyInspection` on `<application>` keeps every activity clear on API 35.
2. `seen` on degenerate nodes: done by R1 and R2.
3. Bars read once: not done. The only flow is portrait, and the driver reads the bars after the screen settles. A
   future flow that rotates needs a fresh read (non-goal).
4. Lower API levels: the phone runs API 33, below 35. R3 and R4 record the window and keyboard behaviour there with
   `enableEdgeToEdge()` and `safeDrawingPadding()`. Other levels stay uncovered.

## Facts read on 2026-12-09
- `adb -s RFCW50M8MXA shell getprop ro.build.version.sdk` prints 33 (Android 13); `wm size` prints 1080x2340.
  The app `nz.myinspection.app` is installed. An adb server (`adb -L tcp:5037 fork-server server`, started
  2026-12-09 09:17) already runs; this card did not start it.
- On API 33, `dumpsys window` prints the bars as
  `InsetsSource type=ITYPE_STATUS_BAR frame=[0,0][1080,75] visible=true` and
  `InsetsSource type=ITYPE_NAVIGATION_BAR frame=[0,2205][1080,2340] visible=true`. The driver's `SysBars` reads only
  the API 34+ form `type=statusBars`, so it cannot run on this phone.
- The driver on 9e50de5e: `Rect` reads `\d+`, so `[-300,200][-10,260]` becomes `300,200,10,260`; `seen` is
  `[bool]$n -and -not (Covered (Rect $n))`, so a zero-width or off-screen node that no bar covers counts as seen.
- `MainActivity` calls `enableEdgeToEdge()` and pads its root `Box` with `safeDrawingPadding()`.

## Phone run (A3, A4)
Run it only when no other card uses the phone. Use `C:\Android\platform-tools\adb.exe` with `-s RFCW50M8MXA` on every
call. If an adb server already runs, use it and leave it running; if none runs, the first call starts one, and the
run stops it by pid at the end. If the phone is locked or asleep, stop and ask the owner.
1. Build in the worktree: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
   The app code equals the base, so there is no before capture.
2. `install -r` the APK; compare the sha256 of the installed file (`pm path`, `sha256sum`) with the APK. If the
   install fails, stop: never uninstall.
3. `am force-stop nz.myinspection.app`, `am start -W -n nz.myinspection.app/.MainActivity`, then wait until three
   dumps in a row show `Walking skeleton`.
4. Row `phone-visible`: `uiautomator dump`, `dumpsys window`, `screencap`; check R3.
5. Tap the centre of the clickable control that holds `Address`, wait 2 s. Row `phone-keyboard`: dump,
   `dumpsys window`, screencap; check R4. The keyboard frame is the visible `ITYPE_IME` InsetsSource; if none is
   listed while the keyboard shows, use the frame of the `InputMethod` window in the same output and say so.
6. Type `1 Example Street` one character per `input text` call, with `%s` for a space as the driver's `Enter`
   does, and check that a fresh dump shows it. Tap `Start inspection`, tap `Item`, type `Sample wall` the same way and
   check a fresh dump, then tap `好`.
7. Row `phone-end`: take a fresh dump; the clickable control that holds `Export PDF` has `enabled="true"`; screencap.
8. `am force-stop nz.myinspection.app`; delete the dump and screenshot files from `/sdcard`.
Each row keeps its own dump, `dumpsys window` output and screenshot. Write the captures to a new directory outside
the repository and every worktree. After `aidlc card attempt` records
the success, keep each capture with `aidlc evidence retain` as the ui-verify skill describes.

## Size estimate
Four changed lines of SKILL.md: the Drive paragraph (one line), the driver line with `Rect`, the driver line with
`Check`, and the Not covered line. 8 counted lines. Budget 12 (50% headroom). The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. It runs under cmd.exe as one `node -e` script whose payload
  holds no `"`, `%`, `$`, backtick or backslash; quotes, dollar signs and fences come from `String.fromCharCode`.
  It writes the harness and the driver copy to a new directory under the system temporary directory and deletes it.
- Expected exit code: 0
- Assertion: see `dod_assert`.
