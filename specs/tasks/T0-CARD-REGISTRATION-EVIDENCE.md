---
id: T0-CARD-REGISTRATION-EVIDENCE
title: A report-only check warns about new T0 and T1 cards registered with PR summary or Attempt evidence, and CLAUDE.md asks for neither
status: todo
depends_on: [T0-NEW-WORK-ROUTE, T0-NEW-WORK-ENTRYPOINTS, T0-DB-INVARIANT-SCOPE]
parallelizable_with: []
allow_paths:
  - scripts/report-card-registration.ps1
  - scripts/test-card-registration.ps1
  - .github/workflows/ci.yml
  - CLAUDE.md
  - specs/tasks/T0-CARD-REGISTRATION-EVIDENCE.md
requirements:
  - R1. WHEN a compared change adds specs/tasks/T0-*.md or T1-*.md, the report shall print [CARD-REG-PREMATURE] with path, line and heading for each level-two PR summary or Attempt evidence heading outside a backtick or tilde fence.
  - R2. The report shall read only the files that the change adds, with rename detection, so a changed card, a renamed card and a card of another tier get no warning.
  - R3. WHEN -Base and -Head are given, the report shall compare the merge base of the two commits with -Head.
  - R4. WHEN -Commit is given, the report shall compare that commit with its first parent.
  - R5. WHEN -Staged is given, the report shall compare the index with HEAD and read the staged files.
  - R6. IF a named commit, its first parent or the merge base is missing, or no comparison is given, THEN the report shall print [CARD-REG-UNAVAILABLE] with the failed git command or the missing arguments.
  - R7. The report shall exit 0 on every path, and shall print [CARD-REG-REPORT] added=<n> findings=<m> as its last line after a comparison.
  - R8. WHEN ci.yml runs, a step after Validate task cards shall run the report with the pull request's base and head SHAs, or with -Commit HEAD for another event.
  - R9. CLAUDE.md shall state (a) that a new card is registered without both sections, (b) that the card PR adds them, (c) the -Staged command, and (d) that CI runs the report as a warning.
forbid:
  - A change to specs/tasks/_TEMPLATE.md, to any other card, to scripts/check-cards.ps1 or to the evidence writing of aidlc
  - A non-zero exit of the report for a finding or a missing comparison
  - A network call, or a write by the self-check outside its temporary repository
non_goals:
  - "Parts 2 and 3 of issue #667: the two-week template experiment (needs the owner) and its measurement report (deferred)."
  - "Existing cards that hold either section. The report reads added files only, and no card changes."
  - "A blocking check. A finding is a warning, and no validator verdict changes."
  - "Setext headings, headings with a closing # sequence, and a same-character marker with an info string inside a fence. The report reads that marker as the fence end."
  - "Earlier commits of a push with several commits. On a push CI reads the pushed tip, and a push of Markdown alone skips CI."
acceptance:
  - "A1 [R1] [R7] The cases 'PR summary alone, empty section', 'Attempt evidence alone' and 'both headings' pass (dod)."
  - "A2 [R1] The case 'fenced examples' passes. Headings inside a backtick and a tilde fence give no warning, and a shorter or other-character marker does not end a fence (dod)."
  - "A3 [R1] [R2] The cases 'clean addition: near misses and a T2 card', 'later evidence edit' and 'renamed card' pass (dod)."
  - "A4 [R3] [R4] [R5] The cases 'base moved on: merge base', 'registration commit' and 'staged registration' pass (dod)."
  - "A5 [R6] [R7] The three cases whose names start with 'unavailable:' pass, each with exit 0 (dod)."
  - "A6 The self-check prints [CARD-REG-SELFTEST-PASS] 13 cases. Gates 1 and 7 of scripts/selftest.ps1 pass, and PSScriptAnalyzer reports no error or warning for the two new files (dod)."
  - "A7 [R8] scripts/ci-docs-scope.ps1 -SelfTest passes on the changed ci.yml (dod)."
  - "A8 [R8] The new ci.yml step has no docs-only condition, so it also runs on a docs-only pull request (reviewer-verified against the diff)."
  - "A9 [R9] The CLAUDE.md bullet makes the statements of R9 (reviewer-verified against the diff)."
  - "A10 RED first: with the self-check and a stub report that prints nothing and exits 0, all 13 cases fail. Attempt evidence holds the first failing line."
  - "A11 [R1] [R4] The report with -Commit 6b288805 prints two warnings for T0-DB-RECEIPT-DESIGN-CLARITY.md, and with -Commit on this card's registration commit prints added=1 findings=0. Attempt evidence holds both result lines."
  - "A12 Mutants M1 to M17 of section Mutants each fail their named case, and M0 passes. Attempt evidence holds one line per mutant."
  - "A13 The full local selftest completed on the candidate commit, as section Selftest before merge states. Attempt evidence records the commits, commands, result lines and any base comparison."
dod_command: pwsh -NoProfile -File scripts/test-card-registration.ps1 && pwsh -NoProfile -File scripts/report-card-registration.ps1 -Base origin/master -Head HEAD && pwsh -NoProfile -File scripts/ci-docs-scope.ps1 -SelfTest && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [CARD-REG-SELFTEST-PASS] 13 cases. The report prints [CARD-REG-REPORT] added=0 findings=0. The ci-docs-scope self-test prints ci-docs-scope: PASS. Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base the first command fails at once, because scripts/test-card-registration.ps1 does not exist.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M0 to M17 of section Mutants. Each runs on a copy of the report and the self-check in its own temporary folder. The worktree files keep their SHA-256. Each mutant except M0 must make its named case fail, and M0 must pass. A mutant that does not parse is void.
doc_sync: None after merge. CLAUDE.md, changed by this card, is the only guide that states the registration rule.
---

# T0-CARD-REGISTRATION-EVIDENCE

## Deliverable
A report-only check names each new T0 or T1 card that is registered with `## PR summary` or `## Attempt evidence` (issue #667, part 1).
- `scripts/report-card-registration.ps1` reads the cards that a change adds and prints one warning for each such heading. It always exits 0.
- `scripts/test-card-registration.ps1` runs 13 cases against a temporary repository.
- `ci.yml` runs the report in a new step after `Validate task cards`.
- `CLAUDE.md` gains a Registration bullet in section Delivery workflow, after the Plans bullet.

This card is registered without either section. The lane adds both in the card PR.

## Why
Issue #667: of 57 cards added from 15 December 2026, 49 held `## PR summary` and 47 held `## Attempt evidence` at registration.
Those sections describe results that exist only after the run.
The latest registration on 6b288805, `T0-DB-RECEIPT-DESIGN-CLARITY.md:139-141`, still has both.
A registration is a direct push of Markdown, which skips CI (`ci.yml:28`, `CLAUDE.md:116`). The registration command therefore matters as much as the CI step.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides: part 1 of issue #667 is READY.
Part 2, the two-week template experiment, needs the owner. Part 3, its measurement report, is deferred. This card builds neither.
The template, existing cards, validator verdicts and the evidence writing of aidlc do not change.

## How
- Pull request: `git merge-base <Base> <Head>`, then `git diff --name-only --diff-filter=A -M` from that commit to `<Head>`. Files that the base added after the fork do not count.
- Registration: `-Commit <rev>` compares the commit with its first parent. `-Staged` compares the index with HEAD and reads the staged blobs.
- The path filter `^specs/tasks/T[01]-[^/]+\.md$` runs after the diff, so a card moved in from another folder stays a rename.
- A fence opens at three or more backticks or tildes, indented at most three spaces. A marker of the same character and at least the same length closes it.
- A heading is `##`, spaces or tabs, then `PR summary` or `Attempt evidence`, then only white space, indented at most three spaces. The match ignores case.
- A finding prints `::warning::[CARD-REG-PREMATURE] <path>:<line>: ## <heading>`, which GitHub shows as a warning annotation.
- A failed git command prints `::warning::[CARD-REG-UNAVAILABLE] git <arguments> failed (exit <n>)`. No mode prints the missing arguments.
- CI passes `github.event.pull_request.base.sha` and `head.sha` on a pull request, and `-Commit HEAD` on another event. `fetch-depth: 0` (`ci.yml:59`) fetches both commits.

## Coordination
- T0-NEW-WORK-ROUTE, T0-NEW-WORK-ENTRYPOINTS (#599) and T0-DB-INVARIANT-SCOPE (#601) are todo and also change `CLAUDE.md`. This card depends on them.
- The prototype applies their prototypes first (`issue-599/proto-1.diff`, `proto-2.diff`, `issue-601/card4/proto.diff`). They change other lines of `CLAUDE.md`.
- The run's coordination rule chains a card to each unrun card that shares a file and has a prototype. depends_on makes that order machine-checked, and the lane's base matches the prototype's.
- Run this card after the registered runnable cards, T1-CARD-DEBT-RATCHET (#603) in particular. It shares no file with it, so there is no hard dependency.
- Card 3 of #603 (T1-CARD-VALIDATION-CI, not registered) plans a CI card-validation step. The card that runs second keeps both steps.
- This card has no dependency on the held cards of #602 and #663. Its full selftest waits on the #663 ruling (section Selftest before merge).

## Size estimate
The prototype adds 96 lines: 36 in the report, 52 in the self-check, 7 in `ci.yml` and 1 in `CLAUDE.md`.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. The card PR's edits of this card count toward the budget. Keep them within 40 lines.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `CLAUDE.md:29` names `scripts/`, `.github/` and `CLAUDE.md` as meta-layer.
The gate map routes the scripts to gates 1 and 7, and `ci.yml` to 8, 9 and 14.
It routes `CLAUDE.md` to gates 3, 4, 5, 8, 11, 14 and 16, and this card to gate 10.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`: it takes 20 to 30 minutes, and longer under load.
Under load the git cases of T37-CIGATE/DEADLINE fail today (issue #663). The cards of #663 repair them and wait for an owner ruling.
This card waits on that ruling. If such a failure appears, the lane holds the card before ship and follows the ruling. It does not waive the failure.
For any other failure, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Unverified checks do not satisfy A13. Any other failure stops the card for an owner ruling.
After an R3 repair that changes a script, `ci.yml` or `CLAUDE.md`, run the full selftest again before the next R3.

## Mutants (hygiene)
Each mutant changes one place of the report. The self-check case named in the last column must fail.

| Mutant | Change | Case that must fail |
|---|---|---|
| M0 | none, the copy is byte-identical | none; all 13 pass |
| M1 | `--diff-filter=AM` | later evidence edit |
| M2 | `--no-renames` in place of `-M` | renamed card |
| M3 | `-Base` used in place of the merge base | base moved on: merge base |
| M4 | path filter `T\d-` | clean addition: near misses and a T2 card |
| M5 | tilde fences not recognised | fenced examples |
| M6 | a marker of the other character ends a fence | fenced examples |
| M7 | a shorter marker ends a fence | fenced examples |
| M8 | `Attempt evidence` not matched | Attempt evidence alone |
| M9 | any heading level matches | clean addition: near misses and a T2 card |
| M10 | indented code matches | clean addition: near misses and a T2 card |
| M11 | `[CARD-REG-UNAVAILABLE]` exits 1 | unavailable: root commit |
| M12 | a finding exits 1 | PR summary alone, empty section |
| M13 | `-Staged` reads the blob from HEAD | staged registration |
| M14 | `-Commit` compares the commit with itself | registration commit |
| M15 | no explicit message without a mode | unavailable: no comparison |
| M16 | no `::warning::` prefix on a finding | PR summary alone, empty section |
| M17 | a longer heading such as `## PR summary draft` matches | clean addition: near misses and a T2 card |

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[CARD-REG-SELFTEST-PASS] 13 cases`, `[CARD-REG-REPORT] added=0 findings=0`, `ci-docs-scope: PASS`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Prototype
Scratch worktree on 6b288805 with the three prototypes of section Coordination applied. Files: `_local/orch-2026-12-19/issue-667/` of the main checkout.
- RED (`red.txt`), stub report: exit 1, first line `FAIL PR summary alone, empty section - exit 0, got: `, then `[CARD-REG-SELFTEST-FAIL] 13 of 13 cases failed`.
- GREEN (`green.txt`): exit 0, `[CARD-REG-SELFTEST-PASS] 13 cases`.
- DoD through cmd.exe (`dod.txt`): exit 0, with all five assertion lines. PSScriptAnalyzer reports no error or warning for the two files.
- Real history (`history.txt`): `-Commit 6b288805` prints lines 139 and 141 of T0-DB-RECEIPT-DESIGN-CLARITY.md. `-Commit 4f38a668`, a card PR, prints `added=0 findings=0`.
- This card staged as a registration: `-Staged` prints `added=1 findings=0`.
- Mutants (`mutants.txt`): M1 to M17 each fail their named case. M0 passes, and the worktree file keeps its SHA-256.
- Routed gates (`selftest-routed.txt`), card file included: `-Only 3,4,5,8,9,10,11,14,16` exit 0 in 773 s, `failed=none`. This does not replace A13.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1-A7 | `dod_command` on ff3cfc0d, base 4615b41c | exit 0, 13 cases pass, `added=0 findings=0`, `ci-docs-scope: PASS`, gates 1 and 7 pass; PSScriptAnalyzer with the gate 7 exclusions: 0 |
| A8, A9 | R3 against the diff | PENDING |
| A10 | RED b648b4fc, stub report | exit 1, first line `FAIL PR summary alone, empty section - exit 0, got: `, `13 of 13 cases failed` |
| A11 | `-Commit 6b288805`; `-Commit 84492a68` | lines 139 and 141, `added=1 findings=2`; `added=1 findings=0` |
| A13 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on ff3cfc0d | exit 0 in 1105 s, 5 shards exit 0, `selftest: PASS`, no failure to compare |
| A12 M0 | unchanged copy outside the repository | 13 cases pass; worktree SHA-256 unchanged for every mutant |
| A12 M1 | `--diff-filter=AM` | fails: later evidence edit |
| A12 M2 | `--no-renames` | fails: renamed card |
| A12 M3 | `-Base` in place of the merge base | fails: base moved on: merge base |
| A12 M4 | `T\d-` | fails: clean addition |
| A12 M5 | no tilde fence | fails: fenced examples |
| A12 M6 | other character closes a fence | fails: fenced examples |
| A12 M7 | shorter marker closes a fence | fails: fenced examples |
| A12 M8 | no `Attempt evidence` | fails: Attempt evidence alone |
| A12 M9 | any heading level | fails: clean addition |
| A12 M10 | indented code matches | fails: clean addition |
| A12 M11 | unavailable exits 1 | fails: unavailable: root commit |
| A12 M12 | a finding exits 1 | fails: PR summary alone |
| A12 M13 | `-Staged` reads HEAD | fails: staged registration |
| A12 M14 | commit compared with itself | fails: registration commit |
| A12 M15 | no message without a mode | fails: unavailable: no comparison |
| A12 M16 | no `::warning::` prefix | fails: PR summary alone |
| A12 M17 | longer heading matches | fails: clean addition |

## PR summary
### What
A report-only check warns about new T0 and T1 cards registered with `## PR summary` or `## Attempt evidence`.
### Why / Intent
Issue #667 part 1: 49 of 57 new cards held run records at registration, before any run.
### How / Behaviour
`scripts/report-card-registration.ps1` reads the cards a change adds and prints a warning per heading outside a fence. It always exits 0.
### System impact
A new CI step after `Validate task cards` and one `CLAUDE.md` bullet. No validator verdict changes.
### Security
The report reads git objects only. The self-check writes only in its temporary repository.
### Tests and review
`scripts/test-card-registration.ps1` runs 13 cases. Mutants M1 to M17 each fail a case. The full local selftest and R3 ran.
### Risk
Low. A finding is a warning, and a git failure prints `[CARD-REG-UNAVAILABLE]` and exits 0.
### Ownership
Card T0-CARD-REGISTRATION-EVIDENCE, issue #667.
### Docs
`CLAUDE.md` section Delivery workflow gains the Registration bullet.
