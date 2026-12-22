---
slug: live-work-selfcheck-load
title: The live-work self-check kill case and STALE case keep their predicates and hold on a loaded machine
spec: scripts/live-work.ps1
size: T0
status: draft
created: 2026-12-21T00:00:00Z
---

# Live-work self-check under load

This plan holds the card T0-LIVE-WORK-SELFCHECK-LOAD (#661).
The self-check of `scripts/live-work.ps1` is the design source: its kill case and its `[LIVE-WORK-STALE] count=3` case.
On 2026-12-20 the owner asked for Codex's solutions on all open issues. Codex's solution for #661 is the decision of the card.

## Files that change
- scripts/live-work.ps1 (the self-check part only)

## Order of work
1. T0-LIVE-WORK-SELFCHECK-LOAD (#661): the kill case gets a fixed budget of 30 s, and the STALE case passes `-BudgetSec 120`. It runs after T0-LIVE-WORK-SUBMODULE-FILTERS merges.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T0-LIVE-WORK-SELFCHECK-LOAD | MUST | Kill case and STALE case budgets that hold on a loaded machine, with their time reported | T0-LIVE-WORK-SUBMODULE-FILTERS | - | 150 |

## T0-LIVE-WORK-SELFCHECK-LOAD (#661)
- Decision: the self-check portion of `scripts/live-work.ps1` changes, and nothing else.
- The STALE invocation passes an explicit `-BudgetSec 120`.
- The kill case gets a fixed test budget of 30 s. Both its invocation and its elapsed-time assertion use that budget.
- The kill case keeps the allowance of the budget plus 10 s, the exit-code check and exactly one `wtB` status-killed diagnostic.
- The kill case keeps the absence of `[LIVE-WORK-NONE]`, and its pipe or FIFO stays blocked until the deadline kill.
- The self-check reports the configured budget and the observed time of both cases. The fixture comment is updated.
- The production defaults, the deadline calculation, the process kill, the hook and every other assertion stay unchanged.
- Rejected: a larger allowance after the deadline, and an earlier budget-exhaustion error in place of the killed-status result.
- Order: after T0-LIVE-WORK-CARD-FALLBACK, T0-LIVE-WORK-NO-LAZY-FETCH, T0-LIVE-WORK-SUBMODULE-DISCOVERY and T0-LIVE-WORK-SUBMODULE-FILTERS. All five change `scripts/live-work.ps1`.

## Risks
- Six other summary runs of the self-check take the 10 s default budget. Under a heavier load than A5 they ran out of time on base and on the candidate alike. They are a non-goal of the card.
- The 40 s bound of the kill case includes the pwsh start-up and the work after the kill. That part took 5 s to 6 s of its 10 s at full CPU here.

## Proof
- T0-LIVE-WORK-SELFCHECK-LOAD: the self-check and gates 1, 7 and 10 in the DoD, three consecutive loaded self-check runs, the R4 mutants of the card, and the full local selftest before merge.
