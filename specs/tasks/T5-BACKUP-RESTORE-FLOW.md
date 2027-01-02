---
id: T5-BACKUP-RESTORE-FLOW
title: The backup flow of the repository covers the password form, one real backup and the way to Restore, and its steps are ready for the restore flow
status: todo
depends_on: [T5-BACKUP-ENTRY-FORM, T5-BACKUP-ACTION, T5-RESTORE-PAGE-CHOOSE]
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-backup.ps1
  - scripts/ui-verify-steps.ps1
  - .claude/skills/verify-backup/SKILL.md
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T5-BACKUP-RESTORE-FLOW.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'ui-verify-backup\\|ui-verify-steps\\|ui-verify-restore\\|verify-restore' -- . ':!specs/tasks' on 266e3dc5e with the prototypes of the page cards before it: only .claude/skills/verify-backup/SKILL.md and plans/backup-page.md name the flow, and nothing names the steps. git grep -n 'permission.CAMERA' -- android/app/src: the main manifest holds the permission, so a release asks for it too."
requirements:
  - R1. The flow scripts/ui-verify-backup.ps1 shall hold each row that T5-BACKUP-ENTRY-FORM, T5-BACKUP-ACTION and T5-RESTORE-PAGE-CHOOSE ran from their lane folders, with each check of it.
  - R2. WHEN the flow ends, also with an error, the folders shared_prefs and databases of the app, the font scale and each file in Download shall be as before its first change. IF one differs, THEN the flow shall end with an error. The flow shall run sync after it makes the folder kept and after it puts the files back, and it shall delete kept only after a comparison that follows that sync.
  - R3. The file scripts/ui-verify-steps.ps1 shall hold each step that the backup flow and the later restore flow share. The backup flow shall define none of them itself.
  - R4. The skill verify-backup shall name both scripts, each row of the flow, and what no row covers. It shall name no row that waits for a later card. For files that a person puts back by hand, the skill shall give these steps in this order - stop the app, copy from kept, sync, compare the sha256 of each file with the one in kept, delete kept only if all are equal, sync, and only then end the emulator. It shall say that after a killed run the font scale and one new backup in Download can be left too.
  - R5. The skill verify-main-screen shall not say that a release does not ask for the camera permission.
forbid:
  - A row or a check of the lane flows that is missing or weaker, without its reason in Attempt evidence
  - A change to a file under android/, to scripts/ui-verify-android.ps1, to scripts/ui-verify-main-screen.ps1, or to another script or skill
  - A backup into a file that exists, or a deletion of a file that the flow did not make
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The flow of a restore and the skill verify-restore: T5-RESTORE-FLOW"
  - "Rows for what the four page cards did once by hand"
  - "An exemption of this flow from the full selftest: that is a rule of CLAUDE.md, and a change of it is a ruling of the owner"
acceptance:
  - "A1 [R1][R3][R4][R5] The node check of dod_command prints [DOD-PASS]: the rows of the flow in their order, each shared step once and only in the steps, both scripts without a syntax error, each row in the skill, no row that waits, and the old sentence on the release gone (dod)."
  - "A2 [R1][R2] Attempt evidence holds one run of scripts/ui-verify-backup.ps1 from the card worktree on the APK of the run commit: exit 0, each row Met, negative and video Met, and the sha256 of both scripts. They equal the scripts of the candidate (reviewer-verified against the diff)."
  - "A3 [R1] Attempt evidence names each line that differs from the final copies of the lanes of T5-BACKUP-ACTION and T5-RESTORE-PAGE-CHOOSE, and why. The sha256 of these copies equal those in the evidence of these cards at f6172886a and a00335632 (reviewer-verified against the diff)."
  - "A4 The full selftest passes on the candidate. Attempt evidence holds the commit, the command, the last lines with exit 0, and the time."
  - "A5 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] missing scripts/ui-verify-steps.ps1. Attempt evidence holds the line and the exit code."
dod_command: node -e "const fs=require('fs'),cp=require('child_process'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)},rd=p=>fs.existsSync(p)?fs.readFileSync(p,'utf8'):f('missing '+p),S='scripts/ui-verify-steps.ps1',B='scripts/ui-verify-backup.ps1',T=String.fromCharCode(96);const s=rd(S),b=rd(B),k=rd('.claude/skills/verify-backup/SKILL.md'),m=rd('.claude/skills/verify-main-screen/SKILL.md'),has=(t,n)=>t.split('function '+n+'(').length+t.split('function '+n+' {').length-2;const rows=[...b.matchAll(/ Row '([a-z-]+)'/g)].map(x=>x[1]),want='settings backup left-backup form form-shown form-hidden form-again form-empty form-question form-kept form-left form-asked verified interrupted interrupted-action large large-keep large-end large-restore returned';if(rows.join(' ')!==want)f('the rows are '+rows.join(' '));for(const n of 'Await Halt Whole Bring Secure Drawn Asked Ask'.split(' ')){if(has(s,n)!==1)f('the steps do not hold '+n+' once');if(has(b,n))f('the flow has its own '+n)}if(!b.includes('ui-verify-steps.ps1'))f('the flow does not read the steps');for(const p of [S,B])if(cp.spawnSync('pwsh',['-NoProfile','-Command','try { [void][scriptblock]::Create((Get-Content -Raw '+p+')); exit 0 } catch { exit 1 }']).status!==0)f('syntax error in '+p);for(const n of rows.concat(['negative','ui-verify-steps.ps1']))if(!k.includes(T+n+T))f('the skill does not name '+n);if(k.includes('wait for T5'))f('a row still waits');if(m.includes('does not ask for the permission yet'))f('verify-main-screen still has the old sentence on the release');console.log('[DOD-PASS] '+rows.length+' rows, the shared steps and both skills')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when each point of A1 holds. It starts no device and does not show that a check of a row is right. A2 and A3 cover that. On the base of this card the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants in the card worktree, one at a time, each must make the DoD exit 1 with a [DOD-FAIL] line - a row is gone, a row has another name, a step stands also in the flow, a step is gone from the steps, a brace is missing in the flow, the skill does not name one row, a sentence of the skill says that a row waits, or the old sentence on the release is back
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. verify-main-screen keeps its Sync commit, because none of its covered files changes.
---

# T5-BACKUP-RESTORE-FLOW

## Deliverable
The repository gets one repeatable flow for the page Backup. Four cards ran their rows from their lane folders (decision D15 of 2027-01-01, 3.1). So `scripts/ui-verify-backup.ps1` shows neither the password form nor a backup. On the simulated app of Drafting evidence it also fails at font scale 2 from T5-BACKUP-ACTION on, before the row large-end.

D15 planned one card for both flows, and a split if they do not fit. They do not fit: section Size estimate. This card is the first part. T5-RESTORE-FLOW is the second part. It brings the restore flow and the skill verify-restore.

## Rows
| Row | From | What it shows |
|---|---|---|
| settings, backup, negative, left-backup, interrupted, large, large-end, returned | T5-BACKUP-PAGE, in the repository | The page with its two permanent rows, an interrupted attempt and font scale 2 |
| form, form-shown, form-hidden, form-again, form-empty, form-question, form-kept, form-left | T5-BACKUP-ENTRY-FORM | The form, its two entries, what hides and what empties them, and the question of Back |
| form-asked, verified, interrupted-action, large-keep | T5-BACKUP-ACTION | No picker without a password, one verified backup in a new file, and what the page advises after an interrupted attempt |
| large-restore | T5-RESTORE-PAGE-CHOOSE | The whole button `Restore encrypted backup` at the end of the page at font scale 2 |

## Decisions
- **The steps get a file of their own.** The backup flow and the restore flow use the same steps. One of them also decides if it is safe to change files of the app (`Halt`). Two copies could differ after a repair.
- **The flow keeps the stricter form of a shared step.** In the final copies of the lanes some steps have two forms. This card takes the form of the restore flow, which also fits a page that does not scroll. `Drawn` of that form accepts one entry. The row before each call asks for both entries in the same dump, so no check gets weaker.
- **The flow takes up to 40 small steps before the row large-end.** The lanes had 25. With a verified backup and two buttons the place is about 1130 px down the page, and 25 steps reach about 1225 px, both by estimate. The loop ends at the place, so a higher limit costs no time there.
- **A full selftest is necessary.** `CLAUDE.md` exempts only `scripts/ui-verify-main-screen.ps1` and the verify skills.
- **The sentence on the camera is corrected here.** T2-CAP2-APP-CAMERA-PERMISSION is merged, so a release asks for the permission. A release stays in the list of what the main-screen flow does not cover.

## Device check
On the emulator only, with its synthetic data. The flow types only `maple` and `mapel`, and it deletes the one backup that it makes.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Take three files of D:/Projects/MyInspection/_local/lanes: T5-BACKUP-ACTION/ui-verify-backup.ps1 (sha256 fff21ce2c98082f67f5fd63ccaccd490145b59101eb9ad918627d96862ead852), T5-RESTORE-PAGE-CHOOSE/flow/scripts/ui-verify-backup.ps1 (f8cfaee54830370d63a2583f49032bf37da791f0d66bf6387fa7dc3c301b7dfd) and T5-RESTORE-PAGE-CHOOSE/flow/ui-verify-steps.ps1 (2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3). The evidence of both cards is in their card files at f6172886a and a00335632. IF a file is gone or differs, THEN stop and report.
3. Join them as proto.diff of this card does: the flow of ACTION, without the steps of the other file, with the row large-restore after large-end, and with 40 small steps before large-end in place of 25. Three points differ from proto.diff. Keep the line of ACTION that opens Show roots and Downloads before Save. Put "&& sync" at the end of the shell command that makes kept. Put "Dev shell sync;" between the last Halt and the last State. Compare the result with proto.diff and explain each other line that differs.
4. Commit the two scripts and the two skills. This is the run commit. Build the APK with `android\gradlew.bat -p android :app:assembleDebug`.
5. Run the flow from the card worktree as `.claude/skills/verify-backup/SKILL.md` describes. Record the sha256 of both scripts, the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture that is not black.
6. In a later commit, set the Sync commit of verify-backup to the run commit. No covered file changes after it.
7. Run the full selftest on the candidate: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`, with TEMP on C:. The last one took 36 min on this computer (2027-01-01, 12:15Z).

**Frozen master.** From the start of the selftest until the merge of this card, nothing else merges and nobody pushes a `card:` commit. A base sync makes a new candidate, and that needs a new full selftest (`docs/DEVOPS-WORKFLOW.md`, 3.2).

What the lane does when a row fails:
- The cause is a step or a wait of the flow: repair it within the budget, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker.
- The cause is in the app: stop and report. This card changes no code of the app.
- The flow says that the files of the app or of `Download` are not as before: save the folder `kept` and the output first. Then put back what the error names, as the skill describes, with its sync and its comparison before the emulator ends, and report.
- A system dialog of the emulator lies over the app: that is no pass. Do it again.
- The selftest fails at a gate that this card does not change: stop and report. Do not run it again before the cause is known.

## Not proven
- The phases of a run, a failed read, TalkBack, a release, another API level and a phone.
- What the four page cards did by hand. The skill lists it for the page Backup.
- A provider other than the storage of the emulator.

## Order
After T5-BACKUP-ENTRY-FORM, T5-BACKUP-ACTION and T5-RESTORE-PAGE-CHOOSE. It does not wait for T5-RESTORE-PAGE-CONFIRM.
- Until this card is merged, the backup flow of the repository stops at the row large-end on a build with T5-BACKUP-ACTION. A card that needs the flow runs a copy with the line of `flow-large-end.diff`, as T5-RESTORE-PREFLIGHT does. T5-RESTORE-PAGE-CONFIRM does not run it.
- T5-RESTORE-FLOW waits for this card.
- It shares no file with an app card, but it freezes master for about 40 min, and the emulator takes one card at a time.
- It does not run beside a card that changes `.claude/skills/verify-main-screen/SKILL.md`.

Before the claim, the orchestrator compares the row list and the step list in `dod_command` with the final copies of the lanes. A lane can add a row in a repair.

## Drafting evidence
Checked on 2027-01-01 without a device. Nothing was built, and the full selftest did not run.
- The prototype applies on the branch of T5-BACKUP-ACTION at 5136c0459, also after another Sync commit. The prototype of T5-RESTORE-PAGE-CHOOSE changes no file of it.
- The scripts are joined from the copies of the lanes of 14:20Z to 14:23Z. `Whole`, `Ask` and `Drawn` had two forms there.
- DoD on the prototype: exit 0, under cmd and under pwsh. On the base: exit 1, `[DOD-FAIL] missing scripts/ui-verify-steps.ps1`. 8 of 8 mutants of `hygiene` exit 1.
- PSScriptAnalyzer with the rules of selftest gate 7: no finding in the two scripts.
- The flow on a simulated app, with the functions of the driver: 21 of 21 Met and the same state after it, also without a keyboard and with two backups before it. Seven wrong apps or states each stop it. They are no button Restore, a run that fails, a question that shows the entry, two new files, an app that runs after a stop, a folder `kept` from an earlier run, and a hidden entry that is drawn as letters. The output is in `ev/flow-sim.txt` beside this draft.
- The flow of the repository on the same simulated app: it ends well before T5-BACKUP-ACTION. With it, and with one or two buttons, it stops after the row large.

Decision D29 changed the limit of the small steps after these runs, and moved the lines of the skill onto the text of T5-BACKUP-ACTION. With both, the DoD exits 0. On the simulated app the flow then passed in three right states and failed in three wrong ones (`ev/flow-sim-2.txt`). The mutants and PSScriptAnalyzer did not run again.

Without a run: the emulator, each picture, and the real time of a backup.

## Size estimate
The prototype changes 64 lines by `git diff --numstat`, added/deleted, on top of the four page cards.
- Scripts, 44: `ui-verify-backup.ps1` 33/2, `ui-verify-steps.ps1` 9/0.
- Skills, 20: verify-backup 9/9 with the Sync commit, verify-main-screen 1/1.

Both flows in one card are about 149 lines. With one skill for both pages they are about 124. Each is above 120 or leaves no line for a repair, so D15 asks for the split.
The budget of 120 is the stop limit of the owner. The card file does not count. IF a repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the node check ends with exit code 0 and prints [DOD-PASS].

## Attempt evidence
Run commit `7df186920f55417aa2eff2090b8cfcc7ea7b34f2`. It holds the two scripts and the two skills, with the repair of both findings of R3 decision 1. After it came a merge of master with T0-UI-VERIFY-NOTE-KEYBOARD, which changes `scripts/ui-verify-main-screen.ps1` and its own card. Each other commit after it changes only this card and the Sync commit of verify-backup. Emulator Pixel_6, serial emulator-5580, API 35, synthetic data. Only `maple` and `mapel` were typed.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on the run commit | `[DOD-PASS] 20 rows, the shared steps and both skills`, exit 0 |
| A2 | Flow run `flow-2a` below | exit 0, each of the 20 rows, negative and video Met |
| A3 | Section Comparison below | for the reviewer |
| A4 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` | on `df10afae70ec955c05a97719650d03b5b0786111`, clean before and after, with TEMP on C:, 2027-01-02T03:05:36Z to 2027-01-02T03:36:34Z: exit 0 in 1845.4 s. The 5 shards ended with exit 0 and together ran all 17 gates. Last lines: `[SELFTEST-PARALLEL] 5 分片退出码全 0 · 并集恒等全 17 闸（本地并行=CI 分片并集同构验收）` and `selftest: PASS`. The commit after it changes only this section of this card. An earlier run passed on `e9d9a8533`, before the repair of F1 and F2 |
| A5 | `dod_command` on the base `915b04d12` | `[DOD-FAIL] missing scripts/ui-verify-steps.ps1`, exit 1 |

### Flow run (A2)
Run `flow-2a`, 2027-01-02T02:51:31Z to 2027-01-02T03:01:13Z, driver exit 0, APK of the run commit, sha256 `d8a98d5cb965b36b3fe3ab7d30166dfe2b6ccf6d55b0ad1b14fa2262a2a30ae2`. Settle: 0 system dialogs answered with Wait. The last line of the driver is `job: 0 left`.
- `scripts/ui-verify-backup.ps1` sha256 `8158a8b03cc863bb4993e935e51d69c3bbb8e2df95db24d02841202e681b9aeb`
- `scripts/ui-verify-steps.ps1` sha256 `d78a026a7743f94675bddcaf57c7a2e09ece3dda190d9680252f05536f84b266`

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `e21c1a7f80df10721b8c6e1c567c146af62c6561642ce87644c45d3defb1f3e1` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `7b77aa95e9a3fdd320348d82948615682c7021b784402cb5a6901ded8fe640df` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `7b77aa95e9a3fdd320348d82948615682c7021b784402cb5a6901ded8fe640df` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `e21c1a7f80df10721b8c6e1c567c146af62c6561642ce87644c45d3defb1f3e1` | Met |
| form | seen:There is no password recovery, above:There is no password recovery|Backup password, above:Backup password|Repeat the password, above:Repeat the password|Show, seen:Show, no:Back up now, no:Enter a password, no:The two passwords | seen:There is no password recovery=True, above:There is no password recovery|Backup password=True, above:Backup password|Repeat the password=True, above:Repeat the password|Show=True, seen:Show=True, no:Back up now=True, no:Enter a password=True, no:The two passwords=True | form.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-shown | seen:maple, above:maple|mapel, above:Repeat the password|The two passwords are different, above:The two passwords are different|Hide, seen:Hide, no:Enter a password | seen:maple=True, above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, above:The two passwords are different|Hide=True, seen:Hide=True, no:Enter a password=True | form-shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-hidden | above:maple|mapel, above:Repeat the password|The two passwords are different, seen:Show, no:Hide | above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, seen:Show=True, no:Hide=True | form-hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-again | seen:Back up now, no:Backup password, no:maple | seen:Back up now=True, no:Backup password=True, no:maple=True | form-again.png sha256 `b1c26671ed00c30aac7d12afca49b6c44cc1af0c80da558a309e93c826839151` | Met |
| form-empty | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel, no:The two passwords | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True, no:The two passwords=True | form-empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-question | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | form-question.png sha256 `47f1646f9074d2ee4cc1f15cee80fbff0be2c34d8a7ad9b69d47a2f7e4d3e242` | Met |
| form-kept | seen:maple, seen:Show, no:Hide, no:Discard | seen:maple=True, seen:Show=True, no:Hide=True, no:Discard=True | form-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-left | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True | form-left.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-asked | above:Backup password|Enter a password, above:Enter a password|Repeat the password, above:Repeat the password|Choose destination, seen:Choose destination, no:The two passwords | above:Backup password|Enter a password=True, above:Enter a password|Repeat the password=True, above:Repeat the password|Choose destination=True, seen:Choose destination=True, no:The two passwords=True | form-asked.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| verified | above:Last verified backup|All app data, above:All app data|File: myinspection-backup-20270102-1557.mibk, above:File: myinspection-backup-20270102-1557.mibk|Latest attempt, above:Latest attempt|Encrypted backup verified, above:Encrypted backup verified|Back up now, seen:File: myinspection-backup-20270102-1557.mibk, seen:Back up now, no:No verified backup, no:Backup password, no:The app , no:Couldn | above:Last verified backup|All app data=True, above:All app data|File: myinspection-backup-20270102-1557.mibk=True, above:File: myinspection-backup-20270102-1557.mibk|Latest attempt=True, above:Latest attempt|Encrypted backup verified=True, above:Encrypted backup verified|Back up now=True, seen:File: myinspection-backup-20270102-1557.mibk=True, seen:Back up now=True, no:No verified backup=True, no:Backup password=True, no:The app =True, no:Couldn=True | verified.png sha256 `80da4a518d5a3e4d5b3bcb8c438d2de6c37abcfa20fe1c68c9661cb783ec02a2` | Met |
| interrupted | above:Last verified backup|All app data, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|All app data=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `4f915a9d6d091d51f30742bed77f250c821b3a1272a6ced448e24c4524b8db3a` | Met |
| interrupted-action | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup, above:The app could not confirm|Try again, once:Try again, seen:Try again, no:Delete it yourself, no:Back up now | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup=True, above:The app could not confirm|Try again=True, once:Try again=True, seen:Try again=True, no:Delete it yourself=True, no:Back up now=True | interrupted-action.png sha256 `4f915a9d6d091d51f30742bed77f250c821b3a1272a6ced448e24c4524b8db3a` | Met |
| large | seen:Backup, above:Last verified backup|All app data | seen:Backup=True, above:Last verified backup|All app data=True | large.png sha256 `971682d148f8f1b54838861686db6e7985a99268ab3ca6433ace1c9e60aaaf97` | Met |
| large-keep | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup, above:The app could not confirm|Try again, seen:Try again | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup=True, above:The app could not confirm|Try again=True, seen:Try again=True | large-keep.png sha256 `f1b62b857084e6ae3d7b761630ffd60dcdb4526e84c0227c76384d7736939289` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `eb208a898158e010e30dab68db1aaeef3a75beb5181e84314357380924890302` | Met |
| large-restore | above:Backups are encrypted|Restore encrypted backup, seen:Restore encrypted backup | above:Backups are encrypted|Restore encrypted backup=True, seen:Restore encrypted backup=True | large-restore.png sha256 `9b13531c8ca7d29ff128593348a20a727ea817b4c437c24d56d448cb76f90261` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `ccb6a9d2a551805b1c304cb9370f9d03850bad0450b49ef1b26a932de4ac855e` | Met |
| video | finished file that lasts to the returned tap (489.3 s) | 496.7 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `6d802b98316ddc921487be13a10ef1ccbd0cc78f69651957d7616c6e9f715371` | Met |

Checks between the rows, in their order:
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the entry is drawn as letters, 44 and 44 px high, drawn-letters.png sha256 16369978540d0fb5245c28868527a2aa40118fe4a178e38bd47391ce0fe87050
- the entry is drawn as dots, 9 and 9 px high, drawn-dots.png sha256 a920813f46d2f1c44d6e35b13e78aacf0ce797728d34c3cd872944097f272ae7
- secure windows of the app: 0 of 1
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1

An earlier run, `flow-1a`, passed on `18564ba67`, before the repair of F1 and F2. No run failed. Each picture was looked at. No text is cut, except at an edge where the page scrolls. The pictures of the form are black, because its window is secure. `drawn-letters.png` shows `maple` and `mapel`, and `drawn-dots.png` shows five dots in each field.

### State after the flow (R2)
One short run of the driver before the flow and one after it listed the files of the app. Each run starts the emulator again, so the second list shows what was on the disk after the emulator went off.
- `shared_prefs` and `databases`: each of the 4 files has the same sha256. `kept` is gone.
- `Download`: the same one file with the same sha256. The font scale is 1.0 in both.
- **Open point.** Outside the folders that the flow keeps, the 13 file names are the same, but the sha256 of four files changed: `files/profileInstalled`, and `no_backup/androidx.work.workdb` with its `-shm` and `-wal` files. Around `flow-1a` the same files changed without the main file `androidx.work.workdb`. The app started several times between the two lists. What wrote these files is not proven. No line of the flow names them.

The run after the flow also tried the commands of the skill for a put-back by hand, in a folder `trial` that it made in the folder of the app and deleted. After the copy the comparison printed OK for each of the 4 files and ended with exit 0. With one emptied file it printed FAILED for that file and did not end with exit 0.

### Order of the cleanup (R2)
The flow ran on a stub of the driver, without a device, and stopped at its first row.

| Script | Result |
|---|---|
| The candidate | `sync` ends the command that makes `kept`. At the end the order is: put back, `sync`, compare, and only then `kept` loses its name and is deleted |
| The candidate, and `sync` fails at the end | `kept` stays |
| The candidate, and a file differs after the put-back | `kept` stays, and the flow ends with its error |
| The candidate, and the first copy fails | The flow stops before its first change |
| Mutant: no `sync` before the comparison | The order is wrong, and `kept` goes also when `sync` fails |
| Mutant: no `sync` after the copy to `kept` | The first command does not end with `sync` |
| Mutant: no comparison | `kept` goes although a file differs |
| The final copy of T5-BACKUP-ACTION | Both calls of `sync` are missing |

### Comparison with the lane copies (A3)
The sha256 of the three copies equal the card and the evidence at f6172886a and a00335632:
- `T5-BACKUP-ACTION/ui-verify-backup.ps1`: `fff21ce2c98082f67f5fd63ccaccd490145b59101eb9ad918627d96862ead852`
- `T5-RESTORE-PAGE-CHOOSE/flow/scripts/ui-verify-backup.ps1`: `f8cfaee54830370d63a2583f49032bf37da791f0d66bf6387fa7dc3c301b7dfd`
- `T5-RESTORE-PAGE-CHOOSE/flow/ui-verify-steps.ps1`: `2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3`

`scripts/ui-verify-backup.ps1` against the copy of T5-BACKUP-ACTION. Each other line is equal.

| Line | Difference | Why |
|---|---|---|
| `Await`, `Halt`, `Whole`, `Bring`, `Secure`, `Drawn`, `Ask` | Gone. One line reads `ui-verify-steps.ps1` instead | R3 |
| The line that makes `kept` | `&& sync` at the end (R2). The copy is made as `kept.part`, compared with its source and then named `kept` | R2, and F2 below |
| The lines with `$mine`: the first lines, the three lines around Save, and the line that deletes the backup | `$mine` holds the full name of the backup in place of `$isSaved`. The name must have the form of the app and be free directly before Save. The cleanup deletes only that file | F1 below |
| The line before `large-end` | 40 small steps in place of 25 | Decision of this card. The loop ends at the place |
| The line of `large-restore` | New, equal to the line of T5-RESTORE-PAGE-CHOOSE | R1 |
| The last line | `Dev shell sync;` between `Halt` and `State` (R2). `kept` becomes `kept.part` before its deletion | R2, and F2 below |

`scripts/ui-verify-steps.ps1` against the copy of T5-RESTORE-PAGE-CHOOSE:
- The first comment names the flow that reads the file.
- `Top` is gone. The backup flow does not use it, and T5-RESTORE-FLOW brings it if the restore flow needs it.

Steps with two forms in the lanes:
- `Whole` also accepts a text on a page that does not scroll, because such a page has room for the whole text.
- `Ask` calls `Asked`, which waits for the question, and then makes the same two checks.
- `Drawn` accepts one entry. The rows `form-shown` and `form-hidden` directly before each call ask for both entries, and the checks under the table of the rows name two heights each time.

Against `proto.diff` the flow has the three differences that step 3 of the card names: the line that opens Show roots and Downloads, and the two calls of `sync`. Each other difference repairs F1 or F2. The skill has the put-back in the order of R4.

### R3 decision 1: two findings, both accepted
The blocked candidate is `31bf615bd`.

**F1, the cleanup could delete a file that the flow did not make.** Cause: `no-test`. The nine mutants change only names and the syntax, and the stub stopped the flow at its first row, before a save. In the device run the only new file was the backup. The line came unchanged from the lane copy, and nobody asked what happens if the save fails.
The flow ran on a stub to the tap on Save, and then no verified backup came:

| New in Download | Blocked candidate | Candidate |
|---|---|---|
| Nothing of the flow, one foreign file | Deletes the foreign file and ends without an error on Download | Deletes nothing. The foreign file is an error |
| The backup of the flow | Deletes it | Deletes it |
| The backup and a foreign file | Deletes nothing | Deletes only the backup. The foreign file is an error |
| A file with a number that Android added to the name | Deletes it | Deletes nothing. The file is an error |
| A file that took the name before Save | Taps Save, then deletes that file | Stops before the tap and deletes nothing |

**F2, a half copy in `kept` passed the put-back.** Cause: `blind-input`. The trial of the put-back used only a whole `kept`. The comparison compares the files with `kept`, so it cannot see what `kept` itself does not hold.
The real shell commands of the flow and of the skill ran in a folder of the lane, and a kill ended them in the middle:

| Case | Blocked candidate | Candidate |
|---|---|---|
| Kill in the first copy, then the put-back by hand | The database is gone, and the comparison ends with exit 0 | `kept` is not there, so nothing is copied. The first files are whole |
| Kill in the deletion of `kept`, then the put-back by hand | The database is gone, and the comparison ends with exit 0 | The same as above |
| The copy misses a folder but ends with exit 0 | Goes on | Stops before the first change |
| The copy fails | Stops before the first change | Stops before the first change |

**The same gap elsewhere.** Each deletion, each copy and each use of `kept` in both scripts and in the skill was read. Found and repaired: the deletion of `kept` in the flow, and step 4 of the skill. The steps file deletes only `drawn-*.png` in the output folder of the run. The flow deletes the record of the latest attempt only after `kept` holds it. T5-RESTORE-FLOW needs the same form.

### Mutants
On the files of the run commit, in the card worktree, one at a time. Each ends the DoD with exit 1 and a `[DOD-FAIL]` line: a row gone, a row with another name, a step also in the flow, a step gone from the steps, a brace missing, the skill without a row, a sentence that a row waits, the old sentence on the release, and a flow that does not read the steps. The unchanged files passed before and after.
PSScriptAnalyzer with the rules of selftest gate 7: no finding in the two scripts.
