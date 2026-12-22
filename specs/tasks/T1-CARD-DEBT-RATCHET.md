---
id: T1-CARD-DEBT-RATCHET
title: A card debt ratchet blocks a candidate that adds task-card findings that its trusted base does not have
status: todo
depends_on: [T1-CARD-VALIDATOR-CENSUS]
parallelizable_with: []
allow_paths:
  - scripts/card-ratchet.ps1
  - specs/tasks/T1-CARD-DEBT-RATCHET.md
requirements:
  - R1. WHEN scripts/card-ratchet.ps1 runs with -AidlcEntry and -Base, it shall compare HEAD of the checkout with the merge base of -Base and HEAD through that one aidlc entry.
  - R2. The ratchet shall validate each side with cards validate --worktree in one temporary repository that holds that side's specs/tasks and specs/archive/tasks from git and the base's aidlc.config.json.
  - R3. IF the candidate changes cardsDir, archiveDir, plansDir, codePaths or tierPaths in aidlc.config.json, THEN the ratchet shall print [RATCHET-FAIL] and exit 2.
  - R4. WHEN a blocking finding or registry error of the candidate names an active card that the candidate adds or changes, by file name or declared id, the ratchet shall print it as [RATCHET-CHANGED].
  - R5. The ratchet shall print each other line of the candidate as [RATCHET-HISTORICAL] while the base has an unused copy of that line, and as [RATCHET-NEW] otherwise.
  - R6. WHEN the candidate adds or changes a card that is archived, merged or superseded, the ratchet shall read that card raw on both sides and print each raw line of it that the base lacks as [RATCHET-RAW].
  - R7. The ratchet shall print [RATCHET-BLOCK] and exit 1 after a CHANGED, NEW or RAW line, and shall print [RATCHET-PASS] and exit 0 otherwise.
  - R8. IF -Base and HEAD have no merge base, git archive fails, or card-census.ps1 fails closed, THEN the ratchet shall print [RATCHET-FAIL] and exit 2.
  - R9. The help of scripts/card-ratchet.ps1 shall state (a) the base, (b) the one configuration, (c) when a card is active, (d) the raw reading, and (e) each output tag with its exit code.
forbid:
  - A fetch, a push or another network call in the ratchet
  - A write by the ratchet outside its temporary folder and the fixture of its self-check
  - A change of a card file, of scripts/card-census.ps1 or of scripts/check-cards.ps1
  - A new card status value, such as retired
non_goals:
  - "The CI step, the aidlc pin in CI and the CI trigger (T1-CARD-VALIDATION-CI, card 3 of issue 603). The ratchet takes -Base from its caller."
  - "A repair of historical findings. The ratchet prints them as [RATCHET-HISTORICAL] and does not block on them."
  - "Uncommitted changes. The candidate is the HEAD commit, and the ratchet does not read the working tree."
  - "Card directories other than specs/tasks and specs/archive/tasks, the two that card-census.ps1 reads."
acceptance:
  - "A1 [R4] [R5] [R7] The five self-check cases whose names start with 'pass:' pass (dod)."
  - "A2 [R4] The eight cases 'block: a new card with [CARD-<s>]' pass, for s in REQ-DANGLING, REQ-DUPLICATE, PLAN-REF, SWEEP, ACCEPTANCE, FM-COMMENT-CUT, TIER-LOWER and SCHEMA (dod)."
  - "A3 [R4] [R5] The cases 'block: a changed active card keeps its history', 'block: remove one finding, add one', 'block: a second copy of a historical finding', 'block: a copy of an active card in the archive' and 'block: a new card whose id differs from its file name' pass (dod)."
  - "A4 [R6] The cases 'block: an archive move that adds a finding', 'block: a broken card added to the archive', 'block: a close that hides a new plan_ref' and 'block: a superseded_by that hides a new plan_ref' pass (dod)."
  - "A5 [R6] The cases 'block: a close with a space before the colon that hides a new plan_ref', 'block: a superseded_by with a tab before the colon that hides a new plan_ref' and 'block: an archived card whose id differs from its file name' pass (dod)."
  - "A6 [R3] [R8] The four cases whose names start with 'fail closed:' pass (dod)."
  - "A7 [R1] [R2] The ratchet run on the card worktree with -Base origin/master exits 0 and prints [RATCHET-PASS] (dod). Attempt evidence records its [RATCHET-BASE] line and its line counts."
  - "A8 Gates 1 and 7 of scripts/selftest.ps1 pass: the script parses, and PSScriptAnalyzer reports no error or warning for it (dod)."
  - "A9 RED first: with the self-check part and one stub ratchet function on this card's base, every self-check case fails. Attempt evidence holds the failing lines."
  - "A10 [R9] The help of scripts/card-ratchet.ps1 makes the statements of R9 (reviewer-verified against the diff)."
  - "A11 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -File scripts/card-ratchet.ps1 -SelfCheck -AidlcEntry D:/Projects/AIDLC/bin/aidlc.js && pwsh -NoProfile -File scripts/card-ratchet.ps1 -AidlcEntry D:/Projects/AIDLC/bin/aidlc.js -Base origin/master && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [RATCHET-SELF-CHECK-PASS] 29 cases. The ratchet prints [RATCHET-PASS]. Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base the first command fails at once, because scripts/card-ratchet.ps1 does not exist.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants, one per guard, as the section Mutants lists. Each runs on a copy of the script in its own temporary folder, so the worktree file stays unchanged. Each must make its named self-check cases fail.
doc_sync: None after merge. T1-CARD-VALIDATION-CI documents the ratchet command in specs/README.md and calls it from CI.
---

# T1-CARD-DEBT-RATCHET

## Deliverable
A new script, `scripts/card-ratchet.ps1`, blocks a candidate that adds task-card findings that its trusted base does not have (issue #603).
It is card 2 of 3 for the issue. It adds no CI step and changes no card.

## Why
CI runs `scripts/check-cards.ps1` (`.github/workflows/ci.yml:76-80` on bfe3d25b). That script reads only `specs/tasks/*.md`.
On bfe3d25b check-cards passes 283 cards. `aidlc cards validate --worktree` (AIDLC 0.2.0, commit 0c2e12a0) reads 510 cards and blocks 70 ids with 165 findings.
The issue asks that new debt cannot be added silently, and that historical findings stay visible without blocking every change.
`aidlc cards validate` alone cannot do this. It drops the parse error of an archived card and clears its findings (AIDLC `src/artifacts/card.ts:243`, `:246`).
It also reads `[CARD-PLAN-REF]`, `[CARD-FM-COMMENT-CUT]`, `[CARD-CONTEXT-SIZE]` and `[CARD-SIZE]` as warnings on a merged or superseded card (`card.ts:154`, `:334`).
So an archive move or a relabel can hide a defect that the same change adds.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides. Issue #603 gets three cards in order.
T1-CARD-VALIDATOR-CENSUS (card 1) adds the aidlc adapter that fails closed. This card compares a candidate with its trusted base and adds the bypass controls.
T1-CARD-VALIDATION-CI (card 3) pins aidlc in CI, adds the required step and corrects the guide.
This card does not depend on the owner's answer to the CI-trigger question on #603. The ratchet takes any base commit, so a pull request and a push can both call it.
The ratchet changes no held card, adds no `retired` status and treats prose retirement as no exclusion.

## How
- The script dot-sources `scripts/card-census.ps1 -AsLibrary` and calls `Get-CensusValidation` and `Get-CensusCards` from card 1.
- The candidate is HEAD of `-RepoPath`. The base is `git merge-base <-Base> HEAD`, so a base branch that moved on gives the fork point.
- `git archive --format=zip` copies `specs/tasks` and `specs/archive/tasks` of each side into one temporary repository (`git init`).
- That repository holds the base's `aidlc.config.json`, so both sides read one configuration through one aidlc entry.
- A candidate that changes a key that `cards validate` reads fails closed: `cardsDir`, `archiveDir`, `plansDir`, `codePaths` or `tierPaths`.
- The changed cards are the `.md` files that `git diff --name-only --no-renames` lists under the two directories, `_` files left out.
- A changed card is active when the candidate has it in `specs/tasks`, not merged and without `superseded_by`. Prose retirement and open dependencies keep it active.
- A line belongs to a changed card when it names the card's file name or the id that the candidate's file declares.
- Lines are the `blocking` and `errors` entries of `cards validate`. They are compared as case-sensitive multisets, so one removed finding does not offset one added finding.
- Raw reading: the card file moves into `specs/tasks`. In its front matter, `status: merged` reads as `todo`, and the `superseded_by` line is removed.
- The raw reading matches each key as aidlc does, with optional spaces or tabs before the colon. Both sides get the same change.
- Only raw lines of the raw-read cards count. A replacing card's `[CARD-REPLACES-UNLINKED]`, which the removed link causes, is ignored there.
- `[RATCHET-BASE]` prints both commits, the entry and its version.

## AIDLC change of 2026-12-21
AIDLC main added `[CARD-REQ-DUPLICATE]` (card T0-CARD-UNIQUE-REQ-IDS, PR 1330, commit f3447b5d).
On bfe3d25b no card has that finding: the 165 findings are still 76 `[CARD-REQ-DANGLING]`, 37 `[CARD-PLAN-REF]`, 26 `[CARD-SWEEP]`, 13 `[CARD-ACCEPTANCE]`, 9 `[CARD-FM-COMMENT-CUT]` and 4 `[CARD-TIER-LOWER]`.
So the finding does not change the census counts of card 1. Those counts change only by the cards added since c949b600.
The ratchet compares lines of every sentinel, so its design does not change either.
The self-check covers it as the seventh family. Its case needs an aidlc that includes f3447b5d.

## Test cases
The fixture base holds T9-OK (clean), T9-DONE (merged, one `[CARD-REQ-DANGLING]`, a `plan_ref` outside plans), T9-ARCH (archived) and T9-OLD.
T9-OLD is prose-retired, depends on an open card and has one `[CARD-REQ-DANGLING]` and one `[CARD-REF-DANGLING]`.
A commit `ahead` on top of the base repairs T9-OLD. Each case commits one change on the base and runs the script in a child pwsh.
Each case compares the sorted output with its expected lines, each finding cut after its sentinel. `[RATCHET-BASE]` is left out.
The first pass case adds a clean card, changes `maxWorkers` and passes `-Base ahead`.
The other pass cases move T9-OLD to the archive unchanged, close T9-OLD, retitle T9-DONE, and add a card that replaces T9-OLD.
Family cases add T9-NEW with one defect each.
Debt cases retitle T9-OLD, add T9-GONE and delete T9-OK, add a second `[R9]` citation to T9-DONE, and copy T9-OK into the archive.
Raw cases move T9-OK to the archive with a dangling citation, and add T9-BAD without `dod_command` to the archive.
Two more raw cases close or supersede T9-OK and give it a new `plan_ref` outside plans.
Two whitespace cases do the same with `status : merged` and with a tab before the colon of `superseded_by`.
Two id cases add T9-FILE.md that declares `id: T9-OTHER`, once in `specs/tasks` and once in the archive.
The archived copy has a body line that starts with `superseded_by:` and holds a template token.
The raw reading must keep that line, so `[CARD-TOKEN-LITERAL]` stays.
Fail cases change `plansDir`, pass `-Base T9-NONE`, name a missing entry, and delete `specs/archive/tasks`.

## Size estimate
The prototype on bfe3d25b, with card 1's prototype applied, adds one file of 106 lines: `scripts/card-ratchet.ps1`.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
Keep the run records of the card PR within 15 lines.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The self-check of 29 cases took 356 s here, alone, under the load of other lanes.
The DoD took 1505 s while four mutant runs shared the machine. An earlier 25-case DoD took 338 s.
Each self-check case starts pwsh, git and two to four aidlc runs. The run on the card worktree takes about 10 s.

## Mutants (hygiene)

| Mutant | Cases that must fail |
|---|---|
| M1 no [RATCHET-NEW]: a line the base lacks reads as historical | remove one finding, add one; a second copy of a historical finding |
| M2, M3 no use of a base copy (normal, raw): set compare | a second copy of a historical finding |
| M4 no [RATCHET-CHANGED] | a new card with [CARD-REQ-DANGLING]; a changed active card keeps its history; a copy of an active card in the archive |
| M26 active lines matched by file name only | a new card whose id differs from its file name |
| M5 a merged card reads as active | a card with history closes; a close that hides a new plan_ref |
| M6 a superseded card reads as active | a superseded_by that hides a new plan_ref |
| M7 an archived card reads as active | an archive move that adds a finding; a broken card added to the archive |
| M8 no move into specs/tasks in the raw reading | an archive move that adds a finding; a broken card added to the archive |
| M9 no status todo in the raw reading | a close that hides a new plan_ref; a close with a space before the colon ... |
| M10 superseded_by kept in the raw reading | a superseded_by that hides a new plan_ref; a superseded_by with a tab before the colon ... |
| M22, M23 no blank before the colon of status or superseded_by | a close with a space ...; a superseded_by with a tab ... |
| M24 raw reading edits the whole file | an archived card whose id differs from its file name |
| M11 base side not read raw | an edited merged card keeps its history |
| M12 no raw reading | the four raw cases of A4 |
| M13 raw lines of other cards counted | a new card replaces a card with history |
| M25 raw lines matched by file name only | an archived card whose id differs from its file name |
| M14 no check of the validator keys | the candidate changes a validator key |
| M15 -Base used as the base, no merge base | a new clean card ... the merge base as base |
| M16 no check of the merge base | a base with no merge base |
| M17 no check of the git archive exit | a tree without specs/archive/tasks |
| M18 exit 1 for [RATCHET-FAIL] | the four fail-closed cases |
| M19 exit 0 for [RATCHET-BLOCK] | a new card with [CARD-PLAN-REF]; remove one finding, add one |
| M20 a historical line counts as a block | a card with history closes |
| M21 registry errors left out | a new card with [CARD-SCHEMA]; a broken card added to the archive |

Guard sweep: each guard of the script has one loosened form above.
The base configuration in the temporary repository has no mutant: with R3 in force, the two configurations agree on every key that `cards validate` reads.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/card-ratchet.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[RATCHET-SELF-CHECK-PASS] 29 cases`, `[RATCHET-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree on origin/master bfe3d25b with card 1's prototype applied, Windows 11, PowerShell 7.6, AIDLC 0.2.0 at 0c2e12a0.
- RED, self-check part with one stub ratchet function: exit 1, `[RATCHET-SELF-CHECK-FAIL] 29 of 29 cases failed`.
- GREEN: exit 0, `[RATCHET-SELF-CHECK-PASS] 29 cases`. PSScriptAnalyzer reports no error or warning for the file.
- A draft of this card quoted a template token. The real run printed `[RATCHET-CHANGED] T1-CARD-DEBT-RATCHET: [CARD-TOKEN-LITERAL]` and exited 1.
- Real run, card committed at 27a52c7b against origin/master (base bfe3d25b): 165 `[RATCHET-HISTORICAL]` lines and `[RATCHET-PASS] changed=1`.
- DoD through cmd.exe: exit 0, with `[RATCHET-SELF-CHECK-PASS] 29 cases`, `[RATCHET-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- Mutants M1 to M26 are killed by their named cases. The unchanged text (M0) passes 29 cases, and the worktree file kept its SHA-256.

Card run of 2026-12-22, base 5ec10539, AIDLC 0.2.0 at fca2a59c.

| Item | Proof | Result |
|---|---|---|
| A1-A6 | `card-ratchet.ps1 -SelfCheck` (dod) | `[RATCHET-SELF-CHECK-PASS] 29 cases` |
| A7 | `card-ratchet.ps1 -Base origin/master` (dod) | exit 0, `[RATCHET-BASE] base=5ec10539 head=54a1532a version=0.2.0`, `[RATCHET-PASS] changed=1 lines=165 historical=165 blocking=0` |
| A8 | `selftest.ps1 -Only 1,7` (dod); PSScriptAnalyzer on the file | `[SELFTEST-ONLY-PASS] gates=1,7`; no error or warning |
| A9 | RED commit 9348b424, stub `Invoke-CardRatchet` | exit 1, `[RATCHET-SELF-CHECK-FAIL] 29 of 29 cases failed` |
| A10 | Help of `scripts/card-ratchet.ps1` | R9 (a) to (e) stated; R3 verifies |
| A11 | `selftest.ps1 -Parallel` on 54a1532a, 02:00 to 02:30Z | exit 0, `selftest: PASS`, 5 shards `failed=none`; no base comparison needed |
| Hygiene | M1 to M26, each on a copy with `-Case` | 26 killed; worktree file SHA unchanged. No case loosens the `.md` filter of changed paths; the `_` filter is equivalent, as aidlc skips `_` files |

## PR summary

### What
A new script, `scripts/card-ratchet.ps1`, blocks a candidate that adds task-card findings that its trusted base does not have.

### Why / Intent
Issue #603: aidlc blocks 70 card ids that CI does not see. New debt must fail, while historical findings stay visible and do not block.

### How / Behaviour
Both sides run through one aidlc entry and one configuration. Lines compare as multisets, and archived, merged or superseded changed cards are read raw.

### System impact
One new script. No CI step, card or validator changes.

### Security
The ratchet reads git objects and runs aidlc and node. It writes only a temporary folder, and its self-check writes a temporary fixture.

### Tests and review
29 self-check cases with the real aidlc, gates 1 and 7, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. The script is new and nothing calls it yet.

### Ownership
Card T1-CARD-DEBT-RATCHET, issue #603, card 2 of 3.

### Docs
The script's help. T1-CARD-VALIDATION-CI adds the command to specs/README.md.
