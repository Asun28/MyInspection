---
id: T0-LIVE-WORK-FILTERS-HOOK
title: The dirty-worktree hook runs no fsmonitor program and no filter driver of the worktree it checks
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - .claude/hooks/guard-dirty-worktree.ps1
  - specs/tasks/T0-LIVE-WORK-FILTERS-HOOK.md
requirements:
  - R1. WHEN the hook runs git in a worktree, git shall run no core.fsmonitor program and no filter command that git's configuration there defines.
  - R2. R1 shall hold for the empty driver name of filter=, for a driver name that holds =, and for a driver marked required.
  - R3. IF a dirty worktree has a required filter driver, THEN the hook shall still ask about that worktree.
  - R4. Invoke-LiveWorkGitRaw shall count the time a filter-driver lookup takes against the deadline of the git call it serves.
  - R5. Get-LiveWorkNoFilterArgs shall keep apart two directories whose paths differ only in case.
  - R6. WHEN a git call of the hook is still running at the 10 s deadline, the hook shall kill it and leave that command and every later one unasked.
  - R7. WHEN the hook stops at its deadline, the hook shall still print the asks it found before the deadline.
  - R8. The hook's header comment shall state (a) that core.fsmonitor and every filter driver the repository configures are off for its git calls, and (b) that a submodule's own drivers still run.
  - R9. The hook's header comment shall state that a file whose time changed counts as uncommitted when only its clean filter makes it match the commit.
forbid:
  - Adding a fetch, a push or another network call to the hook
  - Adding a write to a worktree, branch, ref or file to the hook
  - Changing which git commands the hook asks about or how it reads them (T0-DIRTY-WORKTREE-HOOK)
non_goals:
  - "The summary and -TaskId modes of scripts/live-work.ps1 (T0-LIVE-WORK-FILTERS-PROBE)"
  - "A filter driver that only a submodule's own configuration defines: the child git status there still runs it (R8); issue 571"
  - "A lazy fetch in a partial clone: git fetches a missing object as before; issue 572"
acceptance:
  - "A1 [R1] [R2] [R3] The self-check case 'hook: no filter driver or core.fsmonitor program the repository configures runs (dirty still asks)' passes: no marker file exists, and the hook asks about the dirty worktree (dod)."
  - "A2 [R4] The case 'library: the time a filter-driver lookup takes counts against the deadline of its git call' passes (dod)."
  - "A3 [R5] The case 'library: the filter-driver cache keeps two paths that differ only in case apart' passes (dod)."
  - "A4 [R6] [R7] The hook's deadline case passes with a slow git status that no filter driver and no fsmonitor program causes (dod)."
  - "A5 [R1] RED first: with only the self-check part of the change on base, the cases of A1, A2 and A3 fail. Attempt evidence holds the failing lines."
  - "A6 [R8] [R9] The header comment of .claude/hooks/guard-dirty-worktree.ps1 makes the statements of R8 and R9 (reviewer-verified against the diff)."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'hook: no filter driver or core.fsmonitor program the repository configures runs (dirty still asks)')) { Write-Host '[DOD-FAIL] no self-check case for the hook and filter drivers'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for the hook and filter drivers.
review_gate: codex {verdict:pass}
budget: 95
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the self-check fail on the case named there, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-FILTERS-HOOK

## Deliverable
The dirty-worktree hook turns core.fsmonitor and every configured filter driver off for each git call it makes.
A new function in `scripts/live-work.ps1`, `Get-LiveWorkNoFilterArgs`, builds those git options for one directory.
T0-LIVE-WORK-FILTERS-PROBE then uses the same function for the probe.

## Why
A git status runs the clean or process filter of each file whose time changed and whose size did not.
The hook turns only core.fsmonitor off today (`.claude/hooks/guard-dirty-worktree.ps1:42`).
So a filter that writes a file or calls the network runs because the hook checked a worktree.
Codex R3 round 2 on PR 455 (T0-DIRTY-WORKTREE-HOOK) found this.

## Supersedes
This card and T0-LIVE-WORK-FILTERS-PROBE replace T0-LIVE-WORK-GIT-FILTERS (owner ruling "split", 2026-12-13).
This card takes the hook half of its A1, with the count note for the hook header.
It also takes the hook case and the deadline case of its A2, and the hook half of A3.
The hook case of A2 is renamed, because it covers core.fsmonitor and every kind of filter command.
The legacy mutants for the hook and for the deadline case are rows 1 and 9 of Mutants.

## Facts read on 46ec2052 (2026-12-13; these files are the same on c3bee05d)
- `.claude/settings.json:37-41` registers the hook under PreToolUse with matcher `Bash|PowerShell`.
- `.claude/hooks/guard-dirty-worktree.ps1:42` sets `$script:LiveWorkGitConfig = @('core.fsmonitor=')`. Its header, lines 8-9, says that clean filters still run.
- `scripts/live-work.ps1:46-52`: `Invoke-LiveWorkGitRaw` adds `--no-optional-locks`, `-C`, `core.quotepath=false` and `$script:LiveWorkGitConfig`. Only the hook sets that variable.
- The hook runs git `rev-parse` (line 116), `status` through `Get-LiveWorkUncommitted` (line 119), `ls-files` (line 120) and `branch` (line 122).
- `scripts/live-work.ps1:349-354`: the hook's deadline case makes git slow with a clean filter that sleeps 14 s.
- AIDLC `src/probes/git.ts:181-185` (T0-CLEANUP-LEFTOVER-FINDINGS, PR 1072) sets each driver's `clean`, `smudge`, `process` and `required` empty through `--config-env`.

## How
- `Get-LiveWorkNoFilterArgs <dir>` runs `git config --name-only --get-regexp '^filter\..*\.(clean|smudge|process)$'` in that directory. The pattern also matches the empty name of `filter=`.
- It returns `-c core.fsmonitor=` and, for each driver name, `--config-env=filter.<name>.<key>=LIVE_WORK_NO_FILTER` for `clean`, `smudge`, `process` and `required`.
- It keeps the result for each directory in a hashtable whose keys compare by case.
- `--config-env` reads the last `=` as the end of the key. `-c` reads the first `=`, so a name that holds `=` keeps its filter under `-c`.
- `required` must be off too: with its commands empty, a required driver makes git status exit 128.
- `Invoke-LiveWorkGitRaw` sets `LIVE_WORK_NO_FILTER` empty for git. When `$script:LiveWorkNoFilter` is true, it adds the options to every call except the lookup itself (`-Plain`).
- `Invoke-LiveWorkGitRaw` runs the lookup before it computes the time left to the deadline.
- The hook sets `$script:LiveWorkNoFilter = $true`. The card removes `$script:LiveWorkGitConfig`.

## Self-check cases
- A helper `$marked` sets marker programs on one worktree through its worktree configuration.
- They are a `core.fsmonitor` program and four filter drivers: a clean filter, the empty name of `filter=`, the name `eq=x`, and a required process filter.
- Each program writes the same marker file. Each file a driver applies to keeps its size but not its time.
- The case of A1 asks about a clean worktree and then about the dirty wtA in one tool call. So a lookup in the wrong directory fails it.
- The case of A2 replaces the lookup with one that sleeps 2 s, sets a 1.5 s budget and expects the budget error.
- A helper `$slowAttr` sets a worktree's `core.attributesFile` to a file no one writes: a named pipe on Windows and a FIFO elsewhere.
- The hook's deadline case uses `$slowAttr` on wtS in place of the clean filter that sleeps 14 s.

## Planning measurements (2026-12-13, Windows, git 2.56.1)
- A plain git status ran four marker filters: a clean filter, the empty name, the name `eq=x` and a required process filter.
- With `--config-env` and the variable set empty, none ran and git exited 0. With `-c`, the filter named `eq=x` still ran.
- With `required` left on, git exited 128 with `clean filter 'proc' failed`. The same results held on Ubuntu (WSL, git 2.43.0).
- An empty `process` alone makes git skip the driver's `clean` and `smudge` commands.
- A git status that reads a file whose time changed waits on a named pipe or FIFO set as `core.attributesFile`. `rev-parse`, `config`, `ls-files` and `branch` do not.
- A filter that only a submodule's configuration defines still ran with these options (non-goal 2).

## Size estimate
A prototype on 46ec2052 changes 76 lines outside this card: 62 added and 14 deleted.
The budget of 95 is at least 1.25 times that count.

## DoD time
The DoD took 835 s here on a loaded machine: the self-check, then gates 1, 7 and 10 in 480 s.
`loopDod.timeoutMs` in `aidlc.config.json` is 2700000, so aidlc stops a DoD after 45 minutes.

## Mutants (hygiene)
Each mutant changes one statement in a copy of the candidate. The self-check must fail on the case shown.

| Mutant | Case that must fail |
|---|---|
| the hook does not set `$script:LiveWorkNoFilter` | A1 case; `hook: a repository's core.fsmonitor program does not run (dirty still asks)` |
| the options leave out `-c core.fsmonitor=` | both cases of the row above |
| `-c filter.<name>.<key>=` in place of `--config-env` | A1 case |
| `required` not cleared | A1 case |
| `process` not cleared | A1 case |
| the pattern needs a name of one character or more (`^filter\..+\.`) | A1 case |
| the configuration is read in the first directory the lookup saw | A1 case |
| `LIVE_WORK_NO_FILTER` is not set in git's environment | A1 case |
| the deadline case sets no slow attributes file on wtS | `hook: past the deadline the slow command and every later one are left unasked, and the ask found before it is printed` |
| the time left is measured before the lookup | A2 case |
| the cache is `@{}`, whose keys ignore case | A3 case |

`clean` not cleared and `smudge` not cleared are equivalent mutants, because an empty `process` already disables both.

## Selftest before merge
`CLAUDE.md:156` says that a targeted DoD does not replace the full selftest of Tier S acceptance. aidlc computes tier S for this card.
Run `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`, because it takes hours.
Start the run in the background and wait for its end.
If a gate fails, select that gate or its documented region with `-Only`.
Run the same selection on the candidate and the card's base commit in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only failures reproduced at the same check with matching diagnostic conditions; list any ignored timing or temporary-path differences.
Do not exempt an entire gate because one check already fails on base.
Record checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[LIVE-WORK-SELF-CHECK-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.

## Attempt evidence


Base `c95c7956`. RED commit `b99f0e53` (self-check part only). First code commit `1b69e396`.
R3 decision 1 repair commit `a5668699`: the lookup pattern also lists `required`, and the A1 case adds a driver that sets only `required`.
Windows 11, git 2.56.1, PowerShell 7, UTF-8 console. Logs: `_local/lanes/T0-LIVE-WORK-FILTERS-HOOK/` in the main checkout.

| Item | Proof | Result |
|---|---|---|
| A5 (RED) | `pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck` on `b99f0e53` | exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 3 of 176 cases failed`: the cases of A1 and A2 fail their assertions; the case of A3 throws, because `$script:LiveWorkNoFilterArgs` is not set on base |
| A5 (behavioural A3) | Mutant "the cache is `@{}`" below: the A3 case runs against a cache whose keys ignore case | exit 1, only the A3 case fails |
| R3 decision 1 F1 (RED) | `a5668699` with the pattern of `1b69e396` (`clean|smudge|process`), in a scratch copy | exit 1, only the A1 case fails: git status exits 128 on the driver that sets only `required`, so the hook leaves wtA unasked |
| A1-A4 | `dod_command` in the card worktree on `1b69e396` | exit 0 in 967 s: `[LIVE-WORK-SELF-CHECK-PASS] 176 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10`, `[DOD-PASS]`. `aidlc card attempt` reruns it on the final candidate |
| A6 | Header lines 8-11 of `.claude/hooks/guard-dirty-worktree.ps1` | reviewer verifies against the diff |
| A7 full run 1 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` in the card worktree on `1b69e396` | exit 1 in 1318 s, `selftest: FAIL`. Only shard 17post failed: `T37-CIGATE/DEADLINE: git-fetch-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24, merge=False)`. The other four shards print `failed=none`. Log `selftest-1.txt` |
| A7 full run 2 (the allowed rerun) | The same command on `1b69e396` | exit 0 in 1583 s, `selftest: PASS`; `T37-CIGATE/DEADLINE OK`. Log `selftest-2.txt` |
| A7 full run 3 | The same command on `a5668699` (same code as the candidate `b450a38e`) | exit 0 in 1923 s, `selftest: PASS`; every shard prints `failed=none`. Log `selftest-3.txt` |
| A7 17post, candidate | `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` in scratch clone `D:/k/lwfh-cand` on `b450a38e` | exit 1 in 883 s, `[GATE-RESULT] 17post FAIL 877.5s`, `[SELFTEST-ONLY-FAIL] gates=17post`. `T37-CIGATE/DEADLINE OK`. New failure: `T37-CIGATE/WORKFLOW-BINDING: wfid-final-drift: missing sentinel [CI-GATE-WORKFLOW-IDENTITY]`, thrown as `[CI-GATE-TIMEOUT] final checks: check_runs timeout/1` at fixture `task.ps1:1817`. Log `17post-cand.txt` |
| A7 17post, base | The same command in scratch clone `D:/k/lwfh-base` on base `c95c7956` | exit 0 in 1636 s, `[GATE-RESULT] 17post PASS 1621.7s`, `[SELFTEST-ONLY-PASS] gates=17post`; `T37-CIGATE/DEADLINE OK` and `T37-CIGATE/WORKFLOW-BINDING OK`. Log `17post-base.txt` |

Base comparison of gate 17post (owner 2026-12-14, session 462b5ede: "Compare, +3 h, 1 R3"):
- The two runs ran one after the other on the same host, 02:31Z and 02:46Z, each under the Gradle gate. Both clones have a local branch `T0-LIVE-WORK-FILTERS-HOOK`.
- `T37-CIGATE/DEADLINE` failed in full run 1 only. It does not reproduce on the candidate or on base.
- `T37-CIGATE/WORKFLOW-BINDING` failed on the candidate only. It does not reproduce on base, and it passed in full runs 2 and 3.
- Both failures are `[CI-GATE-TIMEOUT]` in a CI-gate fixture of `task.ps1 -Phase ship`. That phase does not load `scripts/live-work.ps1`; only `-Phase start` runs it, in `-TaskId` mode, which the card leaves unchanged.
- Ignored differences: run times (883 s against 1636 s) and the temporary fixture paths under `%TEMP%`.
- Unverified on the candidate run: the seven checks after the failure, `TD134-CIMANUAL`, `TD134-CIWFMISS`, `TD134-CIAPIFAIL`, `TD134-CIHEADMOVE`, `TD134-CIMATRIX` and the two gate 15t checks. Full run 1 also left the checks after `T37-CIGATE/DEADLINE` unverified.
- Result: neither failure meets the base-comparison conditions. Under Selftest before merge, the candidate failure stops the card for an owner ruling.

Owner ruling (delegated):
The owner delegated decisions on 2026-12-14 in session 462b5ede: "any decission disscuss with codex and go". Codex gpt-6-astra decided RULE-ACCEPT under that delegation. Ruling text, verbatim:

> Under the owner's delegation of 2026-12-14, session 462b5ede, and the card's "Selftest before merge" owner-ruling provision, I accept the recorded T37-CIGATE/DEADLINE failure on 1b69e396 and T37-CIGATE/WORKFLOW-BINDING failure on b450a38e as host-load fixture timeouts independent of this card's code. Neither failure reproduced on base; do not describe either as satisfying the matching-base conditions. Preserve both failures and all skipped checks as unverified in their respective runs. Retain full selftest run 3 on a5668699 as passing evidence for the unchanged candidate code. This ruling resolves only these two failures; A7, full Tier-S acceptance, DoD, CI and R3 requirements remain unchanged. Proceed with the card attempt, continue record and the owner-authorized R3 decision 3.

Codex's basis: the failing driver starts a separate `task.ps1 -Phase ship` process (`scripts/selftest.ps1:16138`). The only live-work call is in `start` (`scripts/task.ps1:1043`), and filter suppression is off by default (`scripts/live-work.ps1:47`). The deadline failure ran out of budget before the injected hang (`selftest-1.txt:1177`). Workflow binding timed out before final identity validation (`scripts/task.ps1:1817`, `:1824`). Full run 3 passed both checks (`selftest-3.txt:1177`, `:1220`).

Mutants: one exact replacement per copy, in scratch copies outside the repository, each run with `live-work.ps1 -SelfCheck`.
Rows marked r2 ran on `a5668699`; the unchanged copy of `a5668699` passed, `[LIVE-WORK-SELF-CHECK-PASS] 176 cases`, exit 0.
The other rows ran on `1b69e396`, whose unchanged copy also passed. The repair changes only the lookup pattern and the fixture of the A1 case, so the text each of those mutants replaces is the same.

| Mutant | Result |
|---|---|
| the hook does not set `$script:LiveWorkNoFilter` | exit 1, 2 failed: the A1 case and the core.fsmonitor case |
| the options leave out `-c core.fsmonitor=` | exit 1, 2 failed: the A1 case and the core.fsmonitor case |
| `-c filter.<name>.<key>=` in place of `--config-env` | exit 1, the A1 case |
| `required` not cleared | exit 1, the A1 case |
| `process` not cleared | exit 1, the A1 case |
| r2: the pattern needs a name of one character or more | exit 1, the A1 case |
| r2: the pattern does not list `required` | exit 1, the A1 case |
| the configuration is read in the first directory the lookup saw | exit 1, the A1 case |
| `LIVE_WORK_NO_FILTER` is not set in git's environment | exit 1, 69 failed, the A1 case among them: the machine's git configuration defines `filter.lfs`, so git refuses the unset variable on every call |
| the deadline case sets no slow attributes file on wtS | exit 1, the deadline case |
| the time left is measured before the lookup | exit 1, the A2 case |
| the cache is `@{}`, whose keys ignore case | exit 1, the A3 case |
| `clean` not cleared (equivalent) | exit 0, 176 cases pass |
| `smudge` not cleared (equivalent) | exit 0, 176 cases pass |

Guard sweep: each guard the change adds and its loosened form is a row above.
`equivalent:` `clean` and `smudge` not cleared, because an empty `process` already makes git skip both commands (Planning measurements).

Diff: 74 lines outside this card, 61 added and 13 deleted, inside the budget of 95.

## PR summary

### What
The dirty-worktree hook turns core.fsmonitor and each configured filter driver off for every git call it makes.

### Why / Intent
A git status runs a repository's clean and process filters, so the hook ran them by checking a worktree.

### How / Behaviour
`Get-LiveWorkNoFilterArgs` lists the filter drivers of git's configuration in the checked directory.
It sets each driver's commands empty and `required` off through `--config-env`, and sets `core.fsmonitor` off.
The lookup's time counts against the hook's deadline. The deadline case now waits on an attributes file no one writes.

### System impact
Only the hook changes behaviour. The probe's modes do not set the new switch.
A worktree whose required filter fails made git status exit 128, so the hook left it unasked. The hook now asks about it.
A file whose time changed counts as uncommitted when only its clean filter makes it match the commit.

### Security
The hook runs fewer programs that a repository configures. A submodule's own filter drivers still run.

### Tests and review
Three new self-check cases and a rewritten deadline case. The full local selftest runs on the candidate before merge, and R3 reviews the diff.

### Risk
Low. Each checked directory costs one more git process, `git config --get-regexp`, within the 10 s deadline.
The FIFO branch of `$slowAttr` ran only in a WSL experiment. Nothing runs the self-check on Linux today.

### Ownership
The aidlc loop delivers this card.

### Docs
The hook's header comment states the change. No other document describes the hook's filter behaviour.
