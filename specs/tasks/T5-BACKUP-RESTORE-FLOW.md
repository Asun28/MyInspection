---
id: T5-BACKUP-RESTORE-FLOW
title: The backup flow of the repository covers the password form, one real backup and the way to Restore, and its steps are ready for the restore flow
status: merged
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
