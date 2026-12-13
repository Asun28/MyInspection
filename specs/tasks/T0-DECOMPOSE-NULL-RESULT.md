---
id: T0-DECOMPOSE-NULL-RESULT
title: decompose-cards.mjs returns an empty card set marked decompose_skipped when the Decompose agent returns null
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - .claude/workflows/decompose-cards.mjs
  - scripts/selftest.ps1
  - docs/PLAN-FORGE.md
  - specs/tasks/T0-DECOMPOSE-NULL-RESULT.md
requirements:
  - R1. IF the Decompose agent returns null, THEN decompose-cards.mjs shall return without throwing, request no Card-Audit agent, log one line that names `decompose_skipped`, and return the eight values of the section Null return.
  - R2. WHEN every agent returns a result, decompose-cards.mjs shall request one Decompose agent and one Card-Audit agent per `LENSES` entry, return the seven existing keys unchanged, and return `decompose_skipped` false.
  - R3. The file docs/PLAN-FORGE.md shall state that a Decompose agent without a result gives an empty card set, `decompose_skipped` true and no card audit.
forbid:
  - A change to any prompt text in decompose-cards.mjs, to the LENSES set, to the schemas or to the cardaudit labels
  - Loosening, removing or renumbering an existing selftest sub-gate or one of its checks, or a change to plan-forge.mjs
  - A path that reads a null Decompose result as a clean result
non_goals:
  - "A Card-Audit agent that returns null, the field skipped_audits and its HIGH issue: card T0-DECOMPOSE-SKIPPED-AUDITS"
  - "The same guards in scout-options.mjs"
  - "A retry of a null agent, or a verdict field in decompose-cards.mjs"
  - "Any other change to the text of docs/PLAN-FORGE.md"
acceptance:
  - "A1 [R1] Sub-gate 1j runs decompose-cards.mjs under stub agent, parallel and log with a null Decompose result, and finds each part of R1 (dod)."
  - "A2 [R2] Sub-gate 1j runs decompose-cards.mjs with every stub agent answering, reads the LENSES length from the file, and finds each part of R2 (dod)."
  - "A3 [R1][R2] Sub-gate 1j collects every failed check before it reports, and prints [DECOMPOSE-NULL-GUARD-OK] only when every check holds (dod)."
  - "A4 [R1][R2] selftest -Only 14 -IncludeMeta exits 0 on the candidate. 14m reports the label 1j inside a floor and a ceiling equal to the measured count. The run is in Attempt evidence."
  - "A5 [R1] With node hidden from PATH, selftest -Only 1 exits 0 and prints the 1j skip line. The 8.2j row node@1 lists that line, and `$esExpectFloor` equals the measured Expect total. The run is in Attempt evidence."
  - "A6 [R3] docs/PLAN-FORGE.md makes the statement of R3 in the decompose-cards section (reviewer-verified against the diff)."
  - "A7 [R1][R2] RED first: with the selftest.ps1 change made and decompose-cards.mjs as on base, the DoD exits 1. 1j reports the thrown null result. The exit code and the 1j lines are in Attempt evidence."
  - "A8 [R1][R2] Each mutant of the section Mutants, applied alone to the candidate, makes the DoD exit 1 with the 1j check it names. The unchanged candidate exits 0. The runs are in Attempt evidence."
  - "A9 [R1][R2] The full local selftest passes on the candidate commit, as the section Selftest before merge states. Attempt evidence records the commit, the command and the result line."
dod_command: node -e "const cp=require('child_process'),fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const r=cp.spawnSync('pwsh',['-NoProfile','-File','scripts/selftest.ps1','-Only','1'],{encoding:'utf8',maxBuffer:1<<28});const o=(r.stdout||'')+(r.stderr||'');if(r.status!==0){console.log(o.slice(-3000));f('selftest -Only 1 exit '+r.status)}if(!o.includes('[DECOMPOSE-NULL-GUARD-OK]'))f('sub-gate 1j did not print [DECOMPOSE-NULL-GUARD-OK]');if(!fs.readFileSync('docs/PLAN-FORGE.md','utf8').includes('decompose_skipped'))f('docs/PLAN-FORGE.md does not name decompose_skipped');console.log('[DOD-PASS] selftest gate 1 passes with sub-gate 1j; docs/PLAN-FORGE.md names decompose_skipped')"
dod_exit: 0
dod_assert: selftest -Only 1 exits 0, its output holds [DECOMPOSE-NULL-GUARD-OK], and docs/PLAN-FORGE.md names decompose_skipped; the DoD then prints [DOD-PASS]. On base 1j does not exist, so the DoD exits 1 with [DOD-FAIL] sub-gate 1j did not print [DECOMPOSE-NULL-GUARD-OK].
review_gate: codex {verdict:pass}
budget: 140
tdd: true
hygiene: R4 guard sweep, one mutant at a time on the candidate, as the section Mutants lists; each must make the DoD exit 1 with the 1j check it names, and the unchanged candidate must exit 0.
doc_sync: None after merge.
---

# T0-DECOMPOSE-NULL-RESULT

## Deliverable
decompose-cards.mjs no longer throws when the Decompose agent returns null.
It returns the usual keys with empty values and `decompose_skipped: true`, and it requests no Card-Audit agent.
A run where every agent answers keeps its values and adds `decompose_skipped: false`.
Selftest sub-gate 1j runs the workflow both ways.

## Why
This card supersedes part 1 of the legacy card `T0-DECOMPOSE-NULL-GUARDS` (registered 2026-09-25, budget 250).
The owner chose to split that card on 2026-12-13, after a read-only Codex triage (gpt-6-astra).
Part 2, the missing card-audit angle, is card `T0-DECOMPOSE-SKIPPED-AUDITS`, which depends on this card.
`agent()` returns null for an agent that was skipped or refused, or that ended without structured output.
decompose-cards.mjs reads `decomp.cards` straight after the Decompose call, so one such result throws and loses the whole run.
Sub-gate 1a guards the same pattern in plan-forge.mjs (TD52); nothing guards it in decompose-cards.mjs.
The legacy card waited for `T0-PLAN-FORGE-FOLLOWUP`, which is merged (PR 378), so this card has no open dependency.

## Facts read on 46ec2052 (2026-12-13)
- `.claude/workflows/decompose-cards.mjs:123-129` calls the Decompose agent. Line 130 reads `decomp.cards`, `decomp.freeze_point` and `decomp.topo_valid` with no null check.
- Line 146 puts `JSON.stringify(decomp)` into each Card-Audit prompt. Lines 158-166 return `decomp.cards`, `decomp.freeze_point`, `decomp.topo_valid` and `decomp.parallel_window`.
- `LENSES` (lines 132-138) has 5 entries. The Card-Audit labels are `cardaudit1` to `cardaudit5` (line 148).
- Callers: `.claude/skills/frontend-flow/SKILL.md:35`, `CLAUDE.md:92` and `:142`, and the ready-to-decompose log line at `.claude/workflows/plan-forge.mjs:386`.
- `scripts/selftest.ps1:1395-1651` is sub-gate 1i. It runs plan-forge.mjs as an AsyncFunction under stub agent, parallel and pipeline. Sub-gate id 1j is unused.
- `scripts/selftest.ps1:8264` sets `$subGateDeclFloor = 151`, and line 8291 sets `$subGateDeclCeil = 151`. Sub-gate 14m reads both, and only under `-IncludeMeta`.
- `scripts/selftest.ps1:546-550` is the 8.2j row node@1 with 3 skip lines. Line 3927 sets `$esExpectFloor = 22`, the total over all rows. Sub-gate 8.2j runs only under `-IncludeMeta`.
- On base, `selftest.ps1 -Only 1` passed in 250 s and `-Only 14 -IncludeMeta` in 564 s, on a machine at full load from other work.

## Null return
| Key | Value |
|---|---|
| `cards` | `[]` |
| `freeze_point` | `null` |
| `topo_valid` | `false` |
| `parallel_window` | `null` |
| `audit_issues` | `[]` |
| `fatal_count` | `0` |
| `high_count` | `0` |
| `decompose_skipped` | `true` |

## What changes
| File | Change |
|---|---|
| `.claude/workflows/decompose-cards.mjs` | A null check after the Decompose call logs a line that names `decompose_skipped` and returns the Null return. The normal return adds `decompose_skipped: false`. No prompt text changes. |
| `scripts/selftest.ps1` | New sub-gate 1j after 1i, with skip lines in the form of 1i. The header list and the gate-map row for `.claude/workflows/*.mjs` name 1j. The 14m floor and ceiling rise from 151 to 152. The 8.2j row node@1 lists the 1j skip line, and `$esExpectFloor` rises from 22 to 23. |
| `docs/PLAN-FORGE.md` | One line in the decompose-cards section states R3. |

Sub-gate 1j stubs `agent`, `parallel` and `log`, as 1i does for plan-forge.mjs.
The stub Decompose agent returns one card. Each stub Card-Audit agent returns one issue, with FATAL, HIGH and MEDIUM in turn.
The harness derives the expected normal return from its own stubs, so the check does not copy the arithmetic of the workflow.
On base, the normal run of 1j already matches that expectation in every key but `decompose_skipped`.
The commit that raises the 14m ceiling states the reason, as the `[SUBGATE-CEILING]` failure text asks: 1j judges another workflow than 1i.
Card `T0-DECOMPOSE-SKIPPED-AUDITS` adds its checks to 1j and adds no sub-gate label.

## Mutants (hygiene)
Each mutant changes one statement of the candidate's decompose-cards.mjs. The DoD must exit 1 with the 1j check shown.

| Mutant | Expected 1j check |
|---|---|
| The null check never fires (`if (false)`) | `[nullDecomp] the workflow threw` |
| The null path calls one Card-Audit agent before it returns | `[null-decompose] requested 1 Card-Audit agent(s), expected 0` |
| The null path returns `decompose_skipped: false` | `[null-decompose] decompose_skipped is false, expected true` |
| The log line of the null path is removed | `[null-decompose] no log line names decompose_skipped` |
| The normal return omits `decompose_skipped` | `[normal] decompose_skipped is <omitted>, expected false` |

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges, besides the DoD and R3.
Run `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree on the candidate commit, with the PowerShell tool (lesson L17).
The run is not part of `dod_command`: aidlc stops a DoD after 9 minutes, and gate 15 alone takes more than 537 seconds.
Start the run in the background and wait for its end.
The run passes when it ends with `selftest: PASS`.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base commit, in separate scratch checkouts.
That comparison is diagnosis only. A failure that the base commit also shows does not pass this card: report it to the owner and stop.
The full run skips sub-gates 14m and 8.2j, which run only under `-IncludeMeta`. A4 and A5 cover them.

## Size estimate
A prototype on 46ec2052 changes 112 lines: 7 in decompose-cards.mjs (7, 0), 104 in selftest.ps1 (100, 4) and 1 in PLAN-FORGE.md (1, 0).
Sub-gate 1j is 90 of the 100 added selftest.ps1 lines.
The budget of 140 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] selftest gate 1 passes with sub-gate 1j; docs/PLAN-FORGE.md names decompose_skipped`

## PR summary

### What
decompose-cards.mjs no longer throws when the Decompose agent returns null.
It returns empty values with `decompose_skipped: true` and requests no card audit.
Selftest sub-gate 1j runs the workflow with a null result and with full results.

### Why / Intent
`agent()` returns null for a skipped or refused agent, or one without structured output.
The workflow read `decomp.cards` at once, so one null result lost the whole run.

### How / Behaviour
A null check after the Decompose call logs a line that names `decompose_skipped`.
Then it returns the eight keys of the Null return table.
A run where every agent answers keeps its values and adds `decompose_skipped: false`.

### System impact
Only the planning workflow and the selftest change.
The 14m sub-gate floor and ceiling rise from 151 to 152, and the 8.2j Expect floor rises from 22 to 23.

### Security
No secrets, network calls or permissions change.

### Tests and review
Sub-gate 1j stubs `agent`, `parallel` and `log` and checks both runs.
RED, the DoD, five mutants, 14m, 8.2j and a full selftest are in Attempt evidence.
R3 runs through `aidlc review r3`.

### Risk
Low. A caller that reads `cards` sees an empty array instead of a thrown error.

### Ownership
Card T0-DECOMPOSE-NULL-RESULT. Card T0-DECOMPOSE-SKIPPED-AUDITS extends sub-gate 1j next.

### Docs
docs/PLAN-FORGE.md gets one line in the decompose-cards section.

## Attempt evidence

Base f22740f0. RED commit 133103e8 (selftest.ps1 only). GREEN commit 35659733 (decompose-cards.mjs and PLAN-FORGE.md).
Later commits change only this card file. Diff outside the card file: 112 lines (decompose-cards.mjs 7+0, selftest.ps1 100+4, PLAN-FORGE.md 1+0), budget 140.
Each DoD run went through the platform shell, as aidlc runs it. Receipts are under `_local/lanes/T0-DECOMPOSE-NULL-RESULT/` in the main checkout (gitignored).

| Item | Proof | Result |
|---|---|---|
| A1 | DoD on 35659733, sub-gate 1j null run | exit 0, 306.7 s, `[DOD-PASS] selftest gate 1 passes with sub-gate 1j; docs/PLAN-FORGE.md names decompose_skipped` (green.txt) |
| A2 | Same DoD run, sub-gate 1j normal run with LENSES length read from the file | exit 0 (green.txt); mutant M5 shows the normal-run check is live |
| A3 | RED run: 1j printed 11 failed checks in one run, then no `[DECOMPOSE-NULL-GUARD-OK]` | 11 `1j decompose-null:` lines before the gate verdict (red.txt) |
| A4 | `selftest.ps1 -Only 14 -IncludeMeta` on 35659733 | exit 0, 415.9 s, `14m sub-gate labels OK (121 column-0 + 31 gate-17 indented seed = 152 declarations ... 152 distinct labels inside 152..152)`. The prototype base run had 120 + 31 = 151; the one added column-0 declaration is `Step '1j/17 ...'` (meta14.txt) |
| A5 | `selftest.ps1 -Only 1` with node hidden from PATH on 35659733, then the 8.2j static arms by `check-82j.ps1` | node hidden True, exit 0, 240.7 s, `1j skipped (node not installed - normal offline, same as 1i).`, all 4 node@1 lines found, `[SELFTEST-ONLY-PASS] gates=1`; `Expect total over exercised rows: 23; esExpectFloor in the file: 23`, `8.2j-STATIC-OK` (meta82j.txt, check82j.txt) |
| A6 | docs/PLAN-FORGE.md decompose-cards section, new line: a Decompose agent without a result gives an empty card set and `decompose_skipped: true`, and no card audit runs | reviewer-verified against the diff |
| A7 | DoD on 133103e8 (selftest.ps1 change, decompose-cards.mjs as on base) | exit 1, 168.9 s, `1j decompose-null: [nullDecomp] the workflow threw: Cannot read properties of null (reading 'cards')`, then 9 `[null-decompose]` lines and `[normal] decompose_skipped is <omitted>, expected false`; no other gate-1 warning; `[DOD-FAIL] selftest -Only 1 exit 1` (red.txt) |
| A8 | mutants.mjs on 35659733: one mutant at a time, DoD through the platform shell, file restored by SHA-256 2432aafb... after each | 5 of 5 killed, each DoD exit 1 with its named check (mutants.txt; table below) |
| A9 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 356597339bc4756844edc0a4f4282d443652e305, a clean scratch worktree, launched with a UTF-8 console (L17) | exit 0, 1687.1 s, `[SELFTEST-PARALLEL] 5 分片退出码全 0`, last line `selftest: PASS` (full1.txt). One earlier start from a Bash-launched pwsh without the UTF-8 console was stopped by pid after about 8 minutes and recorded nothing |

Guard sweep (R4, section Mutants):

| Guard | Loosened form | 1j check that failed |
|---|---|---|
| `if (!decomp)` null check | M1 `if (false)` | `[nullDecomp] the workflow threw: Cannot read properties of null (reading 'cards')` |
| null path requests no Card-Audit | M2 one Card-Audit call before the return | `[null-decompose] requested 1 Card-Audit agent(s), expected 0` |
| null path `decompose_skipped: true` | M3 `decompose_skipped: false` | `[null-decompose] decompose_skipped is false, expected true` |
| null path log line | M4 line removed | `[null-decompose] no log line names decompose_skipped` |
| normal return `decompose_skipped: false` | M5 key removed | `[normal] decompose_skipped is <omitted>, expected false` |
