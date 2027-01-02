---
id: T0-AIDLC-SYNC-UI-ROWS
title: The ui-verify skill has the aidlc rules for rows, runs and failures, and docs/TESTING-STRATEGY.md says which check proves which change
status: todo
depends_on: [T0-AIDLC-SYNC-UI-VERIFY, T0-AIDLC-SYNC-AGENTS, T0-BROWSER-SKILL-ROUTES]
parallelizable_with: []
allow_paths:
  - .claude/skills/ui-verify/SKILL.md
  - .claude/skills/ui-verify/references/rows-and-runs.md
  - docs/TESTING-STRATEGY.md
  - .claude/agents/planner.md
  - CLAUDE.md
  - specs/tasks/T0-AIDLC-SYNC-UI-ROWS.md
requirements:
  - R1. The file .claude/skills/ui-verify/references/rows-and-runs.md shall equal, byte for byte, its aidlc template at 508eed63ae873053518b0b87fe0098fe8b34e260.
  - R2. The file .claude/skills/ui-verify/SKILL.md shall equal its aidlc template at 508eed63ae873053518b0b87fe0098fe8b34e260, except that it names the skill webapp-testing where the template names web-devtools.
  - R3. The file docs/TESTING-STRATEGY.md shall equal, byte for byte, its aidlc template at 508eed63ae873053518b0b87fe0098fe8b34e260.
  - R4. The item Proof of .claude/agents/planner.md shall have the line on docs/TESTING-STRATEGY.md of its aidlc template at 508eed63ae873053518b0b87fe0098fe8b34e260, and no other line of the file shall change.
  - R5. The index of authoritative documents in CLAUDE.md shall name docs/TESTING-STRATEGY.md once, as its next number, and no other line of the file shall change.
forbid:
  - A change to another skill or agent, or to scripts/, .claude/hooks/, .claude/settings.json, android/ or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "The other lines in which planner.md differs from its template at the pin: the wording of one ready check and the form of a test-backed item"
  - "The start state of a part of a flow and how to put it back: a separate card for verify-main-screen"
  - "A driver that writes the run lines by itself"
  - "State event rows for a page that no later card changes"
acceptance:
  - "A1 [R1][R2] The DoD finds both files of the skill equal to their templates at 508eed63ae873053518b0b87fe0098fe8b34e260, with the one local name (dod)."
  - "A2 [R2] The skill names webapp-testing once and web-devtools never, as T0-BROWSER-SKILL-ROUTES decided (dod)."
  - "A3 [R1][R2][R3][R4][R5] RED first - on base the DoD exits 1 with one [DOD-FAIL] line for each of the five files. Attempt evidence holds the lines and the exit code."
  - "A4 The full local selftest passes on the candidate commit: the exemption in CLAUDE.md, CI, names the verify-* skills and not ui-verify. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for a decision."
  - "A5 [R3][R4] The DoD finds the page equal to its template, and the planner equal to its text on base with the added line (dod)."
  - "A6 [R5] The DoD finds the page named once in CLAUDE.md, with the number after that of the line above it (dod). The diff of CLAUDE.md is that one line (reviewer-verified against the diff)."
dod_command: node -e "const fs=require('fs'),c=require('crypto'),N=String.fromCharCode(10);const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const d='.claude/skills/ui-verify/',g='docs/TESTING-STRATEGY.md',s=r(d+'SKILL.md');if(s===null)f(d+'SKILL.md is missing');else if(s.split('webapp-testing').length!==2||s.includes('web-devtools'))f(d+'SKILL.md does not name webapp-testing once and web-devtools never');else if(h(s.replace('webapp-testing','web-devtools'))!=='a3048253ccf5c19c1c1ee5870b6e2075eab7b0ee8c787e176bea98a1c33cba4a')f(d+'SKILL.md differs from its aidlc template in more than the local name');const W=[[d+'references/rows-and-runs.md','b18bef56d5656d4670acbcba360b8bc5c8e80a90b52e4371ead22fe299347456','its aidlc template'],[g,'55548b4a4761a1e67d78ae8a535fdeb34e2ef9fc9251274b742ee1bac10e0fa6','its aidlc template'],['.claude/agents/planner.md','818a0ccf28f702e32c3a569613c802fe4a90c29823aaca3c3b8c88b2b875b368','its text on base with the added line']];for(const [p,w,t] of W){const x=r(p);if(x===null)f(p+' is missing');else if(h(x)!==w)f(p+' differs from '+t)}const C=(r('CLAUDE.md')||'').split(N),i=C.findIndex(l=>l.includes(g));if(i<1||C.filter(l=>l.includes(g)).length!==1||parseInt(C[i])!==parseInt(C[i-1])+1)f('CLAUDE.md does not name '+g+' once, as the next number of its index');if(bad)process.exit(1);console.log('[DOD-PASS] the skill and the page equal their aidlc templates with one local name, and the planner and CLAUDE.md name the page')"
dod_exit: 0
dod_assert: The node check puts the template name back in memory and compares the SHA-256 of the skill, its reference and the page with those of the templates at 508eed63ae873053518b0b87fe0098fe8b34e260. It compares planner.md with the SHA-256 of its text on base plus the one line, and reads the number of the index line in CLAUDE.md.
review_gate: codex {verdict:pass}
budget: 190
tdd: true
hygiene: R4 mutants in scratch copies, each must make the DoD exit 1 with the line of its file, as the section Mutants lists; an unchanged copy must exit 0.
sweep: "On ac23c3c0b, git grep -l ui-verify -- .claude finds the skill itself and the four verify-* skills, which name it without a section or a line. git grep TESTING-STRATEGY finds nothing. tests/test_context_browser_routes.py reads the line Drive of the skill and stays green."
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-UI-ROWS

## Deliverable
- The skill `ui-verify` has the rules of AIDLC for the order, repeats and causes of runs, for the seven state events of a page, for how a check reads and acts, and for the end of a run.
- The page `docs/TESTING-STRATEGY.md` says which check proves which change, when a model may explore, how to sort a failure and when to repeat a run.
- The planner and the index in `CLAUDE.md` name the page, so that a session finds it.

The card copies three files with one local name and adds two lines.

## Why
The owner approved the rules for the order, the causes and the state events on 2027-01-01 (AIDLC issue 1818, phase 1). On 2027-01-02 the owner asked for more test practices and a strategy for downstream projects. The rules for steady runs and for the end of a run, and the page, come from that.
On 2027-01-01, 59 percent of 128 runs of a part were not the first pass of the part for its card.
The three real faults that the emulator found that day came from the rows that a card wrote for its own change. None came from a repeated part.
`aidlc init` does not replace a file that exists, so the new skill text and the line in the planner need this card.

## Start condition
Met. These pull requests of the AIDLC repository are merged: 1828 (order of runs), 1831 (state events), 1847 (steady runs), 1850 (end of a run) and 1851 (the page).
The pin is the merge commit of 1851. It is the last commit that changed one of the four templates.

| Template at 508eed63ae873053518b0b87fe0098fe8b34e260 | SHA-256 |
|---|---|
| `templates/claude/skills/ui-verify/SKILL.md` | `a3048253ccf5c19c1c1ee5870b6e2075eab7b0ee8c787e176bea98a1c33cba4a` |
| `templates/claude/skills/ui-verify/references/rows-and-runs.md` | `b18bef56d5656d4670acbcba360b8bc5c8e80a90b52e4371ead22fe299347456` |
| `templates/docs/TESTING-STRATEGY.md` | `55548b4a4761a1e67d78ae8a535fdeb34e2ef9fc9251274b742ee1bac10e0fa6` |

`planner.md` with the added line has the SHA-256 `818a0ccf28f702e32c3a569613c802fe4a90c29823aaca3c3b8c88b2b875b368`.

## Facts read on ac23c3c0b
- The installed `SKILL.md` is the template of AIDLC 3a0564f8 with one local name: `webapp-testing` where the template names `web-devtools`. T0-BROWSER-SKILL-ROUTES made this choice, and it stays.
- The installed `planner.md` is the template at 72c0efd5, byte for byte. The template has two later changes: the form of a test-backed item (AIDLC pull request 1441) and the line of this card.
- `CLAUDE.md` asks that each new document in `docs/` gets a line in its index of authoritative documents. The last number there is 26.
- Each section and item that the page names exists here: in `ui-verify` and its reference after this card, and in `tdd` today (`Seams`, `The loop`).
- The page says that the full suite runs in CI for a dependency, a platform version or the build. `ci.yml` does that: it runs `gradlew build` and then `scripts/verify.ps1`.
- The two sentences on the device recorder and the Windows job object leave `SKILL.md`. They stand in the section Cleanup of the reference.
- No card that is still to run lists one of these files in `allow_paths`. T0-MAIN-CHECKOUT-READONLY, T0-RECEIPT-LOSS-FOUNDATION and T1-CONTEXT-PRUNE list some of them, and their status lines say that they are retired.
- `.gitattributes` gives the files `eol=lf`. Write them in Git Bash, because a PowerShell redirection can change the line endings.

## How to write the files
In Git Bash, from the card worktree. `<aidlc checkout>` is a checkout of the AIDLC repository that has the pin.
```
mkdir -p .claude/skills/ui-verify/references
git -C <aidlc checkout> show 508eed63ae873053518b0b87fe0098fe8b34e260:templates/claude/skills/ui-verify/SKILL.md | sed 's/web-devtools/webapp-testing/' > .claude/skills/ui-verify/SKILL.md
git -C <aidlc checkout> show 508eed63ae873053518b0b87fe0098fe8b34e260:templates/claude/skills/ui-verify/references/rows-and-runs.md > .claude/skills/ui-verify/references/rows-and-runs.md
git -C <aidlc checkout> show 508eed63ae873053518b0b87fe0098fe8b34e260:templates/docs/TESTING-STRATEGY.md > docs/TESTING-STRATEGY.md
```
In `.claude/agents/planner.md`, add this line, with its two spaces, below the line that starts with `- Proof (the tests`:
```
  `docs/TESTING-STRATEGY.md` helps to choose each check.
```
In `CLAUDE.md`, add this line below number 26 of the index:
```
27. `docs/TESTING-STRATEGY.md`: which check proves which change, how to sort a failed run, and when to repeat it. It is a copy of an aidlc template, so change the template first.
```
IF another card took number 27 first, THEN use the next free number.

## Mutants
Each mutant changes one file of a scratch copy of the candidate. The DoD must exit 1 with one line, for that file.

| Mutant | Line of the DoD |
|---|---|
| M1 to M4: one more character in the skill, the reference, the page or the planner | `differs from` |
| M5 to M8: CRLF line endings in one of these four files | `differs from` |
| M9: `web-devtools` in place of `webapp-testing` | `does not name webapp-testing once` |
| M10: the reference removed | `is missing` |
| M11: the page removed | `is missing` |
| M12: the added line of the planner removed | `differs from its text on base with the added line` |
| M13: the index line removed from `CLAUDE.md` | `does not name` |
| M14: the index line twice | `does not name` |
| M15: the index line with the number 26 | `does not name` |

## Size
A trial copy on ac23c3c0b changes 167 lines, added plus deleted: skill 7 (4, 3), reference 64, page 94, planner 1 and CLAUDE.md 1. The budget is 190. The card file does not count.

## Selftest before merge
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, in the background, with the PowerShell tool (lesson L17).
It is not part of `dod_command`: the parallel run of T0-AIDLC-SYNC-AGENTS took 24 minutes.
A base sync, or a repair that changes one of the five files, makes a new candidate and needs a new run (`docs/DEVOPS-WORKFLOW.md`, 3.2). So nothing else merges from the start of the run until the merge of this card.

## Effect on later cards
- A card that adds a page, or changes what a page keeps, shows or loads, writes its rows for the seven events before the first run. The estimate is 5 to 8 minutes more on the emulator.
- The reference asks the verify skill of the project for the start state of each flow and for the command that ends the process as the system does. `verify-main-screen` names the part that must run before, and not yet how to restore that state. Its flow script has the command (`am kill`), and its skill text does not. Until a separate card changes this, a failed part starts the chain again.
- The reference says to release the device after a failed run and then to diagnose. After a failed flow of `verify-restore` or `verify-backup`, the steps of that skill to save or put back the data come first, because another run opens the app.
- The reference asks Android at the end of each run if the app crashed or hung. The driver `scripts/ui-verify-android.ps1` does not do that, so the lane asks by hand and names the command in its evidence.

## Attempt evidence

Base `675cd9f73`.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` in the card worktree, run with cmd.exe and with sh | exit 0, `[DOD-PASS] the skill and the page equal their aidlc templates with one local name, and the planner and CLAUDE.md name the page` |
| A2 | The same DoD run counts both names in `SKILL.md`; mutant M9 puts `web-devtools` back | exit 0 on the candidate, exit 1 on M9 |
| A3 | `dod_command` on base `675cd9f73`, before any change | exit 1 with the five lines below |
| A4 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on commit `5626d5f0c`, 09:11Z to 09:50Z on 2027-01-02 | exit 0: all 5 shards exit 0, `[GATE-TIME-TOTAL] 2312s (parallel wall)`, `selftest: PASS`. The shards cover all 17 gates. |
| A5 | The same DoD run reads the page and the planner; mutants M3, M4, M7, M8, M11 and M12 change them | exit 0 on the candidate, exit 1 on each mutant |
| A6 | The same DoD run reads the index; mutants M13 to M15 change it; `git diff --numstat` for `CLAUDE.md` | exit 0 on the candidate, exit 1 on each mutant; 1 line added, 0 deleted |

RED on the base:
```
[DOD-FAIL] .claude/skills/ui-verify/SKILL.md differs from its aidlc template in more than the local name
[DOD-FAIL] .claude/skills/ui-verify/references/rows-and-runs.md is missing
[DOD-FAIL] docs/TESTING-STRATEGY.md is missing
[DOD-FAIL] .claude/agents/planner.md differs from its text on base with the added line
[DOD-FAIL] CLAUDE.md does not name docs/TESTING-STRATEGY.md once, as the next number of its index
exit 1
```

Guard sweep: the card adds no guard to the product or to a script. The checks of the DoD are the only guards. The 15 mutants of the section Mutants ran in scratch copies: 15 of 15 exit 1 with one line, for the changed file. The unchanged copy exits 0.

Diff outside the card file: skill 7 (4, 3), reference 64, page 94, planner 1, `CLAUDE.md` 1. Total 167, inside the budget of 190.

The commit after `5626d5f0c` adds only the row A4 and this sentence to the card file. The five files are the same bytes as in the selftest run.
