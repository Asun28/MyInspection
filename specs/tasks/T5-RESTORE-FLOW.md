---
id: T5-RESTORE-FLOW
title: The repository holds the flow of a restore, from the choice of a backup to the text after the next start, with a verify skill
status: todo
depends_on: [T5-BACKUP-RESTORE-FLOW, T5-RESTORE-PAGE-CONFIRM]
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-restore.ps1
  - scripts/ui-verify-steps.ps1
  - .claude/skills/verify-restore/SKILL.md
  - .claude/skills/verify-backup/SKILL.md
  - docs/DELIVERY-CHAINS.md
  - specs/tasks/T5-RESTORE-FLOW.md
plan_ref: plans/backup-restore.md
sweep: "git grep -n 'ui-verify-restore\\|verify-restore' -- . ':!specs/tasks' on d71318e0e with the prototypes of the page cards and of T5-BACKUP-RESTORE-FLOW: no hit. Selftest gate 9j compares the folders of .claude/skills with the list in docs/DELIVERY-CHAINS.md. The lint of gate 7 warns of a function with the name End, so the flow calls it Ended."
requirements:
  - R1. The flow scripts/ui-verify-restore.ps1 shall hold each row that T5-RESTORE-PAGE-CHOOSE and T5-RESTORE-PAGE-CONFIRM ran from their lane folders, with each check of it.
  - R2. WHEN a restore ends, the flow shall compare each row of each table but the receipts, each photo that a record names, and one setting with the data that must be there.
  - R3. IF the flow does not see the data that must be there after a restore, THEN it shall save the evidence, stop the app, put nothing back, neither rename nor delete kept, and end with an error.
  - R4. WHEN the flow ends in any other way, the folders shared_prefs, databases, files and no_backup of the app and the names in Download shall be as before its first change. IF one differs, THEN the flow shall end with an error.
  - R5. The skill verify-restore shall name both scripts, each row of the flow, its need for a photo, and what no row covers. docs/DELIVERY-CHAINS.md shall name the skill. For files that a person puts back by hand, the skill shall say that kept is always whole, that kept.part can be half a copy and is never a source, and that nothing is put back if kept is not there. It shall give these steps in this order - start the emulator without the driver, stop the app, copy the four folders and kept out of the emulator, copy from kept, sync, compare the sha256 of each file with the one in kept, rename kept to kept.part only if all are equal, sync, delete kept.part, sync, and only then end the emulator. It shall say that the driver opens the app before a flow can look for kept, so nobody starts a run before these copies exist. Its section Not covered shall also name a check that the user leaves, a backup made before the restore, and a power cut right after a restore.
  - R6. IF kept or kept.part is there when the flow starts, THEN the flow shall stop before its first tap and its first change. The flow shall copy the four folders to kept.part, run sync, compare each file of the four folders with the copy, rename kept.part to kept, and run sync. After it puts the files back, it shall run sync and compare them with the first state. Only if all are equal it shall rename kept to kept.part, run sync and delete kept.part.
  - R7. The flow shall restore, and delete in Download, only a file whose full name it chose itself and whose name was free directly before the file was made. It shall leave each other new file there. IF the list of names in Download differs from the first list, THEN the flow shall end with an error.
forbid:
  - A row or a check of the lane flows that is missing or weaker, without its reason in Attempt evidence
  - A change to a file under android/, to scripts/ui-verify-android.ps1, to scripts/ui-verify-backup.ps1, to scripts/ui-verify-main-screen.ps1, or to another script or skill
  - A change of a step that the backup flow calls
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Rows for what the two page cards did once by hand"
  - "The page Restore in a release: T5-BACKUP-IN-RELEASE"
acceptance:
  - "A1 [R1][R5] The node check of dod_command prints [DOD-PASS]: the rows of the flow in their order, the step Top once and only in the steps, both scripts without a syntax error, each row in the skill, and the skill in the list of docs/DELIVERY-CHAINS.md (dod)."
  - "A2 [R1][R2][R4] Attempt evidence holds one run of scripts/ui-verify-restore.ps1 from the card worktree on the APK of the run commit: exit 0, each row Met, negative and video Met, the two lines that name the process that ended, and the sha256 of both scripts. They equal the scripts of the candidate (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R6][R7] Attempt evidence names each line that differs from the final copies of the lane of T5-RESTORE-PAGE-CONFIRM, and why. The sha256 of these copies equal those in the evidence of that card at 899a40a50 (reviewer-verified against the diff)."
  - "A4 [R3] Before each confirmation the flow notes the data that must be there. Only after its comparison it forgets that. In the finally, with that note there, no line changes, renames or deletes a file of the app, the folder kept or a file of Download (reviewer-verified against the diff)."
  - "A5 The full selftest passes on the candidate, and gate 9j counts the new skill. Attempt evidence holds the commit, the command, the last lines with exit 0, and the time."
  - "A6 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] missing scripts/ui-verify-restore.ps1. Attempt evidence holds the line and the exit code."
  - "A7 [R4][R6][R7] Attempt evidence holds checks without a device, in the form of half.mjs, own.ps1 and order.ps1 of the lane of T5-BACKUP-RESTORE-FLOW, with the real commands of this flow and this skill and with all four folders. A kill in the first copy or in the deletion leaves the first files whole, and the steps by hand then lose no file. A foreign new file, a name with an added number and a name that is taken are neither restored nor deleted, and a name that is gone is an error. With kept or kept.part there, the flow makes no tap and no change (reviewer-verified against the diff)."
dod_command: node -e "const fs=require('fs'),cp=require('child_process'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)},rd=p=>fs.existsSync(p)?fs.readFileSync(p,'utf8'):f('missing '+p),S='scripts/ui-verify-steps.ps1',R='scripts/ui-verify-restore.ps1',T=String.fromCharCode(96);const N=String.fromCharCode(10),r=rd(R),s=rd(S),k=rd('.claude/skills/verify-restore/SKILL.md'),c=rd('docs/DELIVERY-CHAINS.md');const rows=[...r.matchAll(/ Row '([a-z-]+)'/g)].map(x=>x[1]),want='leave-asked leave-kept leave-discarded left file shown hidden question kept discarded empty refused again gone closed wrong good effects cancelled ask later word ready kept-old restored list';if(rows.join(' ')!==want)f('the rows are '+rows.join(' '));if(s.split('function Top(').length!==2)f('the steps do not hold Top once');if(r.includes('function Top(')||r.includes('function Halt '))f('the flow has a step of its own');if(!r.includes('ui-verify-steps.ps1'))f('the flow does not read the steps');for(const p of [S,R])if(cp.spawnSync('pwsh',['-NoProfile','-Command','try { [void][scriptblock]::Create((Get-Content -Raw '+p+')); exit 0 } catch { exit 1 }']).status!==0)f('syntax error in '+p);if(!k.startsWith('---'+N+'name: verify-restore'+N))f('the front matter does not open with the name verify-restore');for(const n of rows.concat(['negative','ui-verify-restore.ps1','ui-verify-steps.ps1','kept']))if(!k.includes(T+n+T))f('the skill does not name '+n);const l=((c.match(/[.]claude[/]skills[/][{]([^}]*)[}]/)||[])[1]||'').split(',');if(!l.includes('verify-restore'))f('docs/DELIVERY-CHAINS.md does not name verify-restore');console.log('[DOD-PASS] '+rows.length+' rows, the steps, the skill and its entry')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when each point of A1 holds. It starts no device and does not show that a check of a row is right. A2 to A4 cover that. On the base of this card the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants in the card worktree, one at a time, each must make the DoD exit 1 with a [DOD-FAIL] line - a row is gone, a row has another name, Top is gone from the steps, a brace is missing in the flow, the skill does not name one row, the skill has another name, or the list in docs/DELIVERY-CHAINS.md does not name the skill
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-restore/SKILL.md and of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that each skill still describes the merged code. verify-backup covers the steps, which change here.
---

# T5-RESTORE-FLOW

## Deliverable
The repository gets one repeatable flow for a restore. Until this card is merged, only the lane folders of T5-RESTORE-PAGE-CHOOSE and T5-RESTORE-PAGE-CONFIRM hold it (decision D15 of 2027-01-01, 3.1).
It is the second part of the split that D15 asks for. T5-BACKUP-RESTORE-FLOW is the first part, and it brings the shared steps.

## Rows
| Row | From | What it shows |
|---|---|---|
| leave-asked, leave-kept, leave-discarded, left | T5-RESTORE-PAGE-CHOOSE | The question before an entry on the page Backup is lost, and the way back from the picker |
| file, shown, hidden, question, kept, discarded, empty | T5-RESTORE-PAGE-CHOOSE | The chosen file, its password entry, what hides and what empties it |
| refused, negative, again, gone, closed | T5-RESTORE-PAGE-CHOOSE | A file that is no backup, a file that is gone, and a page that starts as new |
| wrong, good, effects, cancelled | T5-RESTORE-PAGE-CONFIRM | A wrong password, a good backup with its numbers and its effects, and Cancel with no unpacked file left |
| ask, later, word, ready | T5-RESTORE-PAGE-CONFIRM | The good backup waits for the return, and only the word RESTORE enables the button |
| kept-old | T5-RESTORE-PAGE-CONFIRM | A restore that cannot stand gives the old data back |
| restored, list, video | T5-RESTORE-PAGE-CONFIRM | A restore gives the data of the backup, and the text comes once |

## Decisions
- **After a possible loss of data the flow cleans nothing.** The four folders, the folder `kept` and the backup in `Download` are the only evidence then. So the next run stops before its first tap. The driver opens the app before that, so nobody starts a run until a person has copied them.
- **The flow needs a photo and makes none.** Part 3 and part 9 of the main-screen flow make one through the camera page. A photo that the flow writes into the database would not show that the app reads its own data.
- **Only the restore flow runs in this card.** `Top` is the only new step, and no line of the backup flow calls it. So the backup flow has no run here.
- **A skill of its own.** A change in `feature/restore/` then needs no run of the backup flow, and each of the two skills keeps its own Sync commit.
- **A full selftest is necessary.** `CLAUDE.md` exempts only `scripts/ui-verify-main-screen.ps1` and the verify skills.

## Device check
On the emulator only, with its synthetic records and photos. The flow types only `maple` and the wrong password `mapel`.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Take both files of D:/Projects/MyInspection/_local/lanes/T5-RESTORE-PAGE-CONFIRM/flow: ui-verify-restore.ps1 (sha256 a3c5d651fa967a4de88f036865cc83b8ebfd0285c27668608fe756b34f0dfde6) and ui-verify-steps.ps1 (2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3). The evidence is in the card file of T5-RESTORE-PAGE-CONFIRM at 899a40a50. IF a file is gone or differs, THEN stop and report: the draft in cards-MI/ lacks three repairs of that lane.
3. Put the flow into scripts/ with End renamed to Ended and with the first comment of proto.diff. Make five changes, in the form of scripts/ui-verify-backup.ps1 on master where it has one. (a) In line 2, before the first file in Download, stop if kept or kept.part is there. (b) Make kept through kept.part, as R6 says. (c) Put "Dev shell sync;" between the last Halt and the comparison with State, and delete kept through kept.part. (d) When the picker shows Downloads, directly before Save, read the name that it offers. Stop if the name does not have the form of the app or is in Download. Use only this name for the restore and the deletion, in place of $save and the only new name. (e) At the end compare the whole list of names in Download with $had. Keep its three lines that proto.diff does not have: Downloads at the fourth try of Pick, Downloads before Save, and the closed keyboard before the row closed. Put the step `Top` into the steps of T5-BACKUP-RESTORE-FLOW. IF another shared step differs from the one in the repository, THEN stop and report, because the backup flow would need a new run too.
4. Commit the scripts, the skill and the list. This is the run commit. Build the APK with `android\gradlew.bat -p android :app:assembleDebug`.
5. Run part 3 and part 9 of the main-screen flow if the emulator has no photo. Then run the restore flow from the card worktree as `.claude/skills/verify-restore/SKILL.md` describes. Record the sha256 of both scripts, the serial, the API level, the APK sha256, each output row and the exit code. Look at the pictures left, closed, kept-old, restored and list. The others are black.
6. In a later commit, set the Sync commit of verify-restore to the run commit. No covered file changes after it.
7. Run the full selftest on the candidate: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`, with TEMP on C:. The last one took 36 min on this computer (2027-01-01, 12:15Z).

**Frozen master.** From the start of the selftest until the merge of this card, nothing else merges and nobody pushes a `card:` commit. A base sync makes a new candidate, and that needs a new full selftest (`docs/DEVOPS-WORKFLOW.md`, 3.2).

What the lane does when a row fails:
- The flow says that it put nothing back: stop at once. Do not open the app and do not run the flow again. Start the emulator without the driver, because the driver opens the app. Copy `databases`, `files`, `no_backup`, `shared_prefs` and `kept` to the lane folder, and report. Do the same after a run that was killed: a restore can have been confirmed. That can be a fault in merged code that costs the user data.
- The cause is a step or a wait of the flow: repair it within the budget, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker.
- The cause is in the app: stop and report. This card changes no code of the app.
- The flow says that the files of the app or of `Download` are not as before: save the four folders, `kept` and the output first. Then put the files back as the skill describes, only from `kept` and never from `kept.part`, and report.
- A system dialog of the emulator lies over the app: that is no pass. Do it again.
- The selftest fails at a gate that this card does not change: stop and report. Do not run it again before the cause is known.

## Not proven
- What the two page cards did by hand. The skill lists it.
- A restore on a phone, of a large backup, or in a release. T5-BACKUP-IN-RELEASE needs that evidence.
- A loss of data by a real fault. The flow was shown to stop for it only on a simulated app.

## Order
After T5-BACKUP-RESTORE-FLOW and T5-RESTORE-PAGE-CONFIRM. It is the last card of decision D15.
- It shares no file with an app card, but it freezes master for about 40 min, and the emulator takes one card at a time.
- It does not run beside a card that changes `docs/DELIVERY-CHAINS.md` or the steps.

Before the claim, the orchestrator compares the row list in `dod_command` with the final copies of the lanes. A lane can add a row in a repair.

## Drafting evidence
Checked on 2027-01-01 without a device. Nothing was built, and the full selftest did not run.
- The prototype applies on the branch of T5-BACKUP-ACTION at 5136c0459 with the prototype of T5-BACKUP-RESTORE-FLOW.
- The flow is the draft of T5-RESTORE-PAGE-CONFIRM of 15:11Z. Its row `kept` also shows that the question before Back hides the entry (decision D29). Only the name `End` and the first comment differ. The final copy of that lane has three later repairs, which Device check 3 names. That comment said that the flow changes no file of the app.
- DoD on the prototype: exit 0, under cmd and under pwsh. On the base: exit 1, `[DOD-FAIL] missing scripts/ui-verify-restore.ps1`. 7 of 7 mutants of `hygiene` exit 1.
- PSScriptAnalyzer with the rules of selftest gate 7: no finding in the two scripts. It warns of the name `End` in the copy of the lane.
- The flow on a simulated app, with the functions of the driver: 27 of 27 Met, also with a keyboard and with an app that Android does not open again. 12 wrong apps each stop it. In five of them the restore changes a record, a photo or the setting, or loses one. After each of the five the folder `kept` is still there. The output is in `ev/flow-sim.txt` beside this draft.

Decision D29 changed the row `kept` and the last section of the skill after these runs. With both, the DoD exits 0. On the simulated app the flow then passed in three right states and failed for each of 13 wrong apps (`ev/flow-sim-2.txt`). The mutants and PSScriptAnalyzer did not run again.

Without a run: the emulator, each picture, a real restore, and the comparison of the tables with sqlite3.

## Size estimate
The prototype changes 89 lines by `git diff --numstat`, added/deleted, on top of T5-BACKUP-RESTORE-FLOW. The changes of R6 and R7 add about 7 lines by estimate, so about 96.
- Scripts, 56: `ui-verify-restore.ps1` 53/0, `ui-verify-steps.ps1` 2/1.
- Skills and list, 33: verify-restore 29/0, verify-backup 1/1, `docs/DELIVERY-CHAINS.md` 1/1.

The budget of 120 is the stop limit of the owner. The card file does not count. IF a repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the node check ends with exit code 0 and prints [DOD-PASS].

## Attempt evidence
Run commit `f29a7aba054ebf83a4f5315b45529930a3762063`. It holds the two scripts, both skills and the list, with the repair of R3 decision 1. Later commits change only the Sync commit of verify-restore and this card. Emulator Pixel_6, serial emulator-5580, API 35, synthetic data. Only `maple` and `mapel` were typed.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` | `[DOD-PASS] 26 rows, the steps, the skill and its entry`, exit 0 |
| A2 | Flow run `flow-3a` below | exit 0, each of the 26 rows, negative and video Met |
| A3 | Section Comparison with the lane copies below | for the reviewer |
| A4 | Section What the flow does after a possible loss of data below | for the reviewer |
| A5 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` | on `6c340eb733dcde8eea081ae9dedb816e9c4fd3d5`, clean before and after, with TEMP on C:, 2027-01-02T06:41:05Z to 2027-01-02T07:06:32Z: exit 0. The 5 shards ended with exit 0 and together ran all 17 gates. Gate 9j: `OK (29 skills parse, ...)`. Last lines: `[SELFTEST-PARALLEL] 5 分片退出码全 0 · 并集恒等全 17 闸（本地并行=CI 分片并集同构验收）` and `selftest: PASS`. The commit after it changes only this section of this card. An earlier run passed on `08dbda9b0`, before the repair of F1 |
| A6 | `dod_command` on the base `6039af2c8` | `[DOD-FAIL] missing scripts/ui-verify-restore.ps1`, exit 1 |
| A7 | Section Checks without a device below | for the reviewer |

### Flow run (A2)
Run `flow-3a`, 2027-01-02T06:23:19Z to 2027-01-02T06:39:09Z, driver exit 0, APK of the run commit, sha256 `6cf9cc8c5fc1c96fe9254fd72f7e1d8dd492641e6c8ecff495ff8f92c03b562c`. Settle: 0 system dialogs answered with Wait. The last line of the driver is `job: 0 left`.
- `scripts/ui-verify-restore.ps1` sha256 `0c7e9459845be1c5ff2dcfd7da5a7c65c0ece10a99db67a8569fbac336aeea94`
- `scripts/ui-verify-steps.ps1` sha256 `5038d354aa43438e40c5bbd4b2bf637bbb1de1be4d64a76862fdf4c9ba075c16`

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| leave-asked | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | leave-asked.png sha256 `061b2bd768fb334ade55d76d077186a911bd5e408514540ba4f852c1e0d499f9` | Met |
| leave-kept | seen:maple, no:Discard | seen:maple=True, no:Discard=True | leave-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| leave-discarded | no:Restore encrypted backup, no:Discard, no:Last verified backup | no:Restore encrypted backup=True, no:Discard=True, no:Last verified backup=True | leave-discarded.png sha256 `7e52bf2d3085d82820b759a344d85ef1e6383b2e1c2129c13ac4352285cacdbb` | Met |
| left | above:Backups are encrypted|Restore encrypted backup, seen:Restore encrypted backup, no:Choose a backup, no:Repeat the password, no:Schedule | above:Backups are encrypted|Restore encrypted backup=True, seen:Restore encrypted backup=True, no:Choose a backup=True, no:Repeat the password=True, no:Schedule=True | left.png sha256 `ff79cb21ddf95e5be385928f542aacbeeed5b979459a3ac6ddf4c3085d364709` | Met |
| file | above:File: restore-flow.mibk|Backup password, above:Backup password|Show, above:Show|Check the backup, above:Check the backup|Choose another backup, seen:Choose another backup, off:Check the backup, no:Last verified backup, no:Schedule | above:File: restore-flow.mibk|Backup password=True, above:Backup password|Show=True, above:Show|Check the backup=True, above:Check the backup|Choose another backup=True, seen:Choose another backup=True, off:Check the backup=True, no:Last verified backup=True, no:Schedule=True | file.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| shown | above:maple|Hide, seen:maple, seen:Hide, seen:Check the backup, on:Check the backup | above:maple|Hide=True, seen:maple=True, seen:Hide=True, seen:Check the backup=True, on:Check the backup=True | shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| hidden | seen:maple, seen:Show, no:Hide, on:Check the backup | seen:maple=True, seen:Show=True, no:Hide=True, on:Check the backup=True | hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| question | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | question.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| kept | seen:Show, no:Hide, seen:Check the backup, on:Check the backup, no:Discard | seen:Show=True, no:Hide=True, seen:Check the backup=True, on:Check the backup=True, no:Discard=True | kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| discarded | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | discarded.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| empty | seen:Hide, seen:Check the backup, off:Check the backup, no:maple | seen:Hide=True, seen:Check the backup=True, off:Check the backup=True, no:maple=True | empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| refused | above:This backup version or scope is not supported, or the file is not a backup|Your data on this device is unchanged, above:Your data on this device is unchanged|Choose another backup, seen:Choose another backup, no:Backup password | above:This backup version or scope is not supported, or the file is not a backup|Your data on this device is unchanged=True, above:Your data on this device is unchanged|Choose another backup=True, seen:Choose another backup=True, no:Backup password=True | refused.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| negative | above:Your data on this device is unchanged|This backup version must exit 1 | exit 1, ASSERT FALSE above:Your data on this device is unchanged|This backup version | negative.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| again | seen:File: restore-flow.mibk, off:Check the backup, no:This backup version | seen:File: restore-flow.mibk=True, off:Check the backup=True, no:This backup version=True | again.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| gone | above:Backup provider unavailable|Your data on this device is unchanged, above:Your data on this device is unchanged|File: restore-flow.mibk, above:File: restore-flow.mibk|Try again, off:Try again, on:Choose another backup | above:Backup provider unavailable|Your data on this device is unchanged=True, above:Your data on this device is unchanged|File: restore-flow.mibk=True, above:File: restore-flow.mibk|Try again=True, off:Try again=True, on:Choose another backup=True | gone.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| closed | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | closed.png sha256 `abc430976d5df482f753bc380d3f8a9de2f505dd2858ef214b09d8a69d50fbaf` | Met |
| wrong | above:The app could not open this backup|Your data on this device is unchanged, seen:Enter the password again, seen:Choose another backup, no:Backup checked | above:The app could not open this backup|Your data on this device is unchanged=True, seen:Enter the password again=True, seen:Choose another backup=True, no:Backup checked=True | wrong.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| good | above:Backup checked. Its files are complete|File: myinspection-backup-, above:File: myinspection-backup-|Backup made, above:Backup made|All app data, format 1, no:Data up to, no:Couldn | above:Backup checked. Its files are complete|File: myinspection-backup-=True, above:File: myinspection-backup-|Backup made=True, above:Backup made|All app data, format 1=True, no:Data up to=True, no:Couldn=True | good.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| effects | above:The restore deletes the records and photos|Records and photos that are not in the backup are lost | above:The restore deletes the records and photos|Records and photos that are not in the backup are lost=True | effects.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| cancelled | seen:File: myinspection-backup-, seen:Show, no:Backup checked, no:Private files | seen:File: myinspection-backup-=True, seen:Show=True, no:Backup checked=True, no:Private files=True | cancelled.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| ask | above:Back up current data first|Type RESTORE to confirm, above:Type RESTORE to confirm|Replace records and photos on this device, off:Replace records and photos on this device | above:Back up current data first|Type RESTORE to confirm=True, above:Type RESTORE to confirm|Replace records and photos on this device=True, off:Replace records and photos on this device=True | ask.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| later | seen:Restore encrypted backup, no:Backup checked | seen:Restore encrypted backup=True, no:Backup checked=True | later.png sha256 `726ca7660674b89404efd6af786932c0214f81f326e7f39163c1cba4f46b95a5` | Met |
| word | seen:restore, seen:Replace records and photos on this device, off:Replace records and photos on this device | seen:restore=True, seen:Replace records and photos on this device=True, off:Replace records and photos on this device=True | word.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| ready | seen:RESTORE, seen:Replace records and photos on this device, on:Replace records and photos on this device | seen:RESTORE=True, seen:Replace records and photos on this device=True, on:Replace records and photos on this device=True | ready.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| kept-old | above:Current data restored safely|The backup was not restored. The app has the same data as before, seen:OK, no:Backup restored, no:Private files, no:Schedule | above:Current data restored safely|The backup was not restored. The app has the same data as before=True, seen:OK=True, no:Backup restored=True, no:Private files=True, no:Schedule=True | kept-old.png sha256 `12fc7c1d9cacb2b974fb0555cec81e2b805acdef3823b48638229a82efbd6bcd` | Met |
| restored | above:Backup restored|The app now has the data of the backup, seen:OK, no:Private files, no:Schedule | above:Backup restored|The app now has the data of the backup=True, seen:OK=True, no:Private files=True, no:Schedule=True | restored.png sha256 `af52bc665eb51572ae5ecf93cc0b06d99e159f388a3b7b405a30bab97ede3913` | Met |
| list | seen:Add property, no:Backup restored | seen:Add property=True, no:Backup restored=True | list.png sha256 `6bcf7b22dd4b12c715ebc5397558c3e97cc2981d619474144e977d4f762fb83c` | Met |
| video | finished file that lasts to the list tap (865.4 s) | 876.1 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `93ccdb8971c882a20a03d418633b52837467c4fd64dbb3cf7be0a900aa175e47` | Met |

Checks between the rows, in their order:
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the entry is drawn as letters, 44 px high, drawn-letters.png sha256 8c1234e86a9e8386bc45cc2869d008f14dabaf2053a84eb76db5cc3f84d328d7
- the entry is drawn as dots, 9 px high, drawn-dots.png sha256 387f0f3024a66ed2bea22748ded583e36d271169e1c72a37cacf21b5d9cd4766
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- Back closed the keyboard
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- process 14504 ended; the app opened by itself: True
- secure windows of the app: 0 of 1
- process 20676 ended; the app opened by itself: True

The pictures `left`, `closed`, `later`, `kept-old`, `restored` and `list` were looked at: no text is cut, except at an edge where the page scrolls, and `list` no longer shows `9 After Street` in the visible part. `drawn-letters.png` shows `maple`, and `drawn-dots.png` shows five dots. Each picture of the page Restore and of its questions is black, because the window is secure. For these rows the dump of the page is the proof.

With exit 0 the flow found after the failed restore each row, each photo, the receipts and the setting as just before the request. After the good restore it found each row and each photo as at the time of the backup, one receipt less, and the changed setting.

### State after the flow (R4)
With exit 0 the flow found the sha256 of each file of the four folders and each name in Download as before its first change, and only then deleted `kept`.

One short run of the driver before the flow and one after it listed the files too. Each run starts the emulator again, so the second list shows what was on the disk after the emulator went off.
- The 18 file names are the same, and 15 files have the same sha256: the settings, the database, each photo and each report. `kept` is gone.
- Download holds the same one name.
- **Open point.** Three files differ: `files/profileInstalled`, and `androidx.work.workdb-shm` and `androidx.work.workdb-wal` in `no_backup`. The driver opens the app at the start of each run, after the comparison of the flow and before the second list. The evidence of T5-BACKUP-RESTORE-FLOW names the same files for a flow that does not touch them. What wrote them is not proven.

The run after the flow also tried the commands of the skill, read from its text, in a folder `trial` in the folder of the app. It deleted that folder at its end.
- Step 4 without the mark `.four` stopped and changed nothing. With the mark it put the files back.
- Step 5 printed OK for each of the 18 files. With one emptied file it printed FAILED for that file and did not end with exit 0.
- Step 6 deleted `kept`.
- Step 3 gave a `copy.tar` whose 18 files equal those on the emulator. `tar -tf` also accepted the first half of this file with exit 0, because the cut was between two members. So step 3 now compares the sha256 of each unpacked file, and the half copy fails that. This was found in the run after `flow-2a`.

The run before the flow also tried the query of `Facts` on a copy of the database, with the `sqlite3` 3.44.3 of the emulator. It gave 440 lines for the 440 rows of 20 tables. Ten changes in a small table were each seen: two lines change places, NULL or empty, number or text, the separator, two rows that exchange a value, a line end, a soft hyphen, another table, a row twice, and a row missing. This run before the flow ended with exit 2: its recording lasted 31.9 s and its last tap was at 35.1 s, so the row video was Unverified. Other programs of the lane used the processor then. The run shows no page, and its lists and checks were complete.

### Comparison with the lane copies (A3)
The sha256 of both copies equal the card and the evidence of T5-RESTORE-PAGE-CONFIRM at 899a40a50:
- `ui-verify-restore.ps1`: `a3c5d651fa967a4de88f036865cc83b8ebfd0285c27668608fe756b34f0dfde6`
- `ui-verify-steps.ps1`: `2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3`

`scripts/ui-verify-restore.ps1` against the copy. Each other line is equal. No row and no check of a row is missing or changed.

| Line | Difference | Why |
|---|---|---|
| The first comment | It names the line up to which the flow changes no file of the app | Device check 3 |
| The line that reads the steps | It also stops if `kept` or `kept.part` is there, before any tap and any change | R6, change (a) |
| The line after it | New. `Names` lists Download, hidden names too. The first list `$had` is read here, before the flow makes a file. `$trial` holds the full name `restore-flow.mibk` | R7, change (e) |
| The line that makes `restore-flow.mibk` | It stands before the `try`, and it writes the file only if the name is free | R7: if the name is taken, the cleanup must not delete that file |
| The row `again`, and the line that deletes `restore-flow.mibk` at the end | The flow forgets the name after it deleted the file, and the end deletes only a name that it did not forget | R7: a file that another writer makes later stays |
| The two calls of `Drawn` | They give the number 1 | The shared step asks for the number of entries. The page has one |
| The line with `$dirs` | `$app` is gone, because the line that reads the steps sets it. `$mine` is there in place of `$save` | R7, change (d) |
| `End` | Its name is `Ended`, also where it is called | The lint of selftest gate 7 |
| `Made` | It uses `Names` | R7 |
| `Facts` | One line for each row, with its table, and the SQL literal and the bytes of each column in hex. Before, the printed lines of all tables were sorted together | F1 below |
| `Setting` | The text of the file and its sha256. Before, only the text | F1 below |
| The check that the data differs before the restore | It looks for `9 After Street` in hex, because `Facts` now gives hex | F1 below |
| The line with `Halt; ... mkdir -p` | It no longer reads the list of Download, the tables and the photo. The first state is read and `kept` is made here, before the first `sqlite3` | R6, change (b): the end of `sqlite3` can change a file of the database, so the copy comes first. T5-BACKUP-RESTORE-FLOW has this order |
| The same command | `kept.part`, `sync`, a comparison with the source, the mark `.four`, the name `kept`, `sync` | R6, change (b) |
| The lines with `$tables` and `$lost` | `$tables` is gone, see `Facts`. The photo is read with the same command, now inside the `try`. If the app holds no photo, the flow puts the files back and deletes `kept` | They come after the copy |
| The line that makes the backup | It ends at `Files in Downloads` and no longer sets `$save` | Change (d) |
| The two lines after it | New. The name that the picker offers must have the form of the app and be free directly before Save. After Save it must be the only new name. The flow then restores the entry of the picker whose whole text is this name. Before, it took the only new name, and an entry that starts with it | R7, change (d) |
| The line that puts the files back | It copies only from a `kept` with the mark `.four`. It deletes only the backup in `$mine`. Before, it deleted the only new file | R6, R7 |
| The comparison of Download | It compares the whole list of names with the first list. Before, a name that was gone was no error | R7, change (e) |
| The last line | `sync` before the comparison. `kept` becomes `kept.part`, then `sync`, then its deletion | R6, change (c) |

The three lines that `proto.diff` does not have are there without a change: Downloads at the fourth try of `Pick`, Downloads before Save, and the closed keyboard before the row `closed`.

`scripts/ui-verify-steps.ps1` against the file on the base: `Top` is new, with the text of the lane copy, and the first comment names both flows. No step that the backup flow calls changes, so the backup flow did not run.

**Each shared step against the lane copy**, and what a wrong page could pass now:

| Step | Difference | A wrong page that passes now and did not before |
|---|---|---|
| `Await`, `Halt`, `Secure`, `Ask` | None, equal text | None |
| `Whole`, `Bring` | Stricter. The lane copy accepted each text of a page that does not scroll. Here only a caller with `-fits` gets that, and this flow gives it nowhere | None |
| `Top` | Equal text. It calls `Whole`, so it is stricter too. A text at the edge of a page that does not scroll passed in the lane copy and stops here | None |
| `Drawn` | The number of entries is a parameter, and a wrong number stops the step | None |
| `Asked` | It also looks for `mapel` | None |

### What the flow does after a possible loss of data (A4)
- Before the first confirmation `$want` gets `$present`, all rows and photos read just before. Before the second one it gets `$old`, those read just before the backup.
- `$want` is emptied only after the comparison of the rows, the photos, the receipts, the setting and the unpacked files.
- With `$want` set, the cleanup reads the log, stops the app, lists `no_backup`, writes two files on the computer and runs `sync`. No line of it changes, renames or deletes a file of the app, `kept` or a file of Download. The `else` holds each command that does.
- The error that ended the flow stays, so the driver ends with exit 1.

**Each command that deletes, moves or overwrites**, and the proof that it relies on:

| Where | Command | Proof |
|---|---|---|
| Flow, start | Writes `restore-flow.mibk` | The same command sees that the name is free |
| Flow, rows | Deletes `restore-flow.mibk`, once in the row `again` or once at the end of that part | This run made it, and the flow forgets the name after the deletion |
| Flow, copy | Makes `kept.part` | No `kept` is there, and `mkdir` fails if `kept.part` is there |
| Flow, copy | `rm -r kept.part` after a failed copy | `mkdir` of the same command made it |
| Flow, copy | `mv kept.part kept` | The sha256 of each first file equals the copy, and `.four` is in it |
| Flow, rows | The tap on Save | The name has the form of the app and is free directly before |
| Flow, rows | Deletes one photo file | `kept` holds it, and `Halt` saw no process of the app |
| Flow, rows | Writes `x.jpg` to the unpacked backup | The folder is the only one with this path, and the app deletes it with the unpacked backup |
| Flow, rows | The two restores of the app | `kept` holds the first files, and `$want` holds the data that must be there |
| Flow, end | `rm -rf` of the four folders, then the copy from `kept` | `$want` is empty, `kept/.four` is there, and `Halt` saw no process |
| Flow, end | `rm` of the backup | `$want` is empty. Its full name is the one of the tap on Save, and it was not in Download at the start |
| Flow, end | `mv kept kept.part`, then `rm -r kept.part` | `sync`, and then each file equals the first state |
| Steps, `Drawn` | `Remove-Item` and a new picture | Only `drawn-letters.png` and `drawn-dots.png` in the output folder of this run |
| Skill, step 4 | `rm -rf` of the four folders, then the copy from `kept` | `kept/.four`, no process in step 2, and the copies of step 3 outside the emulator |
| Skill, step 6 | `mv kept kept.part`, then `rm -r kept.part` | Step 5 printed OK for each file |
| Skill | Deletes `kept.part` | No `kept` is there, so the first files are in place, and step 3 copied it |
| Skill, step 7 | Deletes a left backup in Download | Its name has the time of the killed run |

### Checks without a device (A7)
**Kills.** The real shell commands of the flow and of the skill ran in folders on a computer, with five files in the four folders. A kill ended them in the middle. The lane copy has no skill, so its own put-back and the same comparison ran.

| Case | Lane copy | This flow and this skill |
|---|---|---|
| Kill in the first copy after 1, 2 or 3 of the 4 folders, then the steps by hand | 4, 3 or 1 of the 5 files are lost, and the comparison ends with exit 0 | `kept` is not there, so nothing is copied. All files as first |
| Kill in the deletion of `kept`, then the steps by hand | 2 files are lost, and the comparison ends with exit 0 | The same as above |
| Kill in the put-back by hand, then the steps by hand again | All files as first | All files as first |
| The copy misses a folder or changes a file, but ends with exit 0 | Goes on | Stops, and no `kept` stays |
| The copy or its `sync` fails | A failed copy stops it. A failed `sync` does not exist there | Stops, and no `kept` stays |
| A `kept` of the backup flow, by hand and by the put-back of the flow | 3 files are lost, and the comparison ends with exit 0 | The put-back stops. All files as first |
| A `kept` without a mark, by hand | 4 files are lost, and the comparison ends with exit 0 | The put-back stops. All files as first |
| A `kept` of this flow, by the steps of verify-backup | The put-back stops | The put-back stops. All files as first |
| One file is empty after the put-back | The comparison ends with exit 1 | The comparison ends with exit 1 |

**The whole flow on a simulated app.** The flow ran from its first to its last line. Its shell commands ran for real in a folder, with a real SQLite database. The steps that look at a page did nothing, and each check of a row was true, so this shows nothing about a page.

| Case | Result |
|---|---|
| All right, also with an empty Download | Exit 0, app files and Download as first, no `kept` |
| `kept` or `kept.part` is there | 0 taps, no change, error |
| `restore-flow.mibk` or `restore-flow (1).mibk` is there | 0 taps, no change, error |
| `restore-flow.mibk` appears between the look and the write, or after its deletion | The file stays, error. The lane copy deleted the later one and ended with exit 0 |
| The name of the backup is taken before Save | No tap on Save, the file stays, error. The lane copy tapped Save |
| The picker offers a name with an added number | No tap on Save, error |
| Android saves with an added number | Not restored, not deleted, error. The lane copy deleted it |
| Nothing is saved, and a foreign file appears | Not restored, not deleted, error. The lane copy deleted it |
| The backup and a foreign file appear | Only the backup is deleted, error |
| The picker shows a longer name that starts with the name of the backup | The flow taps the whole name. The lane copy tapped the longer one |
| A name of Download is gone at the end | Error. The lane copy ended with exit 0 |
| The app holds no photo | App files as first, no `kept`, error |
| After the first restore the setting gets a soft hyphen | The same as in the next row |
| After one of the two restores a record, a photo or the setting changed, a photo is lost, or the number of receipts is wrong | 10 cases. Nothing is put back, renamed or deleted, and `kept` and the backup stay, error |
| Unpacked files are left, or the process does not end | The same |
| The put-back loses a file, `sync` fails at the end, or the app does not stop at the end | `kept` stays, error |

**Guards.** Each guard of the flow was loosened on a copy, and the case that it is for ran on both:
These runs used the script of `76d48c8f4`. The lines with these guards are equal in the candidate, but for the line that reads the photo. The first four ran again on the candidate with the same results.

| Guard that was loosened | Case where the loosened flow gives another result |
|---|---|
| the look for kept before the first tap | kept is there |
| the look for restore-flow* in Download | a longer trial name is there |
| the trial name is free directly before | trial name taken just before |
| the trial file is deleted only once | trial name taken after its deletion |
| the app holds a photo | no photo |
| the form of the name | the picker offers another form |
| the name is free before Save | name taken before |
| only the backup is new after Save | foreign file with the backup |
| the picker gives the whole name | all right, with a longer name in the picker |
| no put-back while the data is not seen | second: a photo is lost |
| only the own name is deleted | Android adds a number |
| all names in Download are compared | a name is gone |
| sync before the comparison | sync fails at the end |
| the comparison before the deletion | the put-back loses a file |
| the app is stopped before the comparison | the app does not stop at the end |
| no kept is there | second run while kept is there |
| the copy is compared | the copy misses a folder but ends with exit 0 |
| sync after the copy | sync fails in the first copy |
| a failed copy is removed | the copy fails |
| the mark before the put-back | a kept of the backup flow, put-back of this flow |
| kept loses its name before its deletion | killed in the deletion, then by hand |
| the number of entries for `Drawn` | the good case, with a step that asks for the number |

- The error `the database names no table` has no case of its own. Without it, the check for `9 After Street` stops the flow before a restore.
- `$mine` in the deletion of the backup has no case of its own. Without it, an empty name reaches `rm` and nothing is deleted.

The seven mutants of `hygiene` each make the DoD exit 1 with a `[DOD-FAIL]` line.

**Earlier runs.** `flow-2a` on `368d4af88` passed with each row Met, before the repair of F1. `flow-1a` on `76d48c8f4` stopped after the row `shown`: this flow called `Drawn` without the number of entries, and the step then asks for 0. It had changed no file of the app. Cause: the simulation had a `Drawn` that took each call. It now asks for the number, and the script of `76d48c8f4` fails there.

### R3 decision 1: one finding, accepted
The blocked candidate is `e95780064`.

**F1, `Facts` lost differences between rows before it compared them.** Cause: `blind-input`. The simulated database was a text file with values of one line, and its changed records differed in visible text. The line came unchanged from the lane copy.
The whole flow ran on the simulated app, now with a real database. After a restore one thing in it changed. "Passes" means: exit 0, files put back, `kept` and the backup deleted. "Stops" means: error, nothing put back, `kept` and the backup stay.

| Change in the database | Blocked candidate | This candidate |
|---|---|---|
| Two lines of a note change places | Passes | Stops |
| NULL becomes empty text | Passes | Stops |
| A number becomes the same text | Passes | Stops |
| The column separator moves from one column to the next | Passes | Stops |
| LF becomes CR LF | Passes | Stops |
| A row goes to another table | Passes | Stops |
| A NUL and text after it appear | Passes | Stops |
| Text becomes a blob with the same bytes | Passes | Stops |
| A new empty table appears | Passes | Stops |
| A line end appears in a value, two rows exchange a value, a row is there twice, one of two equal rows is missing, a row is missing, a soft hyphen appears | Stops | Stops |

Each of the 15 changes ran after the first restore on both candidates, and after the second restore on this one. The good case ends with exit 0 on both.
The same query also ran on the `sqlite3` of the emulator: see State after the flow.

**The same gap elsewhere.** Each place where the flow, its steps or the skill makes something smaller before it compares was read:

| Place | What it compares | What it can miss |
|---|---|---|
| `Setting` | Before: the joined text. PowerShell also calls two texts equal that differ only in a soft hyphen or a NUL. Repaired: the sha256 is in it, and a missing file differs from an empty one | Nothing in this file. It is the one setting of R2 |
| `Facts`, tables | All tables but `verified_backup_receipt`, `verified_backup_receipt_entry` and `report_export_receipt`, now by their exact names, before by their first letters | The content of these three, as R2 says, and the order of rows |
| `Receipts` | The number of verified backups | Their content. R2 exempts it |
| `Photos` | Path and sha256 of each photo file that an active record names | A file that no active record names. R2 asks only for the named ones. At the end `State` compares all files |
| `State`, the copy to `kept`, steps 3 and 5 of the skill | Path and sha256 of each file | An empty folder, access rights and times. `cp -a` copies them |
| `Names`, `Made` | The names in Download, as R4 and R7 say | Another content of a file that was there, and a name that differs only in letter case |
| `Unpacked` | Files that are not empty | An empty file or folder that the app leaves |
| `Ended` | The word of the mark and the exact name of the end | Other text in the file of the mark |
| `Numbers` | The numbers of the page against each other | A page that is wrong in both numbers. `Facts` reads the database |
| The choice in the picker | The whole name | The same name in another folder |
| `Check`, in each row | The start of a text, as the driver does | The rest of the text |
| `Bring`, `Top` | Two dumps of the page, to see that it no longer moves | A change of letter case only |
| `Secure`, `Drawn`, `Asked` | The number of windows, the height of the drawn text, the words `maple` and `mapel` | Which letters the picture shows |

`scripts/ui-verify-backup.ps1` has no such comparison of rows. It compares the number of verified backups and the sha256 of the files.
