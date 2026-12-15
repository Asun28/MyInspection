---
id: T1-CONTEXT-PRUNE
title: Measure and remove optional agent guidance and publish reproducible evidence
status: todo
depends_on: [T1-CONTEXT-GATES]
parallelizable_with: []
allow_paths:
  - AGENTS.md
  - CLAUDE.md
  - .claude/skills/
  - .claude/rules/
  - .claude/commands/
  - .claude/agents/
  - docs/
  - context/
  - specs/README.md
  - specs/android-module-boundaries.md
  - scripts/context/
  - tests/test_context_audit.py
  - scripts/check-context.py
  - specs/tasks/T1-CONTEXT-PRUNE.md
plan_ref: plans/agent-context.md
tier: S
requirements:
  - R1. The inventory shall report Git sizes, claim locations and classes for baseline agent documentation including rules, skills and architecture records.
  - R2. The experiment shall use the registered comparison, isolate replicas and separate injected, read and unavailable text.
  - R3. The change shall remove losing optional guidance, keep operational inputs and add regression checks for context growth and recurring failures.
forbid:
  - Changes to frozen code, existing tests to relax assertions or live product behavior
non_goals:
  - Release, production operations or changes to other task cards
acceptance:
  - "A1 [R1] The baseline export covers tracked documents and maps each claim to a class. Coverage and byte tests pass (dod)."
  - "A2 [R2] The scorecard names all nine outcomes, probe and judge scores, exposures and limits. Tests check scoring and leak rejection (dod and reviewer-verified)."
  - "A3 [R3] The root and optional advice shrink according to issue 597. Regression tests reject regrowth and required workflow inputs remain usable (dod and reviewer-verified)."
  - "A4 Record a behavioral RED and GREEN, full selftest and verify results in Attempt evidence."
dod_command: python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && pwsh -NoProfile -File scripts/lessons.ps1 check
dod_exit: 0
dod_assert: All named tests pass and the repository checks exit zero on the candidate.
review_gate: codex {verdict:pass}
budget: 9500
hygiene: Check one disallowed input per guard against a passing control, recording the observable failure.
sweep: "Baseline d2940ace. No direct test references in cards impact. T1-CONTEXT-GATES precedes this card. T0-MAIN-CHECKOUT-READONLY and T0-RECEIPT-LOSS-FOUNDATION are pending scaffold changes to CLAUDE.md and do not run concurrently. Check directory references, active skill links and selftest expectations before pruning."
doc_sync: None after merge.
---

# T1-CONTEXT-PRUNE

## Attempt evidence

## PR summary
Measure and remove optional agent guidance and publish reproducible evidence. See Asun28/MyInspection issues 596 and 597.
