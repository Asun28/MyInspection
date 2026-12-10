---
id: T0-CLAUDE-MD-AIDLC-WORKFLOW
title: CLAUDE.md teaches the aidlc loop as the delivery workflow, names the old scripts that no longer run for new cards, and carries the current aidlc section
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - CLAUDE.md
  - specs/tasks/T0-CLAUDE-MD-AIDLC-WORKFLOW.md
requirements:
  - R1. The candidate CLAUDE.md shall equal CLAUDE.md at c4510781 with each base line range of the section Replacement text replaced by its block, in order, and with no other line changed; the ranges shall be the 19 ranges that the DoD names.
  - R2. The replacement text shall name the aidlc loop as the delivery workflow for new cards, shall name the scripts that no longer run for new cards (task.ps1, review.ps1, post-merge.ps1 r5 and retire), and shall say that the other scripts stay as tools.
  - R3. The replacement text shall state that a card's plan_ref names Markdown under plans/ or docs/plans, and that a card whose design lives elsewhere gets a plan under plans/ that points to that design.
  - R4. The block for base lines 252-323 shall equal the text of templates/CLAUDE.aidlc.md of the AIDLC repository at e25de50a without its leading and trailing blank lines.
  - R5. The replacement text shall keep every rule of the replaced lines that still applies, as the section Kept and dropped lists, and shall make no claim about aidlc that the section Facts does not support.
  - R6. Selftest gates 11, 14, 15, 16 and 17post shall pass on the candidate; the candidate CLAUDE.md shall keep the texts that gates 15s(r) and 17z read.
forbid:
  - A change outside allow_paths, to another card, to scripts/, .claude/, .github/, docs/, plans/ or aidlc.config.json, or to the AIDLC repository; a finding against one of those files becomes a follow-up issue
  - A change to a CLAUDE.md line outside the 19 base ranges, in particular the Tier-1 lessons section 经验铁律 (lessons.ps1 parses it) and the heading 当前阶段 (post-merge.ps1 anchors on it)
  - Text in the block for base lines 252-323 other than the template text of R4
non_goals:
  - "Retiring the task-loop skill, the route-new-work hook or scripts/task.ps1, review.ps1 and post-merge.ps1; CLAUDE.md only stops teaching them for new cards. The route-new-work hook text still names task-loop; the entry pointer says to use the aidlc loop instead."
  - "Rewriting the doc_sync or plan_ref fields of other cards. On c4510781, 40 todo cards keep a plan_ref outside plans/ and docs/plans; each gets a plan under plans/ when it runs."
  - "Syncing .claude/skills/aidlc-loop with the AIDLC repository. The Delivery workflow section says that its Tier S / scaffold-core rule does not apply here."
  - "Editing the Tier-1 lessons that name review.ps1 (L21, L205, L266); the item Older text of the Delivery workflow section says which rules apply."
  - "The three relative links of docs/DELIVERY-LOG.md; T0-DELIVERY-LOG-LINKS fixed them in PR 525 (c1533110)"
  - "Translating Chinese lines that this card does not replace; docs/DEVOPS-WORKFLOW.md, docs/QUALITY-RUBRIC.md and docs/TASK-BOARD.md stay as they are"
acceptance:
  - "A1 [R1][R4][R6] The node check of the DoD reads CLAUDE.md at the pinned commit c4510781 with git show, finds exactly the 19 block ranges it names, finds that the block 252-323 has the sha256 of the template text, applies the blocks, and finds the candidate CLAUDE.md equal line for line. It also finds one CLAUDE.md line with [SHIP-MANUAL-RESUME], then fresh R3, then workflow/run-attempt/PR/jobs (the text of selftest 15s(r)), and finds ReviewModel and ReviewEffort (the texts of selftest 17z). It prints [DOD-PASS] (dod)."
  - "A2 [R2][R3][R5] Each block drops only what the section Kept and dropped marks as dropped and keeps every rule it marks as kept; the blocks make no claim about aidlc that the section Facts does not support (reviewer-verified against the diff)."
  - "A3 [R6] pwsh -NoProfile -File scripts/selftest.ps1 -Only 11, -Only 16 and -Only 14 each exit 0 (dod). Gate 14b still finds the literal 17 闸 on the unchanged base line 152. Gates 15 and 17post take longer than the DoD allows, so pwsh -NoProfile -File scripts/selftest.ps1 -Only 15 and -Only 17post each exit 0 in the card worktree on the candidate, and Attempt evidence holds their result lines (reviewer-verified)."
  - "A4 RED first - on the base c4510781 with this card file, the DoD exits 1 with [DOD-FAIL] CLAUDE.md line 6 differs from base c4510781 with the blocks of this card; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the node check exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
  - "A6 git diff --name-only from the base to the candidate lists only CLAUDE.md and specs/tasks/T0-CLAUDE-MD-AIDLC-WORKFLOW.md (reviewer-verified against the diff)."
dod_command: node -e "const fs=require('fs'),cp=require('child_process'),cr=require('crypto');const B='c4510781de84d0e77b8e04c14f958deef12cb88f',C='specs/tasks/T0-CLAUDE-MD-AIDLC-WORKFLOW.md',R='6-6,10-12,46-46,75-75,82-82,84-84,105-117,121-124,154-154,163-163,213-213,216-216,222-222,232-232,234-234,236-236,237-237,246-246,252-323',H='0ba88c6682cabec114c74f820260f6bbfbcac3185d25fe9171becf890ec9ca09',N=String.fromCharCode(10);const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const n=s=>{s=s.split(String.fromCharCode(13)).join('');return s.charCodeAt(0)===65279?s.slice(1):s};const base=n(cp.execFileSync('git',['show',B+':CLAUDE.md'],{encoding:'utf8',maxBuffer:1<<26})).split(N);const reps=[];let cur=null;for(const l of n(fs.readFileSync(C,'utf8')).split(N)){const m=/^~~~text CLAUDE[.]md ([0-9]+)-([0-9]+)/.exec(l);if(m&&m[0]===l){if(cur)f('block '+cur.a+'-'+cur.b+' is not closed');cur={a:+m[1],b:+m[2],t:[]};continue}if(cur&&l==='~~~'){reps.push(cur);cur=null;continue}if(cur)cur.t.push(l)}if(cur)f('block '+cur.a+'-'+cur.b+' is not closed');const got=reps.map(r=>r.a+'-'+r.b).join(',');if(got!==R)f('the block ranges are '+got+', expected '+R);let p=0;for(const r of reps){if(r.a<=p||r.b<r.a||r.b>base.length)f('block '+r.a+'-'+r.b+' overlaps, descends or leaves the base');p=r.b}if(cr.createHash('sha256').update(reps[reps.length-1].t.join(N)).digest('hex')!==H)f('block 252-323 is not the aidlc template text');const e=[];let i=1;for(const r of reps){while(i<r.a)e.push(base[i++-1]);e.push(...r.t);i=r.b+1}while(i<=base.length)e.push(base[i++-1]);const g=n(fs.readFileSync('CLAUDE.md','utf8')).split(N);for(let k=0;k<Math.max(e.length,g.length);k++)if(e[k]!==g[k])f('CLAUDE.md line '+(k+1)+' differs from base c4510781 with the blocks of this card');if(!g.some(L=>{const a=L.indexOf('[SHIP-MANUAL-RESUME]'),b=L.indexOf('fresh R3',a),c=L.indexOf('workflow/run-attempt/PR/jobs',b);return a>=0&&b>a&&c>b}))f('CLAUDE.md has no line with the [SHIP-MANUAL-RESUME] text that selftest 15s(r) reads');for(const w of ['ReviewModel','ReviewEffort'])if(!g.some(L=>L.includes(w)))f('CLAUDE.md does not name '+w+', which selftest 17z reads');console.log('[DOD-PASS] CLAUDE.md equals base c4510781 with '+reps.length+' blocks; block 252-323 is the aidlc template text; the selftest 15s(r) and 17z texts are present')" && pwsh -NoProfile -File scripts/selftest.ps1 -Only 11 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 16 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 14
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the 19 named block ranges, finds the block 252-323 equal to the aidlc template text by sha256, and finds the candidate CLAUDE.md equal to CLAUDE.md at c4510781 with the blocks applied; it also finds the texts that selftest 15s(r) and 17z read. Selftest gates 11 (cross-links), 16 (lesson ids) and 14 (counts, budgets and config) each exit 0. On c4510781 with this card file the node check exits 1 with [DOD-FAIL] CLAUDE.md line 6 differs from base c4510781 with the blocks of this card.
review_gate: codex {verdict:pass}
budget: 180
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the node check exit 1 with its line, and an unchanged copy must exit 0. Each copy starts from the candidate bytes, checked by SHA-256.
sweep: "Every CLAUDE.md line at c4510781 that names task.ps1, post-merge.ps1 r5 or retire, review.ps1 as the R3 gate, task-loop as the card driver or as a step that runs, TASK-BOARD as a current record, codex-review, ReviewModel or ReviewEffort, the R1-R5 loop, the route-new-work entry or the _guard.ps1 gh check is in a block, except - line 97 (a historical pointer into the TASK-BOARD plan of 2026-09-06); line 145 (cites task-loop steps 1.5 and 3.5 to place two skills); line 211 (the post-merge.ps1 prune exception, still valid); lines 195 to 203 (Tier-1 lessons, parsed by lessons.ps1; the item Older text covers L21, L205 and L266). aidlc cards impact on c4510781 (2026-12-10) lists no test file and two todo cards that declare CLAUDE.md, T0-MAIN-CHECKOUT-READONLY and T0-RECEIPT-LOSS-FOUNDATION. Both are scaffold-workflow cards with pwsh DoDs and unmet dependencies, and neither runs before this rewrite."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-CLAUDE-MD-AIDLC-WORKFLOW

## Deliverable
One change to CLAUDE.md that replaces 19 base line ranges with the English blocks of the section Replacement text.
After it, CLAUDE.md teaches the aidlc loop as the delivery workflow for new cards. It names the old scripts that no
longer run for new cards and says which scripts stay as tools. It states the plan_ref rule. Its section AI-native SDLC
(aidlc) equals the current aidlc template.

## Why
GitHub issue 516. Since PR 514 (9241f258, card T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG), cards ship through the aidlc loop on
the `github` ship path. CLAUDE.md still teaches `scripts\task.ps1` phases, R3 through `review.ps1`, R5 doc sync through
`post-merge.ps1 r5` and `docs/TASK-BOARD.md` as a current record. Every session loads these lines and can follow them.

Owner rulings:
- 2026-12-09: new work uses the aidlc loop and is written in English. Old records may stay in Chinese; edited text may
  move to English.
- 2026-12-10, in session, on issue 516: "rewrite to line up the new aidlc".
- 2026-12-10, AIDLC issue 947: a plan source stays Markdown under plans/ or docs/plans. A card whose design lives
  elsewhere gets a plan under plans/ that points to that design, as plans/app-boundary-assembly.md does.

The section AI-native SDLC (aidlc) of CLAUDE.md is the template from before AIDLC PR 204. `aidlc init` skips a CLAUDE.md
that already has the section, so this card copies the current template by hand.

The issue also names three links of docs/DELIVERY-LOG.md. T0-DELIVERY-LOG-LINKS fixed them in PR 525, so this card does
not touch that file.

## Facts read on c4510781 (2026-12-10)
- CLAUDE.md is unchanged since 9e50de5e. It has 323 lines and ends with a newline.
- `aidlc.config.json`: `shipPath` github, `worktreeRoot` `D:\wt\MyInspection`, `plansDir` plans, `github.requiredChecks`
  [required], `github.requireVerdict` true, `gateRequired` true, `preReview.command` [], `formalReview.command`
  `codex exec -m gpt-6-astra` with `formalReview.effort.default` medium, fallback `claude -p --model claude-opus-5-5`.
- AIDLC docs/OPERATIONS.md, Fallback reviewer: the fallback runs only while the primary is held on quota.
- AIDLC `src/delivery/worktree.ts`: the PREPARE directive names `git worktree add -b <card id> <worktreeRoot>\<card id>`.
- AIDLC `src/delivery/github-ship.ts`: the github path pushes the card branch and opens the PR with the card's
  `## PR summary`. It squash-merges with `gh pr merge --squash --match-head-commit` after each required check concludes
  success and every other reported check ends success, neutral or skipped. `github.requireVerdict` needs the
  candidate-bound R3 verdict.
- AIDLC docs/OPERATIONS.md: `aidlc review r3` refuses to dispatch when a changed path lies outside `allow_paths`.
- AIDLC `src/review/mutants.ts` `dodCall`: on the github path the DoD runs with `shell: true` (cmd.exe on Windows).
- AIDLC `src/artifacts/card.ts`: `aidlc cards validate` reports `[CARD-PLAN-REF]` for a `plan_ref` that is not Markdown
  under `plansDir` or `docs/plans`; it blocks a card that is not merged and not superseded.
- AIDLC `aidlc card close`: `--metadata` writes `status: merged` in the card of the main checkout, and the session
  commits it; `--lesson` appends one line to `docs/LESSONS.md`; `--skip-lesson` records why there is none.
- AIDLC `src/scaffold/init.ts`: `aidlc init` appends `templates/CLAUDE.aidlc.md` only when CLAUDE.md lacks the heading
  `## AI-native SDLC (aidlc)`. The template last changed in e25de50a. Its text, CR and BOM removed and trimmed, has
  sha256 `0ba88c6682cabec114c74f820260f6bbfbcac3185d25fe9171becf890ec9ca09`.
- AIDLC `src/artifacts/card.ts` `computeTier`: with `tierPaths.tierS` empty, as in `aidlc.config.json`, every card
  computes tier S. `aidlc cards validate --card T0-CLAUDE-MD-AIDLC-WORKFLOW` reports `tier=S`.
- `.claude/skills/aidlc-loop/card-loop.md` PREPARE and `arc.md` route Tier S and scaffold-core cards to task-loop.
  `.claude/hooks/route-new-work.ps1` still answers the trigger phrase with routes to task-loop R1-R5.
- `.github/workflows/ci.yml`: push and pull_request on [main, master]; the push side ignores `**.md` and `docs/**`.
  Job `required` needs `verify`. The step E2E verify gate runs unless `scripts/ci-docs-scope.ps1` reports docs-only.
  The step Validate task cards runs `scripts/check-cards.ps1`. `scaffold-selftest.yml` has no pull_request trigger.
- `docs/TASK-BOARD.md` last changed in f9a47d3e (2026-11-27).
- `scripts/check-cards.ps1` rejects a `branch` field that differs from the id and a `worktree` whose last segment
  differs from it. `scripts/_config.ps1` sets `GhAccount = 'Asun28'`.
- `scripts/selftest.ps1`: gate 11 checks that each `docs/`, `specs/`, `scripts/`, `.claude/` and `.github/` path in
  CLAUDE.md exists; gate 14b needs the literal `17 闸` in CLAUDE.md (base line 152 keeps it); gate 14e and gate 11b skip
  downstream (no CLAUDE.template.md); gate 16 checks each L-id.
- `scripts/selftest.ps1` pins two more CLAUDE.md texts and skips neither downstream. Gate 15s(r) (line 11030) needs one
  line that matches `\[SHIP-MANUAL-RESUME\].*fresh R3.*workflow/run-attempt/PR/jobs`; base line 154 holds it. Gate 17z
  (lines 14771-14773, region 17post) needs the strings `ReviewModel` and `ReviewEffort`; base line 111 holds them.
- On the prototype of this card, `selftest.ps1 -Only 15` passed in 649 s and `-Only 17post` passed in 1243 s. Each
  exceeds the 540 s DoD timeout of the loop, so the DoD checks their CLAUDE.md texts and A3 records the gate runs.
- `.github/workflows/ci.yml`, for a PR that `scripts/ci-docs-scope.ps1` reports as docs-only: the steps Validate task
  cards, Validate archive card index and Secret-leak gate run; the Python, Pytest, Java, Android SDK, Gradle, license
  and E2E verify steps are skipped.

## Kept and dropped
| Base lines | Dropped (scaffold workflow) | Kept |
| --- | --- | --- |
| 6 | "R1-R5 delivery workflow" | the summary of what the file holds |
| 10-12 | the trigger phrase as the entry for new work | the route-new-work hook, its size question and its funnel, as aids |
| 46 | task.ps1 locating the card | branch and worktree derived from the card id; display-only fields; the check-cards drift check |
| 75 | DEVOPS-WORKFLOW.md as the current loop manual | the file, as the manual of the scripts kept as tools |
| 82 | QUALITY-RUBRIC.md as the current R3 rubric | its two principles; REVIEW.md named for the aidlc R3 |
| 84 | the R1-R5 account as current | the pointer, as a record and not a second source of truth |
| 105-117 | task.ps1 phases, review.ps1 and its codex-review status as the R3 gate, ReviewModel and ReviewEffort as the R3 pin, post-merge.ps1 r5 and retire, the R1, R2 and R5 labels, `.venv` and `node_modules` per worktree (aidlc may use the main checkout's `.venv` and links its `node_modules`) | worktree per card, TDD, R3 by Codex with a pinned model, ReviewModel and ReviewEffort named as settings of review.ps1 only (selftest 17z), the CI trigger shape, the 17-gate union, the full local selftest for meta-layer changes, the push-side and pre-push layers, R4 test hygiene, post-merge.ps1 prune; new: the template differences of this repository |
| 121-124 | the heading's pointer to DEVOPS-WORKFLOW.md §7; task-loop as the card driver; the codex plugin as the sole reviewer | scripts as the shared deterministic layer, guard-frozen, Codex as the R3 reviewer |
| 154 | the scaffold ship scope gate; the long recovery sentence | check-scope.ps1 as a diagnostic, its decision core and exit rule; the [SHIP-MANUAL-RESUME] recovery, as the rule for a scaffold-workflow card (selftest 15s(r)) |
| 163 | TASK-BOARD as a current table | the ADR pointers; TASK-BOARD as the record up to 2026-11-27 |
| 213 | the task.ps1 -Phase start overlap stop | the live-work rule (L218) and the dirty-worktree hook |
| 216 | the r5 and retire scope as a current rule | the two owner rulings, as covering only those PRs |
| 222 | `_guard.ps1` as a check of every gh call | the personal-account rule |
| 232 | the pre-ship evidence audit of task-loop step 4.7 | every Fable routing rule |
| 234 | ReviewEffort in _config.ps1 | every effort rule; the Codex R3 effort now in aidlc.config.json |
| 236 | review.ps1; the R3 seat pinned at gpt-5.6-sol | Codex R3 as the independent gate (L26), the subagent routing, no small tier |
| 237 | TASK-BOARD as the per-card routing truth; the R3 seat in _config.ps1; the scaffold context pack | the fleet list, reviewer independence |
| 246 | R1-R5, task-loop, task.ps1 and review.ps1 as gates | work in the card worktree; DoD, R3 and CI as gates |
| 252-323 | the old aidlc template text; the deadline line and the companion-skill line (both in `.claude/skills/aidlc-loop/SKILL.md`) | every rule of the current template; the lessons rule, moved to the Closure item of the Delivery workflow section |

## Replacement text
The DoD applies these blocks in order. A block header `~~~text CLAUDE.md <a>-<b>` replaces base lines a to b
(1-based, inclusive) with the lines up to the next `~~~` line. The header ranges are fixed by R1. An R3 repair may
change the text of a block within R2, R3 and R5, except the block 252-323 (R4); the PR then states each change.

~~~text CLAUDE.md 6-6
> EN: This file is the resident agent contract that every Claude Code session loads. It indexes file placement, naming, hard boundaries, key invariants and the delivery workflow (the aidlc loop). Details live in `docs/` and `specs/`.
~~~

~~~text CLAUDE.md 10-12
> **Entry pointer**: new work starts with `aidlc goal new "<request>"`, which routes it by size and kind (section AI-native SDLC (aidlc) below).
> The trigger phrase `根据脚手架` still fires the `UserPromptSubmit` hook `route-new-work` (`.claude/hooks/route-new-work.ps1`). Its size question (`ProjectTier` in `scripts/_config.ps1`) and its funnel skills can help shape an idea.
> Its injected text still sends cards to `task-loop` and R1-R5. Run cards through the aidlc loop instead.
~~~

~~~text CLAUDE.md 46-46
- Branch and worktree names are never chosen by hand. Both come from the card id: branch `<ID>` and worktree `<worktreeRoot>\<ID>` (`worktreeRoot` in `aidlc.config.json`), as the aidlc PREPARE directive names them. A card's `branch` and `worktree` fields are display only, and `check-cards.ps1` rejects drift from the id.
~~~

~~~text CLAUDE.md 75-75
1. `docs/DEVOPS-WORKFLOW.md`: operating manual of the scaffold workflow (`task.ps1`, `review.ps1`, `post-merge.ps1`). New cards follow the aidlc loop (section Delivery workflow). The manual still documents the scripts that stay as tools.
~~~

~~~text CLAUDE.md 82-82
8. `docs/QUALITY-RUBRIC.md`: the R3 rubric of the scaffold workflow (`review.ps1`): block when unsure, and give evidence for every reason. The aidlc R3 reviews under `REVIEW.md`.
~~~

~~~text CLAUDE.md 84-84
   - Companion reading: `docs/HARNESS-LIFECYCLE-AND-R3-DIAGNOSIS.md` walks through the scaffold workflow step by step (requirement, design and tech debt, card, R1-R5, PR and merge) and holds the R3 timing evidence of PR #20. It is a record, not a second source of truth. Where it conflicts, this index and the aidlc loop decide.
~~~

~~~text CLAUDE.md 105-117
## Delivery workflow (each card)
Cards run through the aidlc loop: skill `.claude/skills/aidlc-loop/SKILL.md`, the commands of the section AI-native SDLC (aidlc) below, and the settings in `aidlc.config.json`.
- **Not run for new cards**: `scripts\task.ps1 -Phase start|ship|cleanup`, `scripts\review.ps1`, and `scripts\post-merge.ps1 r5` and `retire`. `docs/DEVOPS-WORKFLOW.md` and `docs/DELIVERY-LOG.md` keep the record of that scaffold workflow. The other scripts stay as tools, for example `scripts\verify.ps1` (the CI E2E verify gate), `scripts\check-cards.ps1` (a CI step), `scripts\selftest.ps1` and `scripts\post-merge.ps1 prune` (deletes merged card branches; see section 执行边界).
- **Tier S and scaffold-core cards**: the aidlc-loop skill rule "Tier S / scaffold-core => task-loop" (`card-loop.md` PREPARE, `arc.md`) does not apply here. Every new card runs through the aidlc loop and ships on the `github` path.
- **Plans**: a card's `plan_ref` names a Markdown file under `plans/` or `docs/plans/`, the only plan sources the aidlc context pack reads (owner ruling, AIDLC issue 947). A card whose design lives elsewhere, such as `specs/`, `docs/adr/`, `context/DESIGN.md` or `docs/TASK-BOARD.md`, gets a plan under `plans/` that points to that design. `plans/app-boundary-assembly.md` is the example. `aidlc cards validate` refuses any other `plan_ref` on a card that is not merged or superseded (`[CARD-PLAN-REF]`).
- **Worktree**: code changes happen in the card worktree, never in the main checkout.
- **TDD**: write the failing test first, make it pass, then refactor; contract tests with mocks pass 100%. aidlc runs the card's `dod_command` through the platform shell (cmd.exe on Windows). `aidlc card attempt` records the RED and DoD receipts.
- **R3 review**: `aidlc review r3 <ID>` runs `formalReview` of `aidlc.config.json` under `REVIEW.md`: Codex `gpt-6-astra`, and `claude-opus-5-5` only while Codex is held on quota. The argv pins the model, so a user-level `~/.codex/config.toml` cannot change it. A missing or malformed verdict blocks the ship. `preReview.command` is empty, so no R2 pre-review runs. `ReviewModel` and `ReviewEffort` in `scripts/_config.ps1` pin only the reviewer of `scripts\review.ps1`; aidlc does not read them.
- **Ship**: on the `github` ship path aidlc pushes branch `<ID>` and opens the PR with the card's `## PR summary` as its text. It squash-merges the PR after the check `required` concludes success, every other reported check ends success, neutral or skipped, and the R3 verdict binds the candidate.
- **Closure**: `aidlc card close <ID>` records the closure steps, and the session commits the card's `status: merged` on master. `aidlc card close --lesson` appends at most one line to `docs/LESSONS.md`, only when a review block or an incident taught a rule the playbook did not state; otherwise `--skip-lesson` records why. PREPARE reads `docs/LESSONS.md` once per card. Past lines are never rewritten.
- **Old `doc_sync` steps**: closure does not update `docs/TASK-BOARD.md`. A `doc_sync` value that asks for the TASK-BOARD row, a CLAUDE.md current-stage line or `post-merge.ps1 r5` belongs to the scaffold workflow, and the session does not do it.
- **CI**: `ci.yml` runs on push and pull request for `[main, master]`; a push that changes only `.md` files or `docs/` skips it. The required check `required` aggregates the `verify` job. `scaffold-selftest.yml` runs on a default-branch push to its paths, daily and as a manual canary, never on a pull request. Its matrix sets the shards and timeouts of both OSes, and their union covers all 17 gates (checks 8.2d, 8.2e and 8.2h). A meta-layer change still needs a full local selftest before merge, besides the card DoD, verify and R3.
  The push trigger detects after the fact; it does not block a push. Without an enforceable ruleset (free private repository), a failing direct push turns red. This matters most for the secret-leak gate: a leaked key must be found before it can be rotated.
  Only two layers enforce before a push: the local pre-push hook that `gh-bootstrap.ps1` installs (only in clones that have it) and a server-side ruleset (needs GitHub Pro or a public repository).
- **Test hygiene (R4)**: prune redundant tests by surviving mutants (each card's `hygiene` field).
- **Where this repository differs from the template**: the section AI-native SDLC (aidlc) is the generic aidlc text. Here a card's `dod_command` runs the checks that card names; it runs a typecheck only when the card names one. For a PR that `scripts/ci-docs-scope.ps1` classifies as docs-only, CI skips Pytest, the Gradle build, the license gate and E2E verify; the card checks and the secret-leak gate still run.
- **Older text**: a Tier-1 lesson (section 经验铁律) or another section that names `task.ps1`, `review.ps1`, ship rounds or a review outside the configured gates describes the scaffold workflow. For new cards, the aidlc loop and the hard limits of the section AI-native SDLC (aidlc) decide.
~~~

~~~text CLAUDE.md 121-124
### Delivery layer (scripts, skills and hooks)
- **Scripts** are deterministic, and CI, people and Claude run the same scripts. **`.claude/skills/aidlc-loop`** drives a card ("do or ship <ID>"). **`.claude/skills/task-loop`** drives the scaffold workflow and is not used for new cards.
  **`.claude/hooks/guard-frozen.ps1`** (PreToolUse) refuses edits to frozen paths (`FrozenPaths` in `scripts/_config.ps1`).
  **Codex** is the R3 reviewer that `aidlc review r3` calls; `formalReview` also names its quota fallback.
~~~

~~~text CLAUDE.md 154-154
- **Scope check** (changes within the card's `allow_paths`; decision core `scripts/_scope.ps1`; exits non-zero when out of scope or undecidable; never fetches): diagnostic `pwsh -NoProfile -File scripts\check-scope.ps1 -TaskId T1-FOO -Base master` (`-Local` checks the local tree). `aidlc review r3` refuses to dispatch a candidate that changes a path outside `allow_paths`. A scaffold-workflow card stopped by `-NoAutoMerge` finishes only through the `[SHIP-MANUAL-RESUME]` command it printed: the same `task.ps1 -Phase ship`, decided by fresh R3 and the exact CI workflow/run-attempt/PR/jobs identity (`docs/DEVOPS-WORKFLOW.md`).
~~~

~~~text CLAUDE.md 163-163
| `docs/adr/0001–0004`, `docs/adr/0006-offline-security-backup-hardening.md`; `docs/TASK-BOARD.md` | Design decisions; the task and model routing table of the scaffold workflow, last changed 2026-11-27 (each card records its own status) |
~~~

~~~text CLAUDE.md 213-213
- **Work held by another session (L218)**: before you start, resume, split or edit a card, run `scripts/live-work.ps1 -TaskId <id>`. Before a reset, a clean or a worktree deletion, run `scripts/live-work.ps1`. If it reports a change by another session in the last 48 hours, stop and ask the user which session holds the work. Do not take it over, reset it or split it. The PreToolUse dirty-worktree hook (`.claude/hooks/guard-dirty-worktree.ps1`) asks the user before a discarding git command that it recognizes runs in a worktree with uncommitted changes. Its header comment lists those commands (reset --hard, checkout -f, restore, clean -f, stash and others); for clean -x and -X, ignored files count too. The hook asks and never refuses; like guard-frozen, it is best effort, not a gate.
~~~

~~~text CLAUDE.md 216-216
- **Merge without R3 (owner rulings 2026-09-25 and 2026-09-26)** covered only the r5 and retire PRs of `post-merge.ps1` (scope in its header comment, refusal `[POST-MERGE-SCOPE]`). The aidlc loop opens neither, and every card PR merges only after R3.
~~~

~~~text CLAUDE.md 222-222
- **GitHub operations use only the personal account set in `scripts/_config.ps1`** (never an organization account). The scaffold scripts check it through `scripts/_guard.ps1` before each gh call. aidlc does not run that check; its gh calls use the active `gh` account.
~~~

~~~text CLAUDE.md 232-232
- **Fable 5** (`claude-fable-5`) = long autonomous or multi-card runs: it sends independent subtasks to parallel subagents while the main line continues, and every lesson goes into the lessons chain. Use Fable **only** for a multi-card arc, work longer than one session, or vague scoping that needs autonomous breakdown. Routine clear-spec work stays with Sonnet, because Fable costs more. When to dispatch and when to reuse a long-lived subagent: `docs/references/claude-fable-5-prompting-llms.txt`. The pre-ship evidence audit of task-loop step 4.7 does not run for new cards: the aidlc loop reviews a candidate only through its configured gates.
~~~

~~~text CLAUDE.md 234-234
- **Effort**: routine model-in-the-loop steps run at low effort (Fable at low effort often beats older models at xhigh); only the most demanding work runs at xhigh. **Inside a loop or retry body the cap is high**: xhigh is for a one-off review or the hardest single point, never for a step a loop repeats. **Opus 5.5 code review starts at `medium`**: in official tests its `medium` matched or beat the `high` of Opus 5 on coding and knowledge-work evals. Early testers also report stronger reviews with fewer false positives, and at the same level it thinks more. A Tier-S or security-surface change may use `high`; `xhigh` and `max` are only for work with a measured gain (task-loop skill, section 回合何时结束). The Codex R3 effort is `formalReview.effort` in `aidlc.config.json` (default `medium`).
~~~

~~~text CLAUDE.md 236-236
- **The independent review gate is still Codex R3** (a second, independent model, not Opus reviewing itself, L26), run by `aidlc review r3` with the model pinned in `formalReview` of `aidlc.config.json`. Only while Codex is held on quota does the `formalReview` fallback, Claude Opus 5.5, review instead. **Route subagents by the kind of task, not one tier for everything**: `gpt-5.6-sol` = production-grade implementation, architecture decisions, security review and final review (no lower tier on a security surface); `gpt-5.6-terra` = repository exploration, reading docs through and large read-only digestion (with the item above: return only conclusions, do not flood the main context). **No small fast tier**: a small model does not check deeply enough for gates or security surfaces. Small clear work stays with Sonnet at low effort, or still goes to `gpt-5.6-sol`. Dispatch forms, including the `.ps1` shim trap on Windows: `docs/DELIVERY-CHAINS.md`, section "Codex 子代理派工".
~~~

~~~text CLAUDE.md 237-237
- **Execution fleet of this project** (cost routing): DeepSeek V4 Pro is the default workhorse for clear-spec or mechanical cards, at the best cost. Opus 5 takes design-heavy or novel single points (camera, PDF composer, encryption format). Sonnet 5 at max effort takes standard Compose screens and mid-level logic. GPT-5.6 Terra is the mid-level backup and digests large read-only input. GPT-5.6 Luna Max takes light content and cross-checks. `docs/TASK-BOARD.md` holds the per-card first choice, backup and effort of the scaffold workflow, last changed 2026-11-27. The aidlc loop does not read that routing: the session builds a card, or an arc starts an `implementer` subagent with the `run-card` directive (`.claude/skills/aidlc-loop/arc.md`). **The R3 reviewer never writes the card it reviews**, so the review stays independent.
~~~

~~~text CLAUDE.md 246-246
- Work runs through the aidlc loop (skill `aidlc-loop`), and code is written in the card worktree. The gates are the card DoD, `aidlc review r3` and the CI check `required`, which aggregates the `verify` job. Its E2E `scripts\verify.ps1` step runs unless `scripts/ci-docs-scope.ps1` reports the change as docs-only.
~~~

~~~text CLAUDE.md 252-323
## AI-native SDLC (aidlc)

This repository runs the AI-native SDLC loop. State lives in `.aidlc/` (main
checkout, gitignored) and is owned by the `aidlc` CLI; never edit it by hand.
Skill: `.claude/skills/aidlc-loop/SKILL.md`. Review policy: `REVIEW.md`.

### Commands
- `aidlc doctor`                       preflight: git, gh, state dir, interrupted writes
- `aidlc goal new "<request>"`         intake + routing (size, kind, target, modules)
- `aidlc next --goal <id>`             one JSON directive: the only next move
- `aidlc report --goal <id> --result <...>`  commit the outcome of that move
- `aidlc board --goal <id>`            regenerate the board view (never the truth)
- `aidlc cards validate`               card registry checks (`check-cards` compatible)
- `aidlc evals run --threshold 0.9`    continuous evals over `evals/*.json`
- `aidlc audit verify --goal <id>`     journal chain, operations, manifest, level
- `aidlc release start --goal <id>`     release attempt for the target set by `aidlc goal new --target`
- `aidlc monitor check --bands bands.yaml --data <file>`  control bands -> intent
- `aidlc orch`                         orchestrator directive: lanes, items, holds (skill `orch`)
- No `aidlc` on PATH: run `node <aidlc checkout>/bin/aidlc.js` in its place, or `npm link` in that checkout; `aidlc init` prints the path.

### Artifact chain (each stage commits what the next consumes)
intent/<slug>.md -> specs/<slug>.md -> plans/<slug>.md -> specs/tasks/<id>.md
(cards) -> diff/PR -> review verdict -> release evidence -> incident intent.
The plan is the single source of truth; cards are its machine-checkable
projection. Findings from monitoring re-enter as intent.md.

### Verifying your work
- Test: the card's `dod_command` runs the typecheck and the card's own
  tests, all green. The full suite and the build run in CI on every
  candidate; run them locally only when the change can break them in a way
  the card's tests cannot show.
- Lint: zero warnings where a lint gate exists.
Paste the DoD output before reporting a task complete. The card machine
refuses SHIP without a DoD receipt; the Stop hook only reminds.

### Hard limits
- Never weaken, skip or delete tests to go green; if a test fails, fix the code, not the test.
- "Done" has exactly one definition: the machine gate passed (DoD, review,
  CI, integrated acceptance). Green cards alone do not deliver a goal.
- No `--no-verify`; no force-push, reset --hard or history rewrite on shared
  branches; never rebase or amend receipt-bound or published history.
- Stop and confirm before hard-to-reverse actions or scope changes;
  production, tag/publish and data operations require recorded authority.
- Maker/checker deadlock: after two rounds of mutual non-acceptance, stop
  for a human ruling; do not fan out reviewers or switch accounts.
- A review ruling (`aidlc review rule`) is recorded only on the owner's instruction in the session.
- Review a candidate only through the configured gates (`aidlc review r3`,
  and `aidlc review pre` first where `preReview.command` is set); run no
  other review of it.
- After a card run starts, a session does not change the card's contract on
  its own. The owner's amendment is recorded with `aidlc card amend` and a
  stopped run continues with `aidlc card continue`, each only on the owner's
  instruction in the session or under a delegation the owner gave and the
  record names. A point the card does not cover and the owner does not amend
  becomes a follow-up issue.
- Never echo or commit secrets; never fabricate endpoints, keys or results.
- Never feed a script to an interpreter on standard input (`python -`, a
  heredoc into `node`): write it to a file outside the worktree and run the
  file.
- Leave no process running: before you report, find any process you started
  that has not ended, check it is that process, stop its tree by pid (never
  by name) and name it in the report.

### Docs
When adding, removing or renaming files, commands or flags, grep `docs/` and
`README.md` for stale references and fix them in the same commit.

### Writing density
Applies to everything written in or about this repository: chat output,
PR titles and bodies, commit messages, code comments, docs, cards, skill
files, changelog entries.

No mannered prose: metaphor or flourish in place of a direct statement, such
as "a dial worth turning" for "a parameter worth varying". It makes the
reader work harder and carries connotations the writer did not choose. When
a literal phrase is available, use it. Remove mannered prose wherever you
find it in text you are editing.

New card/doc prose, not chat/console output: STE-inspired targets. Result
first. One action or fact per sentence. At most 25 words a sentence (literal
= 1); 40 per EARS requirement. Name actors in active voice. One term per
thing. No openers or recaps. Keep needed conditions, exceptions and exact
terms over brevity. Targets, not gates or reason to rewrite old prose.
~~~

## Mutants (hygiene)
Each mutant changes one copy of the candidate CLAUDE.md or card file, in its own directory outside the repository. The
node check runs there with `GIT_DIR` set to the repository, so `git show` reads the pinned base.

| Mutant | Change | Expected node check line |
| --- | --- | --- |
| M1 | change one character of the unchanged base line 152 in CLAUDE.md | `[DOD-FAIL] CLAUDE.md line <n> differs ...` at the candidate line of base line 152 |
| M2 | put base line 246 back in place of its block in CLAUDE.md | `[DOD-FAIL] CLAUDE.md line <n> differs ...` at that line |
| M3 | delete the line `- **Worktree**: ...` of the block 105-117 in CLAUDE.md | `[DOD-FAIL] CLAUDE.md line <n> differs ...` at that line |
| M4 | append one line at the end of CLAUDE.md | `[DOD-FAIL] CLAUDE.md line <n> differs ...` past the expected end |
| M5 | change one word of the block 237 in CLAUDE.md | `[DOD-FAIL] CLAUDE.md line <n> differs ...` at that line |
| M6 | remove the closing `~~~` of the block 6-6 in the card copy | `[DOD-FAIL] block 6-6 is not closed` |
| M7 | change the header of the block 222-222 to 221-222 in the card copy | `[DOD-FAIL] the block ranges are ..., expected ...` |
| M8 | change one character of the block 252-323 in the card copy and in CLAUDE.md | `[DOD-FAIL] block 252-323 is not the aidlc template text` |
| M9 | delete the `[SHIP-MANUAL-RESUME]` sentence of the block 154 in the card copy and in CLAUDE.md | `[DOD-FAIL] CLAUDE.md has no line with the [SHIP-MANUAL-RESUME] text that selftest 15s(r) reads` |
| M10 | delete the `ReviewModel` sentence of the block 105-117 in the card copy and in CLAUDE.md | `[DOD-FAIL] CLAUDE.md does not name ReviewModel, which selftest 17z reads` |

## Size estimate
Prototype in a scratch worktree from c4510781 (removed after the count): `git diff --numstat` gives 81 added and 65
deleted lines in CLAUDE.md, 146 changed lines. Budget 180 (23% headroom). The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. It runs under cmd.exe on the github ship path. The node payload
  holds no `"`, `%`, `$`, backtick or backslash; CR, LF and the BOM come from `String.fromCharCode`.
- It reads the base with `git show` from the pinned commit and does not read master. If CLAUDE.md changes on master
  before this card merges, the merge of master into the card branch brings that change into the candidate. The DoD then
  fails, and the owner re-pins the base by amendment.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
Attempt 1, goal g-20261210104251-9eb63a, worktree `D:\wt\MyInspection\T0-CLAUDE-MD-AIDLC-WORKFLOW`, branch base 0e4f40e5.

Attempt 2, after the owner amendment d2b609c3 (A1b folded into A1): ff20ca88 merges master into the branch. The merge
changes only the acceptance list of this card file; CLAUDE.md keeps SHA-256 b89390fa...c9a4 of 11e5da5e. DoD: the full `dod_command` under cmd.exe exits 0 in 223 s
(`[DOD-PASS] ...`, `[GATE-RESULT] 11 PASS 0.1s`, `[GATE-RESULT] 16 PASS 1s`, `[GATE-RESULT] 14 PASS 212.4s`), and
`scripts/check-cards.ps1` prints `check-cards: PASS`.

- RED (A4): on 0e4f40e5, CLAUDE.md is the c4510781 file (SHA-256 2700b9af...0322). The node check of the DoD exits 1
  with `[DOD-FAIL] CLAUDE.md line 6 differs from base c4510781 with the blocks of this card`.
- GREEN: CLAUDE.md built from c4510781 and the 19 blocks, committed as 11e5da5e (SHA-256 b89390fa...c9a4).
  `git diff --numstat 0e4f40e5 11e5da5e` gives 81 added and 65 deleted lines in CLAUDE.md: 146 changed lines, budget 180.
- DoD: the full `dod_command` under cmd.exe in this worktree, with this evidence in the card file, exits 0 in 209 s:
  `[DOD-PASS] CLAUDE.md equals base c4510781 with 19 blocks; block 252-323 is the aidlc template text; the selftest
  15s(r) and 17z texts are present`, `[GATE-RESULT] 11 PASS 0.1s`, `[GATE-RESULT] 16 PASS 0.5s`,
  `[GATE-RESULT] 14 PASS 201.4s`.
- Gates 15 and 17post (A3), run in this worktree on 11e5da5e with `pwsh -NoProfile -File scripts/selftest.ps1 -Only <id>`:
  - `-Only 15`: exit 0 in 702 s; `[GATE-RESULT] 15 PASS 698.9s`, `[SELFTEST-ONLY-PASS] gates=15`.
  - `-Only 17post`: exit 0 in 1053 s; `17z R3 模型/档位钉在项目配置 ... OK`, `[GATE-RESULT] 17post PASS 1050.8s`,
    `[SELFTEST-ONLY-PASS] gates=17post`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DoD node check on the candidate, with its 15s(r) and 17z text checks; mutants M9 and M10 below | `[DOD-PASS] CLAUDE.md equals base c4510781 with 19 blocks; block 252-323 is the aidlc template text; the selftest 15s(r) and 17z texts are present`, exit 0; M9 and M10 each exit 1 with their line |
| A2 | the section Kept and dropped against `git diff 0e4f40e5 11e5da5e -- CLAUDE.md` | reviewer-verified at R3 |
| A3 | DoD gates 11, 16 and 14; the gate 15 and 17post runs above | gates 11, 16 and 14 pass in the DoD; gate 15 PASS 698.9s and gate 17post PASS 1050.8s on 11e5da5e |
| A4 | the RED run above | exit 1, `[DOD-FAIL] CLAUDE.md line 6 differs ...` |
| A5 | guard sweep below | each of M1-M10 exits 1 with its line; the unchanged copy exits 0 |
| A6 | `git diff --name-only 0e4f40e5 HEAD` | `CLAUDE.md` and `specs/tasks/T0-CLAUDE-MD-AIDLC-WORKFLOW.md` |

Guard sweep: one copy per case under the scratchpad, outside the repository. Each copy starts from the candidate bytes,
CLAUDE.md SHA-256 b89390fa...c9a4; the candidate files had the same SHA-256 before and after the sweep. `GIT_DIR` is the
repository, so `git show` reads c4510781.

| Case | Node check exit | Line |
| --- | --- | --- |
| unchanged | 0 | `[DOD-PASS] CLAUDE.md equals base c4510781 with 19 blocks; ...` |
| RED (base CLAUDE.md) | 1 | `[DOD-FAIL] CLAUDE.md line 6 differs from base c4510781 with the blocks of this card` |
| M1 | 1 | `[DOD-FAIL] CLAUDE.md line 156 differs ...` (candidate line of base line 152) |
| M2 | 1 | `[DOD-FAIL] CLAUDE.md line 250 differs ...` |
| M3 | 1 | `[DOD-FAIL] CLAUDE.md line 110 differs ...` |
| M4 | 1 | `[DOD-FAIL] CLAUDE.md line 338 differs ...` |
| M5 | 1 | `[DOD-FAIL] CLAUDE.md line 241 differs ...` |
| M6 | 1 | `[DOD-FAIL] block 6-6 is not closed` |
| M7 | 1 | `[DOD-FAIL] the block ranges are 6-6,...,221-222,..., expected 6-6,...,222-222,...` |
| M8 | 1 | `[DOD-FAIL] block 252-323 is not the aidlc template text` |
| M9 | 1 | `[DOD-FAIL] CLAUDE.md has no line with the [SHIP-MANUAL-RESUME] text that selftest 15s(r) reads` |
| M10 | 1 | `[DOD-FAIL] CLAUDE.md does not name ReviewModel, which selftest 17z reads` |

## PR summary
### What
CLAUDE.md now teaches the aidlc loop as the delivery workflow. It names the old scripts that no longer run for new cards, states the plan_ref rule, and carries the current aidlc section.

### Why / Intent
Closes #516. CLAUDE.md still taught task.ps1, review.ps1, post-merge.ps1 r5 and TASK-BOARD as the current workflow. The owner ruled: rewrite it to line up with the new aidlc.

### How / Behaviour
The card replaces 19 line ranges of CLAUDE.md with English blocks. The DoD rebuilds CLAUDE.md from the pinned base and the blocks and compares it line for line.

### System impact
Only CLAUDE.md and this card file change. Scripts, hooks, skills, CI and docs stay as they are.

### Security
No secrets and no code. The text keeps the secret, account and review rules.

### Tests and review
The DoD node check, selftest gates 11, 16 and 14, recorded runs of gates 15 and 17post, and a guard sweep of ten mutants. R3 reviews the candidate.

### Risk
Low. Every session reads the new text, so a wrong claim would mislead later sessions; Facts back each claim.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 516.

### Docs
CLAUDE.md is the document. docs/ keeps the scaffold manuals as records.
