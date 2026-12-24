---
id: T0-SELFTEST-ARTIFACT-DIAGNOSIS
title: Selftest checks t26 and close-std give a child pwsh 20 s to start, and 17ib, t27 and the review path check print the facts of a failed review artifact
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - scripts/review.ps1
  - scripts/dod/T0-SELFTEST-ARTIFACT-DIAGNOSIS.ps1
  - docs/rubric-detail.md
  - specs/tasks/T0-SELFTEST-ARTIFACT-DIAGNOSIS.md
requirements:
  - R1. Gate 17t check t26 shall run its timeout mode with a 20 s reviewer budget and a stub that sleeps 300 s.
  - R2. The close-std case of T37-CIGATE/DEADLINE shall use a 20 s deadline and a child that sleeps 120 s, and accept only a total in [21.5, 23.3) seconds.
  - R3. IF the close-std marker file is absent when Invoke-ExternalBeforeDeadline returns, THEN T37-CIGATE/DEADLINE shall fail with a message that names the missing marker, the elapsed seconds and the deadline.
  - R4. IF review.ps1 exits non-zero in a 17ib case, THEN gate 17ib shall print the status lines of review.ps1 and the state of the verdict file.
  - R5. IF a t27 case takes another path than it declares, THEN gate 17t shall print the leaf state before and after the run, the status lines and the output tail.
  - R6. The path state of R4 and R5 shall name a missing path, a directory, a reparse point, a lookup error or a file, open only an ordinary file, and never throw.
  - R7. WHEN Set-Content throws while review.ps1 writes the normalized verdict, review.ps1 shall print the exception type, the HResult and the exception message on its console line.
  - R8. IF Get-Item in Test-ScaffoldPathUnsafe fails with an error other than ItemNotFoundException, THEN review.ps1 shall print the path, the exception type, the HResult and the message, and return the same result as before.
forbid:
  - A retry or rerun around a failed assertion
  - Removing or loosening an assertion of t26, T37-CIGATE/DEADLINE, 17ib or t27, other than rescaling the close-std window with its deadline
  - A change to a verdict reason, the verdict file, an exit code, the result of Test-ScaffoldPathUnsafe or another decision of review.ps1
  - A change to scripts/task.ps1
non_goals:
  - "Repairing the cause of the 17ib and t27 failures. This card makes both checks print the facts that name it, and a later card repairs it."
  - "Making Test-ScaffoldPathUnsafe fail closed when Get-Item fails. A follow-up card does that, with its own deterministic RED."
  - "The other sub-checks of T37-CIGATE/DEADLINE: the orphan case with its 1 s deadline, the open-stream case and the git cases."
  - "Gate 17g and check t24 of gate 17t. Their timeout assertions hold whether or not the stub starts."
  - "Closing issue #663. It needs three consecutive full -Parallel runs under load after every repair."
diagnosis:
  root_cause: t26 gave its timeout stub 2 s and close-std gave its child 3 s. In both failures the first write of the child was absent. A delayed child start reproduces both failures on base.
  same_class: Gate 17g, t24 and the open-stream case also use 2 s or 3 s, but none of them needs the child to act first. The orphan case asserts only absences after a 1 s deadline (non-goal).
acceptance:
  - "A1 [R1] [R2] [R4] [R5] [R6] [R7] [R8] The dod_command runs five fault regions, each of which ends with its expected result, and gates 1 and 7 pass (dod)."
  - "A2 RED first: with only the DoD script added to this card's base, the dod_command exits 1, and the DoD script fails all five regions. Attempt evidence holds the lines."
  - "A3 [R1] [R2] With a 5 s start delay in the t26 stub and a 7 s delay in the close-std child, t26 and close-std pass on the candidate (dod)."
  - "A4 [R4] [R6] [R7] With a read-only verdict file, T900-IB-NODIFF exits 1 and fails once, and its status line names UnauthorizedAccessException 0x80070005 and a message (dod)."
  - "A5 [R4] [R6] The same 17ib failure prints the verdict file as state=file with ReadOnly and open=0x80070005 (dod)."
  - "A6 [R5] [R6] With its link removed, t27 counter-read fails once with exit=0/1, reviewer calls=1/0, both leaf states state=missing, an [R3- status line and a nonempty tail (dod)."
  - "A7 [R8] A shadowed Get-Item that throws IOException 0x80070020 makes Test-ScaffoldPathUnsafe print [R3-PATH-PROBE-ERROR] and return False, and a missing path prints nothing (dod)."
  - "A8 [R3] Mutant M3 fails close-std with the missing-marker message of R3. Attempt evidence holds the line."
  - "A9 Each mutant of the section Mutants fails its region and matches every expect pattern of mutants.json, with no reject pattern and no [REGION-THREW]. The unchanged candidate passes. Attempt evidence records each result."
  - "A10 The full local selftest completed on the candidate commit under the rules of Selftest before merge."
dod_command: pwsh -NoProfile -File scripts/dod/T0-SELFTEST-ARTIFACT-DIAGNOSIS.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The DoD script prints [DOD-REGIONS-PASS] close-std,17ib,t27,t26,probe, gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. With only the DoD script on base, the DoD script prints [DOD-FAIL] with all five region names and exits 1.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants of scripts/review.ps1, scripts/task.ps1 and scripts/selftest.ps1, one at a time in a scratch worktree, each run through only its region of the DoD script as the section Mutants says. Each must fail with its named message. The file is restored byte for byte.
doc_sync: "The card PR adds one row for [R3-PATH-PROBE-ERROR] to the code table of docs/rubric-detail.md, which gate 17t(doc) requires. The commit that changes review.ps1 carries [doc-sync:none] for gate 14f, because docs/QUALITY-RUBRIC.md no longer holds that table. Nothing after merge."
---

# T0-SELFTEST-ARTIFACT-DIAGNOSIS

## Deliverable
Two load failures of issue #663 get a repair, and two get a diagnosis (card 3 of #663).
Check t26 of gate 17t and the close-std case of T37-CIGATE/DEADLINE give a child pwsh 20 s to start.
Gates 17ib and 17t(t27) print the review artifact state when they fail.
review.ps1 prints the exception of a failed verdict write and of a failed path lookup.
The merged cards T0-SELFTEST-API-DEADLINE and T0-SELFTEST-GIT-DEADLINE name this card in their non-goals.

## Why
Four failures in loaded full runs:
1. 17ib, T900-IB-NODIFF: `review.ps1 exited 1 ... could not be written to '...\Temp\st17ib_3533aa27\repo\.review\T900-IB-NODIFF.json'` (T0-LIVE-WORK-NO-LAZY-FETCH, `selftest-1.txt:1305`).
2. 17t(t27:counter-read): `reparse boundary did not take the declared path (exit=1/1, reviewer calls=1/0, missing code=[R3-REVIEW-DIR-UNSAFE])` (same log, line 1324).
3. 17t t26: `invoked unsuccessful mode 'timeout' did not consume exactly one attempt (exit=1, calls=4, counter=5, expected=5)`, then three messages that follow from the missing call (#663, run 3 of T0-SELFTEST-GIT-DEADLINE).
4. 17post T37-CIGATE/DEADLINE: `root wait 未与已关闭的 streams 共用 deadline+1×grace（5.02s）` (T1-CONTRAST-PAIR-COVERAGE, `selftest-2.txt:1400`).

## Causes
- t26 (`selftest.ps1:14047` on 5ec6c51d) gives the timeout mode a 2 s budget, which review.ps1 receives as `-TimeoutSec 2`. review.ps1 starts the 2 s wait when it starts the reviewer pwsh. The stub writes its call mark first. calls=4 means that the expected call mark was absent.
- Reproduced mechanism for t26: a 5 s delay before the stub's first line gives the same four messages on base.
- close-std (`selftest.ps1:16939`) gives its child a 3 s deadline. The child starts pwsh, compiles Add-Type, closes its streams and writes the marker. 5.02 s lies inside the 4.5 s to 6.3 s window, so the failed condition is the missing marker.
- The log proves a missing marker, not where the child stopped. Reproduced mechanism: a delay before Add-Type gives the same message on base.
- 17ib: Write-Verdict (`review.ps1:229-238`) sets `[R3-VERDICT-WRITE-FAILED]` on a reparse refusal or on any Set-Content exception. Its catch prints neither the exception nor its HResult. The 400-character tail shows only the reason, so the log cannot tell a lock, a denied access and a reparse refusal apart.
- t27: the reviewer ran although `review.ps1:961` refuses a reparse point at the counter path. The message shows no output and no leaf state. The log cannot tell a missing link from a link that the check did not see.
- Test-ScaffoldPathUnsafe (`review.ps1:83-94`) treats a failed Get-Item as safe. The log does not show that this happened. The removed-link fault gives exit=0/1, and the loaded failure had exit=1/1. That fault proves the diagnosis, not the cause.

## How
- t26: `Budget = 20` for the timeout mode, and its stub sleeps 300 s.
- close-std: `$csDeadline = 20`. The child sleeps 120 s. The window is `$csDeadline + 1.5` up to `$csDeadline + 3.3`.
- close-std: a missing marker gets its own message before the window check.
- New helpers after `New-ReviewFixtureRepo`: `Get-SelftestPathState` returns `state=missing`, `state=lookup-error`, `state=reparse`, `state=directory` or `state=file`. Only `state=file` opens the file, exclusively. `Get-SelftestStatusLines` returns the output lines that start with `[R3-`.
- 17ib: the non-zero-exit message adds `Status lines:` and `Verdict file:`.
- t27: the message adds `Leaf before:`, `Leaf after:`, `Status lines:` and `Output tail:`.
- review.ps1 Write-Verdict: the catch line adds the exception type, the HResult and the message. The posted reason stays the same.
- review.ps1 Test-ScaffoldPathUnsafe: a lookup error other than ItemNotFoundException prints `[R3-PATH-PROBE-ERROR]`. The function returns what it returned before.
- `scripts/dod/T0-SELFTEST-ARTIFACT-DIAGNOSIS.ps1` extracts four regions from `scripts/selftest.ps1` and injects one fault into each. A fifth region runs Test-ScaffoldPathUnsafe with a shadowed Get-Item. A region with an expected failure must end with exactly one Fail message. `-Only` runs a subset for mutant runs.

## Measurements
- Final draft, RED: on base 5ec6c51d with only the DoD script, all five regions failed. t26 printed the same four messages as loaded run 3. close-std printed the timing message at 5.02 s.
- Final draft, GREEN in the dod_command, light load: close-std 22 s, 17ib 7.9 s, t27 6.3 s, t26 37.8 s, probe under 0.1 s. The whole dod_command took 207 s, 127 s of it gates 1 and 7.
- Final draft, mutants: all 13 killed, each file restored byte for byte.
- Round 1 of the draft (four regions, a 5 s close-std delay): on base, all four regions failed.
- Round 1 candidate, light load: close-std 22.1 s, 17ib 33.3 s, t27 26.9 s, t26 152.6 s.
- Round 1 candidate, during another lane's full selftest: close-std 22.1 s, 17ib 68.0 s, t27 85.9 s, t26 167.2 s.
- Child start at 54% to 65% CPU here: 0.39 s to 0.64 s for a plain pwsh script, and 0.79 s to 1.38 s with the Add-Type of close-std.
- Loaded runs of the merged #663 cards measured single gh mock calls of up to 7.3 s, each a pwsh start. 20 s is 2.7 times that.
- The two longer waits add about 35 s to a full run. Loaded full runs took 1000 s to 2900 s.

## Amendment of 2026-12-24
The first full selftest failed at two documentation checks that the draft had not run: 17t(doc) and 14f.
The owner allowed the row in `docs/rubric-detail.md` and the exemption `[doc-sync:none]` on 2026-12-24. No requirement, test or limit changes.

## Overlap with other cards
- T1-SELFTEST-DOC-SEMANTICS and T1-SELFTEST-REVIEW-CONSUMERS (todo) change gates 14a, 14b, 15s, 17z and a new 14r of `scripts/selftest.ps1`. On 5ec6c51d this card changes lines 955, 14004 to 14047, 14207 to 14216, 15800 and 16936 to 16942.
- Several todo cards list `scripts/review.ps1`, among them the T0-PREREVIEW cards and T0-R3-DIFF-INPUT-TRUST. This card changes one line in Test-ScaffoldPathUnsafe and one line in Write-Verdict.
- No running lane changes either file.

## Size estimate
The prototype changes 108 lines: 6 in `scripts/review.ps1`, 35 in `scripts/selftest.ps1` and 67 in the new DoD script.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
The card is registered on master before the implementation PR. Every later change to the card file counts toward 150.
Keep the run record within 30 lines.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
Run each mutant through `_local/orch-2026-12-19/issue-663-diag/mutant-run.ps1` of the main checkout. It applies one edit from `mutants.json`, runs `-Only <region>`, and restores the file byte for byte.
A mutant counts as killed only when the region exits 1 and its output matches every `expect` pattern and no `reject` pattern.
`[REGION-THREW]` and a moved anchor never count as a kill. The runner refuses a manifest that does not declare exactly M1 to M13. It keeps each full output and exits 1 unless every selected mutant is killed.

| Mutant | Edit | Region | Evidence that must appear |
|---|---|---|---|
| M1 | a reviewer timeout spends no attempt (review.ps1) | t26 | the attempt message with `calls=5` |
| M2 | the root wait takes a second grace (task.ps1) | close-std | the window message with 23 s or more |
| M3 | under the terminate-job fault the child is never resumed (task.ps1) | close-std | `close-std.ps1 left no marker ... (2<n>s, deadline 20s)` |
| M4 | the verdict write line drops the exception (review.ps1) | 17ib | T900-IB-NODIFF exited 1, the write line without an exception, the file state intact |
| M5 | the open probe always reports ok | 17ib | T900-IB-NODIFF exited 1, the exception intact, `open=ok` |
| M6 | 17ib prints no verdict file state | 17ib | T900-IB-NODIFF exited 1, the exception intact, no `Verdict file:` |
| M7 | the status lines come back empty | 17ib | T900-IB-NODIFF exited 1, `Status lines: .` |
| M8 | t27 prints no leaf state before the run | t27 | `exit=0/1, reviewer calls=1/0`, no `Leaf before:` |
| M9 | a missing path prints an empty state | t27 | `exit=0/1, reviewer calls=1/0`, `Leaf before: .` |
| M10 | t27 keeps the tail label but prints no tail | t27 | `exit=0/1, reviewer calls=1/0`, an empty `Output tail:` |
| M11 | the path check never reports a failed lookup (review.ps1) | probe | `missing=False busy=False` |
| M12 | the path check reports an ordinary missing path (review.ps1) | probe | a probe line with ItemNotFoundException for the missing path |
| M13 | the path check turns a failed lookup into unsafe (review.ps1) | probe | the busy probe line, then `True` |

## Selftest before merge
`CLAUDE.md:118` asks for a full local selftest before merge of a meta-layer change.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17), under the shared selftest lock.
The run is not part of `dod_command`, because it takes 15 to 50 minutes under load.
The run log must show that t26, close-std, 17ib and t27 ran.
IF an earlier failure stopped one of them, THEN run its gate (`-Only 17t` or `-Only 17post`) on the candidate, or stop before ship.
For a failure in a check this card does not change, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Accept only a failure that base reproduces at the same check with matching diagnostics.
Record the candidate and base commits, the commands, the matching diagnostics, the differences ignored and every check not verified.
A failure of t26, close-std, 17ib or t27 stops the card, whatever base shows. Record its full message.
Any other failure stops the card for an owner ruling.
An R3 repair that changes `scripts/selftest.ps1`, `scripts/review.ps1` or the DoD script needs a new full run.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-REGIONS-PASS] close-std,17ib,t27,t26,probe`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence
Lane run of 2026-12-24 UTC. Records: `_local/lanes/T0-SELFTEST-ARTIFACT-DIAGNOSIS/`. The three scripts are the same on 2d7bd46e and 7e3580b0.

| Item | Proof | Result |
|---|---|---|
| A1 | dod_command on 7e3580b0 (`short2.txt`) | exit 0, `[DOD-REGIONS-PASS] close-std,17ib,t27,t26,probe`, `[SELFTEST-ONLY-PASS] gates=1,7`, `[DOD-PASS]` |
| A2 | dod_command on 8779c562, base plus the DoD script (`red.txt`) | exit 1, `[DOD-FAIL]` names all five regions; t26 `calls=4, counter=5, expected=5`; close-std 5.06 s |
| A3 to A7 | the regions of the A1 run | close-std 22.1 s, 17ib 46.2 s, t27 38.4 s, t26 107.6 s, probe 0.1 s, each OK; 17ib printed `UnauthorizedAccessException 0x80070005` and `state=file attrs=ReadOnly, Archive ... open=0x80070005` |
| A8 | M3 on 2d7bd46e (`mut-rest.txt`) | `close-std.ps1 left no marker by the time Invoke-ExternalBeforeDeadline returned (22.1s, deadline 20s)` |
| A9 | M1 to M13 on 2d7bd46e (`mut-probe.txt`, `mut-rest.txt`) | 13 of 13 killed, no reject pattern, each file restored |

- Guards of the path state and the status lines: G1 to G5 (`guards-probe.txt`, `guards-g5.txt`), 5 of 5 killed.
- First full run on 2d7bd46e (`full1.txt`): exit 1 in 3333 s. Only 14f and 17t(doc) failed. Commit 7e3580b0 repairs both.
- On 7e3580b0, gate 14 passes alone (`short2.txt`). The 17t(doc) region alone finds 24 codes and 24 rows.
- Second full run on b1afee76 (`full2.txt`), CPU 98 to 99% two minutes after the failure: exit 1. Only 17post failed, at T37-CIGATE/DEADLINE `git-revparse-hang` (hangSec=64.4, allSec=94.6, limit 92.5). The seven checks after it did not run.
- `-Only 17post` on b1afee76 (`post2.txt`): exit 0, the case took 89.7 s, the seven checks passed. This is diagnosis, not acceptance. No base run was made.
- Ruling of 2026-12-24 (Opus 5.6 agent, owner's delegation of 09:50Z): no exemption. One more full run while other lanes hold heavy local commands; it must pass.
- A10: `selftest.ps1 -Parallel` on 2bf439de (`full3.txt`), 11:59:15Z to 12:24:25Z: exit 0, `selftest: PASS`, failed shards: none. git-revparse-hang all 89.8 s. t26, close-std, 17ib, t27 and the seven checks: OK.
