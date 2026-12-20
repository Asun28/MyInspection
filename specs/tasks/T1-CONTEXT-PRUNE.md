---
id: T1-CONTEXT-PRUNE
title: Measure and remove optional agent guidance and publish reproducible evidence
status: todo # 已退役，不再开工；沿用既有退役卡约定，不伪标 merged（owner 2026-12-20 裁定取消目标 g-20261215090950-f38e71，有界工作改由 #599、#600 的新卡承接）
depends_on: [T1-CONTEXT-GATES]
parallelizable_with: []
allow_paths:
  - AGENTS.md
  - CLAUDE.md
  - .claude/skills/
  - .claude/rules/
  - .claude/commands/
  - .claude/agents/
  - .claude/hooks/route-new-work.ps1
  - .claude/hooks/lessons-reminder.ps1
  - .claude/workflows/
  - docs/
  - context/
  - specs/README.md
  - specs/android-module-boundaries.md
  - scripts/context/
  - tests/test_context_audit.py
  - tests/test_context_domain.py
  - scripts/check-context.py
  - scripts/selftest.ps1
  - scripts/_config.ps1
  - scripts/task.ps1
  - android/core/src/main/kotlin/nz/myinspection/core/retention/ContactRetentionPolicy.kt
  - android/core/src/test/kotlin/nz/myinspection/core/defaults/CaptureDefaultsTest.kt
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
  - "A5 [R3] CI tests enforce component parity, contrast metadata and media schema boundaries, exercise the defaults registry with independent expected values and reject local copies of the inspection-type set (dod)."
dod_command: python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && pwsh -NoProfile -File scripts/lessons.ps1 check && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.defaults.CaptureDefaultsTest"
dod_exit: 0
dod_assert: All named tests pass and the repository checks exit zero on the candidate.
review_gate: codex {verdict:pass}
budget: 9500
hygiene: Check one disallowed input per guard against a passing control, recording the observable failure.
sweep: "On e82258a9 cards impact lists no direct test references. T1-CONTEXT-GATES precedes this card. Pending scaffold cards do not run concurrently - T0-MAIN-CHECKOUT-READONLY, T0-RECEIPT-LOSS-FOUNDATION, T0-LESSONS-COLD-RECALL-R3-CLOSURE, T0-LICENSE-CI-INTEGRATION-R3-CLOSURE, T0-PREREVIEW-FACTS, T0-PREREVIEW-FACTS-EXTRACT, T0-PREREVIEW-RUNNER, T0-R3-DIFF-BUDGET-R3-CLOSURE, T0-R3-DIFF-INPUT-TRUST, T0-RECEIPT-LOSS-FAIL-CLOSED, T0-RECEIPT-LOSS-SOURCE-CONTRACT. Active references in hooks, workflows, scripts, the retention comment and documentation need updates. No check relaxation."
doc_sync: None after merge.
---

# T1-CONTEXT-PRUNE

## Scope clarification before PREPARE
The owner requested executable replacements and retirement of losing text. Issue 597 fixed the decision rule before generation.
Remove the obsolete vendored name exception when its directory leaves. Keep every selftest assertion.
Update references at their callers, including the legacy ship hint, hook prompts and retention comment. Keep product decisions and evidence.
Probe the 84-component registry, color metadata and SQLDelight definitions without changing frozen sources.
Check the two recurring issues in the defaults replay. The delivery branch never contains the model solutions.

## Attempt evidence

## PR summary
Measure and remove optional agent guidance and publish reproducible evidence. See Asun28/MyInspection issues 596 and 597.
