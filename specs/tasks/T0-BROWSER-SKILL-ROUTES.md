---
id: T0-BROWSER-SKILL-ROUTES
title: The implementer and the verifier route browser work to the shipped frontend-design and webapp-testing skills, and a session without a browser tool reports VERIFY inconclusive
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - .claude/agents/implementer.md
  - .claude/agents/verifier.md
  - .claude/skills/webapp-testing/SKILL.md
  - .claude/skills/ui-verify/SKILL.md
  - tests/test_context_browser_routes.py
  - specs/tasks/T0-BROWSER-SKILL-ROUTES.md
requirements:
  - R1. The implementer's rule for browser-facing code shall name .claude/skills/frontend-design/SKILL.md, which the checkout tracks.
  - R2. The verifier's web page rule shall send the page to the project's browser harness when the project has one.
  - R3. WHEN the project has no browser harness, the rule shall name .claude/skills/webapp-testing/SKILL.md, which the checkout tracks, and three browser tools.
  - R4. The three tools shall be Playwright MCP, a built-in skill, and an installed Playwright library run from a script outside the worktree.
  - R5. The rule shall tell the verifier to check each tool without assuming one is installed, to navigate, interact and assert, and to stop the browser it started.
  - R6. IF the session has none of the three tools, THEN the rule shall mark each browser row Unverified, name the missing prerequisite and end with VERIFY inconclusive.
  - R7. Item 3 of webapp-testing shall name an installed Playwright library, run from a script outside the worktree, as a browser tool.
  - R8. Item 4 of webapp-testing shall state the outcome of R6 when none of items 1 to 3 is available. The offline static fallback shall end the same way.
  - R9. The Drive line of ui-verify shall name webapp-testing for a web page with no harness. No route file shall name web-guidance or web-devtools.
forbid:
  - A new skill directory, or a copy of the AIDLC skills web-guidance or web-devtools or of any proprietary skill text
  - A change to .claude/settings.json, .mcp.json, a hook, a script, CI or a project dependency
  - A network call, or a write outside a temporary directory, in the tests
non_goals:
  - "The CI check of skill references in agent definitions. T0-AGENT-SKILL-REFERENCES adds it."
  - "Installing the AIDLC skills web-guidance and web-devtools, item D3 of plans/aidlc-install-refresh.md."
  - "Other text of frontend-design, webapp-testing and ui-verify. Issues 596 and 597 stay deferred."
  - "The AIDLC templates of the agents and of ui-verify. An upstream change is a separate AIDLC issue."
  - "A run of the verifier agent itself. The tests pin the rule text, and A7 proves the tool by one drive by hand."
diagnosis:
  root_cause: T0-AIDLC-SYNC-AGENTS copied the pinned implementer and verifier, which name web-guidance and web-devtools. Plan aidlc-install-refresh deferred both skills as item D3.
  same_class: ui-verify/SKILL.md:22 names web-devtools for the same case. Outside specs/ and plans/, no other tracked file names either skill.
sweep: "git grep on e235c145 for web-guidance and web-devtools found implementer.md:15, verifier.md:21, ui-verify/SKILL.md:22, plans/aidlc-install-refresh.md:42 and 149, and three merged cards. The plan lines and the cards are history and stay."
acceptance:
  - "A1 [R1] The test test_implementer_reads_the_shipped_design_skill of tests/test_context_browser_routes.py passes (dod)."
  - "A2 [R2] [R3] [R4] [R5] [R6] The test test_verifier_drives_pages_through_the_shipped_browser_skill passes (dod)."
  - "A3 [R7] [R8] The tests test_browser_skill_names_an_installed_playwright_library and test_browser_skill_reports_a_missing_tool_as_inconclusive pass (dod)."
  - "A4 [R9] The test test_no_route_names_a_skill_the_checkout_lacks passes (dod)."
  - "A5 The CI context command and selftest gates 9 and 16 pass on the candidate (dod)."
  - "A6 RED first: with only the test file on this card's base, the five tests fail. Attempt evidence holds the failing lines."
  - "A7 [R4] [R5] Attempt evidence holds one drive of a fixture page with a browser tool of R4, with each result that the section Browser drive lists."
  - "A8 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: python -B -m unittest discover -s tests -p test_context_browser_routes.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && pwsh -NoProfile -File scripts/selftest.ps1 -Only 9,16 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 5 tests and OK, and the second prints OK. check-context.py prints 0 context violations. The gates print [SELFTEST-ONLY-PASS] gates=9,16, and the command prints [DOD-PASS]. On base the first run exits 5 with NO TESTS RAN.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time, as the section Mutants lists. Restore each file by bytes and check the tracked tree clean before the next. Each mutant must make its named tests fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge.
---

# T0-BROWSER-SKILL-ROUTES

## Deliverable
The implementer and the verifier name browser skills that a clean checkout ships, and a session without a browser tool reports `VERIFY: inconclusive` (issue #600).
- `implementer.md:15` names `.claude/skills/frontend-design/SKILL.md` for browser-facing code.
- `verifier.md:20-22` becomes one rule: the project's browser harness first, else `.claude/skills/webapp-testing/SKILL.md` with a browser tool the session has.
- `webapp-testing` gains item 3, an installed Playwright library. Item 4 states the outcome when no tool is available.
- `ui-verify:22` names `webapp-testing`.
- New: `tests/test_context_browser_routes.py`, which CI runs in its existing context step.

## Why
Issue #600: on e235c145, `git ls-files -- '.claude/skills/web-*'` lists nothing.
`implementer.md:15` requires `web-guidance`, and `verifier.md:20-22` requires `web-devtools`. Neither skill exists in the checkout.
Item 3 of `webapp-testing` tells the reader to do browser acceptance with no tool loaded. Its offline fallback replaces the browser with static assertions.
A verifier that follows either line can report a browser check it never ran.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
It points implementation guidance to `frontend-design` and browser verification to `webapp-testing`, both tracked.
It makes browser availability explicit: harness first, then an available browser tool, else `VERIFY: inconclusive` with the missing prerequisite.
It splits issue #600 into this card and then T0-AGENT-SKILL-REFERENCES.
In the card agreement, Codex required the installed Playwright library as a third tool. The result is `inconclusive` only when all three are absent.

## How
- The verifier rule keeps its place in the Rules list. It adds no report field: the rows and the summary line stay as they are.
- `frontend-design` routes to `taste-skill`, which the checkout vendors. Its other routes are marked optional or "if present".
- `webapp-testing` item 1 is Playwright MCP with its install command, and item 2 a built-in `webapp-testing` if present.
- New item 3 is a Node or Python `playwright` package with a browser it can start, driven by a script outside the worktree.
- Item 4 replaces the old item 3. The offline-fallback line points to item 4.
- The tests read tracked files only, and compare ASCII tokens. `git ls-files --error-unmatch` proves that each named skill is tracked.

## Local delta from the aidlc templates
`verifier.md` and `ui-verify/SKILL.md` equal the AIDLC templates at AIDLC d8f52d02 before this card. `implementer.md` differs in its model line and one skill line.
After this card, the three files also differ in the lines of this card.
`aidlc init` skips an existing file unless forced (AIDLC `src/scaffold/init.ts:175`).
A later template sync must keep these lines. The tests fail if a sync restores the template text.

## Size estimate
The prototype on e235c145 changes 93 lines: 86 added and 7 deleted.
The agents take 9 added and 4 deleted lines, the two skills 7 and 3, and the new test file 70.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 21 s here, and 66 s under load from other lanes. Gates 14 and 15 of the `.claude/skills/*` row of the gate map read no line this card changes.
Gate 14 took 216 s and gate 15 takes about 540 s, so both are left to the full selftest of A8.

## Browser drive (A7)
1. Make a new directory under the system temporary directory, outside every worktree. Put the drive script and a fixture page there.
2. The page has a heading, a Save button and a status line `Not saved`.
3. Use one tool of R4 that the session has. Record the tool and its version.
4. Navigate to the page and assert the title. Assert the status `Not saved`, click Save, and assert `Saved 1 room`.
5. Assert zero console errors. Close the browser, then list processes whose command line names the directory: expect none.
6. Delete the directory. With none of the three tools, record that, and A7 is not met.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M1 the implementer names `web-guidance` again | `test_implementer_reads_the_shipped_design_skill`, `test_no_route_names_a_skill_the_checkout_lacks` |
| M2 the checkout does not track `frontend-design` (`git rm --cached`) | `test_implementer_reads_the_shipped_design_skill` |
| M3 the verifier names `web-devtools` again | `test_verifier_drives_pages_through_the_shipped_browser_skill`, `test_no_route_names_a_skill_the_checkout_lacks` |
| M4 the verifier drops the harness-first sentence | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M5 the verifier drops the check of each tool | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M6 the verifier drops navigate, interact and assert | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M7 the verifier drops the browser cleanup | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M8 a missing browser tool ends with `VERIFY: pass` | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M9 the verifier drops the no-tool sentence | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M10 the checkout does not track `webapp-testing` | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M11 the verifier drops the Playwright library from its tools | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M12 the verifier drops the script location outside the worktree | `test_verifier_drives_pages_through_the_shipped_browser_skill` |
| M13 item 3 of `webapp-testing` no longer names the Playwright library | `test_browser_skill_names_an_installed_playwright_library` |
| M14 item 3 drops the script location outside the worktree | `test_browser_skill_names_an_installed_playwright_library` |
| M15 item 4 restores the base text of old item 3 | `test_browser_skill_reports_a_missing_tool_as_inconclusive` |
| M16 item 4 drops the clause that assumes no installed tool | `test_browser_skill_reports_a_missing_tool_as_inconclusive` |
| M17 item 4 no longer lists the `playwright` package among the missing tools | `test_browser_skill_reports_a_missing_tool_as_inconclusive` |
| M18 the offline static fallback replaces browser acceptance again | `test_browser_skill_reports_a_missing_tool_as_inconclusive` |
| M19 `ui-verify` names `web-devtools` again | `test_no_route_names_a_skill_the_checkout_lacks` |

Guard sweep: the change adds no code branch. Each mutant removes one clause the tests pin, or restores a retired route.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `.claude/` is meta-layer.
`check-cards.ps1` computes tier 1 for this card and aidlc computes tier S. Either way the full selftest runs.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes an agent or a skill file, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 5 tests`, `OK`, `0 context violations`, `[SELFTEST-ONLY-PASS] gates=9,16` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master e235c145, Windows 11, Python 3.13, PowerShell 7.6.
- RED, test file with the base route files: exit 1, `FAILED (failures=22)`. All five tests fail, each on its route file.
- GREEN: exit 0, `Ran 15 tests` and `OK` for the whole context suite.
- DoD: exit 0 in 66 s, `Ran 5 tests`, `OK`, `0 context violations`, `[SELFTEST-ONLY-PASS] gates=9,16` and `[DOD-PASS]`.
- DoD on base: exit 5 at once, `NO TESTS RAN`.
- Browser drive: Playwright 1.61.1, a Node library from the npm cache, with the installed Chrome, headless. The run directory sat under the system temporary directory.
- All four steps held, and no process was left.
- Mutants M1 to M19: each kills its named tests with an assertion failure. The unchanged tree M0 passes.

Card run of 2026-12-20 in the card worktree on origin/master 2c7b3571, Python 3.13.13, PowerShell 7.6.11. Raw logs: `_local/lanes/T0-BROWSER-SKILL-ROUTES/`.
- RED (A6) at 4e16230e, test file only: exit 1, `Ran 5 tests`, `FAILED (failures=22)`. All five tests fail with AssertionError on their base route files.
- DoD on candidate 898067df: exit 0 in 21 s, `Ran 5 tests`, `OK`, `Ran 15 tests`, `OK`, `0 context violations`, `[SELFTEST-ONLY-PASS] gates=9,16`, `[DOD-PASS]`.
- Browser drive (A7): Playwright 1.61.1 Node library, Chrome channel, headless, in a new directory under the system temporary directory. No worktree holds it.
- The steps printed title=Fixture, `Not saved`, `Saved 1 room` after the click, and 0 console errors. The context closed, 0 processes named the directory, and the directory was removed.
- Mutants on 898067df: M0 passes. M1 to M19 each fail exactly their named tests with FAIL and no ERROR. The tracked tree was clean after the batch.
- Full selftest (A8), `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 898067df, run 1: exit 1 in 1678 s. All gates PASS except 17post.
- Run 1, 17post: `TD134-CIAPIFAIL/hang: check-runs endpoint was not actually consumed (count=0).` TD134-CIHEADMOVE, TD134-CIMATRIX, 15t and T37-REMOTEMX/4 did not run: unverified in run 1.
- `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` in detached checkouts of 898067df and base 2c7b3571, run together: both exit 0, `[GATE-RESULT] 17post PASS` in 1379 s.
- In both, TD134-CIAPIFAIL and every later 17post check print OK. Base does not reproduce the run 1 failure.
- Run 2 on 898067df: exit 1 in 1275 s. All gates PASS except 17post.
- Run 2, 17post: `T37-CIGATE/DEADLINE: git-fetch-hang 未被统一 deadline 收口（exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=22.1, merge=False）`. The 8 later 17post checks did not run.
- T37-CIGATE/DEADLINE passed in run 1 and in both `-Only 17post` runs. A8 is not met: neither failure reproduces on base, so the card stops for an owner ruling.

Resume of 2026-12-22, by the owner's ruling to run one more full selftest. Base sync: merge 25ac67a1 of origin/master 5ec6c51d (PR #702) into 7982045f, no conflict.
- One isolated run started at 04:41:35Z and was stopped by the orchestrator at 04:54Z before a result, because more lanes were started. It counts as no result.
- Lock wait from 08:18:25Z to 09:58:49Z, behind other lanes' runs on D:/k/selftest.lock.
- DoD on 25ac67a1: exit 0 in 66 s, `Ran 5 tests`, `OK`, `Ran 34 tests`, `OK`, `0 context violations`, `[SELFTEST-ONLY-PASS] gates=9,16`, `[DOD-PASS]`.
- Full selftest run 3, `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 25ac67a1, from 10:00:56Z to 10:44:51Z: exit 0, `selftest: PASS`. Every shard lists `failed=none`.
- Run 3: both git cases of T37-CIGATE/DEADLINE print OK (git-fetch-hang 60.9 s, git-revparse-hang 68.9 s, deadline 90 s), and TD134-CIAPIFAIL prints OK.
- Other lanes ran at the same time, so run 3 was not isolated.

| Item | Proof | Result |
|---|---|---|
| A1 | `test_implementer_reads_the_shipped_design_skill` in the DoD | pass |
| A2 | `test_verifier_drives_pages_through_the_shipped_browser_skill` in the DoD | pass |
| A3 | `test_browser_skill_names_an_installed_playwright_library`, `test_browser_skill_reports_a_missing_tool_as_inconclusive` | pass |
| A4 | `test_no_route_names_a_skill_the_checkout_lacks` | pass |
| A5 | `check-context.py` and `selftest.ps1 -Only 9,16` in the DoD | pass |
| A6 | RED at 4e16230e, `FAILED (failures=22)` | fail as required |
| A7 | Playwright 1.61.1 drive of the fixture page | pass |
| A8 | Full selftest run 3 on 25ac67a1, `selftest: PASS` | pass |

## PR summary

### What
The implementer and the verifier name browser skills that the checkout ships. A session without a browser tool reports `VERIFY: inconclusive`.

### Why / Intent
Issue #600: both agents required `web-guidance` or `web-devtools`, which a clean checkout lacks.

### How / Behaviour
The implementer reads `frontend-design`. The verifier uses the project harness, else `webapp-testing` with Playwright MCP, a built-in skill or an installed Playwright library. With none, it marks the rows `Unverified`.

### System impact
Instruction text in two agents and two skills. No script, hook, configuration or dependency changes.

### Security
No new input is read. The tests read tracked files and write nothing.

### Tests and review
`tests/test_context_browser_routes.py` runs in the existing CI context step. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. Three agent and skill files now differ from the aidlc templates, and the tests guard the lines.

### Ownership
Card T0-BROWSER-SKILL-ROUTES, issue #600.

### Docs
The agent definitions and the two skills are the change.
