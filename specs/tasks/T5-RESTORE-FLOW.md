---
id: T5-RESTORE-FLOW
title: The repository holds the flow of a restore, from the choice of a backup to the text after the next start, with a verify skill
status: merged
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
