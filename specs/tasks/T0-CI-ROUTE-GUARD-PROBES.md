---
id: T0-CI-ROUTE-GUARD-PROBES
title: The ci-docs-scope self-test catches a single star that crosses a slash, a case-blind path match and a case-blind branch match
status: todo
depends_on: [T1-CARD-VALIDATION-CI]
parallelizable_with: []
allow_paths:
  - scripts/ci-docs-scope.ps1
  - specs/tasks/T0-CI-ROUTE-GUARD-PROBES.md
requirements:
  - R1. WHEN scripts/ci-docs-scope.ps1 -SelfTest runs, it shall route ten sample events through ci.yml and cards.yml: the eight of T1-CARD-VALIDATION-CI, and those of R2 and R3.
  - R2. The self-test shall expect that a push to master of DOCS/guide.txt runs ci.yml and does not run cards.yml.
  - R3. The self-test shall expect that a push to branch Master of specs/tasks/T9-X.md runs neither workflow.
  - R4. The self-test shall assert the named error of 22 mutated workflow texts: the 21 of T1-CARD-VALIDATION-CI, and that of R5.
  - R5. WHEN ci.yml has its paths-ignore entry '**.md' narrowed to '*.md', the self-test shall expect the error `route: push to master of specs/tasks/T9-X.md runs ci.yml=True`.
  - R6. The self-test shall require cards.yml, with each 40-hex pin read as `<sha>`, to hash to 5877A55066D6EF7542BB323E0CB82C0DEC414A81858B8383A10CC70CAC03F038, the contract hash of base.
forbid:
  - A change of .github/workflows/ci.yml, of .github/workflows/cards.yml or of the cards.yml contract hash
  - A change of another card
non_goals:
  - "A change of how Test-WorkflowRunsFor reads filters. The probes pin its current reading: case-sensitive, with `*` inside one path segment."
  - "Proof that GitHub matches filters case-sensitively. The probes test the model that T1-CARD-VALIDATION-CI chose."
  - "Filter syntax that neither workflow uses: `?`, `[...]`, a leading `!`, and paths with paths-ignore on one trigger."
acceptance:
  - "A1 [R1] [R2] [R3] [R6] The ci-docs-scope self-test routes the ten sample events of section Test cases as listed there, and prints ci-docs-scope: PASS (dod)."
  - "A2 [R4] [R5] [R6] The same self-test asserts the named error of each of its 22 mutated workflow texts (dod)."
  - "A3 [R2] [R3] [R5] RED first: with the probes added, X1, X2 and X3 of section Mutants each make the self-test exit 1 with the named error. Attempt evidence holds those lines and the base lines, where each prints ci-docs-scope: PASS."
  - "A4 Gates 1 and 7 of scripts/selftest.ps1 pass (dod). Gate 7 lists for scripts/ci-docs-scope.ps1 only the five warnings that it lists on the card's base."
  - "A5 M1 to M10 of section Mutants still fail with their named first errors, and M0 passes. Attempt evidence holds one line per mutant, X4 to X6 included."
  - "A6 The full local selftest completed on the candidate commit, as section Selftest before merge states. Attempt evidence records the commits, commands, result lines and any base comparison."
dod_command: pwsh -NoProfile -File scripts/ci-docs-scope.ps1 -SelfTest && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-test prints ci-docs-scope: PASS. Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. Gate 7 lists five warnings for ci-docs-scope.ps1, as on base. The command also passes on base, so A3 holds the RED.
review_gate: codex {verdict:pass}
budget: 99
tdd: true
hygiene: R4 mutants M0, X1 to X6 and M1 to M10 of section Mutants. Each runs on a copy of scripts/ci-docs-scope.ps1 in its own temporary folder, beside copies of ci.yml and cards.yml, from the card worktree. The worktree files keep their SHA-256. X1 to X3 and M1 to M10 must fail with their named first error, and M0 must pass. A mutant that does not parse is void.
doc_sync: None after merge. T1-CARD-VALIDATION-CI keeps its eight events and 21 texts as the record of what it shipped.
---

# T0-CI-ROUTE-GUARD-PROBES

## Deliverable
The ci-docs-scope self-test fails when `Test-WorkflowRunsFor` loses any of three guards (issue #701).
The guards: `*` stays inside one path segment, and paths and branches match case-sensitively.

## Why
The lane of T1-CARD-VALIDATION-CI (PR #700) loosened each guard on a copy, and three forms still printed `ci-docs-scope: PASS`.
No event spells a filtered directory in upper case or pushes to `Master`, and neither workflow has a single `*`.
That card fixed its events at eight (R9, A1). This draft reproduced all three forms on b97fbed9.

## Decision
X2 and X3 each get a sample event through the real ci.yml and cards.yml.
An event cannot catch X1, because the real workflows hold no single `*`.
So X1 gets a mutated ci.yml: `'**.md'` narrowed to `'*.md'`. Under X1, `*.md` matches nested Markdown, and the route error disappears.
The new events follow the eight old ones, so the old named first errors stay. Neither workflow changes, so the contract hash stays.

## Test cases
Routes, as (ci.yml runs, cards.yml runs). Events 1 to 8 stay as T1-CARD-VALIDATION-CI lists them.
- Event 9: push to master of `DOCS/guide.txt`: (yes, no).
- Event 10: push to `Master` of `specs/tasks/T9-X.md`: (no, no).
Mutated texts: the 21 of T1-CARD-VALIDATION-CI, and ci.yml `['**.md',` as `['*.md',` after the `docs/**` removal.

## Mutants (hygiene)
The harness `_local/orch-2026-12-19/issue-701/mutants.ps1` of the main checkout holds each edit.
Run `pwsh -NoProfile -File <harness> -Repo <checkout> -Out <file>` twice, each run with its own output file.
The base run uses a scratch checkout of the card's base, and the candidate run uses the card worktree.
Record the X1 to X3 lines of the candidate run as the RED receipt before the first DoD run.
M0 and M1 to M10 are those of T1-CARD-VALIDATION-CI.

| Mutant | Edit in `Test-WorkflowRunsFor` | Named first error |
|---|---|---|
| X1 | `'[^/]*'` as `'.*'` | `cards.yml contract missed: route: push to master of specs/tasks/T9-X.md runs ci.yml=True` |
| X2 | `$path -cmatch` as `-match` | `route: push to master of DOCS/guide.txt runs ci.yml=False` |
| X3 | `$Branch -cnotin` as `-notin` | `route: push to Master of specs/tasks/T9-X.md runs cards.yml=True` |

X4 to X6 are the equivalent forms of issue #701. Each prints `ci-docs-scope: PASS` and still fails closed:
- X4, hash compare `-cne` as `-ne`: `ToHexString` gives upper-case hex only.
- X5, the `cards.yml missing` return removed: an empty cards.yml fails event 1 and the hash.
- X6, pin lookahead `(?=\s)` dropped: a longer hex run keeps its tail after `<sha>`, so the hash differs.

## Size estimate
The prototype changes 5 lines of `scripts/ci-docs-scope.ps1`. The DoD took 158 s here.
IF the card PR exceeds 99 added plus deleted lines across all files, run records included, THEN the lane stops before ship and reports.

## Selftest before merge
`CLAUDE.md:118` asks for a full local selftest of a meta-layer change, and `CLAUDE.md:29` names `scripts/`.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
If a gate fails, run it with `-Only` on the candidate and on the base, in separate scratch checkouts, and record both.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `ci-docs-scope: PASS`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence
Card run of 2026-12-22. Base e81f3981, probe commit fc29bd9e. The harness runs of section Mutants ran before the first DoD run.

| Item | Proof | Result |
|---|---|---|
| A1 | `ci-docs-scope.ps1 -SelfTest`, ten sample events | `ci-docs-scope: PASS`, exit 0 (harness M0; the DoD reruns it) |
| A2 | the same self-test, 22 mutated workflow texts | `ci-docs-scope: PASS`, exit 0 (harness M0; the DoD reruns it) |
| A3 | harness, X1 to X3 on base and on the candidate | base: each exit 0, `ci-docs-scope: PASS`. Candidate: each exit 1, lines below |
| A4 | the `dod_command`; gate 7 on base | gates 1 and 7 PASS in the A6 run; aidlc records the DoD receipt. Gate 7 lists the same five warnings on both: base lines 69, 251 (2), 252 (2), candidate lines 69, 253 (2), 254 (2) |
| A5 | harness on the candidate, table below | `declared=17 ran=17 not-as-expected=0 worktree-files-unchanged=True` |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on fc29bd9e | exit 0 in 2116 s, 17:48Z to 18:24Z: `selftest: PASS`, 5 shards exit 0. No gate failed, so no base comparison |

Candidate mutant lines, first error of each (M0, X4 to X6 print the same on base; M1 to M10 have the same first error on base):

| Mutant | Exit | First line after `ci-docs-scope selftest: ` |
|---|---|---|
| M0 | 0 | `ci-docs-scope: PASS` |
| X1 | 1 | `cards.yml contract missed: route: push to master of specs/tasks/T9-X.md runs ci.yml=True` |
| X2 | 1 | `route: push to master of DOCS/guide.txt runs ci.yml=False` |
| X3 | 1 | `route: push to Master of specs/tasks/T9-X.md runs cards.yml=True` |
| X4 | 0 | `ci-docs-scope: PASS`, equivalent |
| X5 | 0 | `ci-docs-scope: PASS`, equivalent |
| X6 | 0 | `ci-docs-scope: PASS`, equivalent |
| M1 | 1 | `cards.yml contract missed: route: push to master of docs/guide.txt specs/README.md README.md runs cards.yml=True` |
| M2 | 1 | `route: push to master of specs/tasks/T9-X.md runs ci.yml=True` |
| M3 | 1 | `route: push to main of specs/archive/tasks/T9-X.md specs/archive/cards-index.md runs cards.yml=False` |
| M4 | 1 | `route: push to master of specs/tasks/T9-X.md runs ci.yml=True` |
| M5 | 1 | `cards.yml contract missed: route: push to master of specs/tasks/T9-X.md runs cards.yml=False` |
| M6 | 1 | `route: push to dev of specs/tasks/T9-X.md runs cards.yml=True` |
| M7 | 1 | `cards.yml contract missed: cards.yml differs from the contract text`, on the added `concurrency: cards` |
| M8 | 1 | the same error, on `actions/checkout@<sha>` |
| M9 | 1 | the same error, on `actions/setup-node@v7` |
| M10 | 1 | the same error, on `ref: main` |

## PR summary

### What
The ci-docs-scope self-test now fails when its route model loses one of three guards.

### Why / Intent
Issue #701: three loosened guards of `Test-WorkflowRunsFor` still passed the self-test.

### How / Behaviour
Two new sample events cover path case and branch case. One mutated `ci.yml` covers a single star that crosses a slash.

### System impact
Only the self-test in `scripts/ci-docs-scope.ps1` changes. Neither workflow nor the CI classification changes.

### Security
No effect on secrets or permissions.

### Tests and review
Each loosened guard fails the self-test with its named error. The full local selftest ran before merge, and R3 reviews the diff.

### Risk
Low. The change adds test data only.

### Ownership
Card T0-CI-ROUTE-GUARD-PROBES, issue #701.

### Docs
No document changes.
