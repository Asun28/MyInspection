---
slug: agent-context
title: Enforce repository boundaries and measure optional agent context
spec: AGENTS.md
size: T1
status: draft
created: 2026-12-15T09:09:50Z
---

# Agent context

Source request and pre-registration are GitHub issues 596 and 597. Baseline d2940ace7e238b18b53b3fa84d5c51c60a6def5d.

## Files that change
- .github/workflows/ci.yml
- scripts/check-context.py (new)
- tests/test_context_gates.py (new)
- tests/test_context_audit.py (new)
- scripts/context/ (new)
- AGENTS.md
- CLAUDE.md
- .claude/skills/
- .claude/rules/
- docs/
- docs/agent-context.md (new)

## Order of work
1. T1-CONTEXT-GATES turns Android and repository conventions into tested CI checks before removing guidance.
2. Replay the defaults codec on the parent of PR 595. The experiment runs separately from candidate review. Use isolated local repositories outside the delivery worktree.
3. T1-CONTEXT-PRUNE depends on T1-CONTEXT-GATES. Classify the original tree, apply the pre-registered rule to optional text and reconcile live references.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T1-CONTEXT-GATES | MUST | CI and behavior tests | - | W1 | 520 |
| T1-CONTEXT-PRUNE | MUST | Inventory, ablation and removals | T1-CONTEXT-GATES | W2 | 9500 |

## Risks
The repository uses some Markdown as input. Preserve required lessons, workflow and review contracts, notices, append-only records, test fixtures and substantive product decisions.
Do not change frozen code, weaken tests, ship experiment implementations or put transcripts in prompts for the judge.
A single task can measure the bundle for that task. Report unresolved classifications and exceptions separately.

## Proof
- Verify behavioral failures on mutated inputs, both card validators, DoDs, full selftest, verify and independent R3.
- Match Git sizes and line coverage to the pinned baseline. Export per-claim results and per-file exposure.
- Verify three clean runs per arm, their common code tree, file events, compiled probes, blinded verdicts and median arithmetic. Apply the rule in issue 597.
- Check required CI on both PRs and verify the integrated revision. No deployment.
