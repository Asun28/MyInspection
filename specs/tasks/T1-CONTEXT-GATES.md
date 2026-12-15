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

| Item | Proof | Result |
|---|---|---|
| A1 | `ContextGates.test_android_import`, `test_import_syntax_and_scope`, `test_only_real_imports_in_core_sources`, `test_direct_app_dependency` | RED on 09554e10 with the new command stubbed to succeed. Kotlin control passed, then android.os.Bundle returned 0 instead of 1. The first Gradle case also returned 0 before that guard. GREEN with exit 1 and the offending path for each violation. |
| A2 | `test_root_placement`, `test_reference_names` | notes.md and docs/references/uv.txt each returned 0 before its guard and 1 after. README.md, docs/references/uv-llms.txt and untracked notes passed. |
| A3 | `pwsh -File scripts/ci-docs-scope.ps1 -SelfTest` and the CI command | PASS. The verify job runs unittest and the checker before conditional Python setup, with no step condition. |
| A4 | Card DoD, `pwsh -File scripts/verify.ps1`, `pwsh -File scripts/selftest.ps1` | DoD exit 0, ten tests and 1122 tracked paths. Verify passed both gates. The initial parallel run failed 17post when T37-CIGATE/DEADLINE timed out before git-revparse-hang started. Full serial selftest passed all 17 gates (2372.9 s). After F1, verify and all 17 gates passed (2370.6 s). After F2, verify passed both gates. Full serial selftest passed all 17 gates again (exit 0, 2364.2 s). |

`aidlc cards impact T1-CONTEXT-GATES` checked all four paths against 09554e10. It found no test references and named T1-CONTEXT-PRUNE for the checker.
Mutation checks used separate copies of Git blob f7e675d4. Tests caught 18 of 20 changes on the first run.
A comment before the project argument and a trailing Markdown suffix caught the other two on rerun.

### R3 repair F1

The initial checker split nested strings at inner quotes. Removing string handling would also expose plain literals to import checks.
The revised scanner tracks literal delimiters and braces until the outer string ends. Both source and build checks consume that token.

| Inputs and failure paths | Evidence |
|---|---|
| Ordinary and raw templates, nested expressions, lambda braces, comments, escaped quotes and dollars, trailing quotes, actual import | `test_nested_templates`. Ordinary and raw examples returned 1 on 7145d323 instead of 0. They now pass. A real Android import still fails. |
| Build script with quoted project text, computed path, actual project dependency after a template | `test_gradle_templates`. The old checker rejected literal project text. The new checker rejects the actual edge. |
| Unclosed ordinary or raw string, expression or block comment | `test_unclosed_literal_or_comment`. Each fails with the file path and an unclosed delimiter diagnostic. |

Mutation checks on 1c6aed46 caught eight of ten changes, including dropping nested brace tracking after adding the lambda example.
Two changes were equivalent at the command boundary. Emitting partial strings adds quoted prefixes containing the template marker.
Moving the start offset to an inner quote keeps the closing brace in the final token.
Neither token can match a keyword or a direct project path.

### R3 repair F2

The original checker matched individual tokens. Removing the comparison would also allow direct dependencies.
The checker now separates top-level arguments, then checks only a complete literal path in the first position or a named path.
The checker does not evaluate Gradle or diagnose invalid Gradle syntax.

| Inputs | Evidence |
|---|---|
| Positional or named paths, reordered arguments, nested calls, parentheses, trailing comma, ordinary and raw quotes, Unicode escapes | `test_project_arguments` rejects direct app paths. It accepts raw text containing a literal backslash escape. |
| Variables, concatenation, method calls, indexing, lambdas, configuration values, unrelated nested named arguments | `test_project_arguments` accepts these inputs. Eight assertions failed on e5152578 before repair. |
| Commented and multiline arguments, project accessor, quoted text | `test_direct_app_dependency` and `test_gradle_templates` still pass. |

Mutation checks on 0d1d8102 caught ten of eleven changes with the committed cases.
A separate fixture used `describe(project(":apple"), path = ":app")` in a temporary copy.
It passed on the checker and failed when argument scanning continued past the closing parenthesis.

## PR summary

### What
Check core imports, direct app references, root entries and reference filenames on pull requests.

### Why / Intent
Issues #596 and #597 require executable checks before we remove optional agent guidance.

### How / Behaviour
The checker reads tracked paths and tokenises core Kotlin sources and the module build script. It reports offending paths and exits with failure.

### System impact
The verify job runs the checks on documentation changes too. The app stays unchanged.

### Security
The checks use Git and the Python standard library offline. They do not execute Gradle scripts.

### Tests and review
Ten tests run the command against temporary Git repositories. They cover nested Kotlin templates and complete Gradle path arguments.

### Risk
The checker recognises direct project declarations and accessors. It does not evaluate computed Gradle paths.

### Ownership
The repository maintainers own the checks and the workflow.

### Docs
This card records the checks and results. No documentation update follows the merge.
