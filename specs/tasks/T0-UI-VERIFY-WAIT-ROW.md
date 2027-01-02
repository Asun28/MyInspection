---
id: T0-UI-VERIFY-WAIT-ROW
title: A row and a tap of the Android verify driver wait for the page, know the on-screen keyboard, and leave what a diagnosis needs
status: todo
depends_on: [T0-UI-VERIFY-NOTE-KEYBOARD, T5-BACKUP-RESTORE-FLOW]
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-android.ps1
  - scripts/ui-verify-android-checks.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T0-UI-VERIFY-WAIT-ROW.md
requirements:
  - R1. WHEN a check of a row other than `no:` is false, the driver shall take a new dump and judge every check of the row again, with at most three dumps for the row.
  - R2. WHEN every check other than `no:` holds in a dump, the driver shall judge the `no:` checks in that same dump and take no further dump for the row.
  - R3. WHEN a dump of a row shows the text of a `no:` check that the last dump before the row did not show, the driver shall end the row as Not Met and take no further dump.
  - R4. The driver shall take the verdict of a row from its last dump alone.
  - R5. The observed column shall end with number, second and keyboard frame of the last dump, and the same with the false checks for each earlier dump. A dump without a keyboard names no frame.
  - R6. WHEN a tap finds no node with its text, the driver shall take a new dump, at most three in all, and then stop with the error of today.
  - R7. The driver shall send at most one tap for each call of `Tap`, at the place from its last dump.
  - R8. WHEN `Row` or `Tap` takes a dump, the driver shall read the frame of the on-screen keyboard from `dumpsys window` once before and once after it.
  - R9. WHILE one of the two reads holds a frame that is not empty, a control that the frame touches shall not count as `seen`, also when Android reports that frame as not visible.
  - R10. WHEN the keyboard covers a part of a control, `Tap` shall tap the middle of the free part. IF no part is free, THEN it shall send no tap and stop with an error that names the frame.
  - R11. WHEN the two reads differ, `Tap` shall take a new dump, within its three. IF they differ in the third too, THEN it shall send no tap and stop with "the keyboard moves".
  - R12. IF `dumpsys window` holds no line for the keyboard, or a malformed frame, THEN `Row` and `Tap` shall stop with an error and send no tap.
  - R13. WHEN the driver sends a dump, a tap, a swipe or a key, it shall add one line to `steps.log` in -Out with its start, its end and the command. The times are seconds on the clock of the video. No line shall hold typed text.
  - R14. WHEN a row is Not Met, the driver shall keep the tree of its last dump as `<row>.xml` in -Out.
  - R15. The checks other than `seen`, `Negative`, `Enter`, the start-up, the clean-up, and a flow that calls `Dump` by itself shall judge as on master. Each flow shall stay unchanged.
  - R16. The section Drive of verify-main-screen shall say (a) how often a row and a tap read, (b) that a `no:` check never waits, (c) that the keyboard covers, (d) that a flow which taps by itself gets none of this.
  - R17. The same section shall say (a) that the evidence names each row that took dump 2 or 3, (b) that the same row twice on one build gets a follow-up issue, (c) that a page later than a time in its requirement is Not Met.
  - R18. The same section shall say (a) that a lane releases the emulator and reads the end of `steps.log` first after a failed run, (b) that a tree can hold the plain text of a password field and is never pasted.
forbid:
  - A change under android/, .github/, .claude/hooks/ or .claude/agents/, or to a flow or another script
  - A second tap, a fourth dump, a longer limit for one row, a tap moved by a fixed distance, a key that closes the keyboard, or a switch that turns any of this off or on
  - A device log, a tree or a picture that is committed, printed in full or sent to a service
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of a physical phone
  - A capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The page that moves by 78 px with the keyboard (issue 1020). That is the app"
  - "The row of issue 1021: it also needs a way to keep the keyboard open after keys from adb. This card gives it the aim"
  - "A floating keyboard. By the source of Android 15 its frame is only the strip at the bottom, so what floats above stays unknown, as today"
  - "A saved start of a part (T0-VERIFY-SAVED-START), the check of display 0 (issue 974), a device log, and a row on crashes of the app"
  - "Fewer pauses in the flows, and another way to read the page"
  - "A row that fails because an old text still stands beside the complete page, or because the focus comes late. Both stay as they are today"
  - "A limit in seconds for the speed of a page. No row has one today"
acceptance:
  - "A1 [R1][R2][R3][R4][R5][R14] scripts/ui-verify-android-checks.ps1 runs Row from the driver on simulated pages, with no device. Its eight ROW cases are PASS: at once, a text of the page before goes, a new unwanted text, a control that comes in dump 2, never, never together, an unwanted text beside a complete page, only no: checks. Each case also checks that only a row that is Not Met keeps a tree, the one of its last dump (dod)."
  - "A2 [R6][R7] The same script runs Tap. Its two new TAP cases are PASS: a text that comes in dump 2 gets one tap at its place there, and a text that never comes gets none (dod)."
  - "A3 [R5][R8][R9] Its five KEYBOARD row cases are PASS, with lines of dumpsys window from API 35: seen under it, has under it, seen above it, opens during each dump, closes during dump 1 (dod)."
  - "A4 [R7][R8][R10][R11][R12] Its eight KEYBOARD tap cases are PASS: covers the lower half, covers all, on its way in, only its bottom strip, closes during dump 1 (one tap, at the place of dump 2), never stands still, no line, a malformed frame. The last three send no tap (dod)."
  - "A5 [R13] Its LOG case is PASS: of a dump, a tap, a text, two keys and another command, the log holds the dump, the tap and the keys (dod)."
  - "A6 [R15] The 28 cases of master pass and none of them changes, and ui-verify-main-screen-checks.ps1 passes unchanged (dod)."
  - "A7 [R5][R8][R13][R15] Attempt evidence holds each flow once on the candidate with one APK: exit 0, each row Met, the list of the rows that took dump 2 or 3 or name a keyboard, and the last five lines of one `steps.log` (reviewer-verified against the diff)."
  - "A8 [R16][R17][R18] The skill makes each statement once (reviewer-verified against the diff)."
  - "A9 RED first - with the checks script of this card on the driver of master, each of the 24 new cases fails and the 28 old ones pass. Attempt evidence holds the lines and the exit code."
  - "A10 The full local selftest passes on the candidate commit, because the driver is not exempt (CLAUDE.md, CI). Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for a decision."
dod_command: pwsh -NoProfile -File scripts/ui-verify-android-checks.ps1 && pwsh -NoProfile -File scripts/ui-verify-main-screen-checks.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The checks script takes Dev, Ime, Look, Row and Tap out of the driver with the PowerShell parser, so a change to them is what it tests. It ends with [UI-CHECKS-PASS] 52 cases.
review_gate: codex {verdict:pass}
budget: 100
tdd: true
hygiene: R4 mutants, each must fail a named case - one dump for a row; four dumps; no end at a new unwanted text; a wait for a no: check; no tree for a Not Met row; a tree for each row; earlier dumps not named; one dump for a tap; four dumps for a tap; a tap while the keyboard moves; no new dump while it moves; the frame read only before the dump; only after it; only a visible frame counts; a missing line passes; a malformed frame passes; the keyboard is no cover; the log holds typed text; the log lacks keys; the log lacks dumps; Dump keeps the keyboard; the frame is not named
sweep: "git grep -nE 'try \\{ (Tap|Row)' origin/master -- scripts: two lines, the checks script and the block of the main screen flow that puts the font size back at its end. So no flow uses a failed Tap or Row as a question. The start-up of the driver calls Tap 'Wait' inside a try, after a dump that shows the system dialog. git grep -n 'type=ime' origin/master -- scripts: one line, KeyboardGone in the flow of the main screen, which stays. Callers of the driver: the flows main-screen, camera, schedule, schedule-banners and backup, and the two checks scripts. Run the searches again after T5-BACKUP-RESTORE-FLOW, which adds scripts/ui-verify-steps.ps1. Its functions read with `Dump`, which clears the keyboard frame, so they judge as today."
doc_sync: In the closing commit, set the Sync commit of the verify skills whose flows ran to the squash merge commit. IF a covered path differs between the candidate and that commit, THEN leave it and report it.
---

# T0-UI-VERIFY-WAIT-ROW

## Deliverable
A row no longer fails because its one dump came before the expected text. A tap no longer uses a place from before the keyboard moved, and a text under the keyboard no longer counts as seen. A failed run shows when each dump and tap was sent.

## Why
- `Tap` waits 2 s and `Row` takes one dump. In the five flows 35 of 109 taps are followed directly by a row, with no wait for a state. Each of them depends on the speed of the computer.
- Part 5 failed four times in two days at such places, on cards that change no note code. T0-UI-VERIFY-NOTE-KEYBOARD repaired that one step with the same principle: at most three dumps, and one dump must show all facts together.
- `uiautomator dump` reads the active window only, and the keyboard is another window. `Bars` knows the status bar, the navigation bar and the action bar. So `seen` is Met for a text behind the keyboard, and `Tap` can aim at a key.
- Two of the four failures were one tap at a place from before the keyboard closed: the page had moved by 78 px. In the other two the dump fell into the second in which the keyboard opened.
- The driver did not log the tap or the time of the dump. The diagnosis took six more starts of the emulator and single frames of the video to find both.

## What the records show
1141 reads of `dumpsys window` on API 35, in an investigation of part 5. Each holds a line for the keyboard:

| Frame | Visible | Reads | Meaning |
|---|---|---|---|
| `[0,0][0,0]` | false | 1056 | closed |
| `[0,1517][1080,2400]` | true | 65 | open |
| `[0,2274][1080,2400]` | true | 15 | the keys are closed, and a black strip with its buttons still covers the page |
| `[0,1517][1080,2400]` | false | 5 | on its way in or out |

- Once a dump held `Suggested phrases` at y 1650 to 1708 in the same two seconds in which the keyboard came in with its top at 1517. The old driver calls that text seen.
- The app lays its pages out above the keyboard. In one whole chain six pictures show it open (`step-1` to `step-3`, `negative`, `invalid`, `typed`). No row asks there for a text below its top, so no verdict of that chain changes.
- Android prints each line of the keyboard twice, from one object (source of Android 15), so the two agree.

## What changes in a verdict
| Case | Today | With this card |
|---|---|---|
| The expected text comes late | Not Met or Met, by chance | Met, with the number and the second of the dump |
| The expected text never comes | Not Met | Not Met after three dumps |
| An error text stands beside the complete page | Not Met | Not Met, in the same dump |
| A new error text shows before the page completes | Not Met if the dump sees it | Not Met if a dump sees it (R3) |
| A text of the page before is still there, then goes, and the page completes | Not Met or Met, by chance | Met, and the row names the text |
| Two facts that never show together | Not Met | Not Met |
| An error text comes after the dump that holds | Missed | Missed, as today: the flow waits before such a row |
| A text of `seen` under the keyboard | Met | Not Met, and the row names the frame |
| The keyboard moves during the dump of a tap | A tap at the old place | A new dump, then one tap |
| A control with no free part | A tap on a key | An error that names the frame |

**Two things become wider.** A page that is ready after 5 s to about 12 s now passes each time, and today it passes by chance. No row has a time limit today. A text that the keyboard hides in dump 1 is Met in dump 2 if the keyboard has closed by itself, as it can after keys from adb. In both cases the row shows the second, the false check and the frame of dump 1, and R17 says what follows.

**One gap stays.** The keyboard can still move between the second read and the tap. That is some tenths of a second in place of the time of a dump. The repair of the page itself is issue 1020.

A row that is Met today can become Not Met. Then its text was hidden from the user, or the flow has to close the keyboard first. Report such a row, and do not change what it expects.

## Cost
- Two reads for each dump of a row or tap. One read took less than 0.3 s beside a running flow. With 96 rows and about 110 taps that is about 2 min of the 70 min.
- The driver is a covered file of three skills, so each flow runs once: about 70 min of the emulator. The full selftest takes about 26 min. Waiting, keyboard and log are one card because each alone would pay both again.
- `steps.log` gets about 100 short lines for each part. Nobody reads it after a green run.

## Notes for the lane
- A tested draft patch exists and the lane gets it with the card: 12 added and 7 removed lines in the driver, 25 and 4 in the checks script, 6 and 0 in the skill. The requirements stand without it.
- On 2027-01-02 the 25 cases that run in one process (LOG, TAP, ROW, KEYBOARD) passed with the patch. On the driver of master 24 of them failed. Each of the 22 mutants of `hygiene` failed at least one named case.
- The 27 CASE and QUOTE cases, the other parts of the `dod_command`, the full selftest and the flows did not run on this patch.
- T0-VERIFY-SAVED-START changes the same skill file, so the two do not run side by side. Run that card first if it is registered: a failed part then runs again alone. It refuses a saved state of another driver, so the states from before this card are made again.
- Issue 974 changes the same driver. Put its chain behind this one and not beside it.

## How we see that it does not work
Count in the next 20 part runs the rows with dump 2 or 3, the rows and taps that name a keyboard, and the failed parts.
- IF no row took dump 2 or 3 and no row failed by timing before it, THEN the wait is not needed and the change is reverted.
- IF a row still fails by timing, THEN three dumps are the wrong limit, or the place of the tap is the cause.
- IF a tap still uses an old place, THEN the keyboard moves after the second read, and the repair belongs to the app (issue 1020).
- IF a diagnosis needs a new run to learn when a dump or a tap was sent, THEN `steps.log` lacks something: name it.
