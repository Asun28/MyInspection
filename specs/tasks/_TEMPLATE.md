---
# id naming (machine-checked): T<stage>-<UPPER-KEBAB>, regex ^T\d+-[A-Z0-9]+(-[A-Z0-9]+)*$
#   OK: T0-SCAFFOLD / T2-API / T3-REVIEW-GATE   NOT: t1-foo / T1_FOO / my-task
#   id == file name == branch == worktree leaf. The T?-EXAMPLE below is a deliberate placeholder
#   violation; check-cards and the aidlc validators SKIP this file. Required fields first, optional block after.
id: T?-EXAMPLE
title: one-sentence deliverable
status: todo            # todo | in-progress | in-review | merged
branch: T?-EXAMPLE
worktree: D:\wt\MyInspection\T?-EXAMPLE   # = <WorktreeRoot>\<id>; scripts/_config.ps1 and aidlc.config.json hold the same root
allow_paths:            # the paths this card may change; the ship scope gate blocks anything outside them
  # A new tool in dod_command means the manifest installing it (pyproject.toml / package.json) sits here too.
  - path/to/...
dod_command: uv run python -m pytest <tests> -q   # the card's own tests and fast static checks; the full suite runs in CI; only tools CI already has, or that the card installs
# Three machine-checked traps, one line each; the reasoning and the sentinels are in specs/README.md:
#   L95  no `$variable` inside a nested `pwsh -Command` payload - it interpolates away and mints a fake RED.
#   L245 a payload that itself spawns pwsh must END on an explicit `; exit 0`, never on a branch's exit.
#   L308 assert every repo function it calls: if (-not (Get-Command <n> -ErrorAction SilentlyContinue)) { exit 1 } - that proves the NAME only; a wrong method on what it RETURNS throws and skips the arm the same way, so read the RED's OUTPUT, not just its exit code.
dod_exit: 0
review_gate: codex {verdict:pass}   # optional, kept filled: declaring it is what invokes the R3 reviewer
acceptance:            # CLOSED numbered list rubric #6 judges against; required once review_gate is set
  #   ([CARD-ACCEPTANCE]). WHAT is verified, not HOW; a gap outside it is [FOLLOW-UP]. Replace the seeds.
  # Shape (check-cards, [CARD-ACCEPTANCE-INVALID]): at least three double-quoted strings, labelled A1, A2, A3 in order.
  # A change of 30 source lines or fewer gets a card of about 400 words or fewer.
  # Doc text is proved with `(reviewer-verified against the diff)` unless a program reads that exact text.
  # A card that reads input or adds I/O names in these items each input form and failure path it handles; non_goals names each form it leaves out and what the code does with it (refuse, ignore or fail closed).
  # The directive that asks for cards (`plan`, `project-cards`) carries the most recent lessons of `docs/LESSONS.md`; check this card against them before it is registered.
  # State each behaviour once: an item names its proof and its requirement; unique edge cases and rationale stay; fixtures and implementation instructions are not repeated.
  # A requirement that asks for documentation lists each statement the text must make, as (a), (b) and so on; a reference to another requirement may follow a statement and never replaces the list. Ask for exact wording only where a program or a person reads that wording as an interface.
  # No item asks for output the reviewer can derive from the candidate, such as a pasted diff or a file list; ask for evidence of a run result, an external result or a fact the diff does not hold.
  # A requirement states one observable behaviour, with its condition first where applicable, in one sentence of at most 40 words; a literal counts as one word. An acceptance item names its proof and its requirement.
  # Shorten an item first. Split only behaviours that are verifiable apart, and keep each condition and exception with the behaviour it qualifies.
  # The Deliverable section opens with the result in one sentence.
  - "A1 <one fact that means done, naming the test or check that proves it> (dod)."
  - "A2 <the next fact; a gap outside this list is [FOLLOW-UP], not a block> (dod)."
  - "A3 <a statement that a document must make> (reviewer-verified against the diff)."
# ─────── Optional below. Absent is silent; no gate asks for any of these. Meanings: specs/README.md.
# requirements:        # optional `R<n>.` items, one EARS line each, one `shall`. UNCOMMENT FIRST, then cite
#   #   `[R<n>]` on the acceptance item each closes - a citation with no live item BLOCKS. skills/spec-ears
#   - R1. The <system> shall <observable response>.
#   - R2. WHEN <trigger>, the <system> shall <observable response>.
#   - R3. WHILE <state>, the <system> shall <observable response>.
#   - R4. IF <condition>, THEN the <system> shall <observable response>.
#   - R5. WHERE <feature> is enabled, the <system> shall <observable response>.
#   - R6. WHEN <trigger>, the <system> shall reject it within [TBD: timeout, ms].  # never invent a number
# depends_on: []       # prerequisite card ids (topological order, decides what may run in parallel)
# parallelizable_with: []   # parallel card ids; their allow_paths must not overlap (machine-checked)
# plan_ref: plans/<slug>.md#section   # this card's plan section - the implementer's minimal pointer
# budget: 150          # declared net changed lines (added+deleted) outside the card file; a merge gate only on the scaffold ship path, advisory on the github ship path that aidlc.config.json sets here
# size_exception: "<who approved, why>"   # records the approval of a code card with a budget over 150; split the card instead where you can. aidlc's [CARD-SIZE] blocks only allow_paths that start with src/, and no path here does
# tier: S              # acceptance tier - computed from allow_paths, may only be RAISED, never lowered
# sweep: "<the grep you ran, and the teaching faces it found>"   # REQUIRED above five allow_paths (L97)
# forbid: [<hard boundaries only: network, credentials, a frozen API named; no incidental line, function-body or import-line restriction, and none restated in requirements, which state observable behaviour>]
# non_goals: [<a capability this card deliberately does not build; rubric #14 judges scope creep on it>]
# diagnosis:           # bugfix cards only (rubric #17: repair the root cause, not the symptom)
#   root_cause: <why it broke, not how it showed>
#   same_class: <sibling call sites checked too?>
# dod_assert: <the machine-checkable assertion the command produces, in prose>
# hygiene: <R4 test hygiene; a promised mutation batch needs room in allow_paths for BOTH its artifacts>
# doc_sync: <the docs to bring back in step after merge (R5)>
# superseded_by: <the later card that deliberately deleted what this card's DoD asserted>
# ─────── aidlc extensions (optional)
# tdd: false           # explicit non-TDD exemption (pure docs/config); default true requires a RED receipt
# freeze: true         # shared interface/contract card: runs alone before its dependents
# migration_phase: expand   # expand | deploy | backfill | verify | contract; contract never runs first
# resources: [db:main, port:8080]   # shared resources beyond paths; two cards sharing one never run in parallel
---

# T?-EXAMPLE

## Deliverable
(The single deliverable, matching this card's section of the plan.)

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
<dod_command>
```
- Expected exit code: 0
- Assertion: <...>
