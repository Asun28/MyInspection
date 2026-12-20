---
slug: contrast-gate
title: The DESIGN.md contrast metadata gets a checker that CI runs, in the order the #602 solution sets
spec: context/DESIGN.md
size: T1
status: draft
created: 2026-12-21T00:00:00Z
---

# Contrast gate

This plan holds the cards of issue #602.
The design source is section Colors of `context/DESIGN.md`.
It holds the contrast threshold contract at line 1313, the CI contrast gate metadata at lines 1386-1483 and the build gate pseudocode at lines 1485-1503.
On 2026-12-20 the owner asked for Codex's solutions on all open issues. That solution is the decision of each card.

## Files that change
- scripts/check-contrast.py (new; T1-CONTRAST-METADATA, T1-CONTRAST-RATIOS)
- tests/test_context_contrast.py (new; T1-CONTRAST-METADATA, T1-CONTRAST-RATIOS)

## Order of work
1. T1-CONTRAST-METADATA: the checker resolves each binding through `namespaceResolution` and reports an unresolved token, an invalid hex value or a mismatched value.
2. T1-CONTRAST-RATIOS: the checker reports a ratio under `minRatio`, an essential decorative binding and a pure color outside `pureColorAllowlist`.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T1-CONTRAST-METADATA | MUST | Checker for token resolution and recorded values | - | W1 | 150 |
| T1-CONTRAST-RATIOS | MUST | Ratio, classification and pure-color checks | T1-CONTRAST-METADATA | W2 | 150 |

## Split of Codex card 1
- Codex card 1, CONTRAST-METADATA, covers the resolver, the ratios and the metadata fixtures. It forecast 140 to 150 lines.
- Its first prototype measured 156 lines before run records, so it is two cards.
- Their prototypes measure 115 lines and 44 lines (43 added, 1 deleted).
- Both cards change the same two files, so the second depends on the first.

## Held: Codex card 2, T1-CONTRAST-TOKEN-PARITY
- It compares the Compose theme with the DESIGN.md tokens. No card is registered for it.
- The light scheme equals DESIGN.md `colors` in all 27 shared roles. The dark scheme differs from `dark-colors` in 21 of 27.
- Either side must change before an equality check passes, so the card waits for the owner's choice of the authoritative dark palette.
- `plans/field-ledger-look-2.md` already lists the Compose dark palette as deferred.

## Not registered: Codex cards 3 and 4
- T1-CONTRAST-PAIR-COVERAGE extracts the color pairs that the DESIGN.md components block declares and requires a binding for each, in both themes. It reports duplicate bindings and each declaration it cannot expand. Pairs from the Compose theme wait for card 2.
- T0-CONTRAST-CI-CONTRACT adds an explicit CI step for the checker and rewrites DESIGN.md lines 1388 and 1501-1502 to the measured coverage. That rewrite narrows a DESIGN.md promise, so it needs the owner's approval.
- Issue #602 stays open until card 4 merges.

## Risks
- T4-DESIGN-PAIR-USAGE-DUTIES (todo) may make the `usage` field a list. The decorative check of T1-CONTRAST-RATIOS compares a string, so that card extends the check.
- The tests edit a copy of the tracked DESIGN.md at fixed anchors. A later DESIGN.md edit that moves an anchor fails the test that uses it, by design.

## Proof
- Each card: a RED run first, its DoD, its R4 mutants, and a full local selftest before merge.
- After T1-CONTRAST-METADATA merges, the CI context step runs the tests on the tracked DESIGN.md for every pull request.
