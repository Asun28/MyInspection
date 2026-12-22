---
id: T1-CARD-VALIDATOR-CENSUS
title: A read-only card census gives each task card one class and counts the cards that aidlc and check-cards block in each class
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/card-census.ps1
  - specs/tasks/T1-CARD-VALIDATOR-CENSUS.md
requirements:
  - R1. WHEN scripts/card-census.ps1 runs with -AidlcEntry, it shall run cards validate --worktree, goal list and orch holds through that entry with -C and the checkout, run the checkout's check-cards.ps1, and write no file.
  - R2. The census shall give each card of specs/tasks the first class that fits, in the order merged, superseded, prose-retired, owned, dependency-blocked, ready, and each card of specs/archive/tasks the class archived.
  - R3. The census shall print one [CENSUS-CARD] line for each card that aidlc or check-cards blocks, one [CENSUS] line per class with its counts by validator, and [CENSUS-PASS], and shall then exit 0.
  - R4. IF the entry is missing, or cards validate exits other than 0 or 1, prints no JSON, lacks or mistypes ok, blocking, errors or findings, or gives an ok against them, THEN the census shall print [CENSUS-FAIL] and exit 2.
  - R5. IF an aidlc finding names no card or no card file, or goal list or orch holds exits non-zero or prints another shape, THEN the census shall print [CENSUS-FAIL] and exit 2.
  - R6. The help of scripts/card-census.ps1 shall define each class and shall state that prose retirement is a report only, because aidlc and the orchestrator still read such a card as todo.
  - R7. WHEN a caller dot-sources scripts/card-census.ps1 with -AsLibrary, the script shall define its functions, run no census and return to the caller.
  - R8. IF check-cards exits other than 0 or 1, or exits 1 and names no live card, THEN the census shall print [CENSUS-FAIL] and exit 2.
forbid:
  - A fetch, a push or another network call in the census
  - A write by the census outside the temporary folder of its self-check
  - A new card status value, such as retired
non_goals:
  - "The comparison with the trusted base and the bypass controls (T1-CARD-DEBT-RATCHET, card 2 of issue 603)."
  - "The pinned aidlc install in CI, the required CI step and the guide corrections (T1-CARD-VALIDATION-CI, card 3 of issue 603)."
  - "A repair of any finding that the census reports."
  - "Live orch claims that no goal binds yet. The census reads open goals and holds only."
acceptance:
  - "A1 [R1] [R2] [R3] The self-check case 'census: one class per card and the blocks of each validator' passes. Its fixture puts four cards in two classes at once (dod)."
  - "A2 [R4] The self-check cases 'fail closed: no aidlc entry', 'fail closed: aidlc cards validate exits 3', 'fail closed: aidlc cards validate prints text' and 'fail closed: aidlc ok true beside blocking findings' pass (dod)."
  - "A3 [R4] The nine self-check cases 'fail closed: aidlc JSON <s>' pass, for s in no-ok, bad-ok, no-blocking, bad-blocking, no-errors, bad-errors, no-findings, bad-findings and array (dod)."
  - "A4 [R5] [R8] The cases 'fail closed: an aidlc finding that names no card', 'fail closed: an aidlc finding for an id that no card file has', 'fail closed: check-cards fails and names no card' and 'fail closed: check-cards exits 3 and names a card' pass (dod)."
  - "A5 [R5] The 13 cases 'fail closed: aidlc ownership <s>' pass (dod). The goal cases are goal-object, goal-exit, goal-member, goal-terminal-type, goal-state-type, goal-cards-type, goal-card-number, goal-card-null and goal-card-object. The holds cases are holds-array, holds-shape, holds-member and holds-exit. In goal-member, goal list prints [{}]. In holds-member, orch holds prints an object whose holds array is [{}]. The six goal field cases, goal-terminal-type to goal-card-object, each change one field of an otherwise valid open goal. In goal-terminal-type, terminal is the string false. In goal-state-type, state is 42. In goal-cards-type, cards is the string T9-OWNED. In goal-card-number, cards is [42]. In goal-card-null, cards is [null]. In goal-card-object, cards is [{}]. In each of the 13 cases, the census prints [CENSUS-FAIL] and exits 2."
  - "A6 [R7] The self-check case 'library: -AsLibrary defines the functions and runs no census' passes (dod)."
  - "A7 [R1] [R3] The census of the card worktree through D:/Projects/AIDLC/bin/aidlc.js exits 0 and prints [CENSUS-PASS] (dod). Attempt evidence records its [CENSUS] lines and the blocked ids of a direct cards validate --worktree run."
  - "A8 Gates 1 and 7 of scripts/selftest.ps1 pass: the script parses, and PSScriptAnalyzer reports no error or warning for it (dod)."
  - "A9 RED first: with the self-check part and one stub census function on this card's base, every self-check case fails. Attempt evidence holds the failing lines."
  - "A10 [R6] The help of scripts/card-census.ps1 makes the statement of R6 (reviewer-verified against the diff)."
  - "A11 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -File scripts/card-census.ps1 -SelfCheck && pwsh -NoProfile -File scripts/card-census.ps1 -AidlcEntry D:/Projects/AIDLC/bin/aidlc.js && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [CENSUS-SELF-CHECK-PASS] 32 cases. The census prints [CENSUS-PASS] with its card and block totals. Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base the first command fails at once, because scripts/card-census.ps1 does not exist.
review_gate: codex {verdict:pass}
budget: 150
size_exception: "The owner pre-approved card PR growth below 200 changed lines. The R3 decision 2 repair takes the card PR from 145 to about 150 lines."
tdd: true
hygiene: R4 mutants, one at a time in the card worktree, as the section Mutants lists. Each must make its named self-check cases fail. The unchanged text must pass, and the file is restored byte for byte.
doc_sync: None after merge. T1-CARD-VALIDATION-CI documents the census command in specs/README.md.
---

# T1-CARD-VALIDATOR-CENSUS

## Deliverable
A new read-only script, `scripts/card-census.ps1`, reports the class of each task card and the validators that block it (issue #603).
It is card 1 of 3 for the issue. It adds no CI step and changes no card.

## Why
CI runs `scripts/check-cards.ps1` (`.github/workflows/ci.yml:76-80` on c949b600). That script reads only `specs/tasks/*.md` (`scripts/check-cards.ps1:274`).
On c949b600 check-cards passes 264 cards. `aidlc cards validate --worktree` (AIDLC 0.2.0) reads 491 cards and blocks 70 ids with 165 findings.
The findings are 76 `[CARD-REQ-DANGLING]`, 37 `[CARD-PLAN-REF]`, 26 `[CARD-SWEEP]`, 13 `[CARD-ACCEPTANCE]`, 9 `[CARD-FM-COMMENT-CUT]` and 4 `[CARD-TIER-LOWER]`.
The issue asks first for a census that separates admissible, retired, superseded and merged cards, with the intersections by validator.
Retirement is prose only: 20 live cards say 已退役 in the comment of `status: todo`. `T0-LESSONS-COLD-RECALL-R3-CLOSURE.md:49` states that no script reads it as a cancellation.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides. Issue #603 gets three cards in order.
This card is the census: an aidlc adapter that fails closed, one class per card and the counts by validator.
T1-CARD-DEBT-RATCHET compares a candidate with its trusted base. T1-CARD-VALIDATION-CI pins aidlc in CI, adds the required step and corrects the guide.

## Amendments
- 2026-12-21, the owner in session (applied by the orchestrator; owner's standing delegation, 'i want to progress can you ask a new agent', Codex answer-ruling-census-r3-2.txt), after R3 decision 2 and before R3 decision 3: R3 decision 2 (F1) found that a goal with `cards: [42]` passes the ownership check. A5 adds the six goal field cases and goes from 7 to 13 ownership cases. The self-check goes from 26 to 32 cases in `dod_assert`, the Acceptance assertion and the PR summary. M34 now removes all four goal checks. M36 to M39 remove the terminal, state, cards-array and card-member checks one at a time. The budget stays 150. Under the owner's pre-approval, the lane stops only past 199 changed lines. The run-record cap goes from 15 to 16 lines, the count the lane already has. The first amendment, cc6f08c7 after R3 decision 1, added goal-member and holds-member.

## How
- `Invoke-CensusAidlc` runs `node <entry> -C <checkout> --json <command>` and reads stdout as JSON. Output that is not JSON fails closed.
- `Get-CensusValidation` runs `cards validate --worktree` and checks the exit, the type of each of the four keys, and `ok` against the findings.
- T1-CARD-DEBT-RATCHET dot-sources the script with `-AsLibrary` and calls `Get-CensusValidation` for the base and the candidate.
- `Get-CensusOwned` reads `goal list` and `orch holds`. A goal that is terminal or DONE owns no card, as `goalEnded` reads it.
- `Get-CensusCheckCardsBlocked` runs the checkout's check-cards. It takes the live card ids that the lines after the last error header name.
- `Get-CensusCards` reads the front matter with the `_cards.ps1` helpers: status line, status, `superseded_by` and `depends_on`.
- The version of the entry is printed, so a later run can show which aidlc answered.

## Test cases
Classes, first match: merged (status merged); superseded (`superseded_by` set); prose-retired (status comment contains U+9000 U+5F79).
Then owned (a card of an open goal or an orch hold, or status in-progress or in-review); dependency-blocked (a `depends_on` id with no merged card); ready.
Merged cards include the archive, as `orchInput` reads them (AIDLC `src/cli/main.ts:103` on d8f52d02).
The fixture holds one card per class, an archived card and T9-BAD without `dod_command`. The real check-cards blocks T9-BAD.
Four cards also fit the next class: T9-MERGED has `superseded_by`, and T9-SUPER has the retired comment.
An open goal names T9-RETIRED, and T9-OWNED depends on an unmerged card. Each keeps the earlier class.
The stub aidlc blocks T9-RETIRED, T9-MERGED and, as a registry error, T9-BAD. It answers only with `-C <fixture>` and `--worktree`.
Its open goal owns T9-OWNED. A DONE goal names T9-READY, and a terminal goal names T9-BLOCKED: neither owns them. Its hold names T9-HELD.
The census case compares the whole output with 12 expected lines.
The JSON cases delete a key (no-) or set it to a string (bad-), or print an array. The ownership cases change the shape or the exit of one answer.
The goal-member case answers goal list with `[{}]`, and the holds-member case answers orch holds with `{"holds":[{}]}`.
The six goal field cases answer goal list with one open goal, `[{"state":"BUILD","terminal":false,"cards":["T9-OWNED"]}]`, with one field changed.
goal-terminal-type sets `"terminal":"false"`. goal-state-type sets `"state":42`. goal-cards-type sets `"cards":"T9-OWNED"`.
goal-card-number sets `"cards":[42]`. goal-card-null sets `"cards":[null]`. goal-card-object sets `"cards":[{}]`.
The library case dot-sources the script in a child pwsh and needs `True` and then `after` from the caller.
At the end, a stub check-cards replaces the real one twice. It exits 1 and names no live card, then exits 3 and names T9-READY.

## Size estimate
The prototype on c949b600 adds one file of 128 lines: `scripts/card-census.ps1`.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
Keep the run records of the card PR within 16 lines. The lane updates the existing run-record lines in place.
The owner pre-approved card PR growth below 200 changed lines (size_exception). After R3 decision 2 the PR had 145: script 129, card 16.
The repair for R3 decision 2 adds about 5 lines: the card-member check, the six stub answers and the six case names.
IF the card PR exceeds 199 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The DoD took 312 s and 297 s here, under the load of other lanes. The self-check takes 40 s to 135 s under that load.
The census takes about 12 s. Gates 1 and 7 take the rest.

## Mutants (hygiene)

| Mutant | Cases that must fail |
|---|---|
| M1 no check of the validate exit code | aidlc cards validate exits 3 |
| M2, M24, M25, M26 no type check of findings, ok, blocking or errors | the no- and bad- JSON cases of that key |
| M27 no check that the JSON is an object | aidlc JSON array |
| M3 no check of ok against the findings | aidlc ok true beside blocking findings |
| M4 registry errors left out | census |
| M5 a finding that names no card is skipped | an aidlc finding that names no card |
| M6 no check for ids without a card file | an aidlc finding for an id that no card file has |
| M7, M8 a terminal goal, a DONE goal owns its cards | census |
| M9 holds left out | census |
| M10, M28 no shape or exit check of goal list | aidlc ownership goal-object, goal-exit |
| M29, M30, M31 no exit, object or array check of orch holds | aidlc ownership holds-exit, holds-array, holds-shape |
| M34 no check of each goal: the terminal, state, cards-array and card-member checks all removed | aidlc ownership goal-member and the six goal field cases |
| M36 no type check of the terminal of each goal | aidlc ownership goal-terminal-type |
| M37 no type check of the state of each goal | aidlc ownership goal-state-type |
| M38 no check that the cards of each goal are an array | aidlc ownership goal-cards-type |
| M39 no check that each card of a goal is a string | aidlc ownership goal-card-number, goal-card-null, goal-card-object |
| M35 no check of the card of each hold | aidlc ownership holds-member |
| M11 no check of the check-cards answer | check-cards fails and names no card, check-cards exits 3 and names a card |
| M33 no check of the check-cards exit code | check-cards exits 3 and names a card |
| M12 ids read from the whole check-cards output | census |
| M13 ids that no live card has are kept | check-cards fails and names no card |
| M14, M15, M20, M21 one class rule removed | census |
| P1 to P4 two neighbouring class rules swapped | census |
| M16 archived merged cards left out of the merged set | census |
| M17, M18 `--worktree` or `-C <checkout>` dropped | census |
| M19 no check of the entry path | no aidlc entry |
| M22 exit 1 for `[CENSUS-FAIL]` | every fail-closed case |
| M23 no check for missing JSON | aidlc cards validate prints text |
| M32 `-AsLibrary` runs the census | library |

Guard sweep: each guard of the script has one loosened form above, and each class order has one swap.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/card-census.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[CENSUS-SELF-CHECK-PASS] 32 cases`, `[CENSUS-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master c949b600, Windows 11, PowerShell 7.6, AIDLC 0.2.0.
The census runs read an empty AIDLC_STATE_DIR, so the drafter ran no orch command on the real state. No goal was open then.
- RED, self-check part with one stub function: exit 1, `[CENSUS-SELF-CHECK-FAIL] 24 of 24 cases failed`.
- GREEN: exit 0, `[CENSUS-SELF-CHECK-PASS] 24 cases`. PSScriptAnalyzer reports no error or warning for the file.
- Census: exit 0. Classes: merged 200 (aidlc 22), superseded 8 (4), prose-retired 20 (16), owned 0, dependency-blocked 22 (20), ready 14 (8; 15 with this card), archived 227 (0).
- check-cards blocks none. `[CENSUS-PASS] cards=491 aidlc=70 check-cards=0`, and 492 cards with this card. A direct `cards validate --worktree` run blocks 70 distinct ids.
- DoD: exit 0, with `[CENSUS-SELF-CHECK-PASS] 24 cases`, `[CENSUS-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- Mutants M1 to M33 and P1 to P4 are killed by their named cases. The unchanged text (M0) passes 24 cases.

Lane run of 2026-12-21, repaired on 2026-12-22 after R3 decisions 1 and 2: master 8699fda0 merged, AIDLC 0394151c (0.2.0). Hygiene: M0 passes 32 cases; M1 to M39 and P1 to P4 are each killed by their named cases; the file is restored byte for byte. The goal-object and holds-shape answers hold one well-formed member, not an array, so the member check cannot hide M10 and M31.

| Item | Proof | Result |
|---|---|---|
| A1 | `-SelfCheck`, census case | passes; DoD run: `[CENSUS-SELF-CHECK-PASS] 32 cases` |
| A2 | `-SelfCheck`, four entry and validate cases | pass |
| A3 | `-SelfCheck`, nine `aidlc JSON` cases | pass |
| A4 | `-SelfCheck`, two finding and two check-cards cases | pass |
| A5 | `-SelfCheck`, 13 ownership cases | pass |
| A6 | `-SelfCheck`, library case | passes |
| A7 | census of the card worktree | exit 0; merged 221 (aidlc 22), superseded 8 (4), prose-retired 20 (16), owned 15 (8), dependency-blocked 31 (19), ready 3 (1), archived 227 (0); `[CENSUS-PASS] cards=525 aidlc=70 check-cards=0`. Direct `cards validate --worktree`: exit 1, 165 findings, the same 70 ids |
| A8 | `selftest.ps1 -Only 1,7` in the DoD | `[SELFTEST-ONLY-PASS] gates=1,7`; no PSScriptAnalyzer error or warning names card-census.ps1 |
| A9 | `-SelfCheck` on RED commit 49b1e6f0 (one stub `Invoke-CardCensus`) | exit 1; each case `[CENSUS-SELF-CHECK-FAIL] <case> (exit 2)` with `[CENSUS-FAIL] not built` (library: `False`); `[CENSUS-SELF-CHECK-FAIL] 24 of 24 cases failed`. Repair RED 2d0a1755: goal-member and holds-member exit 0 with `[CENSUS-PASS]`; `2 of 26 cases failed`. Repair RED 764c2e4a: goal-card-number, goal-card-null and goal-card-object exit 0; `3 of 32 cases failed`. The other three goal field cases already fail closed there |
| A10 | help `.DESCRIPTION` of the script | states R6; reviewer verifies |
| A11 | `selftest.ps1 -Parallel` in the card worktree on 335b7de3 (the script of the candidate; later commits change only this card) | exit 0, 1865 s, `[SELFTEST-PARALLEL] 5` shards exit 0 over all 17 gates, `selftest: PASS`; no failure, so no base comparison |

## PR summary

### What
A new read-only script, `scripts/card-census.ps1`, gives each task card one class and counts the cards each validator blocks.

### Why / Intent
Issue #603: CI passes check-cards while aidlc blocks 70 card ids. The census shows where those blocks fall.

### How / Behaviour
An aidlc adapter that fails closed, the front matter of each card, and the error lines of check-cards. A self-check uses a stub aidlc.

### System impact
One new script. No CI step, card or validator changes.

### Security
The census reads files and runs aidlc, node and check-cards. It writes only its self-check fixture in the temporary folder.

### Tests and review
32 self-check cases, gates 1 and 7, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. The script is new and nothing calls it yet.

### Ownership
Card T1-CARD-VALIDATOR-CENSUS, issue #603, card 1 of 3.

### Docs
The script's help. T1-CARD-VALIDATION-CI adds the command to specs/README.md.
