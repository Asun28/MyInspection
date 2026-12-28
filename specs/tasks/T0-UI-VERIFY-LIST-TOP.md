---
id: T0-UI-VERIFY-LIST-TOP
title: The device check of the main screen works on a long property list - the flow reaches its top, and the recording has no time limit
status: merged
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
