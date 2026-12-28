---
id: T0-UI-VERIFY-LIST-TOP
title: The device check of the main screen works on a long property list - the flow reaches its top, and the recording has no time limit
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-main-screen.ps1
  - scripts/ui-verify-main-screen-checks.ps1
  - scripts/ui-verify-android.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - .claude/skills/verify-schedule/SKILL.md
  - specs/tasks/T0-UI-VERIFY-LIST-TOP.md
requirements:
  - R1. WHEN Card runs with -Top, it shall swipe towards the top of the property list until two dumps in a row are equal, at most 15 times four swipes, and only then search down the list.
  - R2. The driver scripts/ui-verify-android.ps1 shall start the recorder without a time limit (--time-limit 0). Every other line of the driver and of scripts/ui-verify-main-screen.ps1 shall stay as on master.
  - R3. scripts/ui-verify-main-screen-checks.ps1 shall run the function Card of the flow on a simulated list and read the time limit of the recorder in the driver, without a device, print one CASE line per case, and exit 1 when a case fails.
  - R4. The section Drive of verify-main-screen shall name the checks script. verify-main-screen and verify-schedule shall no longer say that a recording ends after 180 s; the limit of 120 s that verify-schedule sets for its own flows stays.
forbid:
  - A change under android/, .github/, .claude/hooks/ or .claude/agents/
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the owner's physical phone
  - A capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Deleting the test properties that earlier runs left on the emulator"
  - "The time that a longer list costs: each run of part 3 leaves one more draft, and the two searches down the list pass it. Their limit of 25 swipes is enough for about 50 drafts; there are about 20"
  - "The Sync commit of the skill: it names the commit of the covered app files, and this card changes none"
acceptance:
  - "A1 [R1][R2][R3] The DoD runs the checks script. Its seven CASE lines are the first card from the end of a list of 60 cards, the first card from the top with at most 8 swipes, the first card of a list that does not scroll, two searches in a row (the first card, then the first one behind 25 drafts), a card that is cut off at the edge of the page, a card that is not in the list, and the recorder without a time limit. Each is PASS, and the last line is [UI-FLOW-CHECKS-PASS] 7 cases (dod)."
  - "A2 [R3] The three scripts parse, and gate 7 of the selftest finds nothing in them (dod)."
  - "A3 [R2][R4] In the flow only the line of Card with -Top changes, and in the driver only the number of the time limit (reviewer-verified against the diff)."
  - "A4 [R1] Attempt evidence holds the parts 2, 3 and 4 of section Device check on the candidate: exit 0, every row Met, and the length of each video (reviewer-verified against the diff)."
  - "A5 RED first - with the checks script and the flow and driver of master, the DoD exits 1 and prints FAIL for the first case, with the words of the failed device run (no card of P1 shows Draft inspection), for the case of two searches, which starts with the same step, and for the case of the recorder. Attempt evidence holds the exit code and the lines."
  - "A6 The full local selftest passes on the candidate commit, because the driver is a script of the meta layer (CLAUDE.md, CI). Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for a decision."
dod_command: pwsh -NoProfile -File scripts/ui-verify-main-screen-checks.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The checks script takes the function Card out of the flow with the PowerShell parser and runs it on the simulated list, so a change to that function is what it tests. Gates 1 and 7 of the selftest cover the skeleton and the scripts.
review_gate: codex {verdict:pass}
budget: 60
tdd: true
hygiene: R4 mutants, each must fail a named case - four swipes and no loop (case 1); the loop takes no dump (case 1); the loop never ends early (case 2); Card takes a card that is cut off (case 5); the driver records for 180 s (case 7)
sweep: "git grep -n 'Card ' scripts/ui-verify-main-screen.ps1 on origin/master at ea50f2167: Card has one definition and four calls, and one call passes -Top (the row list of part 3). git grep -n 'input swipe' scripts: the driver and this flow alone. git grep -n '180 s' .claude/skills: one line in each of the two skills."
doc_sync: None after the merge. The Sync commit of verify-main-screen stays.
---

# T0-UI-VERIFY-LIST-TOP

## Deliverable
Part 3 of the device check works on an emulator that holds the properties of many earlier runs.
Changed: one line of `scripts/ui-verify-main-screen.ps1`, one number in `scripts/ui-verify-android.ps1`, and the sentences of the two skills. New: `scripts/ui-verify-main-screen-checks.ps1`, which tests both without a device.

## Why
`Card` with `-Top` made four swipes and took the page then for the top. Each run of part 3 leaves one more draft, and drafts come first in the list.
On 2026-12-28 the list was too long for four swipes. Part 3 of T2-CAP2-UI-PHRASE-RULES stopped with `no card of 1 Rimu Road 349045649 shows Draft inspection (line 10)`, and its app code was not the cause.
The parts of each later card with this flow would stop at the same place.

The recording has the same cause of failure. The driver wants the recorder alive when the flow ends, and the recorder stopped at 180 s. The three last good runs of part 3 made videos of 173.5 s, 174.1 s and 177.2 s, and a longer list makes a longer run. A trial with the first repair alone met every row but `video`: the recorder had stopped.

## Design notes
- Two equal dumps in a row show that the list no longer moves: each property of the flow has its own number in its address, so two places of the list have two dumps. IF the app is too slow to move, THEN the search ends with its message and the run fails, as before. At the top the first round ends the loop, so a short list costs one round.
- `screenrecord --help` on the AVD of the driver (API 35) says: Default is 180. Set to 0 to remove the time limit. The driver ends the recorder itself and checks that it is gone, as before.
- A prototype of this change ran part 3 on the emulator on 2026-12-28 with the APK of T2-CAP2-UI-PHRASE-RULES: exit 0, 6 of 6 rows Met, a video of 209.5 s with the last tap at 155.4 s.

## Device check
The card changes no app file, so an APK built from the candidate has the app of master.
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Add property' -Flow scripts\ui-verify-main-screen.ps1`. This is part 2.
4. Run the same command with `-Ready 'Open property'` and a new output directory. This is part 3.
5. Directly after part 3, run it with `-Ready 'Draft inspection'` and a new output directory. This is part 4.
6. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

## Attempt evidence
RED commit `bbe896711`: the checks script alone. `3f4a74a45`: the flow, the driver and the skills. `f5394f32b` merges master with the corrected order of A5 and A6. Later commits change only this card file.
Size: 26 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | The DoD on the content of `3f4a74a45`: seven CASE lines. `aidlc card attempt` runs it again on the committed candidate | PASS, `[UI-FLOW-CHECKS-PASS] 7 cases` |
| A2 | The DoD, gates 1 and 7 | `[SELFTEST-ONLY-PASS] gates=1,7`. Gate 7 names one advisory warning for these scripts: the flow has no BOM. That file has non-ASCII text without a BOM on master too |
| A3 | The diff | for the reviewer |
| A4 | Device check below | parts 2, 3 and 4: exit 0, every row Met, videos of 181 s, 192.8 s and 127.9 s |
| A5 | The RED run below | exit 1 |
| A6 | The full selftest on `f5394f32b` below | exit 0, `selftest: PASS` |

### RED (A5)
The `dod_command` on `bbe896711`: exit 1.

```
CASE the first card, from the end of a long list | no card of P1 shows Draft inspection | FAIL, want P1 at 1
CASE two searches in a row, a card with a draft and then one without | no card of P1 shows Draft inspection | FAIL, want 0 before P26: True
CASE the recorder of the driver has no time limit | screenrecord --time-limit 180  | FAIL, want screenrecord --time-limit 0
[UI-FLOW-CHECKS-FAIL] 3 of 7 cases
```

### Mutants and guard sweep (R4)
Copies of the three scripts. The unchanged copy passed its seven cases.

| Mutant | Failing case |
|---|---|
| Four swipes and no loop | the first card, from the end of a long list; two searches in a row |
| The loop takes no dump | the same two cases |
| The loop never ends early | the first card, from the top |
| The loop ends after a round that moved the list | those three cases |
| A limit of 4 rounds in place of 15 | the first card, from the end of a long list; two searches in a row |
| Card takes a card that is cut off | a card that is cut off at the edge of the page |
| The driver records for 180 s | the recorder of the driver has no time limit |

No case tells a limit of 15 rounds from a higher one: the simulated list always stops moving, so the loop ends first.

### Full selftest (A6)
`pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on `f5394f32b`. It runs the shards of the CI matrix, whose union is all 17 gates.
A first run on `3f4a74a45` ended with exit 1. Gate 10 alone failed: `[CARD-ACCEPTANCE-INVALID] entry=5 reason=number expected=A5 actual=A6`. The card on master had A6 before A5. The owner side corrected the order there, and no word of an item changed.

```
candidate f5394f32baa022aa03599dbdde794e2d9651acff start 2026-12-28T07:53:17Z
SELFTEST-EXIT 0 2026-12-28T08:28:57Z
[GATE-RESULT] 1 PASS 221s
[GATE-RESULT] 2 PASS 15.4s
[GATE-RESULT] 3 PASS 0s
[GATE-RESULT] 4 PASS 0s
[GATE-RESULT] 5 PASS 0s
[GATE-RESULT] 6 PASS 0.2s
[GATE-RESULT] 7 PASS 61.8s
[GATE-RESULT] 8 PASS 0.7s
[GATE-RESULT] 9 PASS 7.8s
[GATE-RESULT] 10 PASS 412.1s
[GATE-RESULT] 11 PASS 0.1s
[GATE-RESULT] 12 PASS 219.8s
[GATE-RESULT] 13 PASS 20.3s
[GATE-RESULT] 14 PASS 318.3s
[GATE-RESULT] 16 PASS 0.8s
[GATE-RESULT] 15 PASS 1410.8s
[GATE-RESULT] 17pre PASS 1423.6s
[GATE-RESULT] 17post PASS 2090.9s
[GATE-RESULT] 17t+17ac PASS 690s
[GATE-TIME-TOTAL] 2129.2s (parallel wall)
[SELFTEST-PARALLEL] 5 分片退出码全 0 · 并集恒等全 17 闸（本地并行=CI 分片并集同构验收）
selftest: PASS
```

### Device check (A4)
Serial `emulator-5580`, headless, API 35. The APK was built from `3f4a74a45`, sha256 `69f5c93d1b1942f445282b7aef576596c82b867f7b37c036af75b1cdbf9fc2f7`. The flow and the driver of `f5394f32b` are byte for byte the ones of `3f4a74a45`: blobs `42cd0fdd104bdf8463b5a0daaa1d7a636afb6b42` and `ae82b707f3e09a8b4c5a50bc9acf39cb53a4baa3`. So these runs hold for the candidate. I looked at each picture of the runs in the tables, and each one shows what its row says.

The good runs came in the order part 3, part 4, part 2, not part 2 first. Three runs of part 2 failed before them, all on the same APK and commit:
1. `r1`: exit 1 before the first row. The script of the lane had not created the output directory.
2. `r2`: exit 1, row `form` Not Met. The display drew one black frame for the whole recording, although the dump showed the property list, and the first tap had no effect. The cause is not proven. It did not come back in the six later runs with the same recorder.
3. `r3`: exit 1, row `saved` Not Met: `once:1 Rimu Road 349042426=False`. The search down the list stopped where `Open property` of the new card was visible and its address was above the edge of the list.

The third failure is a fault of the flow that master has too. Part 2 calls `Card` without `-Top`, so the line that this card changes does not run there. `Card` asks only for the button to be visible, and the row asks for the address. The number of cards above decides whether both are visible. Part 3 added a draft, and then part 2 passed. R2 keeps that line as it is, so part 2 can still fail at some list lengths. A follow-up issue covers it.

Part 3, `r4/part3`, 2026-12-28T07:02:47Z to 07:07:16Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349042206, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349042206=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `812e19f41b1eb57da42418fd645515fbf8104c6993db4de7ab4cd31547dda058` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `fbf7ea8646568a02f163056c5c40a8d75df9fbe92e098f8f95e6b99b0e4f862d` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `9fd3ab6df6a2a838ff157070b9cad987a929ad006f62b9f3c872fa0651a6010b` | Met |
| draft | above:Property|1 Rimu Road 349042206, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349042206=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `888652a10b805fdc9403b2472dcbb283da33660bbe2d2ef5f93052a546fb424b` | Met |
| list | seen:1 Rimu Road 349042206, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349042206=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `8e20f6c141c9ec51a5444d66c26fcfa2a28688af9b7002c5ba905d142c39a1cf` | Met |
| video | finished file that lasts to the list tap (152.6 s) | 192.8 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `de527f885324c300777aadad30f8015be2e2556c4f1831445875c69d663f34b5` | Met |

Part 4, directly after part 3, `r4/part4`, 2026-12-28T07:07:16Z to 07:10:45Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `98e15b0c9db5fb3181bbc9b482ab28ffd0fabe2c197345241ff36854406c6e58` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `5df3a92e85067d935ddc7724206d54cf5d3a0f666a0afdfd2516f674e877d3f6` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `f2769aa6596247b0fa2e951514bede0d150e50d9988021283d33630990a3b76a` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `56007d38a2d8e87b0834e12edd8e01541623e395d4c41378278a950dec265d63` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `f2769aa6596247b0fa2e951514bede0d150e50d9988021283d33630990a3b76a` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `8d19501829d771e14fbbfcfdfceaa733d5e2bdd01acd10323cb17dff0f1b4a73` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `27cf241db28ec3eea2f5655d5427f6833cf447fdea53f626477e84456cc75994` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `be0b7e605f851c3a8c9b26cb29d2ecfc3bb355b945144b9780bbbd72f5b0eb68` | Met |
| left | above:Property|1 Rimu Road 349042206, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349042206=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `67b5e7fb1b5ab3f7f5ab35571e0e194a63f7a6cb42937eb13457a819a199674e` | Met |
| video | finished file that lasts to the left tap (123.1 s) | 127.9 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `c3024317715d660f6ccc9e8778150e74044d89f8a18829cb527cef4f3f159ea7` | Met |

Part 2, `r4/part2`, 2026-12-28T07:10:45Z to 07:15:10Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `edb48208a9b872333a5ad0cac045ee986d02b77c11b44e3f08392452a91c7270` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `20d8b09e812c41c6319d61c36d5f9766c351d54608c9374d7b0cc10b9671f68e` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `6b0d2c6efc06fcba4bb692ac8d2bef8b5034a7a8f460d8472aa9a0e63b575421` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `0b068be7a0ced516aa5dddc9b87864edf97ec42107ed550e1f79dc5acba31e28` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `7eb0be424e28dcc44d24485679410d5822a16d71b813172e6be3deab3d9c2e00` | Met |
| large | seen:1 Rimu Road 349041721, seen:Cancel, seen:Save property | seen:1 Rimu Road 349041721=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `6d620b3d310ef6bd5507cc930b95ab80ab1988d2b37589fb8fb755da60b93768` | Met |
| saved | once:1 Rimu Road 349041721, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349041721=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `0c171dd950596a42916a04d649f73df74e8dd6198f69a2c4f02096d895eaaf8a` | Met |
| hub | above:Property|1 Rimu Road 349041721, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349041721=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `ff3d413a6f718cd0bcdc89a142903a850043f4ffc512820c071870bbf558d607` | Met |
| list | seen:1 Rimu Road 349041721, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349041721=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `c2245021f21f234d4b518a01c64778fe849f63f4ebae2abf5c617d9a7a23a082` | Met |
| schedule-row | seen:1 Rimu Road 349041721, no:Not available in this version, no:Open property | seen:1 Rimu Road 349041721=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `22b4961942cbcc7caa22438173e029fed568c2ed658b9ec96286836b40644710` | Met |
| opened | above:Property|1 Rimu Road 349041721, seen:Property, seen:1 Rimu Road 349041721, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349041721=True, seen:Property=True, seen:1 Rimu Road 349041721=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `0e827d9916f4ba07c789eb7cc9f2e8e2862d37017a95fb04df1539f892f6c549` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `cc089b913332ec75d46371ee6da430849d9038750b539c278dd1bbade62b19f0` | Met |
| video | finished file that lasts to the returned tap (176.8 s) | 181 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `810077ad7cbcf57fef39c193f17f1920538a096e8b3c3d066c5a87b30eb72a09` | Met |

The driver is also covered by the skill verify-schedule. Its two flows ran on the same APK, and each video is below its limit of 120 s.

Schedule, `s1/partschedule`, 2026-12-28T07:15:24Z to 07:17:35Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| list | has:Last event: Opened Schedule list, above:3 inspections listed|1 Sample Lane, above:1 Sample Lane|2 Example Road, above:2 Example Road|3 Test Street, seen:1 Sample Lane, seen:3 Test Street, has:27 December 2026, has:in 5 days | has:Last event: Opened Schedule list=True, above:3 inspections listed|1 Sample Lane=True, above:1 Sample Lane|2 Example Road=True, above:2 Example Road|3 Test Street=True, seen:1 Sample Lane=True, seen:3 Test Street=True, has:27 December 2026=True, has:in 5 days=True | list.png sha256 `cf49a4a056cc92895d7a43f5978e441c8e0d715aad3a673375699602d068e5fc` | Met |
| route | has:Last event: Route sample-b ANNUAL | has:Last event: Route sample-b ANNUAL=True | route.png sha256 `a78e6e9db685901b3164807a02a147ec7035619c5b95026c11e567041f5ab4e3` | Met |
| route-2 | has:Last event: Route sample-c INGOING | has:Last event: Route sample-c INGOING=True | route-2.png sha256 `379e439790cc71cdce10b89b3c2c1bdd8b15f206a1f9dfa80a56774f365b397f` | Met |
| back | has:Last event: Back from Schedule list, has:Schedule empty, no:1 Sample Lane | has:Last event: Back from Schedule list=True, has:Schedule empty=True, no:1 Sample Lane=True | back.png sha256 `481448861d0378e45f86d8fd32785f7c06ad12c390f6da252703027b803a9372` | Met |
| empty | above:No inspections are scheduled yet|Add a property, seen:Add a property, no:1 Sample Lane | above:No inspections are scheduled yet|Add a property=True, seen:Add a property=True, no:1 Sample Lane=True | empty.png sha256 `f3bbf87d1e862a0658fde77651f49633d3d4d8fe5053adff9333292ce83ae41a` | Met |
| negative | above:Add a property|No inspections are scheduled yet must exit 1 | exit 1, ASSERT FALSE above:Add a property|No inspections are scheduled yet | negative.png sha256 `f3bbf87d1e862a0658fde77651f49633d3d4d8fe5053adff9333292ce83ae41a` | Met |
| next | has:Last event: Add a property | has:Last event: Add a property=True | next.png sha256 `d5181dc1044b5707778559ec570369eabcb1ece98a04f683746307c87889c46f` | Met |
| system-back | has:Last event: Back from Schedule empty, has:Schedule list, no:No inspections are scheduled yet | has:Last event: Back from Schedule empty=True, has:Schedule list=True, no:No inspections are scheduled yet=True | system-back.png sha256 `ce682314b10730e23fc85120040ad29a941f746b5959acb4ac69dcaecea32d6d` | Met |
| video | finished file that lasts to the system-back tap (47.3 s) | 51.6 s, recorder at system-back alive, at the end gone, error:  | video.mp4 sha256 `c38a2b0b2624b39b40c8e527ae1887ca31bf1cc31c135a4656d79d914a81d8a9` | Met |

Schedule banners, `s1/partschedule-banners`, 2026-12-28T07:17:36Z to 07:19:47Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| permission | above:Reminders are turned off|Open notification settings, above:Open notification settings|1 Sample Lane, seen:Reminders are turned off, seen:1 Sample Lane, seen:3 Test Street | above:Reminders are turned off|Open notification settings=True, above:Open notification settings|1 Sample Lane=True, seen:Reminders are turned off=True, seen:1 Sample Lane=True, seen:3 Test Street=True | permission.png sha256 `6e9c5b3a86f6fd7fe362b640dd9f8814ce96a6082deb3498a1f277770c37bc7d` | Met |
| settings | has:Last event: Notification settings, seen:1 Sample Lane | has:Last event: Notification settings=True, seen:1 Sample Lane=True | settings.png sha256 `7d7f942609fd6fdb7e256357c589b0afdcbedc1cfdf3b9dc667c401119448cc7` | Met |
| no-retry | has:Last event: Registration 1 failed, above:That reminder cannot be set|1 Sample Lane, no:Retry registering this reminder, seen:1 Sample Lane, seen:3 Test Street | has:Last event: Registration 1 failed=True, above:That reminder cannot be set|1 Sample Lane=True, no:Retry registering this reminder=True, seen:1 Sample Lane=True, seen:3 Test Street=True | no-retry.png sha256 `03eca8aa44ff05f9f214410473c754e27f9b53a2bffe27b6ca3baa6c277f1e1d` | Met |
| retry-1 | has:Last event: Registration 1 failed, above:That reminder did not go through|Retry registering this reminder, above:Retry registering this reminder|1 Sample Lane, seen:1 Sample Lane | has:Last event: Registration 1 failed=True, above:That reminder did not go through|Retry registering this reminder=True, above:Retry registering this reminder|1 Sample Lane=True, seen:1 Sample Lane=True | retry-1.png sha256 `fa00914cca22d83ac0667f900f1d3a871360e22233dd86948a4219e49dc53dfd` | Met |
| retry-2 | has:Last event: Registration 2 failed, once:That reminder did not go through, above:Retry registering this reminder|1 Sample Lane, seen:1 Sample Lane, seen:3 Test Street | has:Last event: Registration 2 failed=True, once:That reminder did not go through=True, above:Retry registering this reminder|1 Sample Lane=True, seen:1 Sample Lane=True, seen:3 Test Street=True | retry-2.png sha256 `6b69cf4f01f00639165d45842478a07442dc314235a51c40dcf25286032ab356` | Met |
| negative | above:1 Sample Lane|That reminder did not go through must exit 1 | exit 1, ASSERT FALSE above:1 Sample Lane|That reminder did not go through | negative.png sha256 `9ac5a7f50c597123864e287f5a790327fb4f84ed2339f8ee885c0d48759eba03` | Met |
| retry-row | has:Last event: Route sample-a ROUTINE, has:That reminder did not go through | has:Last event: Route sample-a ROUTINE=True, has:That reminder did not go through=True | retry-row.png sha256 `d7828d03339a5f35823b935bbd8437abd2fc2a88c052ebabf7240b1532359757` | Met |
| retry-3 | has:Last event: Registration 3 admitted, no:That reminder did not go through, no:Retry registering this reminder, seen:1 Sample Lane | has:Last event: Registration 3 admitted=True, no:That reminder did not go through=True, no:Retry registering this reminder=True, seen:1 Sample Lane=True | retry-3.png sha256 `f77c5051dac2d96597e5529935ae4f7f2ee76e6b2b8dbe372a17541e59e698b3` | Met |
| video | finished file that lasts to the retry-3 tap (54.4 s) | 60.9 s, recorder at retry-3 alive, at the end gone, error:  | video.mp4 sha256 `e74dbcb8e60c32877fadb3ec78df4d1acbe0902a3d88b2182299dd3348178ef3` | Met |

Not run: part 1 of the main screen flow, and a physical phone.
