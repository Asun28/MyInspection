---
slug: aidlc-install-refresh
title: Installed aidlc agents, skills and review policy equal the aidlc templates at 72c0efd5
spec: CLAUDE.md
size: T1
status: draft
created: 2026-12-12T07:05:00Z
---

# Plan: Installed aidlc agents, skills and review policy equal the aidlc templates at 72c0efd5 (from CLAUDE.md)

## 1. Goal and boundaries
Goal: the agents, the loop skills and the review policy in this repository equal the aidlc templates at one pinned commit.
The pin is commit 72c0efd5182ea0d08e7ac295c7158a5301ad8945 of the AIDLC repository (2026-12-12), written 72c0efd5 below.
The AIDLC checkout on this machine is `D:/Projects/AIDLC`; `.claude/settings.json` names it in the hook command.

Source: the owner's words in session on 2026-12-12 (b47864d3, label aidlc-2d).
The session had reported that the size check of `aidlc cards validate` reads only paths under `src/`. It had asked whether to log an AIDLC card.
The owner answered: "yes please but this is downproject My inspection issue because was using the old settings".
The session reads the answer as: log the work in this repository, and replace the old installed files. This reading is a working interpretation.

Facts measured on 2026-12-12, on master 5c2d44c7 and AIDLC 72c0efd5:
- `aidlc init` installed its files here in PR 464 (518a806c, 2026-11-06). A later run adds missing files and overwrites none (AIDLC `docs/OPERATIONS.md`).
- A dry run of `aidlc init` lists 37 paths as skipped. 35 of them exist here, and 20 of those differ from the template at the pin.
- 14 of the 20 are unedited copies of an earlier template version. Eleven are under `.claude/`. The others are `REVIEW.md`, `evals/README.md` and `.github/workflows/security-scanners.yml`.
- `.claude/agents/implementer.md` is the template of 2026-10-23 with one local line, `model: sonnet`. T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG set that line (R5, PR 514).
- The other five hold local content: `aidlc.config.json`, `docs/LESSONS.md`, `docs/DELIVERY-OPS.md`, `specs/README.md` and `specs/tasks/_TEMPLATE.md`.
- The installed planner asks for "budgets about <= 400 net lines per card". The installed implementer and `card-loop.md` stop a card at "about 200 lines".
- At the pin the planner asks for about 150 added plus deleted lines. The implementer and `card-loop.md` stop a card at about 150 lines.
- `REVIEW.md` here is the template of 2026-10-24, and `aidlc.config.json` names it `REVIEW.md@5`. `templates/aidlc.config.json` names the template at the pin `REVIEW.md@9`.
- The R3 prompt carries the `REVIEW.md` text of the main checkout (AIDLC `src/loop/card-review-common.ts`).
- The check `[CARD-SIZE]` of `aidlc cards validate` tests `allow_paths` for the prefix `src/` (AIDLC `src/artifacts/card.ts`). No key of `aidlc.config.json` changes that prefix, and no path here starts with it.

In scope: thirteen files and one configuration key, in five cards.
Each card copies template bytes. No card writes new text.

Cut: any change under `scripts/`, `.claude/hooks/` or `android/`, and any change to `.claude/settings.json`.

Deferred. A later revision of this plan registers an item only on the owner's word:
- D1, a machine check of a declared budget over 150. `[CARD-SIZE]` stays off here after this plan. The check needs a rule in `scripts/check-cards.ps1` or a path key in aidlc. Asked which, the owner answered on 2026-12-12: "yes please both may be because we will need to deploy aidlc to other projects as well". AIDLC registers the key in a card of its own. A later revision of this plan registers the card that sets the key here. Of the cards still to run, 5 declare a budget over 150 on a path outside the Tier 0 paths of `scripts/_config.ps1`, and 47 with such a path declare no budget.
- D2, `.claude/settings.json`. 47 deny entries of the template are absent here. They refuse destructive git commands, `--no-verify`, `aidlc authorize`, `aidlc report` with an approved result, and a read of `~/.ssh`. The hook matcher lacks `NotebookEdit`. The file is a Tier S path of `scripts/_config.ps1`.
- D3, the five files that `aidlc init` would add: the skills `orch`, `web-devtools` and `web-guidance`, `PR-TEMPLATE.md` and `.github/pull_request_template.md`.
- D4, `evals/README.md`, `.github/workflows/security-scanners.yml` and `docs/DELIVERY-OPS.md`, which holds local lines.
- D5, keys of `aidlc.config.json` that hold values of aidlc's own layout: the effort paths `src/core/**`, `src/coordination/**` and `src/state/**`, which match no path here, and the older `hooks.productionPatterns`.
- D6, a check that reports an installed file that differs from the template of the AIDLC checkout. Without it the files fall behind again at the next template change.

Success criteria:
- On master after the five merges, each DoD of section 7 exits 0.
- The planner, the implementer and `card-loop.md` name about 150 lines as the size of a card.
- `aidlc.config.json` names `REVIEW.md@9`, and `REVIEW.md` holds that text.

## 2. Minimal acceptable loop
T0-AIDLC-SYNC-REVIEW-POLICY installs the pinned review policy. The card's Merge timing section states when each run uses it.
T0-AIDLC-SYNC-LOOP-SKILL and T0-AIDLC-SYNC-AGENTS together replace the limits of 400 and 200 lines with 150.

## 3. Tech stack
none this version

## 4. Directory structure
none this version

## 4.5 Module design
- `.claude/agents/*.md` define the subagents of a session that starts in this checkout. A session that starts in the AIDLC checkout uses the agent files of that checkout.
- `.claude/skills/aidlc-loop/` is the loop skill. `SKILL.md` routes a request, `arc.md` holds the goal arc and `card-loop.md` holds the card states. `migrate.md` and `release.md` equal their templates already.
- `.claude/skills/diagnose`, `secure-api-review`, `tdd` and `ui-verify` hold one `SKILL.md` each. `card-loop.md` at the pin tells an implementer to read `.claude/skills/<name>/SKILL.md` for each name in the directive's `skills`.
- `REVIEW.md` is the policy that R3 applies. `reviewPolicyVersion` of `aidlc.config.json` is part of the review admission key.
- `.claude/skills/verify-main-screen/` is this repository's own verify skill. It has no template, and no card of this plan changes it.

## 5. Data model and state machine
none this version

## 6. Contracts and core interfaces
Each file below equals, byte for byte, its template at 72c0efd5. The SHA-256 is that of the template blob, whose lines end in LF.
`.gitattributes` gives every file of this table `eol=lf`.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 | Card |
|---|---|---|---|
| `REVIEW.md` | `templates/REVIEW.md` | `e835dbefc515b3d8cafaaccb723ec3253abfb800858fe55c0c333a994bc1da8f` | T0-AIDLC-SYNC-REVIEW-POLICY |
| `.claude/skills/aidlc-loop/SKILL.md` | `templates/claude/skills/aidlc-loop/SKILL.md` | `ce90290d5150eabc09720d354987321118d74a0ec1a167ddaccf4f4656fe4de0` | T0-AIDLC-SYNC-LOOP-SKILL |
| `.claude/skills/aidlc-loop/arc.md` | `templates/claude/skills/aidlc-loop/arc.md` | `6847f3c74cf2c40fbdec80a92a2993c51eef06eadc42e8993f73d4e02e79e998` | T0-AIDLC-SYNC-LOOP-SKILL |
| `.claude/skills/aidlc-loop/card-loop.md` | `templates/claude/skills/aidlc-loop/card-loop.md` | `3be46f1cf64c2218da0dfab982bb68c5e323466878191c6eacefcd1fc6588718` | T0-AIDLC-SYNC-LOOP-SKILL |
| `.claude/skills/diagnose/SKILL.md` | `templates/claude/skills/diagnose/SKILL.md` | `ff1da8509c123f92fb2e1330ccd606d51a4ad4df6597801b8c9970fc6d1be70b` | T0-AIDLC-SYNC-SKILLS |
| `.claude/skills/secure-api-review/SKILL.md` | `templates/claude/skills/secure-api-review/SKILL.md` | `15f0466bc712be200427305e6096b8bb921f401cc01c9c223db27f692590f83b` | T0-AIDLC-SYNC-SKILLS |
| `.claude/skills/tdd/SKILL.md` | `templates/claude/skills/tdd/SKILL.md` | `0dc646b52c5cb916e5c9321258416fdf8dd7102c1b68b7acf0a2c0e0b8aaebbf` | T0-AIDLC-SYNC-SKILLS |
| `.claude/skills/ui-verify/SKILL.md` | `templates/claude/skills/ui-verify/SKILL.md` | `25def0535e8596dea014657fc6c9499cdcd15a2e7e27772de23e46cfc777c0d0` | T0-AIDLC-SYNC-UI-VERIFY |
| `.claude/agents/planner.md` | `templates/claude/agents/planner.md` | `e79b1d49fc349d8d07d28aaac8e0ad6bab72639e865e7ff30fdfc5fdef8cb3d9` | T0-AIDLC-SYNC-AGENTS |
| `.claude/agents/investigator.md` | `templates/claude/agents/investigator.md` | `7f78627e2281199c460d45cc9c6e7f974c262bb1be189ed34c017a51e4611551` | T0-AIDLC-SYNC-AGENTS |
| `.claude/agents/reviewer.md` | `templates/claude/agents/reviewer.md` | `b042f8cbfb7911f9a020d41b85239a5415ee76181d988dd9ee862ba2d8b5f3dc` | T0-AIDLC-SYNC-AGENTS |
| `.claude/agents/verifier.md` | `templates/claude/agents/verifier.md` | `aa29c84d36c0f065e9ba5f29af0d5970b3d25b76c4f5dd44c3f7da5398a60b0a` | T0-AIDLC-SYNC-AGENTS |
| `.claude/agents/implementer.md` | `templates/claude/agents/implementer.md` | `e94873c5d2836813b813f2cad9b80886af37875a2ff3789d20f09d666a187bae` | T0-AIDLC-SYNC-AGENTS |

One exception: `.claude/agents/implementer.md` holds the line `model: sonnet` where the template holds `model: opus`. Its SHA-256 above is that of the template, and the DoD compares after it restores the template line.

`aidlc.config.json` changes in one value: `reviewPolicyVersion` goes from `REVIEW.md@5` to `REVIEW.md@9`.
A review pass that is already recorded for a candidate stays valid. Only a changed candidate is reviewed under the new text (AIDLC `docs/OPERATIONS.md`).

To write a file, use the bytes of `git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path>`.
In Git Bash a `>` redirection keeps the bytes. A PowerShell redirection rewrites the line endings, and the DoD then fails.

## Files that change
- plans/aidlc-install-refresh.md (new)
- specs/tasks/T0-AIDLC-SYNC-SKILLS.md (new)
- specs/tasks/T0-AIDLC-SYNC-LOOP-SKILL.md (new)
- specs/tasks/T0-AIDLC-SYNC-UI-VERIFY.md (new)
- specs/tasks/T0-AIDLC-SYNC-REVIEW-POLICY.md (new)
- specs/tasks/T0-AIDLC-SYNC-AGENTS.md (new)
- .claude/skills/diagnose/SKILL.md
- .claude/skills/secure-api-review/SKILL.md
- .claude/skills/tdd/SKILL.md
- .claude/skills/aidlc-loop/SKILL.md
- .claude/skills/aidlc-loop/arc.md
- .claude/skills/aidlc-loop/card-loop.md
- .claude/skills/ui-verify/SKILL.md
- REVIEW.md
- aidlc.config.json
- .claude/agents/planner.md
- .claude/agents/implementer.md
- .claude/agents/investigator.md
- .claude/agents/reviewer.md
- .claude/agents/verifier.md

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. Registration needs the agreement of Claude and Codex. Before it, `scripts/check-cards.ps1` and `aidlc cards validate` run again for the five cards. The main checkout is checked for open or running cards on the same files, and an overlap is resolved first. The registration commit adds this plan and the five cards and changes no existing card.
2. T0-AIDLC-SYNC-SKILLS, T0-AIDLC-SYNC-LOOP-SKILL, T0-AIDLC-SYNC-UI-VERIFY and T0-AIDLC-SYNC-REVIEW-POLICY run in any order. No two of them change the same file.
3. T0-AIDLC-SYNC-AGENTS runs after T0-AIDLC-SYNC-SKILLS. The implementer text at the pin names the Guards section of the tdd skill, which T0-AIDLC-SYNC-SKILLS adds.
4. Apply the card's Merge timing rule before the main checkout takes this merge. The rule ends after T1-REVIEW-POLICY-PIN lands and this repository runs that aidlc. That AIDLC card asks for both steps before this merge.
5. A later revision registers the deferred items that the owner approves.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget (sketch) |
|---|---|---|---|---|---|
| T0-AIDLC-SYNC-REVIEW-POLICY | MUST | `REVIEW.md` at the pin; `reviewPolicyVersion` is `REVIEW.md@9` | - | W1 | 55 (44) |
| T0-AIDLC-SYNC-LOOP-SKILL | MUST | `SKILL.md`, `arc.md` and `card-loop.md` of the loop skill at the pin | - | W1 | 110 (88) |
| T0-AIDLC-SYNC-SKILLS | MUST | The diagnose, secure-api-review and tdd skills at the pin | - | W1 | 60 (47) |
| T0-AIDLC-SYNC-UI-VERIFY | SHOULD | The ui-verify skill at the pin | - | W1 | 105 (84) |
| T0-AIDLC-SYNC-AGENTS | MUST | The five agent files at the pin; the implementer keeps `model: sonnet` | T0-AIDLC-SYNC-SKILLS | W2 | 105 (83) |

Each budget counts added plus deleted lines outside the card file.
The sketch count in brackets is the `git diff --numstat` total of the copied files on master 5c2d44c7 (2026-12-12). Each budget is at least 1.25 times the count.
The split keeps each card at or under 150 lines and at most five changed files.
No existing card gains a dependency.

## Risks
- The pin ages. The thirteen templates changed 50 times between the installed versions and the pin. Item D6 is the control, and it is not in this plan.
- Before T1-REVIEW-POLICY-PIN is deployed here, this merge changes the policy read by later R3 dispatches, including repair decisions. Step 4 of Order of work controls that transition. After deployment, the policy comes from the merge base of the run's base ref and candidate. A repair without a base sync keeps that policy. The pinned text adds dimensions 18 and 19, severity tags and an impact bar, so a review can return other findings than before.
- A card worktree that exists when a card of this plan merges keeps the old files until it merges master.
- The implementer and the verifier at the pin name the skills `web-guidance` and `web-devtools` for browser-facing code. Those skills are absent here (D3). The only browser-facing files here are two static pages under `docs/`.
- The planner and `REVIEW.md` at the pin hold rules for scripts under `bench/`. No such directory exists here, so the rules apply to nothing.
- The implementer keeps `model: sonnet`, and the template names `model: opus`. The owner can change the line with a later card.
- The DoD compares bytes. A checkout that converts line endings fails the DoD; it cannot pass a wrong file.

## Proof
- Each card runs its declared DoD and records its RED evidence.
- Each card records a full local selftest run before merge, which `CLAUDE.md` asks for a meta-layer change. Every reported failure must meet the base-comparison conditions in the card's Selftest before merge section.
- R3 and CI follow as configured. The planning trials below do not replace these delivery checks.
- Sketch trials of 2026-12-12 on master 5c2d44c7: on base each DoD exits 1 with one `[DOD-FAIL]` line for each file or value it checks, and on the copied files each exits 0.
- A guard sweep of the five DoD commands ran in scratch copies: 44 mutants declared, 44 applied, 44 killed. Each card's section Mutants lists its part.
- `scripts/selftest.ps1` gate 9j reads skill front matter, and gate 16 reads skill Markdown for lesson references. These gates do not prove equality with the pinned templates. The script also names `REVIEW.md` as an allowed root entry.
- On 2026-12-12 a planning run of the full selftest covered a sketch commit with the changes of all five cards. 16 of 17 gates passed in 3 hours 24 minutes, on a machine at full load from other work. Gate 17 failed in one check, `T37-CIGATE/DEADLINE`, with the tag `[CI-GATE-TIMEOUT]`. The checks of gate 17 that follow it in `scripts/selftest.ps1` did not run, so they are unverified. Both `-Only 17post` runs reported the same failing check and diagnostic conditions. Their `allSec` values differed: 25.1 on base `5c2d44c7`, and 24.9 on sketch `82e2560f`.
- The skill description ceiling of selftest gate 14 is off here: `scripts/_config.ps1` defines no `ResidentBudgets` key.

## 10. After merge
none this version (development-only target)
