---
id: T1-SELFTEST-DOC-SEMANTICS
title: Selftest gates 14a, 14b and 15s(r) read each document fact within one Markdown block, so a line wrap or a measure word keeps their verdict
status: todo
depends_on:
  - T1-DOC-FORM-CHECK
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - specs/tasks/T1-SELFTEST-DOC-SEMANTICS.md
requirements:
  - R1. The count check of gates 14a and 14b shall accept a document whose blocks that name triage or selftest publish only the true count. Chinese text may stand before the number, and 个, 道 or a line wrap before the unit.
  - R2. IF a block that names triage or selftest publishes another count of the unit, or no such block publishes a count, THEN the count check shall fail and name the document and the counts it found.
  - R3. Gate 15s(r) shall accept a required clause of CLAUDE.md or the task-loop skill when one Markdown block holds its phrases in order, whatever whitespace stands between or inside them. A block is what section Accepted forms of T1-DOC-FORM-CHECK defines.
  - R4. IF a required clause lacks a phrase, has its phrases out of order or has them in different blocks, THEN gate 15s(r) shall fail with its existing message.
  - R5. IF one block of CLAUDE.md holds the bare-merge phrase, with or without a line wrap inside it, THEN gate 15s(r) shall fail.
  - R6. Gate 14b shall fail a fixture case whose edit leaves the document unchanged or whose failure count differs from the expected count.
  - R7. IF gate 15s(r) no longer calls the shared clause check on CLAUDE.md and the task-loop skill, THEN gate 14b shall fail.
  - R8. IF CLAUDE.md or the task-loop skill has a line that Get-DocBlock refuses, THEN gate 15s(r) shall fail with the message of Get-DocBlock, which names the file and the line.
  - R9. IF a document of gate 14a or 14b has a line that Get-DocBlock refuses, THEN the count check shall fail with that message and read no count from the document.
forbid:
  - A change to CLAUDE.md, the task-loop skill, docs/DELIVERY-CHAINS.md, docs/LOOP-ENGINEERING.md or the triage skill
  - A removed assertion in 14a, 14b, 15s(r) or 15t, or one weaker than R2, R4 and R5 state
  - A network call, or a write outside a temporary directory
non_goals:
  - "Whether gate 15 reaches its call. For R7, gate 14b looks for the call statement in the parsed script. It does not decide whether a condition or an unused function around the statement stops it."
  - "Markdown forms outside Accepted forms of T1-DOC-FORM-CHECK (owner ruling of 2026-12-23). A document with such a form fails, so R1 to R5 state nothing about its blocks."
  - "The legacy reviewer keys of gate 17z and the check of the active R3 route. T1-SELFTEST-REVIEW-CONSUMERS changes them."
  - "The recipe checks of docs/DEVOPS-WORKFLOW.md in 15s(r). They anchor to executable command lines on purpose (L165) and stay line-bound."
  - "Other document predicates of selftest.ps1, such as 14c, 14d and 14e. The inventory of machine inputs, card 3 of issue 604, lists them."
  - "A change to the manual-resume fixtures of 15t. The full selftest of A7 runs them unchanged."
  - "Pruning or rewording a document. Issues 596 and 597 stay deferred."
diagnosis:
  root_cause: Gate 14b matched the number and the unit with nothing between them. Gate 15s(r) matched each clause with a regex whose dot stops at a line end.
  same_class: Gate 14a shares Test-Count with 14b and changes with it. Gate 14c already allows 个. The recipe checks of 15s(r) stay line-bound on purpose.
acceptance:
  - "A1 [R1] [R2] The 14b fixture cases 'count: measure word', 'count: wrap', 'count: wrong', 'count: wrong beside a right one', 'count: missing', 'count: Chinese before the number', 'count: wrong after Chinese', 'probe count: Chinese before the number' and 'probe count: wrong after Chinese' pass (dod)."
  - "A2 [R3] [R4] [R5] The cases 'resume: wrap', 'resume: no fresh R3', 'resume: no CI identity', 'resume: split block', 'resume: one wrapped list item', 'resume: heading then paragraph', 'resume: two list items', 'resume: wrong order' and 'bare merge: wrapped' pass (dod)."
  - "A3 [R3] [R4] The cases 'loop resume: wrap', 'loop resume: missing', 'loop L15: wrap' and 'loop L15: missing' pass (dod)."
  - "A4 [R1] [R6] [R7] Gate 14 passes on the candidate. 14a and 14b accept the real documents, and gate 14 prints 14b fixtures: 22 cases OK. Each fixture text uses accepted forms only, or its case fails (dod)."
  - "A5 Gates 1 and 7 pass: the script parses, and PSScriptAnalyzer reports no error for it (dod)."
  - "A6 RED first: on this card's base, the fixture block with stubs that keep the base predicates fails 11 of the 22 cases and the call check. Attempt evidence holds the failing lines."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines, diagnostic comparison, the 15s OK line and both 15t OK lines."
  - "A8 [R8] [R9] A text with a refused second line, in place of CLAUDE.md and then of the task-loop skill, gives an error with that file name and line in gate 14b. The gate 15s(r) line and Test-Count turn the error into a failure (dod for the file name, the line and the 15s(r) handler; reviewer-verified for Test-Count)."
dod_command: pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,14 && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gate 14 prints 14b fixtures: 22 cases OK. The run prints [SELFTEST-ONLY-PASS] gates=1,7,14, and the command prints [DOD-PASS]. The RED build of A6 prints 11 14b fixture failures and the wiring failure, and exits 1.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants, one at a time in the card worktree, as the section Mutants lists. Each must make its named case or check fail under -Only 14. The unchanged text must pass, and the file is restored byte for byte.
doc_sync: None after merge. The gate 14 note in the header of scripts/selftest.ps1 states the new rule.
---

# T1-SELFTEST-DOC-SEMANTICS

## Deliverable
Selftest gates 14a, 14b and 15s(r) read each document fact within one Markdown block (issue #604, card 1 of 3).
A soft line wrap, Chinese text before a count, or 个 or 道 between a count and its unit keeps their verdict.
A wrong count, a missing phrase or a clause split across blocks still fails them.
Changed: `scripts/selftest.ps1` only. New: three prelude functions and 22 fixture cases in gate 14b. `Get-DocBlock` comes from T1-DOC-FORM-CHECK.

## Why
Issue #604 found three document predicates that fail on presentation alone. On 2c7b3571 the reproduction still prints `True, False, True, False`.
- Gate 14b (`scripts/selftest.ps1:7562-7571`) requires `\b17\s*闸`. It rejects `17 个闸`.
- It also accepts a document that publishes 17 in one place and 16 in another.
- Gate 15s(r) (`:11157-11160`) matches each clause of `CLAUDE.md:158` and the task-loop skill with `.*`, which stops at a line end.
- A wrap inside the `[SHIP-MANUAL-RESUME]` bullet fails the gate, and a wrapped bare-merge phrase passes it.
Gate 17z is the third predicate. T1-SELFTEST-REVIEW-CONSUMERS changes it.

## Decision
The owner asked for Codex's solutions on all open issues on 2026-12-20, and that solution decides.
Issue #604 gets three cards in order: this card, T1-SELFTEST-REVIEW-CONSUMERS, then T0-CONTEXT-MACHINE-INPUTS.
This card replaces the predicates with section-bounded checks and adds positive and negative fixtures.
The manual-resume fixtures of 15t at `scripts/selftest.ps1:17352` stay unchanged. The full selftest of A7 runs them.

## Amendment of 2026-12-23
Three R3 decisions each found a Markdown form that this card's own block reader misread. None of the forms is in the five documents.
Owner ruling: "limit each rules to make down and then make some linter scripts if we can". The session read "make down" as "Markdown".
- The rule holds for the forms that T1-DOC-FORM-CHECK accepts. A document with any other form fails, with the file, the line and the form to write.
- `Get-DocBlock` of `scripts/check-doc-form.ps1` replaces this card's `Get-DocBlock`, which is removed with its `ConvertFrom-Markdown` code.
- The block-boundary checks of ruling D10 leave gate 14b. T1-DOC-FORM-CHECK holds them as accepted or refused cases.
- The case `resume: two list items` uses `1.` and `2.`, because `1)` is refused. The case `resume: split block` starts the new paragraph at column 1.

| R3 decision | Input | Result now |
|---|---|---|
| 1 | a clause over two rows of a table without outer pipes | refused at line 2 |
| 2 | a clause over a quote and a nested quote | refused at line 2 |
| 3 | `selftest 17 gates` and a next line `\| 16 gates` | refused at line 2 |
| 3 | `selftest` and a next line `\| 17 gates` | refused at line 2 |

## How
- `Get-DocBlock` returns the blocks of a text, or throws at the first line outside the accepted forms.
- `Test-DocClause` takes these blocks. It is true when one block holds every phrase in order. It ignores whitespace in the block and in the phrases.
- `Get-DocCountIssue` reads each count of the unit in the blocks that name the anchor. It returns '' when all equal the truth.
- Otherwise it returns the counts it found, or `none`. A measure word, 个 or 道, may stand before the unit.
- A number counts after Chinese text, as in `共17道闸`. An ASCII letter, digit, underscore or dot before it still excludes it.
- A count is a row of ASCII digits as written. `16.5 gates` holds no count, `017` is not `17`, and a sign or dash before the digits is not part of it.
- A block names an anchor when it contains that text, as in `scaffold-selftest.yml`.
- Gate 14b reads the unit `闸|gates` in blocks that name `selftest`. `gates` directly before an ASCII letter, as in `gateside`, is not the unit. The case of `gates` does not matter, as on base. `CLAUDE.md:118` publishes `all 17 gates`, and it now counts too.
- Gate 14a reads `探针` in blocks that name `triage`. Both pairs are variables, so the fixtures call the same arguments.
- The anchor leaves out the `frontend/README` 5 闸 of `CLAUDE.md:142` and the table row at `docs/DELIVERY-CHAINS.md:19`.
- `Get-ResumeDocIssue` holds the four clause checks of 15s(r) and their messages. Gate 15s(r) calls it in one line, which also turns a refused line into a failure.
- Gate 14 holds the fixtures, because gate 15 runs for 15 minutes here and builds worktrees.
- A check in 14b fails when the parsed script does not hold the 15s(r) call statement with both `Get-Content` arguments. No run of gate 15 can show a deleted call.

## Fixture cases
Each case edits the real `CLAUDE.md`, task-loop skill or `docs/LOOP-ENGINEERING.md` in memory, or is a short Markdown text. It states its expected failure count.
A case whose edit changes nothing fails, so a later wording change cannot make a case pass by default.

| Case | Edit | Failures |
|---|---|---|
| count: measure word | `17 闸` to `17 个闸`, `17 gates` to `gates` | 0 |
| count: wrap | a line break and indent between `17` and `闸`, `17 gates` to `gates` | 0 |
| count: wrong | `17 闸` to `16 闸` | 1 |
| count: wrong beside a right one | `17 gates` to `16 gates` | 1 |
| count: missing | every `17 闸` and `17 gates` removed | 1 |
| count: Chinese before the number | `17 闸` to `共17道闸`, `17 gates` to `gates` | 0 |
| count: wrong after Chinese | `; 共16闸` added after `17 gates` | 1 |
| probe count: Chinese before the number | in `docs/LOOP-ENGINEERING.md`, `12 探针` to `共12个探针` | 0 |
| probe count: wrong after Chinese | `，共11探针` added after `12 探针` | 1 |
| resume: wrap | a line break inside `fresh R3` | 0 |
| resume: no fresh R3 | `fresh R3` to `R3` | 1 |
| resume: no CI identity | `workflow/run-attempt/PR/jobs` to `CI` | 1 |
| resume: split block | a blank line before `fresh R3` | 1 |
| resume: one wrapped list item | the text `- [SHIP-MANUAL-RESUME]` and an indented line with the rest | 0 |
| resume: heading then paragraph | the text `# [SHIP-MANUAL-RESUME]` and a paragraph line with the rest | 1 |
| resume: two list items | the text `1. [SHIP-MANUAL-RESUME]` and `2.` with the rest | 1 |
| resume: wrong order | `fresh R3` moved after the CI identity | 1 |
| bare merge: wrapped | a new bullet with the bare-merge phrase across a line break | 1 |
| loop resume: wrap | a line break inside `fresh 重跑同一 ship` | 0 |
| loop resume: missing | `fresh` removed from that phrase | 1 |
| loop L15: wrap | a line break inside `受保护` | 0 |
| loop L15: missing | `须重新评审` to `无须评审` | 1 |

## Size estimate
The prototype of the amendment changes 100 lines of `scripts/selftest.ps1` on top of T1-DOC-FORM-CHECK: 89 added and 11 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
That leaves 50 lines for run records and R3 repairs.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 435 s here, under load from two lanes: gate 1 took 135 s, gate 7 32 s and gate 14 263 s.
Sub-gate 14q runs its child selftest inside gate 14. Gate 15 is left to the full selftest of A7.

## Mutants (hygiene)
Each mutant runs `-Only 14` with `SCAFFOLD_TIER_FIXTURE=1`, which skips only 14q. No mutant reaches 14q.

| Mutant | Case or check that must fail |
|---|---|
| M1 `Get-ResumeDocIssue` reads the whole CLAUDE.md text as one block | resume: split block, resume: heading then paragraph, resume: two list items |
| M2 `Test-Count` reads the whole text as one block | the real 14b check of `CLAUDE.md` |
| M18 `Get-ResumeDocIssue` reads the whole task-loop text as one block | the check of a refused line in the task-loop skill |
| M19 a call of `Get-DocBlock` in `Get-ResumeDocIssue` gives no file name | the check of a refused line in that file |
| M20 a number after Chinese text is not read | count: Chinese before the number |
| M3 `Test-DocClause` keeps whitespace in the block | resume: wrap |
| M4 `Test-DocClause` ignores the order of phrases | resume: wrong order |
| M5 no measure word before the unit | count: measure word |
| M17 no line wrap before the unit | count: wrap |
| M6 the anchor is ignored | the real 14b check of `CLAUDE.md` |
| M7 a document without a count passes | count: missing |
| M8 another count beside the true one passes | count: wrong beside a right one |
| M9 14b reads `闸` only | count: wrong beside a right one |
| M10 the edit of one case changes nothing | resume: wrap, as an edit that changed nothing |
| M11 14a reads a wrong anchor | the real 14a check of `docs/LOOP-ENGINEERING.md` |
| M12 to M15 one clause check of `Get-ResumeDocIssue` loses its polarity or phrase | resume: no fresh R3, bare merge: wrapped, loop resume: missing, loop L15: missing |
| M16 the 15s(r) call is deleted, commented out with `#` or `<# #>`, left without its error handler, or given another path or a path instead of a text | the 14b wiring check |

Guard sweep: each function line that decides a verdict has one loosened form above.
The error handler of `Test-Count` has none: gate 14b runs the form check on the same documents first, so gate 14 fails without the handler too.

## Selftest before merge
`CLAUDE.md:118` asks for a full local selftest before merge of a meta-layer change. `scripts/selftest.ps1` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
Gate 15 must print its `15s` OK line. Region 17post must print the two `闸15t` OK lines of the manual-resume fixtures.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/selftest.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `14b fixtures: 22 cases OK`, `[SELFTEST-ONLY-PASS] gates=1,7,14` and `[DOD-PASS]`.

## Attempt evidence
Prototype of the amendment, 2026-12-23, in a scratch worktree on master 04b0f735 with T1-DOC-FORM-CHECK applied:
- `-Only 1,7,14`: exit 0 in 435 s, `14b document forms: 81 cases OK, 5 documents OK` and `14b fixtures: 22 cases OK`. The full selftest did not run on it; A7 runs it.
- 35 mutants of the amended text ran against the gate 14b text alone. Each fails, and the unchanged text passes.

Prototype of 2026-12-21 in a scratch worktree on origin/master 2c7b3571, Windows 11, PowerShell 7.6.
- Reproduction on base: the issue's four predicates print `True, False, True, False`. A wrap fails 15s(r), and `17 个闸` fails 14b.
- RED, the fixture block and the call check with stubs that keep the base predicates: exit 1. 11 of the 22 cases fail, and the call check fails too.
- GREEN: `-Only 14` exit 0, `14b fixtures: 22 cases OK`.
- DoD: exit 0 in 435 s, `[SELFTEST-ONLY-PASS] gates=1,7,14` and `[DOD-PASS]`.
- Mutants M1 to M20: each fails gate 14 with its named case or check. The unchanged copy M0 passes, and the restored file matches its SHA-256.
- Base `-Only 15` passed in 906 s and printed the 15s OK line. The prototype did not run gate 15 or region 17post; A7 runs them.

Card run of 2026-12-24 (UTC), Windows 11, PowerShell 7.6. RED is 33335adc. The tested script is c588b3e5, on master 475708e3. Later commits change this card file only.

| Item | Proof | Result |
|---|---|---|
| A1 | gate 14b, 7 count and 2 probe count cases | pass: `14b fixtures: 22 cases OK` |
| A2 | gate 14b, 8 resume cases and 1 bare merge case | pass, same line |
| A3 | gate 14b, 4 loop cases | pass, same line |
| A4 | gate 14 on c588b3e5 | `[GATE-RESULT] 14 PASS 778.3s` |
| A5 | gates 1 and 7 on c588b3e5 | `[GATE-RESULT] 1 PASS 381.3s`, `[GATE-RESULT] 7 PASS 105.9s` |
| A6 | the `dod_command` on 33335adc | exit 1: 11 of 22 cases and the call check fail |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 6d42cd00, clean, 2026-12-25 | exit 0 in 1339.9 s: `selftest: PASS`, all 5 shards exit 0, no failed gate, so no base comparison. OK lines: `15s 独立范围检查器 OK`, `闸15t protected-resume 特殊 Base 单次调用 + 参数保真 + 无额外命令 OK`, `闸15t / T37-REMOTEMX/4 manual diagnostics + protected ship resume OK` |
| A8 | gate 14b, a refused second line in each document; mutants M18, M19 and M16 | pass. `Test-Count`: by reading, no test |

A6 lines, each `14b fixture '<case>': expected <n> failure(s), got <m>`: count: measure word, count: wrong beside a right one, count: Chinese before the number, count: wrong after Chinese, probe count: Chinese before the number, probe count: wrong after Chinese, resume: wrap, resume: one wrapped list item, bare merge: wrapped, loop resume: wrap, loop L15: wrap. The call check: `14b: gate 15s(r) no longer calls Get-ResumeDocIssue on CLAUDE.md and the task-loop skill.` Four checks beside the cases fail too: two on letters beside a count and two on a refused line.
Mutants: 35 loosened forms, which cover M1 to M20 and each guard, exit 1 under `-Only 14` with `SCAFFOLD_TIER_FIXTURE=1`, each with its named case or check. The unchanged text exits 0.
They ran three at a time in scratch worktrees of c588b3e5, not one at a time in the card worktree. SHA-256 confirms each restore.
The first card run ended in three R3 blocks on this card's own block reader. The amendment removed that reader, so its evidence does not apply.

## PR summary

### What
Selftest gates 14a, 14b and 15s(r) read each document fact within one Markdown block.

### Why / Intent
Issue #604: a line wrap or `17 个闸` failed the selftest, and a second wrong count passed it.

### How / Behaviour
Three prelude functions check counts and clauses in the blocks that `Get-DocBlock` returns. A document with a Markdown form outside the accepted list fails with its file and line. Gate 14b runs 22 fixture cases.

### System impact
`scripts/selftest.ps1` only. No document, gate number or other assertion changes.

### Security
The checks read tracked files and edit copies in memory. They write nothing.

### Tests and review
22 fixture cases and a call check in gate 14, gates 1 and 7, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. A count in a selftest block that is not the gate total now fails 14b, and the message names it.

### Ownership
Card T1-SELFTEST-DOC-SEMANTICS, issue #604, card 1 of 3. The owner limited the rule to the listed Markdown forms on 2026-12-23.

### Docs
The gate 14 note in the header of `scripts/selftest.ps1`.
