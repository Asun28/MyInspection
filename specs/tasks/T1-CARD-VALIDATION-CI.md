---
id: T1-CARD-VALIDATION-CI
title: A cards workflow runs check-cards and the card debt ratchet alone on each pull request and on each push that touches task cards
status: todo
depends_on: [T1-CARD-DEBT-RATCHET]
parallelizable_with: []
allow_paths:
  - .github/workflows/cards.yml
  - .github/workflows/ci.yml
  - scripts/ci-docs-scope.ps1
  - specs/README.md
  - CLAUDE.md
  - specs/tasks/T1-CARD-VALIDATION-CI.md
sweep: "git grep for paths-ignore, skips it, card-census, card-ratchet and docs/PLAN.md# in CLAUDE.md, README.md, docs, .github, scripts and specs/README.md. Faces found: ci.yml:24-28 and CLAUDE.md:117 state the push skip; specs/README.md:31-33 and :57 teach check-cards and plan_ref. The _config.ps1:334 comment records the old example and stays."
requirements:
  - R1. WHEN a push to main or master changes a file under specs/tasks/ or specs/archive/tasks/, cards.yml shall run check-cards, then install the pinned AIDLC and run the card ratchet against the commit before the push.
  - R2. WHEN a pull request to main or master opens or changes, cards.yml shall run the steps of R1, with the pull request's base commit as the ratchet base.
  - R3. WHEN a push changes no file under specs/tasks/ or specs/archive/tasks/, or goes to a branch other than main or master, cards.yml shall not run.
  - R4. ci.yml shall keep its push paths-ignore of **.md and docs/**, its unfiltered pull_request trigger, and its jobs and steps.
  - R5. cards.yml shall pin each action and its AIDLC checkout to a 40-hex commit.
  - R6. cards.yml shall run five steps only, in this order, each command uncommented: checkout, Node setup, AIDLC checkout, check-cards, and the ratchet step.
  - R7. cards.yml shall declare no concurrency group.
  - R8. IF npm ci of the pinned AIDLC exits non-zero, THEN the ratchet step shall fail with that exit code and shall not start the ratchet.
  - R9. WHEN scripts/ci-docs-scope.ps1 -SelfTest runs, it shall route eight sample events through both workflows, require cards.yml to match the contract hash with only its 40-hex pins free, and assert the named error of 21 mutated workflow texts.
  - R10. specs/README.md shall state (a) the census command, (b) the ratchet command, (c) when cards.yml runs and against which base, and (d) that plan_ref names Markdown under plans/ or docs/plans/.
  - R11. CLAUDE.md shall state that cards.yml runs card validation alone on each pull request and on a push that touches specs/tasks/** or specs/archive/tasks/**.
forbid:
  - A change of another card, of scripts/check-cards.ps1, of scripts/card-census.ps1 or of scripts/card-ratchet.ps1
  - A change of aidlc.config.json, of a GitHub ruleset, or of the triggers, filters, jobs or steps of ci.yml
  - A step in cards.yml that builds, tests or lints code, or reads a secret
non_goals:
  - "Stopping a direct push. cards.yml reports after the push, like the push leg of ci.yml. Only a ruleset or a local hook can stop a push."
  - "A required cards check. Codex round 4, as the owner's delegate, accepted an optional check: a failed cards check blocks ship, an absent one does not. A separate card may add the ratchet to the required fan-in."
  - "The registration report and the archive index check on a card push. Both stay in the verify job of ci.yml."
  - "A push of more than 300 changed files. GitHub matches path filters against the first 300 files only, so such a push can skip cards.yml."
  - "A push whose commit before is missing or all zeros, such as a new branch. The ratchet then finds no merge base and fails closed with exit 2."
  - "Skipping the cards run of a push that merges a pull request whose cards check already passed."
  - "A repair of historical findings. The ratchet prints them as [RATCHET-HISTORICAL] and passes."
acceptance:
  - "A1 [R1] [R2] [R3] [R4] [R9] The ci-docs-scope self-test routes the eight sample events of section Test cases as listed there, and prints ci-docs-scope: PASS (dod)."
  - "A2 [R5] [R6] [R7] [R9] The same self-test asserts the named contract error for each of its 21 mutated workflow texts (dod). It stops at the first missed error and names that edit."
  - "A3 [R1] [R2] The ratchet run on the card worktree with -Base origin/master through D:/Projects/AIDLC/bin/aidlc.js exits 0 and prints [RATCHET-PASS] (dod)."
  - "A4 Gates 1 and 7 of scripts/selftest.ps1 pass (dod). Gate 7 lists for scripts/ci-docs-scope.ps1 only the five warnings that it lists on the card's base."
  - "A5 RED first: on this card's base, with the self-test part of scripts/ci-docs-scope.ps1 and no cards.yml, the self-test exits 1 with cards.yml missing. Attempt evidence holds that line."
  - "A6 [R8] The lane runs the ratchet step command of cards.yml under bash -e, with npm and pwsh replaced by shell functions. npm exit 7 gives step exit 7 and no pwsh start; npm exit 0 starts pwsh."
  - "A7 [R1] [R2] The lane reads the two step commands from cards.yml and runs each under bash -e on scratch commits, with the parent commit as base. A clean card passes both; a card citing an undeclared requirement exits 1 with [RATCHET-BLOCK]."
  - "A8 [R10] [R11] specs/README.md and CLAUDE.md make the statements of R10 and R11 (reviewer-verified against the diff)."
  - "A9 Mutants M1 to M10 of section Mutants each make the self-test fail with their named first error, and M0 passes. Attempt evidence holds one line per mutant."
  - "A10 The full local selftest completed on the candidate commit, as section Selftest before merge states. Attempt evidence records the commits, commands, result lines and any base comparison."
dod_command: pwsh -NoProfile -File scripts/ci-docs-scope.ps1 -SelfTest && pwsh -NoProfile -File scripts/card-ratchet.ps1 -AidlcEntry D:/Projects/AIDLC/bin/aidlc.js -Base origin/master && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-test prints ci-docs-scope: PASS. The ratchet prints [RATCHET-PASS]. Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. Gate 7 lists five warnings for ci-docs-scope.ps1, as on base. With only the self-test part on base, the first command exits 1 with cards.yml missing.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M0 to M10 of section Mutants. Each runs on a copy of scripts/ci-docs-scope.ps1 in its own temporary folder, beside copies of ci.yml and cards.yml, from the card worktree. The script and both workflows in the worktree keep their SHA-256. Each mutant except M0 must fail the self-test with its named first error, and M0 must pass. A mutant that does not parse is void.
doc_sync: None after merge. specs/README.md and CLAUDE.md, changed by this card, state the commands and the trigger.
---

# T1-CARD-VALIDATION-CI

## Deliverable
`.github/workflows/cards.yml` runs card validation alone on each pull request and on each push that touches task cards (issue #603).
Card validation here is `scripts/check-cards.ps1`, then the card debt ratchet of T1-CARD-DEBT-RATCHET through one pinned AIDLC commit.
It is card 3 of 3 for the issue.

## Why
`ci.yml:24-28` holds the owner's ruling of 2026-07-29: a push of only `.md` files or `docs/` skips CI.
Cards are `.md` files, and the orchestrator registers and closes cards by direct push.
In the week to 2026-12-21, master took 116 direct pushes. All changed only Markdown, and 114 touched `specs/tasks`. None ran CI.
One such push left a card that check-cards rejects; e27070e3 fixed it later.
CI also runs no aidlc validation. The ratchet of card 2 exists, but nothing calls it.

## Decision
The owner ruled in session on 2026-12-21: "go with Codex on all" (Codex answer A22, section #603).
That answer approves option 1: card validation runs alone on pushes that touch `specs/tasks/**` or `specs/archive/tasks/**`.
Every other documentation exclusion and every existing pull request check stays.
One new workflow serves both events. Its pull request leg runs the ratchet before merge, on the runner that the push leg uses.
aidlc ship fails a pull request on any failed check (AIDLC `src/delivery/github-ship.ts:673-681` at 34723f3a).
An absent cards check does not block ship, because `github.requiredChecks` stays `["required"]`.
A required cards check would add a second required CI context. docs/DEVOPS-WORKFLOW.md:191 and scripts/_ci.ps1:4-6 allow one, `required`.
Codex round 2 referred required invocation to the owner, who delegated it to Codex. Codex round 4 (2026-12-22) chose an optional cards check for this card.
A required ratchet would enter through the `required` fan-in under a separate card.
Rejected: the ratchet as three steps of the `verify` job. They add 25 lines and a second AIDLC pin, and the PR exceeds 150 lines.
The job runs on ubuntu-latest, because Linux minutes bill at 1x and Windows minutes at 2x.

## How
- Triggers: `push` to main and master with `paths: ['specs/tasks/**', 'specs/archive/tasks/**']`, and `pull_request` to main and master with no path filter.
- No `concurrency` key. A push run compares one push with the tip before it, so a cancelled run would leave that push unchecked.
- Steps: checkout with full history; setup-node 22 (v7.2.0 at 8fccf151); the AIDLC checkout at 34723f3a into `_local/aidlc`, which is gitignored.
- check-cards runs next. The ratchet step starts only after it passes, by the default step condition.
- The ratchet step is one folded command in the default shell, bash -e: `npm ci ... && pwsh ... card-ratchet.ps1 ...`.
- `&&` starts the ratchet only after `npm ci --omit=dev --ignore-scripts` exits 0.
- The ratchet base is `${{ github.event.pull_request.base.sha || github.event.before }}`: the pull request base, else the tip before the push.
- The ratchet compares HEAD with the merge base of that commit and HEAD. For a fast-forward push, that merge base is the tip before the push.
- Each action is pinned to a 40-hex commit. The checkout commit is the one ci.yml already pins.
- The AIDLC pin is the AIDLC origin/main commit that the prototype ran. With no `dist/`, `bin/aidlc.js` runs the TypeScript sources on Node 22.
- `scripts/ci-docs-scope.ps1` holds the contract, beside the ci.yml contract. `Test-WorkflowRunsFor` applies the branch and path filters of one trigger.
- `paths` runs on any matching path; `paths-ignore` skips only when every path matches. `**` matches across `/`, and `*` does not.
- `Get-CardWorkflowContractError` routes the sample events through both workflows.
- It then reads cards.yml with LF line ends, writes each 40-hex pin as `<sha>`, and compares the SHA-256 of that text with the contract hash.
- A literal `<sha>` in cards.yml fails. Any other edit fails too, a comment, a space or a block-scalar line included.
- A change of cards.yml needs a new contract hash in the same change. A pin bump needs none: the probes read the current pins from cards.yml.

## Test cases
Routes, as (ci.yml runs, cards.yml runs):
- Push to master of `specs/tasks/T9-X.md`: (no, yes). Push to main of an archived card and `specs/archive/cards-index.md`: (no, yes).
- Push to master of `docs/guide.txt`, `specs/README.md` and `README.md`: (no, no). Push to master of `scripts/check.ps1`: (yes, no).
- Push to master of a card and `android/app/Main.kt`: (yes, yes). Push to dev of a card: (no, no).
- Pull request to master of `docs/guide.txt`: (yes, yes). Pull request to dev of a card: (no, no).
Twenty-one probes each edit one workflow text and expect the named error. Eight change routing:
card paths widened to `specs/**` or `**`, the archive path removed, the push trigger renamed, the push or pull request branches removed,
a pull request path filter, and `docs/**` removed from ci.yml. Thirteen expect `cards.yml differs from the contract text`:
a concurrency group, also as `concurrency :`; a setup-node tag, also as `uses :`; an AIDLC ref `main` or with `#x`; a flow-mapping step;
a literal `<sha>` as the checkout pin; a `# disabled` line inside the folded run value;
a commented check-cards command; `&&` replaced by `;`; the base without `github.event.before`; a step appended at the end.

## Size estimate
The prototype changes 122 lines: cards.yml 39, ci-docs-scope.ps1 73, specs/README.md 7, CLAUDE.md 2 and ci.yml 1.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. The card PR adds PR summary and Attempt evidence; keep them within 28 lines.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The whole DoD took 122 s. Gates 1 and 7 took 113 s of it.

## Mutants (hygiene)

| Mutant | Named first error |
|---|---|
| M1 no route error | the `specs/**` probe |
| M2 paths-ignore read as paths | the real files: push of a card runs ci.yml |
| M3 paths read as every path matching | the real files: push of an archived card skips cards.yml |
| M4 `**` read as one path segment | the real files: push of a card runs ci.yml |
| M5 a missing trigger reads as running | the push trigger renamed |
| M6 branch filter ignored | the real files: push to dev runs cards.yml |
| M7 no contract check | a concurrency group |
| M8 a literal `<sha>` in cards.yml passes | a literal `<sha>` as the checkout pin |
| M9 an action ref other than a commit reads as `<sha>` | a setup-node tag |
| M10 an AIDLC ref other than a commit reads as `<sha>` | an AIDLC ref `main` |

Guard sweep: each guard of the two new functions has one loosened form above.

## Selftest before merge
`.github/workflows/` is a TierSPaths entry, so this card is Tier S. `CLAUDE.md:117` asks for a full local selftest of a meta-layer change.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `ci-docs-scope: PASS`, `[RATCHET-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Ship
The PR adds a workflow file. GitHub refuses that push from a token without the `workflow` scope.
Before ship, `gh auth status` must list the `workflow` scope. Without it the lane stops before ship and reports.

## Check after merge
`gh pr checks <PR>` of the card's pull request must list a cards check that succeeded.
The closure push of this card changes `specs/tasks` only. `gh run list --commit <sha>` must show a cards run that succeeded and no ci run.
A missing or failed run becomes a follow-up issue.

## Cost
In the week to 2026-12-21, 114 of 116 direct pushes and 55 of 56 pull request merges touched cards.
That is about 169 push runs a week, plus one run for each pull request event. A run bills about one Linux minute.
## PR summary
### What
A new workflow, `.github/workflows/cards.yml`, runs check-cards and then the card debt ratchet. It runs no build.
### Why / Intent
Issue #603: card pushes change only Markdown, so `ci.yml` skips them. A bad card reached master that way.
### How / Behaviour
It runs on each pull request and on a push to main or master under `specs/tasks/` or `specs/archive/tasks/`. The ratchet base is the pull request base, else the tip before the push.
### System impact
One optional check named `cards`. The `required` check, `ci.yml` triggers and its jobs do not change.
### Security
The job reads the repository only and uses no secret. Each action and the AIDLC checkout are pinned to a commit.
### Tests and review
The ci-docs-scope self-test routes eight events and checks 21 mutated workflow texts. Mutants, step runs and the full selftest are in Attempt evidence.
### Risk
Low. A failed cards check blocks ship of a pull request. A failed push run turns master red but stops nothing.
### Ownership
Card T1-CARD-VALIDATION-CI, issue #603, card 3 of 3.
### Docs
`specs/README.md` gives the census and ratchet commands and the `plan_ref` rule. `CLAUDE.md` states when `cards.yml` runs.
## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ci-docs-scope.ps1 -SelfTest` (DoD): eight routes through both workflows | `ci-docs-scope: PASS` |
| A2 | same self-test: 21 mutated workflow texts, each with its named error | pass |
| A3 | `card-ratchet.ps1 -AidlcEntry D:/Projects/AIDLC/bin/aidlc.js -Base origin/master` (DoD) | `[RATCHET-PASS]`, exit 0 |
| A4 | `selftest.ps1 -Only 1,7` (DoD) | `[SELFTEST-ONLY-PASS] gates=1,7`; gate 7 lists the five ci-docs-scope.ps1 warnings that base a6900a51 lists |
| A5 | RED ac693dc7: the self-test part only, no cards.yml. Behavioural RED: lane script `behaviour-red.ps1` routes a push to master of a card citing an undeclared `[R12]` through every workflow with the candidate `Test-WorkflowRunsFor`, then runs the routed check-cards and ratchet steps under `bash -e` | self-test: exit 1, `ci-docs-scope selftest: cards.yml missing`. Behavioural on base a6900a51: exit 1, `FAIL: no workflow runs card validation on a push to master of specs/tasks/T9-CI-BAD.md`. On candidate 888df98a: exit 0, cards.yml routed, check-cards exit 0, ratchet step exit 1 `[RATCHET-BLOCK] blocking=1` |
| A6 | ratchet step under `bash -e`, npm and pwsh as functions | npm 7: step exit 7, ratchet not started; npm 0: ratchet started |
| A7 | both step commands under `bash -e` on scratch commits over 3ab73bc9 | clean card: 0, 0 `[RATCHET-PASS]`; undeclared R12: 0, 1 `[RATCHET-BLOCK]`; no dod_command: check-cards 1, ratchet skipped |
| A8 | `specs/README.md:35` (R10 a-c) and `:59` (R10 d), `CLAUDE.md:118` (R11) | reviewer-verified |
| A9 | M0 to M10 on temporary copies beside both workflows; worktree files keep their SHA-256 | M0 PASS `ci-docs-scope: PASS`<br>M1 KILLED: the `specs/**` probe<br>M2 KILLED: push of a card runs ci.yml<br>M3 KILLED: push of an archived card skips cards.yml<br>M4 KILLED: push of a card runs ci.yml<br>M5 KILLED: the push trigger renamed<br>M6 KILLED: push to dev runs cards.yml<br>M7 KILLED: a concurrency group<br>M8 KILLED: a literal `<sha>` as the checkout pin<br>M9 KILLED: a setup-node tag<br>M10 KILLED: an AIDLC ref `main` |
| A10 | `selftest.ps1 -Parallel` on 3ab73bc9 (base a6900a51) | 05:06:15Z to 05:26:54Z UTC: exit 0, `selftest: PASS`, five shards exit 0 over all 17 gates; no gate failed, so no base run |
