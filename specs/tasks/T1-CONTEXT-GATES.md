---
id: T1-CONTEXT-GATES
title: Enforce core module and repository boundaries in CI
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/check-context.py
  - tests/test_context_gates.py
  - .github/workflows/ci.yml
  - specs/tasks/T1-CONTEXT-GATES.md
plan_ref: plans/agent-context.md
tier: S
requirements:
  - R1. The offline checker shall reject Android and AndroidX imports in core Kotlin sources and a direct core dependency on app.
  - R2. The checker shall enforce root file placement and reference document naming on tracked inputs.
  - R3. The pull request workflow shall run the checker and its tests including on docs-only changes.
forbid:
  - Changes to frozen code, existing tests to relax assertions or live product behavior
non_goals:
  - Release, production operations or changes to other task cards
acceptance:
  - "A1 [R1] Behavior tests reject Android imports and the reversed module edge and accept valid Kotlin (dod)."
  - "A2 [R2] Fixtures reject a stray root document and a misnamed reference and accept existing paths (dod)."
  - "A3 [R3] The diff wires the checker and tests into the verify job without a docs-only skip (reviewer-verified)."
  - "A4 Record a behavioral RED and GREEN, full selftest and verify results in Attempt evidence."
dod_command: python -B -m unittest discover -s tests -p test_context_gates.py && python -B scripts/check-context.py
dod_exit: 0
dod_assert: All named tests pass and the repository checks exit zero on the candidate.
review_gate: codex {verdict:pass}
budget: 520
hygiene: Check one disallowed input per guard against a passing control, recording the observable failure.
sweep: "Baseline d2940ace. Check all declared paths with aidlc cards impact and preserve the existing CI, workflow and document contracts."
doc_sync: None after merge.
---

# T1-CONTEXT-GATES

## Attempt evidence

## PR summary
Enforce core module and repository boundaries in CI. See Asun28/MyInspection issues 596 and 597.
