---
id: T2-NOTICE-TOUCH-SIZE
title: The primary actions of the Notice screens and the rows of both radio groups are full width and at least 56dp high, and a whole row takes the tap
status: todo
depends_on: [T2-NOTICE-MISSING-INPUT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerControls.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/media/PhotoQualitySettings.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt
  - specs/tasks/T2-NOTICE-TOUCH-SIZE.md
plan_ref: plans/notice-follow-ups.md
requirements:
  - R1. FieldLedgerPrimaryButton shall be as wide as its parent and at least 56dp high.
  - R2. New notice, Check and generate, Copy notice, Review inspection time, Record delivery and the Clear contact info action of a retention row shall be FieldLedgerPrimaryButton.
  - R3. FieldLedgerRadioRow shall be as wide as its parent and at least 56dp high, and shall be one control with the role radio button.
  - R4. WHEN the user taps anywhere in an enabled delivery method row or photo quality row, the screen shall select that option once.
  - R5. The delivery method rows shall be one selectable group with a gap of 8dp between its rows, and so shall the photo quality rows.
  - R6. WHILE a delivery is being recorded, no delivery method row shall take a tap.
forbid:
  - A change to a frozen path, to context/DESIGN.md, to FieldLedgerTheme.kt, or to the Schedule or skeleton screens
  - A change to a label, to the enabled rule of an action, or to what PhotoQualityPreferenceStore stores
  - A new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The shape, padding, type and colors of button-primary: the look 2 revision that plans/field-ledger-look-2.md defers"
  - "The confirm button of the clear-contact dialog. It is destructive, and the cards of issue 708 change it."
  - "The Schedule actions: T4-SCHEDULE-UI-SYMBOL-CHROME"
  - "The text buttons I understand and Open notice, which are not primary actions and measure 48dp"
  - "A bottom action dock (issue 707, fact 4, names the reach of the right thumb). Full width puts each action under either thumb."
  - "A debug scenario for the photo quality section. Its rows are the FieldLedgerRadioRow that A3 measures."
acceptance:
  - "A1 [R1][R2][R3][R5] The DoD compiles :app, passes the three Notice test classes, and reads the four sources. Neither radio group imports a Material Button or RadioButton. The Notice screens hold five primary buttons and one radio row. The primary button of the retention screen calls onRequestPurge. Both controls set a least height of 56dp (dod)."
  - "A2 [R1][R2] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, and New notice, Copy notice and Review inspection time each at least 56dp high (reviewer-verified against the diff)."
  - "A3 [R3][R4] In the same run each of the three delivery method rows is at least 56dp high, and a tap 8dp inside the right edge of the Email row reports Delivery method EMAIL (reviewer-verified against the diff)."
  - "A4 [R4] Each delivery method row calls onDeliveryMethodChange once in the one onClick of the row. Each photo quality row stores its profile and moves the selection in one onClick. The radio circle has no onClick (reviewer-verified against the diff)."
  - "A5 [R6] The delivery method rows take enabled from isRecordingDelivery, as before this card (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] feature/notice/NoticeScreens.kt holds 1 of 0 import androidx.compose.material3.Button. The driver run on the base APK exits 2 with each of the six sizes Not Met. Attempt evidence holds both."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.NoticeBlockerTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest" && node -e "const fs=require('fs'),d='android/app/src/main/kotlin/nz/myinspection/app/',f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.existsSync(d+p)?fs.readFileSync(d+p,'utf8').split(String.fromCharCode(13)).join(''):f('missing '+p);const n=(p,t,k)=>{const c=rd(p).split(t).length-1;if(c!==k)f(p+' holds '+c+' of '+k+' '+t)};const N='feature/notice/NoticeScreens.kt',Q='feature/settings/media/PhotoQualitySettings.kt',R='feature/settings/retention/RetentionSettingsScreen.kt',C='ui/theme/FieldLedgerControls.kt';for(const p of [N,Q])for(const c of ['Button','RadioButton'])n(p,'import androidx.compose.material3.'+c+String.fromCharCode(10),0);n(N,' FieldLedgerPrimaryButton(',5);n(N,' FieldLedgerRadioRow(',1);n(N,'Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp))',1);n(Q,' FieldLedgerRadioRow(',1);n(Q,'.selectableGroup()',1);n(R,' FieldLedgerPrimaryButton(',1);n(R,' FieldLedgerPrimaryButton(onClick = onRequestPurge)',1);n(C,'.fillMaxWidth().heightIn(min = 56.dp)',2);n(C,'.selectable(selected, enabled, Role.RadioButton, onClick = onClick)',1);n(C,'RadioButton(selected, onClick = null',1);console.log('[DOD-PASS] five Notice actions, one retention action and both radio groups use the 56dp controls')"
dod_exit: 0
dod_assert: The main and debug sources of :app compile and the three Notice test classes pass. The node check prints [DOD-PASS] only when the five Notice actions and the retention row action are FieldLedgerPrimaryButton, both radio groups use FieldLedgerRadioRow in a selectable group, and both controls set a least height of 56dp. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must make the DoD exit 1 with its [DOD-FAIL] line - a Notice action returns to the Material Button, the retention row action returns to it, the dialog button becomes the primary button in place of the row action, the primary button loses its least height, the radio row has 48dp, the radio circle takes the tap itself, the method rows leave their selectable group, the photo rows leave theirs, the method rows lose their gap (A1, nine mutants)
doc_sync: None after merge. The registration commit adds the three cards of issue 707 to plans/notice-follow-ups.md.
---

# T2-NOTICE-TOUCH-SIZE

## Deliverable
Every primary action of the Notice screens and every radio row is full width and at least 56dp high (issue #707, option A, items 3 and 5).
- New: `FieldLedgerControls.kt` beside the theme, with `FieldLedgerPrimaryButton` and `FieldLedgerRadioRow`.
- Changed: the five actions and the delivery method rows of `NoticeScreens.kt`, the rows of `PhotoQualitySettings.kt`, and one action of `RetentionSettingsScreen.kt`.

This is card 2 of 3 for issue #707. T2-NOTICE-MISSING-INPUT comes before it and T2-NOTICE-DELIVERY-PICKER after it.

## Why
Issue #707, facts 2 and 4.
- `context/DESIGN.md:1556`: "primary actions and status choices are `56dp` high". Each primary action measured 48dp on the phone, and only as wide as its label.
- `context/DESIGN.md:980`: touch targets are at least 48dp. A delivery method row computes to 32 to 35dp.
- In `PhotoQualitySettings.kt:67-85` only the radio circle takes a tap. The two lines of text beside it do not.

## Design notes
- `FieldLedgerPrimaryButton` is the `codeName` of `button-primary` in `context/DESIGN.md:267-275`. This card sets its size only.
- The two screens share one radio row, so one measurement covers both. The row is `selectable` with the role radio button, and its circle has no click of its own.
- `context/DESIGN.md:1894` asks for at least 8dp between adjacent targets. The gap between the delivery method rows goes from 12dp to 8dp, because a row now holds its own space.
- In `PhotoQualitySettings.kt` the existing Column becomes the group, so its rows keep their gap of 8dp and most lines keep their indent.
- The first delivery method row keeps `methodFocus`, so the focus after a copy does not change.
- No JVM test reaches a composable in this module. The DoD reads which control each screen uses, and the device check measures the result.

## Device check (A2, A3, A6)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build a debug APK on the base and one on the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`. Copy each to a new directory outside every worktree.
3. Write the flow below to `flow.ps1` in that directory. It is not committed.
4. For each APK run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk <apk> -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Record in Attempt evidence the serial, API level, APK sha256, each output row and the exit code of both runs.

```powershell
# Device check of T2-NOTICE-TOUCH-SIZE on Pixel_6.
$px = [int][regex]::Match("$(Dev shell wm density)", '\d+(?=\D*$)').Value / 160; "| density | px per dp | $px |"
function Size([string]$t) { Dump; $r = Rect (Control $t); $h = [Math]::Round(($r[3] - $r[1]) / $px, 1); $ok = $h -ge 56; if (-not $ok) { $script:bad++ }; "| size | $t at least 56dp high | $([Math]::Round(($r[2] - $r[0]) / $px, 1)) x $h dp | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
Tap 'Notice center'; Size 'New notice'; Tap 'Back'
Tap 'Notice valid'; Size 'Copy notice'; Tap 'Back'
Tap 'Notice recorded'; Size 'Review inspection time'; Tap 'Back'
Tap 'Notice copied'; Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2
Row 'copied' 'has:Last event: Opened Notice copied', 'seen:Choose the delivery method.'
Size 'Text message (SMS)'; Size 'Email'; Size 'Letter'
Mark 'edge-tap'; $r = Rect (Control 'Email'); Dev shell input tap ([int]($r[2] - 8 * $px)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 2; Row 'edge-tap' 'has:Last event: Delivery method EMAIL'
```

The drafter ran no emulator, so this flow is untested. The lane may correct a step or a coordinate of the flow. It does not lower a limit or drop a row.
On the base the edge tap can pass, because the whole row already takes a tap there. Its height is what fails.

## Order
- This card needs `Notice center` and `Notice copied` of T2-NOTICE-MISSING-INPUT for its device check.
- T5-CLEAR-CONTACT-TOKEN and T5-CLEAR-CONTACT-RESULT (drafted for issue #708) change the dialog of `RetentionSettingsScreen.kt`. This card changes one call and one import there. Either order merges, but they do not run in parallel.
- T5-LOCAL-MEDIA-RETENTION (todo) lists `feature/settings/media/`, and T2-CAPTURE-UI (todo) lists `feature/`. Neither runs in parallel with this card.
- T2-NOTICE-UI-VERIFY (todo) covers `NoticeScreens.kt` with a Sync commit. The three cards of issue #707 merge before it.
- T1-CONTRAST-ON-PRIVACY-SLOT (todo) changes `FieldLedgerTheme.kt`. This card adds a new file and does not touch that one.

## Size estimate
A prototype on the prototype of T2-NOTICE-MISSING-INPUT changes 108 lines by `git diff --numstat`. The gap of R5 came later and changes no line count.
Added/deleted: `NoticeScreens.kt` 15/23, `PhotoQualitySettings.kt` 10/16, `RetentionSettingsScreen.kt` 2/1, `FieldLedgerControls.kt` 41/0.
The budget of 120 is the stop limit of issue #707. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root. Its `node -e` payload holds no `"`, `%`, `$`, backtick or backslash.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the node check prints `[DOD-PASS]`.

## Attempt evidence
Base: 10550c7b. Code of this card: 4d2fcfad, 108 changed lines by `git diff --numstat` (68 added, 40 deleted). A later commit changes only this card file.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on 4d2fcfad with `--rerun` on the test task | exit 0, `[DOD-PASS]`; NoticeBlockerTest 2, NoticeVerificationTest 6, NoticeScrollVerificationTest 2, 0 failed, 0 skipped |
| A2 | Driver run on the candidate APK, table below | exit 0; the three actions are 379.4 x 56 dp |
| A3 | Same run, rows `size` and `edge-tap` | the three rows are 379.4 x 56 dp; the tap 8dp inside the right edge reports `Delivery method EMAIL` |
| A4 | `NoticeScreens.kt` DeliveryForm, `PhotoQualitySettings.kt` row, `FieldLedgerControls.kt`: one `onClick` for each row, and `RadioButton(selected, onClick = null)` | reviewer-verified; mutant M6 fails the DoD |
| A5 | `NoticeScreens.kt` DeliveryForm: `enabled = !state.isRecordingDelivery`, passed to `selectable` | reviewer-verified; no device run covers a delivery in progress |
| A6 | DoD with `--rerun` and the driver run, both on base 10550c7b | DoD exit 1, `[DOD-FAIL] feature/notice/NoticeScreens.kt holds 1 of 0 import androidx.compose.material3.Button`; driver exit 2, each of the six sizes Not Met |

Device: headless AVD Pixel_6, serial emulator-5580, API 35, 2.625 px per dp. The flow is the one in section Device check, unchanged (sha256 `c43c4335e58c1ef6215a7ea75f4df7d954615a2d4b7747e709c8737c62a038aa`). Two runs in all, one for each APK. After each run the driver printed `job: 0 left`.

| Row | Base APK | Candidate APK |
|---|---|---|
| apk sha256 | `4c1356d84a0a3638efd5a0a2d3971f62bbb098b21b00bd8205f73954a288e6ad` | `20499e83d180e8d7c6f554d5e36b3e1aaf943ba3130a4059dc4a09d4900a674c` |
| size New notice | 118.1 x 48 dp, Not Met | 379.4 x 56 dp, Met |
| size Copy notice | 121.9 x 48 dp, Not Met | 379.4 x 56 dp, Met |
| size Review inspection time | 192 x 48 dp, Not Met | 379.4 x 56 dp, Met |
| copied | Met, copied.png `a33c4c34c3f36004d86cdf86b3dadba91eaa9acf766c9b9154bae064b378860c` | Met, copied.png `9f78cccda23eef4727b3f4131fd79f36c747aa650d2ee3e4aceae252f4826bec` |
| size Text message (SMS) | 379.4 x 44.6 dp, Not Met | 379.4 x 56 dp, Met |
| size Email | 379.4 x 44.6 dp, Not Met | 379.4 x 56 dp, Met |
| size Letter | 379.4 x 48 dp, Not Met | 379.4 x 56 dp, Met |
| edge-tap | Met, edge-tap.png `c87d3d16ff58c88bfdef04516f10ca33a2efb1f26aa1c2499c88fc12bfc9871e` | Met, edge-tap.png `76c3fa2dba49a816669a7fedba2784954ea6acab74efd5bb7613a3b75a0cc6f2` |
| video | Met, 52.7 s, `cdb66b446a2954a202d971e718047ccfb1bf2c8feeca9f11452aa86926189ed6` | Met, 53.4 s, `5515842c7a8b2fb2a53638a9b9a49a57634c2c1e8545b4dfc61bf295d3a4d130` |
| exit code | 2 | 0 |

- The last dump of the candidate run (sha256 `b5ad18af5182cd922f8ac36f550df5992db5678542b820f199da36b03bab466d`) shows 21 px, 8dp, between the delivery rows, and each row is checkable. The disabled Record delivery is 996 x 147 px, 379.4 x 56 dp, and reports `enabled=false`.
- Mutants on 4d2fcfad, each with the whole `dod_command`, each restored by SHA-256. The unchanged file, rewritten, passed. Each of the nine exits 1 with its `[DOD-FAIL]` line: M1 Copy notice as Material Button, M2 the retention row action as Material Button, M3 the dialog button in place of the row action, M4 no least height on the button, M5 a radio row of 48dp, M6 the circle takes the tap, M7 no group on the method rows, M8 no group on the photo rows, M9 no gap. The first form of M3 did not compile, because the primary button takes no `colors`, and does not count. The form that counts drops `colors`. These runs had no `--rerun`, so Gradle could take a test result from its cache; the node check read the files each time.
- Guard sweep: least height of the button (M4), least height of the row (M5). The change adds no other bound, filter or early return.
- Not measured on a device: Check and generate, an enabled Record delivery, the retention row action and the photo quality rows. They use the same two controls.
