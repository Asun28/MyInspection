---
id: T0-DECOMPOSE-SKIPPED-AUDITS
title: decompose-cards.mjs lists a Card-Audit agent that returns null in skipped_audits and counts one HIGH issue for it
status: merged
depends_on: [T0-DECOMPOSE-NULL-RESULT]
parallelizable_with: []
allow_paths:
  - .claude/workflows/decompose-cards.mjs
  - scripts/selftest.ps1
  - docs/PLAN-FORGE.md
  - specs/tasks/T0-DECOMPOSE-SKIPPED-AUDITS.md
requirements:
  - R1. IF a Card-Audit agent returns null, THEN decompose-cards.mjs shall list its label `cardaudit<N>` in `skipped_audits` and name the label in one log line.
  - R2. IF a Card-Audit agent returns null, THEN decompose-cards.mjs shall add one HIGH issue whose `lens` is its label, whose `problem` says the angle was not audited, whose `fix` asks to re-run decompose-cards, and count it in `high_count`.
  - R3. decompose-cards.mjs shall return `skipped_audits` on every return path, as `[]` when no Card-Audit agent returned null, and `decompose_skipped` false whenever the Decompose agent returned a result.
  - R4. The file docs/PLAN-FORGE.md shall state that a Card-Audit agent without a result is listed in `skipped_audits` and counted as one HIGH issue, and that its angle does not read as clean.
forbid:
  - A change to any prompt text in decompose-cards.mjs, to the LENSES set, to the schemas or to the cardaudit labels
  - Loosening, removing or renumbering an existing selftest sub-gate or one of its checks, or a change to plan-forge.mjs
  - A path that reads a null Card-Audit result as an angle that found nothing
non_goals:
  - "The same guards in scout-options.mjs"
  - "A retry of a null agent, or a verdict field in decompose-cards.mjs"
  - "A new sub-gate label or a new Step header: the checks join sub-gate 1j"
  - "Any other change to the text of docs/PLAN-FORGE.md"
acceptance:
  - "A1 [R1] Sub-gate 1j runs decompose-cards.mjs with stub cardaudit3 returning null. It finds skipped_audits holding only cardaudit3, and a log line that names skipped_audits and cardaudit3 (dod)."
  - "A2 [R2] In that run, 1j finds exactly one issue with lens cardaudit3. It is HIGH, has a problem text, and its fix names decompose-cards and cardaudit3 (dod)."
  - "A3 [R2] In that run, 1j finds one issue per LENSES entry, and fatal_count and high_count equal the FATAL and HIGH issues in audit_issues (dod)."
  - "A4 [R3] 1j finds skipped_audits [] in the null-Decompose run and in the run where every agent answers, with their other values unchanged. The null-audit run returns decompose_skipped false (dod)."
  - "A5 [R1][R2][R3] Sub-gate 1j prints [DECOMPOSE-SKIPPED-AUDITS-OK] only when every 1j check holds (dod)."
  - "A6 [R4] docs/PLAN-FORGE.md makes the statement of R4 in the decompose-cards section (reviewer-verified against the diff)."
  - "A7 [R1][R2][R3] RED first: with the selftest.ps1 change made and decompose-cards.mjs as T0-DECOMPOSE-NULL-RESULT leaves it, the DoD exits 1. 1j names the failed checks. The exit code and the 1j lines are in Attempt evidence."
  - "A8 [R1][R2][R3] Each mutant of the section Mutants, applied alone to the candidate, makes the DoD exit 1 with the 1j check it names. The unchanged candidate exits 0. The runs are in Attempt evidence."
  - "A9 [R1][R2][R3] The full local selftest passes on the candidate commit, as the section Selftest before merge states. Attempt evidence records the commit, the command and the result line."
dod_command: node -e "const cp=require('child_process'),fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const r=cp.spawnSync('pwsh',['-NoProfile','-File','scripts/selftest.ps1','-Only','1'],{encoding:'utf8',maxBuffer:1<<28});const o=(r.stdout||'')+(r.stderr||'');if(r.status!==0){console.log(o.slice(-3000));f('selftest -Only 1 exit '+r.status)}if(!o.includes('[DECOMPOSE-SKIPPED-AUDITS-OK]'))f('sub-gate 1j did not print [DECOMPOSE-SKIPPED-AUDITS-OK]');if(!fs.readFileSync('docs/PLAN-FORGE.md','utf8').includes('skipped_audits'))f('docs/PLAN-FORGE.md does not name skipped_audits');console.log('[DOD-PASS] selftest gate 1 passes with the skipped_audits checks of sub-gate 1j; docs/PLAN-FORGE.md names skipped_audits')"
dod_exit: 0
dod_assert: selftest -Only 1 exits 0, its output holds [DECOMPOSE-SKIPPED-AUDITS-OK], and docs/PLAN-FORGE.md names skipped_audits; the DoD then prints [DOD-PASS]. On the base that T0-DECOMPOSE-NULL-RESULT leaves, the DoD exits 1 with [DOD-FAIL] sub-gate 1j did not print [DECOMPOSE-SKIPPED-AUDITS-OK].
review_gate: codex {verdict:pass}
budget: 75
tdd: true
hygiene: R4 guard sweep, one mutant at a time on the candidate, as the section Mutants lists; each must make the DoD exit 1 with the 1j check it names, and the unchanged candidate must exit 0.
doc_sync: None after merge.
---

# T0-DECOMPOSE-SKIPPED-AUDITS

## Deliverable
decompose-cards.mjs reports a Card-Audit agent that returns null instead of dropping it.
The return lists its label in `skipped_audits`, carries one HIGH issue for it and counts that issue in `high_count`.
Every return path carries `skipped_audits`.
Selftest sub-gate 1j gains the checks.

## Why
This card supersedes part 2 of the legacy card `T0-DECOMPOSE-NULL-GUARDS` (registered 2026-09-25, budget 250).
The owner chose to split that card on 2026-12-13, after a read-only Codex triage (gpt-6-astra).
Part 1 is card `T0-DECOMPOSE-NULL-RESULT`. This card depends on it, because it extends sub-gate 1j and both returns that card writes.
`audits.filter(Boolean)` drops a null Card-Audit result before the issues are counted.
A missing angle then reads as an angle that found nothing, and `fatal_count` and `high_count` can be lower than they should be.
`T0-OPUS55-PROMPT-FIT` (PR 334) fixed the same fail-open for the plan-forge lenses with `skipped_lenses` and one HIGH correction per missing lens.

## Facts read on 46ec2052 (2026-12-13)
- `.claude/workflows/decompose-cards.mjs:140-151` requests one Card-Audit agent per `LENSES` entry, labelled `cardaudit1` to `cardaudit5`.
- Line 153 drops null results with `audits.filter(Boolean)`. Lines 154-155 count FATAL and HIGH over the results that are left.
- Lines 158-166, the only return on base, have no field that names a missing angle.
- `.claude/workflows/plan-forge.mjs:323-324` derives `skipped_lenses`, and lines 365-374 add one HIGH correction per missing lens.
- Sub-gate 1i checks `skipped_lenses` on every plan-forge return (`scripts/selftest.ps1:1638-1645`).
- These line numbers are on base. Card `T0-DECOMPOSE-NULL-RESULT` adds 6 lines above line 140 and adds sub-gate 1j.

## What changes
| File | Change |
|---|---|
| `.claude/workflows/decompose-cards.mjs` | `skippedAudits` holds the label of each null Card-Audit result. One log line names `skipped_audits` and the labels. Each label adds one HIGH issue before the counts, with a `fix` that asks to re-run decompose-cards for that label. Both returns carry `skipped_audits`. No prompt text changes. |
| `scripts/selftest.ps1` | Sub-gate 1j adds a run where stub `cardaudit3` returns null, with the checks of A1 to A4. It adds `skipped_audits` to the keys it checks and prints `[DECOMPOSE-SKIPPED-AUDITS-OK]` on its pass line. The header list and the 1j comment describe the run. |
| `docs/PLAN-FORGE.md` | One line in the decompose-cards section states R4. |

The issue for a missing angle has `card: '(all)'`, because the angle audited no card.
The stub issue of `cardaudit3` is MEDIUM, so the HIGH issue for the missing angle raises `high_count` from 2 to 3.
The card adds no sub-gate label and no Step header, so sub-gate 14m reads the same 152 declarations.

## Mutants (hygiene)
Each mutant changes one statement of the candidate's decompose-cards.mjs. The DoD must exit 1 with the 1j check shown.

| Mutant | Expected 1j check |
|---|---|
| No HIGH issue is added for a missing angle | `[null-audit] the return carries 0 HIGH issue(s) whose lens is cardaudit3, expected 1` |
| `high` leaves out the issue of a missing angle | `[null-audit] high_count is 2, expected 3` |
| `skippedAudits` is always `[]` | `[null-audit] skipped_audits is [], expected ["cardaudit3"]` |
| The log line for missing angles is removed | `[null-audit] no log line names skipped_audits and cardaudit3` |
| The normal return omits `skipped_audits` | `[normal] skipped_audits is <omitted>, expected []` |
| The null-Decompose return omits `skipped_audits` | `[null-decompose] skipped_audits is <omitted>, expected []` |
| The `fix` of a missing angle no longer names decompose-cards | `[null-audit] the HIGH issue of cardaudit3 lacks a problem text, or its fix does not ask for a re-run of decompose-cards` |
| The normal return gives `decompose_skipped: skippedAudits.length > 0` | `[null-audit] decompose_skipped is true, expected false` |

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges, besides the DoD and R3.
Run `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree on the candidate commit, with the PowerShell tool (lesson L17).
The run is not part of `dod_command`: aidlc stops a DoD after 9 minutes, and gate 15 alone takes more than 537 seconds.
Start the run in the background and wait for its end.
The run passes when it ends with `selftest: PASS`.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base commit, in separate scratch checkouts.
That comparison is diagnosis only. A failure that the base commit also shows does not pass this card: report it to the owner and stop.

## Size estimate
A prototype on top of the T0-DECOMPOSE-NULL-RESULT prototype changes 57 lines: 14 in decompose-cards.mjs (12, 2), 42 in selftest.ps1 (35, 7) and 1 in PLAN-FORGE.md (1, 0).
The budget of 75 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] selftest gate 1 passes with the skipped_audits checks of sub-gate 1j; docs/PLAN-FORGE.md names skipped_audits`

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1 | DoD, 1j null-audit run: `skipped_audits` is `["cardaudit3"]`; log line names `skipped_audits` and `cardaudit3` | pass on candidate; M3, M4 fail it |
| A2 | DoD, 1j null-audit run: exactly one `cardaudit3` issue, HIGH, problem text, fix names decompose-cards and cardaudit3 | pass on candidate; M1, M7 fail it |
| A3 | DoD, 1j null-audit run: 5 issues (one per LENSES entry); `fatal_count` and `high_count` equal the counts in `audit_issues` | pass; M1 (4 issues), M2 (`high_count is 2, expected 3`) fail it |
| A4 | DoD, 1j normal and null-Decompose runs: `skipped_audits` `[]`, other keys unchanged; null-audit `decompose_skipped` false | pass; M5, M6, M8 fail it |
| A5 | DoD: `[DECOMPOSE-SKIPPED-AUDITS-OK]` is on the 1j pass line, printed only when `$f1j` is empty | pass |
| A6 | `docs/PLAN-FORGE.md` decompose-cards section, one new line | reviewer-verified |
| A7 | RED commit f3605640 (selftest.ps1 only): DoD exit 1, `[DOD-FAIL] selftest -Only 1 exit 1` | see RED below |
| A8 | Mutant runs below | 8 of 8 exit 1 with the named check; candidate exit 0 |
| A9 | Full selftest on the candidate commit | see Full selftest below |

### RED (A7)
Commit f3605640, decompose-cards.mjs as T0-DECOMPOSE-NULL-RESULT leaves it. DoD exit 1. 1j lines:
- `[null-decompose] skipped_audits is <omitted>, expected [].`
- `[normal] skipped_audits is <omitted>, expected [].`
- `[null-audit] skipped_audits is <omitted>, expected ["cardaudit3"].`
- `[null-audit] no log line names skipped_audits and cardaudit3.`
- `[null-audit] the return carries 0 HIGH issue(s) whose lens is cardaudit3, expected 1.`
- `[null-audit] the return carries 4 issue(s), expected 5 (one per LENSES entry).`
- `[DOD-FAIL] selftest -Only 1 exit 1`

### Mutants (A8, guard sweep)
Each mutant applied alone to the candidate decompose-cards.mjs, then the DoD.
| Mutant | Exit | 1j check |
|---|---|---|
| unchanged candidate | 0 | `[DOD-PASS]` |
| M1 no HIGH issue for a missing angle | 1 | `[null-audit] the return carries 0 HIGH issue(s) whose lens is cardaudit3, expected 1.` |
| M2 `high` leaves out the missing-angle issue | 1 | `[null-audit] high_count is 2, expected 3.` |
| M3 `skippedAudits` always `[]` | 1 | `[null-audit] skipped_audits is [], expected ["cardaudit3"].` |
| M4 log line removed | 1 | `[null-audit] no log line names skipped_audits and cardaudit3.` |
| M5 normal return omits `skipped_audits` | 1 | `[normal] skipped_audits is <omitted>, expected [].` |
| M6 null-Decompose return omits `skipped_audits` | 1 | `[null-decompose] skipped_audits is <omitted>, expected [].` |
| M7 fix does not name decompose-cards | 1 | `[null-audit] the HIGH issue of cardaudit3 lacks a problem text, or its fix does not ask for a re-run of decompose-cards for cardaudit3.` |
| M8 `decompose_skipped: skippedAudits.length > 0` | 1 | `[null-audit] decompose_skipped is true, expected false.` |

### R3 decision 1 repair
R3 decision 1 blocked: A3 checked only the issue total. Sub-gate 1j now checks one issue per cardaudit<N> label in the null-audit run. Mutant M9 (cardaudit4 issue relabelled cardaudit1 when an audit is missing) exits 1 with `[null-audit] the return carries 2 issue(s) whose lens is cardaudit1, expected 1 (one per LENSES entry).` The candidate exits 0. M1-M8 ran before this repair; the repair only adds a check, so each still fails.

### Full selftest (A9)
Commit b1eea633, after the R3 decision 1 repair. Later commits change only this card file. Command: `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree. Exit 0. Result lines: `[GATE-RESULT-SUMMARY] failed=none ran=17 wall=2980.1s` and `selftest: PASS`. An earlier run on c375bd68, before the repair, also passed; it does not prove A9 for this candidate.

## PR summary

### What
decompose-cards.mjs lists each Card-Audit agent that returns null in `skipped_audits`. It adds one HIGH issue for each such agent.

### Why / Intent
Before this change, `audits.filter(Boolean)` dropped a null audit. A missing angle then read as an angle that found nothing.

### How / Behaviour
The workflow derives the labels of null audits and logs them. Each label adds one HIGH issue with card `(all)`. Both returns carry `skipped_audits`.

### System impact
Only the decompose-cards workflow return changes. It gains one key. Prompts, LENSES, schemas and labels do not change.

### Security
Not applicable. The change adds no input, secret or network call.

### Tests and review
Selftest sub-gate 1j adds a run where stub cardaudit3 returns null. RED, eight mutants and the DoD are in Attempt evidence. Codex R3 reviews the candidate.

### Risk
Low. A caller that reads `high_count` can see a higher count when an audit is missing. That is the intended result.

### Ownership
The planning workflow layer owns this change.

### Docs
docs/PLAN-FORGE.md gains one line in the decompose-cards section.
