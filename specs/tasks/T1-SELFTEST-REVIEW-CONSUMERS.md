---
id: T1-SELFTEST-REVIEW-CONSUMERS
title: Selftest checks the legacy reviewer keys against the review.ps1 help and the R3 route of CLAUDE.md against formalReview
status: todo
depends_on:
  - T1-SELFTEST-DOC-SEMANTICS
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - specs/tasks/T1-SELFTEST-REVIEW-CONSUMERS.md
requirements:
  - R1. Gate 17z shall require the .PARAMETER Model entry of the scripts/review.ps1 help to name ReviewModel and its .PARAMETER Effort entry to name ReviewEffort, and shall not require CLAUDE.md to name either key.
  - R2. IF aidlc.config.json has no formalReview, or its command pins no model after -m, or its fallback.command pins no model after --model, THEN sub-gate 14r shall fail.
  - R3. IF formalReview.command or formalReview.fallback.command passes no {effort}, THEN sub-gate 14r shall fail.
  - R4. Sub-gate 14r shall require one CLAUDE.md block to hold aidlc review r3, formalReview, the pinned model and then the fallback model, in that order, whatever whitespace stands between them.
  - R5. Sub-gate 14r shall require one CLAUDE.md block to hold `formalReview.effort` and then (default `<effort>`), where <effort> is formalReview.effort.default.
  - R6. Sub-gate 14r shall fail a fixture case whose edit leaves its input unchanged, whose failure count differs from the expected count, or whose failures lack the text the case names.
  - R7. IF gate 17z no longer calls the key check on the text of scripts/review.ps1, THEN sub-gate 14r shall fail.
forbid:
  - A change to aidlc.config.json, CLAUDE.md, scripts/review.ps1 or scripts/_config.ps1
  - A change to the R3 model, effort, fallback or dispatch policy
  - A removed 17z assertion other than the CLAUDE.md key check that R1 replaces
  - A network call, or a write outside a temporary directory
non_goals:
  - "Removing the ReviewModel and ReviewEffort sentence from CLAUDE.md:112. Pruning stays deferred under issues 596 and 597."
  - "The other legacy checks of 17z: the _config keys, the argv delivery fixtures and the init blanking. They stay as they are."
  - "The baseSync command of formalReview and the preReview settings. They are not the R3 route."
  - "The inventory of machine inputs. T0-CONTEXT-MACHINE-INPUTS, card 3 of issue 604, makes it."
diagnosis:
  root_cause: Gate 17z required CLAUDE.md to name ReviewModel and ReviewEffort, which only scripts/review.ps1 reads. No gate compared the R3 route that CLAUDE.md states with formalReview.
  same_class: 17z also requires docs/scaffold-architecture.html to name the keys. That page documents review.ps1, so the check stays.
acceptance:
  - "A1 [R1] The 14r cases 'keys: wrapped entry', 'keys: Model entry names no key', 'keys: key in the wrong entry', 'keys: only ReviewEffortBySize' and 'keys: no Effort entry' pass (dod)."
  - "A2 [R2] [R3] The cases 'route: no formalReview', 'route: config model changed', 'route: config fallback changed', 'route: config pins no model', 'route: fallback pins no model', 'route: command gets no effort', 'route: fallback gets no effort' and 'effort: config default changed' pass (dod)."
  - "A3 [R1] [R4] [R5] The cases 'route: CLAUDE.md names no legacy key', 'route: wrap', 'route: doc names another model', 'route: split block', 'route: no fallback named', 'effort: wrap' and 'effort: doc states none' pass (dod)."
  - "A4 [R6] [R7] Gate 14 passes with its meta sites. It prints 14r fixtures: 20 cases OK, 14m accepts label 14r and 14n counts 8 tags (dod)."
  - "A5 Gates 1 and 7 pass: the script parses, and PSScriptAnalyzer reports no error for it (dod)."
  - "A6 RED first: on this card's base, the 14r block with stubs that keep the base behaviour fails 17 of the 20 cases and the wiring check. Attempt evidence holds the failing lines."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines, diagnostic comparison and that 17z reported no failure."
dod_command: pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,14 -IncludeMeta && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gate 14 prints 14r fixtures: 20 cases OK and [META-SUMMARY] declared=7 ran=7 skipped=0. The run prints [SELFTEST-ONLY-PASS] gates=1,7,14, and the command prints [DOD-PASS]. The RED build of A6 prints 17 14r fixture failures and the wiring failure, and exits 1.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants, one at a time in the card worktree, as the section Mutants lists. Each must make its named case or check fail under -Only 14. The unchanged text must pass, and the file is restored byte for byte.
doc_sync: None after merge. The gate 14 list in the header of scripts/selftest.ps1 states 14r.
---

# T1-SELFTEST-REVIEW-CONSUMERS

## Deliverable
Selftest checks each reviewer fact against the file that consumes it (issue #604, card 2 of 3).
Gate 17z checks the legacy keys `ReviewModel` and `ReviewEffort` against the help of `scripts/review.ps1`, the script that reads them.
New sub-gate 14r checks the R3 route that `CLAUDE.md` states against `formalReview` of `aidlc.config.json`.
Changed: `scripts/selftest.ps1` only. New: two prelude functions, sub-gate 14r and its 20 fixture cases.

## Why
Issue #604 found that gate 17z requires `CLAUDE.md` to name `ReviewModel` and `ReviewEffort`.
The check is at `scripts/selftest.ps1:14897-14901` on 2c7b3571. Only `scripts/review.ps1` reads the keys.
`aidlc review r3` runs `formalReview` of `aidlc.config.json`, and no gate compares that route with `CLAUDE.md:112` and `:238`.
A model or effort change in the configuration therefore leaves `CLAUDE.md` stale with every gate green.

## Decision
The owner asked for Codex's solutions on all open issues on 2026-12-20, and that solution decides.
It keeps the legacy reviewer tests attached to `review.ps1` and its operating documentation.
It tests the active route against `formalReview` and changes no model, effort, fallback or dispatch policy.
This card follows T1-SELFTEST-DOC-SEMANTICS and calls its `Test-DocClause`.

## How
- `Get-ReviewKeyDocIssue` reads a help text. Each `.PARAMETER` entry ends at the next `.PARAMETER` or `.EXAMPLE`.
- The Model entry must name `ReviewModel`. The Effort entry must name `ReviewEffort` as a word, so `ReviewEffortBySize` alone fails.
- Gate 17z calls it on the text of `scripts/review.ps1`, in place of the three-line `CLAUDE.md` check.
- `Get-ReviewRouteIssue` reads `formalReview` as a hashtable. It takes the model after `-m` and the fallback model after `--model`.
- It requires `{effort}` in both argv lists. Then it calls `Test-DocClause` for the route block and the effort block of `CLAUDE.md`.
- Sub-gate 14r runs that check on the real files and 20 fixture cases on edited copies. A case may also name the failure text it expects.
- The key cases edit a fixed review.ps1 help excerpt, because the `review.ps1` row of the GATE-MAP routes to gate 17, not 14.
- A text check in 14r fails when the 17z call is gone. Region 17post runs 17z, and no gate-14 run reaches it.
- The `CLAUDE.md` row of the GATE-MAP routes to 14. `aidlc.config.json` has no row, so a change to it runs the full suite.
- Two counts change with the new sub-gate. `$subGateDeclCeil` goes from 152 to 153 with its reason, and `$docReadExpected` from 7 to 8.

## Fixture cases
H edits the help excerpt, C the `CLAUDE.md` text and J the configuration text. A case whose edit changes nothing fails.
Three cases also name the failure they expect, because a missing model would also fail the route block.

| Case | Edit | Failures |
|---|---|---|
| keys: wrapped entry | a line break before `ReviewModel` | 0 |
| keys: Model entry names no key | `ReviewModel` removed | 1 |
| keys: key in the wrong entry | `ReviewModel` moved to the Effort entry | 1 |
| keys: only ReviewEffortBySize | the flat `ReviewEffort` removed | 1 |
| keys: no Effort entry | `.PARAMETER Effort` renamed | 1 |
| route: CLAUDE.md names no legacy key | `ReviewModel` and `ReviewEffort` replaced | 0 |
| route: wrap | a line break inside ``Codex `gpt-6-astra` `` | 0 |
| route: doc names another model | `` `gpt-6-astra` `` to `` `gpt-5.6-sol` `` | 1 |
| route: split block | a blank line before ``Codex `gpt-6-astra` `` | 1 |
| route: no fallback named | `` `claude-opus-5-5` `` removed from the R3 bullet | 1 |
| route: no formalReview | the key renamed | 1, naming `has no formalReview` |
| route: config model changed | `gpt-6-astra` to `gpt-7-astra` | 1 |
| route: config fallback changed | `claude-opus-5-5` to `claude-opus-6` | 1 |
| route: config pins no model | `-m` to `--profile` | 1, naming `pins no model` |
| route: fallback pins no model | `--model` to `--agent` | 1, naming `pins no model` |
| route: command gets no effort | `model_reasoning_effort={effort}` to `model_reasoning_effort=high` | 1 |
| route: fallback gets no effort | `{effort}` to `high` | 1 |
| effort: wrap | a line break inside ``(default `medium`)`` | 0 |
| effort: config default changed | `medium` to `high` | 1 |
| effort: doc states none | ``(default `medium`)`` removed | 1 |

## Size estimate
The prototype on the card-1 prototype (2c7b3571 plus 102 lines) changes 89 lines of `scripts/selftest.ps1`: 80 added and 9 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
That leaves 61 lines for run records and R3 repairs.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 406 s here, under load from two lanes: gate 1 took 135 s, gate 7 37 s and gate 14 232 s.
The meta sites of gate 14 add about 15 s. Region 17post, where 17z runs, is left to the full selftest of A7.

## Mutants (hygiene)
Each mutant runs `-Only 14` with `SCAFFOLD_TIER_FIXTURE=1`, which skips only 14q. N13 and N14 add `-IncludeMeta`.

| Mutant | Case or check that must fail |
|---|---|
| N1 a help entry runs to the end of the text | keys: key in the wrong entry |
| N2 the key match drops its word boundaries | keys: only ReviewEffortBySize |
| N3 the key check loses its polarity | keys: wrapped entry |
| N4 the model pin check is dropped | route: config pins no model |
| N5 the fallback model is a constant | route: config fallback changed |
| N6 the route block need not name the fallback | route: no fallback named |
| N7 the fallback need not pass `{effort}` | route: fallback gets no effort |
| N8 the effort block need not name the effort | effort: config default changed |
| N9 the effort is a constant | effort: config default changed |
| N10 the edit of one case changes nothing | route: wrap, as an edit that changed nothing |
| N11 the 17z call is deleted | the 14r wiring check |
| N12 the null guard for a missing formalReview is dropped | gate 14 stops on a StrictMode error at route: no formalReview |
| N13 the sub-gate ceiling stays at 152 | 14m `[SUBGATE-CEILING]` |
| N14 the tag count stays at 7 | 14n read tags |
| N15 the Codex command need not pass `{effort}` | route: command gets no effort |
| N16 the fallback pin check is dropped | route: fallback pins no model |

Guard sweep: each function line that decides a verdict has one loosened form above.
Deleting the real-file call of 14r leaves a green tree green, so no gate run can kill that mutant. R3 reads that line.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/selftest.ps1` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
Region 17post must report no 17z failure, because the 17z call runs only there.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/selftest.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `14r fixtures: 20 cases OK`, `[META-SUMMARY] declared=7 ran=7 skipped=0`, `[SELFTEST-ONLY-PASS] gates=1,7,14` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree on the card-1 prototype 166a86e8 (origin/master 2c7b3571 plus card 1), Windows 11, PowerShell 7.6.
- RED, the 14r block and the wiring check with stubs that keep the base behaviour: exit 1. 17 of the 20 cases fail, and the wiring check fails.
- The base stub requires `CLAUDE.md` to name both keys, so 'route: CLAUDE.md names no legacy key' fails with the two old 17z messages.
- GREEN: `-Only 14 -IncludeMeta` exit 0, `14r fixtures: 20 cases OK`, 14m counts 153 labels and 14n counts 8 tags.
- DoD: exit 0 in 406 s, `[META-SUMMARY] declared=7 ran=7 skipped=0`, `[SELFTEST-ONLY-PASS] gates=1,7,14` and `[DOD-PASS]`.
- Mutants N1 to N16: each fails gate 14 with its named case or check. The unchanged copy M0 passes, and the restored file matches its SHA-256.
- Probe: the key check finds no issue in the real `scripts/review.ps1`, and one issue after either key is removed from its entry.
- The prototype did not run region 17post. A7 runs it.

## PR summary

### What
Selftest checks the legacy reviewer keys against the review.ps1 help and the R3 route of `CLAUDE.md` against `formalReview`.

### Why / Intent
Issue #604: gate 17z required `CLAUDE.md` to name keys that only `review.ps1` reads, and no gate checked the active route.

### How / Behaviour
Gate 17z reads the review.ps1 help. Sub-gate 14r compares `CLAUDE.md` with `formalReview` and runs 20 fixture cases.

### System impact
`scripts/selftest.ps1` only. The R3 route, the configuration and every document stay as they are.

### Security
The checks read tracked files and edit copies in memory. They write nothing.

### Tests and review
20 fixture cases and a call check in gate 14, the meta sites of gate 14, gates 1 and 7, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. A change of the R3 model or effort now fails 14r until `CLAUDE.md` names the new value.

### Ownership
Card T1-SELFTEST-REVIEW-CONSUMERS, issue #604, card 2 of 3.

### Docs
The gate 14 list in the header of `scripts/selftest.ps1`.
