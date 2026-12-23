---
id: T0-SELFTEST-START-OUTPUT
title: A failed fixture start in the selftest prints the output of task.ps1 with its exit code, and gate 15 names the checks an earlier failure skips
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - scripts/dod/T0-SELFTEST-START-OUTPUT.ps1
  - specs/tasks/T0-SELFTEST-START-OUTPUT.md
requirements:
  - R1. The selftest shall run each of its 21 task.ps1 start calls that discard their output through one function, Invoke-FixtureStart, and no start call shall send its output to $null.
  - R2. IF a start run by Invoke-FixtureStart exits non-zero or leaves no worktree, THEN Invoke-FixtureStart shall print one [FIXTURE-START] warning with the card id, the exit code, the worktree state and the whole stdout and stderr.
  - R3. WHEN a start run by Invoke-FixtureStart exits 0 and its worktree exists, Invoke-FixtureStart shall print nothing.
  - R4. Invoke-FixtureStart shall leave the exit code of the start in $LASTEXITCODE.
  - R5. IF an earlier failure makes gate 15 skip 15b, 15b', 15w1 to 15w4, the block from 15c to 15m, 15lw or 15d4, THEN gate 15 shall print a [CHECKS-SKIPPED] warning that names each skipped check.
  - R6. IF the setup start of 15w fails, THEN its failure message shall name 15w1, 15w2, 15w3 and 15w4 as not run.
  - R7. IF the setup start of 15d2 builds no worktree, THEN its failure message shall name 15d3 and 15d4 as not run.
forbid:
  - Removing or loosening a condition or a Fail call of scripts/selftest.ps1
  - A retry or rerun of a failed start
  - A change to scripts/task.ps1 or scripts/live-work.ps1
non_goals:
  - "The cause of the 15b' failure of 2026-12-22. It is not known. This card makes the next failure name it."
  - "The ship, red and cleanup calls that also discard their output. Issue 723 covers the start calls."
  - "The guards between the cases of 15w and of 15d4. The failure line before them names the sub-gate."
  - "The guards of 17aa and 17post. A failed start there prints its output, but later scenarios are still skipped without their names. Issue 723 stays open for that follow-up."
  - "An exception that ends the run. The two starts of 15h4 write into the worktree at once, so a missing worktree there can end the run before a skip line. The [FIXTURE-START] warning is printed first."
  - "A permanent check that a later start call uses Invoke-FixtureStart. The DoD script checks this candidate."
diagnosis:
  root_cause: 21 start calls end in a redirect to $null. Each refusal of task.ps1 exits 1, so the reported exit code does not name the step.
  same_class: The other start calls of scripts/selftest.ps1 already keep their output. The ship, red and cleanup calls are a non-goal.
acceptance:
  - "A1 [R1] The DoD script finds no start call and no Invoke-FixtureStart call that sends output to $null, and at least 21 calls of Invoke-FixtureStart (dod)."
  - "A2 [R2] [R4] Against a stub task.ps1, a start that throws, one that exits 0 without a worktree and one that exits 7 with a worktree each print one record of the warning stream with the stub's whole stdout and stderr, and keep their exit code (dod)."
  - "A3 [R3] Against the same stub, a start that builds its worktree prints nothing, at the default path and at a path the caller gives (dod)."
  - "A4 [R5] Six guarded blocks of gate 15 have a [CHECKS-SKIPPED] line, and each line names exactly the checks whose results its block prints (dod)."
  - "A5 Gates 1 and 7 pass: the script parses, and PSScriptAnalyzer reports no error for it (dod)."
  - "A6 RED first: with only the DoD script added to this card's base, the DoD script exits 1 and names 21 discarding start calls. Attempt evidence holds the lines."
  - "A7 [R1] [R6] [R7] Each of the 21 calls keeps its fixture root, card id, -TakeOver and worktree path, and the setup messages of 15w and 15d2 name the checks of R6 and R7 (reviewer-verified against the diff)."
  - "A8 [R3] The full local selftest completed on the candidate commit under the rules of Selftest before merge. Its log holds no [FIXTURE-START] and no [CHECKS-SKIPPED] line. Attempt evidence lists the result line of each changed check that ran."
dod_command: pwsh -NoProfile -File scripts/dod/T0-SELFTEST-START-OUTPUT.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The DoD script prints [DOD-START-OUTPUT-PASS], gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. With only the DoD script on base, the DoD script prints four [DOD-FAIL] lines and exits 1.
review_gate: codex {verdict:pass}
budget: 120
tdd: true
hygiene: R4 mutants, one at a time in scratch copies outside the repository, as the section Mutants lists. Each must make the DoD script exit 1 with its named message, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-SELFTEST-START-OUTPUT

## Deliverable
A failed fixture start in the selftest prints the output of `task.ps1` with its exit code (issue #723).
Gate 15 names the checks that an earlier failure skips.
A passing run prints no more than today.

## Why
A full parallel selftest of T0-LIVE-WORK-SUBMODULE-FILTERS failed on 2026-12-22 with one line: `15b' setup: required-review worktree was not created (exit 1).`
The start call ended in `*> $null`, so its reason was lost. The failure did not come back in 9 fixture runs or in a run of gate 15.
Gate 15 also printed no line for the 17 checks that it skipped after the failure.
On 408f972d, the 21 calls of the issue are at the lines it lists.

## How
- New function `Invoke-FixtureStart $Root $Id [$Worktree] [-TakeOver]`, after `New-ShipFixtureCard`. It keeps the output of the start and prints it only for R2.
- The worktree path defaults to `$Root/wt/$Id`. 17aa(8) and T37-REMOTEMX pass their own path.
- Each of the 21 calls becomes one call of the function. The check after each call stays as it is.
- Some checks after a start read only the worktree. A start that exits non-zero and leaves a worktree now prints a warning there, and the verdict stays the same.
- Six `if (-not $fail ...)` blocks of gate 15 get an `else` line with the names of their checks. A pass never reaches these lines.
- The card adds no sub-gate, so the sub-gate floor and ceiling of gate 14 stay at 152.

## Prototype evidence
- The e2e region of gate 15 ran verbatim outside the selftest, with the real `task.ps1`. The fault was an uncommitted `README.md` edit in the T0-SMOKE worktree.
- With the fault, base 408f972d printed only the failure line of the issue.
- With the fault, the prototype printed the same line, the `[START-LIVE-WORK]` refusal with its `[LIVE-WORK-OVERLAP]` line, and the skipped checks.
- Without the fault, base and prototype printed the same lines up to and including 15b'.

## Overlap with other cards
- T1-SELFTEST-DOC-SEMANTICS stopped on 2026-12-23 without a merge and waits for the owner. This card needs no part of it, so it starts first. If that branch continues, it takes master with this card in it. T0-SELFTEST-ARTIFACT-DIAGNOSIS comes after this card, so that its full selftest explains a failed start.
- The prototype merges without a conflict with both. The DoD script passes on that merged tree, with the same self counts as base.
- The three cards change different lines. Find each place by its text, because line numbers move after each merge.
- T1-SELFTEST-REVIEW-CONSUMERS, T0-DECOMPOSE-NULL-GUARDS and T0-R3-DIFF-BUDGET-R3-CLOSURE (todo) also list `scripts/selftest.ps1`. None can run at the same time as this card.

## Size estimate
The prototype changes 108 lines: 61 in `scripts/selftest.ps1` and 47 in the new DoD script.
The budget of 120 counts added and deleted lines without this card file.
IF the change passes 120 lines, THEN the lane stops before ship and reports.

## Mutants (hygiene)

| Mutant | Edit in `scripts/selftest.ps1` | Message of the DoD script |
|---|---|---|
| M1 | the warning drops the output | `helper: T0-REFUSED` |
| M2 | the exit code is not checked | `helper: T0-LATE` |
| M3 | the worktree is not checked | `helper: T0-NOTREE exit=0 records=0` |
| M4 | the warning is always printed | `helper: T0-BUILT exit=0 records=1` |
| M5 | stderr is discarded | `helper: T0-REFUSED` |
| M6 | `-TakeOver` is not passed on | `helper: T0-REFUSED`, with `takeover=False` |
| M7 | the given worktree path is ignored | `helper: T0-NOTREE exit=0 records=1` |
| M8 | the 15b' call discards its output again | `discarded: 1 start calls` |
| M9 | one skip line loses 15h5 | `15h5 missing` |
| M10 | the skip line of 15d4 is deleted | `skips: 5 blocks` |
| M11 | the 15b' call of the function gets `*> $null` | `discarded: 1 start calls` |
| M12 | the function writes to the output stream | `helper: T0-REFUSED`, with `records=1 String` |
| M13 | one skip line loses 15b | `15b missing` |
| M14 | the skip line of 15lw names a check that is not in its block | `15z not in the block` |

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before merge of a meta-layer change.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17), under the shared selftest lock.
The run is not part of `dod_command`, because it takes 15 to 50 minutes under load. The drafter did not run it, and did not run gates 1 and 7.
IF a start fails in that run, THEN record its `[FIXTURE-START]` warning whole in Attempt evidence. That output is the diagnosis issue #723 lacks.
For a failure in a check this card does not change, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.
IF the run exits 0 and its log holds a `[FIXTURE-START]` or `[CHECKS-SKIPPED]` line, THEN the lane stops before ship and reports it. The verdict of the selftest stays as it is.
The log must show the result line of each check in this list:
- the start and ship lines of 15a and 15b, 15b', every check of the 15c to 15m skip line with the cases 15h4(a) to 15h4(f) and 15h5(a) to 15h5(c), and 15lw;
- 15r(e), 15i, 15d2, 15d3, 15d4, 15o, 15j, 15k, 17y and T37-REMOTEMX/1.
IF an earlier failure skipped one of them, THEN run its gate (`-Only 15` or `-Only 17post`) on the candidate. A check that still did not run stops the card.
17aa(8) does not run in this repository, because its fixture card T11-R3-BASELINE is absent. A3 and A7 cover its call.
Record the commits, the commands and the result lines.
An R3 repair that changes `scripts/selftest.ps1` needs a new full run. A repair of only the DoD script needs a new run of `dod_command`, which holds every gate that reads that file.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-START-OUTPUT-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1 | DoD script, syntax tree of `scripts/selftest.ps1` | pass, `calls=21 discarded=0`; M8 and M11 fail it |
| A2 | DoD script, stub starts T0-REFUSED (with and without `-TakeOver`), T0-NOTREE and T0-LATE | pass; M1, M2, M3, M5, M6 and M12 fail it |
| A3 | DoD script, stub starts T0-BUILT (default path) and T0-NOTREE (given path) | pass; M4 and M7 fail it |
| A4 | DoD script, six skip lines compared in both directions with the results their blocks print | pass, `skips=6`; M9, M10, M13 and M14 fail it |
| A5 | `scripts/selftest.ps1 -Only 1,7` in `dod_command` | see Full selftest and the DoD receipt |
| A6 | RED commit 4e566724, only the DoD script added to base 80915621 | exit 1, 21 start calls named; see RED |
| A7 | Diff of `scripts/selftest.ps1`, 21 calls and two setup messages | reviewer-verified |
| A8 | Full parallel selftest on the candidate | pass, exit 0 on 56d5da0c, every listed check ran and neither warning is in the log; see Full selftest |

### RED (A6)
DoD script on 4e566724, exit 1:
- `[DOD-FAIL] discarded: 21 start calls send output to $null, lines 964, 9029, 9061, 9178, 9213, 9237, 9280, 9299, 9314, 9360, 9373, 9445, 9515, 9548, 10636, 10725, 11242, 11309, 14806, 16033, 16583`
- `[DOD-FAIL] calls: 0 calls of Invoke-FixtureStart, expected at least 21`
- `[DOD-FAIL] skips: 0 blocks name the checks they skip, expected 6`
- `[DOD-FAIL] helper: scripts/selftest.ps1 has no Invoke-FixtureStart`

### Behavioural RED and GREEN (issue #723)
The e2e region of gate 15 ran verbatim outside the selftest with the real `task.ps1`. The fault is an uncommitted `README.md` edit in the T0-SMOKE worktree before the 15b' start.
- RED, commit 4e566724: the run printed only `15b' setup: required-review worktree was not created (exit 1).` It gave no reason and no skipped check.
- GREEN, commit 8fdcef54: the run printed that same line. Before it came `[FIXTURE-START] task.ps1 -Phase start of T0-LOCALREVIEW exited 1, worktree built=False` with the `[START-LIVE-WORK]` refusal and its `[LIVE-WORK-OVERLAP]` line.
- GREEN also printed two `[CHECKS-SKIPPED]` lines, for the 15c to 15m block and for 15lw. Both runs ended with `fail=True FailCount=1`.

### Mutants (guard sweep)
Each mutant of the section Mutants ran alone in its own scratch copy of the candidate.
The unchanged copy exited 0. M1 to M14 each exited 1 with the message the section names.
The guards of the change are the exit-code check (M2), the worktree check (M3), their absence (M4), and the `-TakeOver` condition (M6).
The six `else` lines are covered by M9, M10, M13 and M14.

### Full selftest (A5, A8)
Commit 56d5da0c, base 80915621. Later commits change only this card file.
Command: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree, under the shared selftest lock.
The lane has no PowerShell tool. A wrapper script started the run with the Windows PATH of the machine and the user, without the Git Bash entries.
Exit 0, 2026-12-23T02:37:06Z to 03:07:38Z. All five shards exited 0. Final lines: `[SELFTEST-PARALLEL] 5` shards with exit code 0, and `selftest: PASS`.
Gates 1 and 7 ran in the first shard, which printed `failed=none ran=15`.
The log holds no `[FIXTURE-START]` line and no `[CHECKS-SKIPPED]` line.
17aa(8) did not run: `[SELFTEST-POSTINIT-R3-FIXTURE-SKIP] T11-R3-BASELINE is absent`.
Result line of each check in the list of Selftest before merge (log line number, then the text up to OK):
- `1201 动态 E2E OK（start）`
- `1202 动态 E2E OK（ship -Local）`
- `1203 15b' local required review backend absent -> SHIP-NO-REVIEWER before merge OK`
- `1204 15c verify 总闸种子缺陷 OK`
- `1205 15d 范围闸种子缺陷 OK`
- `1206 15g4 RED 检查点 OK`
- `1207 15g(T68) RED 闸拆除契约 OK`
- `1208 15w1 ship 侧预算闸种子缺陷 OK`
- `1209 15w2 base-card binding OK`
- `1210 15w3 抬预算出路 OK`
- `1211 15w4 缺省即关 OK`
- `1212 15g9(-Command) RED 相前置 check-cards OK`
- `1213 15g9(--Command) RED 相前置 check-cards OK`
- `1214 15h1 cleanup 脏树守卫 OK`
- `1215 15h2 cleanup -Force 覆盖 OK`
- `1216 15h3 cleanup 正路径 OK`
- `1218 15h4(a) 凭据正路径 OK`
- `1219 15h4(b) tip 前移保留 OK`
- `1220 15h4(c) -Force 优先于凭据 OK`
- `1221 15h4(d) 在线补验匹配删除 OK`
- `1222 15h4(e) 在线补验不匹配保留 OK`
- `1223 15h4(f) 补验不可解析保留 OK`
- `1225 15h5(a) 分支残留态 OK`
- `1226 15h5(b) 无卡 cleanup OK`
- `1228 15h5(c) 缺卡守卫 OK`
- `1229 15m L86 双守卫 OK`
- `1230 15lw start vs live work OK`
- `1235 15r(e) hermetic 失败路径 OK`
- `1244 15i push 失败 → push 步 fail-fast abort（未走到 gh/合并）OK`
- `1245 15d2 范围闸段级匹配 OK`
- `1246 15d3 范围闸抗改名绕过 OK`
- `1247 15d4(a) OK`
- `1248 15d4(b) OK`
- `1249 15d4(c) OK`
- `1250 15d4 [SHIP-SCOPE-CARD-BINDING] OK`
- `1252 15o 许可闸扫工作树 OK`
- `1253 15j TD45 正文行屏蔽 OK`
- `1254 15k TD45 大小写一致 OK`
- `1444 17y detached HEAD（master-only、无 main、无 origin）下默认基线正确探测为 master、worktree 建出 OK`
- `1458 T37-REMOTEMX/1 pushed-no-PR(S2) rerun recovery: run1 push ok (origin==HEAD)/PR leg fails -> run2 idempotent push + PR create -> run3 reuse leg + mock merge mints token; HEAD unchanged across runs OK`

## PR summary

### What
`scripts/selftest.ps1` runs 21 fixture starts through one new function, `Invoke-FixtureStart`. A failed start prints the output of `task.ps1` and its exit code. Gate 15 names the checks that an earlier failure skips.

### Why / Intent
Each of these starts sent its output to `$null`. A failed start therefore gave no reason (issue #723).

### How / Behaviour
The function keeps the output. It prints one `[FIXTURE-START]` warning when the exit code is not zero or the worktree is missing. Six blocks of gate 15 print a `[CHECKS-SKIPPED]` warning when they do not run.

### System impact
Only the selftest changes. Its conditions, `Fail` calls and exit codes stay the same. A passing run prints no more than before.

### Security
The change adds no secret, network call or permission. The warning shows output of fixture repositories in the temporary folder.

### Tests and review
A new DoD script checks the calls, the skip lines and the function against a stub `task.ps1`. RED, 14 mutants and the full selftest are in Attempt evidence. Codex R3 reviews the candidate.

### Risk
Low. A start that exits non-zero but leaves a worktree now prints a warning. The verdict of its check stays the same.

### Ownership
The selftest of the scaffold layer owns this change.

### Docs
No document changes. Issue #723 stays open for the guards of 17aa and 17post.
