---
id: T0-UI-VERIFY-NOTE-KEYBOARD
title: Part 5 of the main screen check waits for the on-screen keyboard - it reads the note when the page has moved, and taps when the keyboard is closed
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-main-screen.ps1
  - specs/tasks/T0-UI-VERIFY-NOTE-KEYBOARD.md
requirements:
  - R1. WHEN part 5 has tapped a phrase, it shall take at most three dumps until one dump shows Phrase added, the whole phrase behind the note and the focus in the note together. IF none of the three does, THEN it shall stop with the message of today.
  - R2. WHEN part 5 has deleted a phrase with keys, it shall wait until Android reports no open keyboard, at most 15 times 1 s, and only then look up Suggested phrases and tap it once. IF the keyboard stays, THEN it shall stop with "the keyboard does not close".
  - R3. Every other check, row, tap and limit of the flow shall stay as on master.
  - R4. A script outside the repository shall run the phrase step of the flow file on a simulated page without a device, and print one CASE line per case.
  - R5. A comment in the flow shall give the reason for the three dumps and for the wait.
forbid:
  - A change under android/, .github/, .claude/hooks/ or .claude/agents/, or to scripts/ui-verify-android.ps1 or scripts/ui-verify-main-screen-checks.ps1
  - A second tap on a button that opened nothing, a check that is removed, or message, phrase and focus taken from different dumps
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the owner's physical phone
  - A capture or an APK committed or written inside a worktree
non_goals:
  - "The move of the page when the keyboard opens or closes. That is the app, and it has its own issue"
  - "A tap on Suggested phrases while the keyboard is open. It gets its own issue, 1021"
  - "The text of the skill verify-main-screen. Its sentence on the phrase step stays true: the flow still stops when the message, the phrase or the focus is missing. T5-BACKUP-RESTORE-FLOW changes that file now, so issue 1021 adds the two limits to it"
  - "The Sync commit of the skill: it names the commit of the covered app files, and this card changes none"
acceptance:
  - "A1 [R1][R2][R4] Attempt evidence holds the SHA-256 of the script, its ten CASE lines on the candidate, each PASS, and its three FAIL lines on master (reviewer-verified against the diff). Three cases open the list: a page that stands still, a keyboard that hides the note during the first dump, a keyboard that closes between a dump and the tap. Seven stop with their message: the note never comes back, no message, no phrase, no focus, message and focus never in one dump, a button that opens nothing (after one tap), a keyboard that stays."
  - "A2 [R3][R5] The flow changes in the phrase step of part 5 and gains the function KeyboardGone; no other file than the flow and this card changes (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3] Attempt evidence holds part 5 on the emulator, run on the state that part 4 leaves, with this flow file: each row Met and no error. A run that is already recorded counts only when the SHA-256 of its flow file equals the one of the candidate (reviewer-verified against the diff)."
  - "A4 RED first - on master the DoD exits 1 at git grep. Two of the three FAIL lines of A1 on master show the messages of the failed device runs: line 90, and the page does not show Fair wear and tear."
dod_command: git grep -q "KeyboardGone; Tap" -- scripts/ui-verify-main-screen.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The flow waits for the keyboard; gates 1 and 7 pass. The cases of A1 and the emulator run of A3 show the behaviour.
review_gate: codex {verdict:pass}
budget: 60
tdd: true
hygiene: R4 mutants, each must fail a named case - one dump only; message or focus is enough; no stop after the third dump; no wait for the keyboard; the wait ends without an error; the bar of a closed keyboard counts as open; the pattern reads on into the next bar; a second tap
sweep: "git grep -n 'keyevent (,67' scripts on origin/master 915b04d12: one line, in part 5. No other step deletes text with keys and then taps."
doc_sync: None after merge.
---

# T0-UI-VERIFY-NOTE-KEYBOARD

## Deliverable
Part 5 of the device check no longer depends on the speed of the computer at two places of its phrase step. One thing is no longer met: a tap on Suggested phrases while the keyboard is open. Master met it only by chance. A note that is hidden for up to about 6 s also passes. Every other check stays.

## Why
Part 5 failed four times in two days with the same two messages, on three cards that change no note code: T3-REPORT-SHEET-SHARE (2027-01-01 09:52Z), T2-CAP2-DB-BEGIN-GUARD (20:03Z) and T2-CAP2-SVC-IMPORT-SCRATCH (2027-01-02 01:22Z and 01:32Z).
1. Line 90, "the message is missing ...": the keyboard opens 2 to 3 s after the tap on a phrase. For a moment the list is too low for the note, and then the page scrolls it into view. The flow took one dump, and it fell into that moment.
2. Line 6, "the page does not show Fair wear and tear": about 3 s after the last key from adb, Gboard closes its keyboard by itself, and the page moves down by 78 px. The flow taps the place from a dump before that (y 1144). The button is then at 1159 to 1285, so the tap misses it.
Runs that passed made the tap about 2.6 s after the last key, only a little before the keyboard closed.

## Design notes
- The change is only the part of `repair.diff` (decision D56, 2027-01-02) for `scripts/ui-verify-main-screen.ps1`. SHA-256 of its flow file with LF: `055d8fd5a0e3788180c035fe87d4012cb292e520fe8382687284c1a8539f606b`. That file ran the whole part 5 at 01:56Z on APK 89d1a3ef (an app without the change of 952): six rows Met, no error (`D:/k/ui-verify/D56/loop-f/whole-2.txt`). The state after part 4 was made again from the stored data of the chain and put back just before.
- Undo lasts 6 s and a dump takes 2.5 to 4 s, so three dumps are the most that can still see the message. Two equal dumps before the check do not fit into that time. Each dump must show all three facts, so one dump that passes proves the same state as today, but up to about 6 s after the tap.
- `dumpsys window` gives the place of the keyboard: `frame=[0,1517]` open, `[0,2274]` closed with its bar, `[0,0] visible=false` hidden. The driver reads the system bars from the same output.
- `KeyboardGone` stands before `Tap`, and `Tap` takes its own dump, so the place comes from a page without the keyboard.
- The full selftest is not needed: this card changes only the flow of the meta layer, and it is exempt (CLAUDE.md, CI, owner ruling 2026-12-23). So the script of R4 stays outside the repository, in the lane folder: a new script below `scripts/` is not exempt.

## Attempt evidence
The flow file is that of commit ba1a09551 on master e84f98c0d. Later commits of the candidate change only this card. The result of the `dod_command` on the candidate is in the record of the attempt.

| Item | Proof | Result |
|---|---|---|
| A1 | The ten CASE lines on the candidate and the FAIL lines on master, below | 10 PASS; master 3 FAIL |
| A2 | The diff of the flow: three lines added, one removed, all in part 5: the comment, `KeyboardGone` and the phrase step | Pass |
| A3 | The recorded run, below. Its flow file has the SHA-256 of the candidate | Six rows Met, no error |
| A4 | On e84f98c0d `git grep -q "KeyboardGone; Tap" -- scripts/ui-verify-main-screen.ps1` ends with 1, so the DoD stops there | RED |

### Cases
The script stands outside the repository, in `_local/lanes/T0-UI-VERIFY-NOTE-KEYBOARD/sim/dod/`. SHA-256 with LF: `6fcd7edbf9ef1e251c9b45a2a106c5ca4c0ea2ad1d2f53bf37d9b145fd18bcb2`. It reads the phrase step and its functions from the two flow files in the folder above it. SHA-256 with LF of `ui-verify-main-screen.ps1`: candidate `055d8fd5a0e3788180c035fe87d4012cb292e520fe8382687284c1a8539f606b`, master `86895941f1d805fbac3829e7559425d00ad7cd110ceb442af1605c7fa501d60d`.

Candidate, exit code 0:
```
CASE the page stands still | the list opens | PASS
CASE the keyboard hides the note during the first dump | the list opens | PASS
CASE the keyboard closes between the dump and the tap | the list opens | PASS
CASE the note never comes back | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE no message | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE no phrase in the note | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE no focus | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE message and focus never in one dump | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE a button that opens nothing | the page does not show Fair wear and tear, 1 tap | PASS
CASE a keyboard that stays | the keyboard does not close | PASS
[DOD-PASS] 10 cases
```
Master, exit code 1, the lines with FAIL:
```
CASE the keyboard hides the note during the first dump | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | FAIL, want the list opens
CASE the keyboard closes between the dump and the tap | the page does not show Fair wear and tear, 1 tap | FAIL, want the list opens
CASE a keyboard that stays | the list opens | FAIL, want the keyboard does not close
[DOD-FAIL] 3 of 10 cases
```
The same script with four other cases, for the two limits on both sides:
```
CASE the note is back in the third dump | the list opens | PASS
CASE the note is back in the fourth dump | the message is missing, the phrase does not stand behind the note, or the note does not have the focus | PASS
CASE the keyboard is closed at look 15 | the list opens | PASS
CASE the keyboard is closed at look 16 | the keyboard does not close | PASS
[DOD-PASS] 4 cases
```

### Emulator
Run of decision D56 on 2027-01-02, API 35, `emulator-5580`. `D:/k/ui-verify/D56/loop-f/whole-2.txt`, SHA-256 `41c91182954186dca7475a25e501a5a87df00cbf5a6e3f38c2e6a323615b4f30`. D56 kept the flow file that it ran as `_local/lanes/D56/new.ps1`: SHA-256 with LF `055d8fd5...606b`, written at 01:54:26Z, run from 01:56:08Z. The APK has the SHA-256 `89d1a3ef82ab1c7787f270ea31d1b692eb10289ad30437563619170ca82fcfee`. The stored state after part 4 was put back just before. D56 had made that state from the stored data of the chain and the last steps of part 4, not with a new run of part 4. The driver was `ui-verify-android.ps1` as on master.

| Time (UTC) | Row | Expected and observed | Result |
|---|---|---|---|
| 01:56:53 | `phrases` | `seen:Action needed`, `seen:Recommend monitoring`, `above:Close\|Recommend monitoring`, `seen:Wear`, `no:Damage` | Met |
| 01:57:03 | `wear` | `seen:Fair wear and tear`, `no:Recommend monitoring` | Met |
| 01:57:40 | `undone` | `seen:Crack near the door`, `no:Crack near the door.`, `no:Undo` | Met |
| 01:58:11 | `place` | `seen:Kitchen-dining 0/14`, `seen:Fair · `, `seen:Note` | Met |
| 01:58:37 | `restored` | `seen:Kitchen-dining 0/14`, `seen:Fair · `, `seen:Note` | Met |
| 01:58:49 | `end` | `above:Property\|1 Rimu Road 348630636`, `seen:Continue inspection` | Met |

The output ends with `bad rows: 0`. The pictures of `undone`, `place`, `restored` and `end` still have the SHA-256 of their rows. A later short run in the same folder, at 01:58:50Z, wrote `phrases.png` and `wear.png` again, so these two no longer have it.
Before that, in the same driver run, a first form of the flow stopped with "the keyboard does not close". Its pattern read on into the next system bar. The candidate has the corrected pattern, and mutant 7 is that fault.

The failed runs that led to this card, of T2-CAP2-SVC-IMPORT-SCRATCH on 2027-01-02 with the flow of master:

| Run | End (UTC) | Message |
|---|---|---|
| `part5-1a` | 01:22:24 | the message is missing, the phrase does not stand behind the note, or the note does not have the focus (line 90) |
| `part5-2a` | 01:32:47 | the page does not show Fair wear and tear (line 6) |

### Mutants
Each on its own copy of the flow file. The script ends with 1 for each.

| Mutant | A case that fails |
|---|---|
| 1. One dump only | the keyboard hides the note during the first dump |
| 2. Message or focus is enough | message and focus never in one dump |
| 3. No stop after the third dump | the note never comes back |
| 4. No wait for the keyboard | the keyboard closes between the dump and the tap |
| 5. The wait ends without an error | a keyboard that stays |
| 6. The bar of a closed keyboard counts as open | the page stands still |
| 7. The pattern reads on into the next bar | the page stands still |
| 8. A second tap | a button that opens nothing (2 taps) |
| 9. The text without the phrase is accepted | no phrase in the note |
| 10. A hidden keyboard counts as open | the page stands still |
| 11. Two dumps, four dumps | the note is back in the third dump, in the fourth dump |
| 12. 14 looks, 16 looks | the keyboard is closed at look 15, at look 16 |

Not proven: how often part 5 passes on the emulator. One whole run with this flow file is recorded.
