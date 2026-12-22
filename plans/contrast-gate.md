---
slug: contrast-gate
title: The DESIGN.md contrast metadata gets a checker that CI runs, in the order the #602 solution sets
spec: context/DESIGN.md
size: T1
status: draft
created: 2026-12-21T00:00:00Z
---

# Contrast gate

This plan holds the cards of issue #602 and the follow-up card of issue #695.
The design source is section Colors of `context/DESIGN.md`.
It holds the contrast threshold contract at line 1313, the CI contrast gate metadata at lines 1386-1483 and the build gate pseudocode at lines 1485-1503.
On 2026-12-20 the owner asked for Codex's solutions on all open issues. That solution is the decision of each card.

## Files that change
- scripts/check-contrast.py (new; T1-CONTRAST-METADATA, T1-CONTRAST-RATIOS, T1-CONTRAST-SCALAR-DIAGNOSTICS, T1-CONTRAST-TOKEN-PARITY, T1-CONTRAST-PAIR-COVERAGE, T1-CONTRAST-ON-PRIVACY-SLOT)
- tests/test_context_contrast.py (new; T1-CONTRAST-METADATA, T1-CONTRAST-RATIOS, T1-CONTRAST-SCALAR-DIAGNOSTICS, T1-CONTRAST-TOKEN-PARITY, T1-CONTRAST-PAIR-COVERAGE, T0-CONTRAST-CI-CONTRACT, T1-CONTRAST-ON-PRIVACY-SLOT)
- context/DESIGN.md (T0-CONTRAST-CI-CONTRACT, T1-CONTRAST-ON-PRIVACY-SLOT)
- android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt (T1-CONTRAST-DARK-PALETTE, T1-CONTRAST-DARK-DERIVED, T1-CONTRAST-NA-STATUS, T1-CONTRAST-ON-PRIVACY-SLOT)
- android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt (T1-CONTRAST-DARK-PALETTE, T1-CONTRAST-DARK-DERIVED, T1-CONTRAST-NA-STATUS, T1-CONTRAST-ON-PRIVACY-SLOT)

## Order of work
1. T1-CONTRAST-METADATA: the checker resolves each binding through `namespaceResolution` and reports an unresolved token, an invalid hex value or a mismatched value.
2. T1-CONTRAST-RATIOS: the checker reports a ratio under `minRatio`, an essential decorative binding and a pure color outside `pureColorAllowlist`.
3. T1-CONTRAST-DARK-PALETTE: the dark Compose scheme and dark status colors take the DESIGN.md value of the 21 roles that differ.
4. T1-CONTRAST-DARK-DERIVED: the 11 derived Material roles that repeat a dark token take its new value, in both schemes.
5. T1-CONTRAST-NA-STATUS: the Compose `notApplicable` status content takes `onSurface`, the one text role DESIGN.md binds on `surface-container-high`, in both themes (issue #688).
6. T1-CONTRAST-SCALAR-DIAGNOSTICS: the checker reports UNRESOLVED_TOKEN for a scalar continued after a blank line and INVALID_HEX for an empty double-quoted scalar (issue #680).
7. T1-CONTRAST-TOKEN-PARITY: the checker reports a color token that differs from its Compose theme value, and a theme color that is no token value.
8. T1-CONTRAST-PAIR-COVERAGE: the checker requires one binding for each pair that the components block or a Compose status color declares. It reports duplicate bindings and each components declaration it cannot read.
9. T0-CONTRAST-CI-CONTRACT: DESIGN.md states the coverage that the checker measures and names each finding code it reports. Issue #602 closes with it.
10. T1-CONTRAST-ON-PRIVACY-SLOT: the Compose status colors hold `onPrivacy`, and token parity checks `on-privacy` (issue #695).

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T1-CONTRAST-METADATA | MUST | Checker for token resolution and recorded values | - | W1 | 150 |
| T1-CONTRAST-RATIOS | MUST | Ratio, classification and pure-color checks | T1-CONTRAST-METADATA | W2 | 150 |
| T1-CONTRAST-DARK-PALETTE | MUST | 21 dark roles of the Compose theme equal DESIGN.md | - | W3 | 150 |
| T1-CONTRAST-DARK-DERIVED | MUST | 11 derived Material roles follow the new dark values | T1-CONTRAST-DARK-PALETTE | W4 | 150 |
| T1-CONTRAST-NA-STATUS | MUST | notApplicable status content uses the bound onSurface pair (#688) | T1-CONTRAST-DARK-DERIVED | W5 | 150 |
| T1-CONTRAST-SCALAR-DIAGNOSTICS | SHOULD | Blank-line and empty-quote scalar diagnostics (#680) | T1-CONTRAST-RATIOS | W5 | 150 |
| T1-CONTRAST-TOKEN-PARITY | MUST | Checker compares the Compose theme with the color tokens | T1-CONTRAST-NA-STATUS, T1-CONTRAST-SCALAR-DIAGNOSTICS | W6 | 150 |
| T1-CONTRAST-PAIR-COVERAGE | MUST | Checker requires a binding for each declared component and status pair | T1-CONTRAST-TOKEN-PARITY | W7 | 150 |
| T0-CONTRAST-CI-CONTRACT | MUST | DESIGN.md states the measured coverage and each finding code (closes #602) | T1-CONTRAST-PAIR-COVERAGE | W8 | 150 |
| T1-CONTRAST-ON-PRIVACY-SLOT | SHOULD | Compose `onPrivacy` slot in both themes; parity covers `on-privacy` (#695) | T0-CONTRAST-CI-CONTRACT | W9 | 150 |

## Split of Codex card 1
- Codex card 1, CONTRAST-METADATA, covers the resolver, the ratios and the metadata fixtures. It forecast 140 to 150 lines.
- Its first prototype measured 156 lines before run records, so it is two cards.
- Their prototypes measure 115 lines and 44 lines (43 added, 1 deleted).
- Both cards change the same two files, so the second depends on the first.

## Codex card 2, T1-CONTRAST-TOKEN-PARITY, after the dark palette cards
- It compares the Compose theme with the DESIGN.md tokens.
- Before T1-CONTRAST-DARK-PALETTE, the light scheme equaled DESIGN.md `colors` in all 27 shared roles. The dark scheme differed from `dark-colors` in 21 of 27.
- On 74b34581, after T1-CONTRAST-NA-STATUS, both schemes equal DESIGN.md in all 27 shared roles.
- The owner ruled on 2026-12-21 (Codex answer A22, option A): the DESIGN.md dark palette stays authoritative, and the Compose theme changes.
- The ruling reopens the Compose dark palette that `plans/field-ledger-look-2.md` deferred, and lifts that plan's rule to keep every color value.
- The whole Compose change measures 136 changed lines before run records, so it is two cards.
- T1-CONTRAST-DARK-PALETTE changes the 21 roles that DESIGN.md names, `onBackground` and the status colors (92 lines).
- T1-CONTRAST-DARK-DERIVED changes the 11 derived Material roles that repeat a dark token (44 lines).
- T1-CONTRAST-TOKEN-PARITY depends on both, on T1-CONTRAST-NA-STATUS and on T1-CONTRAST-SCALAR-DIAGNOSTICS, which changes the same two files.
- The check is in `scripts/check-contrast.py`, because the CI context step runs it on every pull request, docs-only ones included.
- Neither Compose theme has a slot for `on-privacy`. The check skips it as the one known gap. T1-CONTRAST-ON-PRIVACY-SLOT adds the slot after card 4 (issue 695).

## Codex cards 3 and 4
- T1-CONTRAST-PAIR-COVERAGE requires a binding for each pair that a readable components color field declares, in both themes. A camera scrim ground counts as its composite over white.
- Each non-privacy Compose status needs a binding whose foreground and background belong to its theme and hold its content and container values.
- The privacy status of each theme needs the binding `on-privacy-container|privacy-container`, which token parity ties to it.
- It reports duplicate bindings, and PAIR_UNEXPANDED for each components declaration it cannot read: another color form, a repeated field or a line outside a component.
- On 2a08b36c it gives 39 component pair checks over 33 bindings and 10 status checks. Its prototype measures 100 lines.
- Cards 3 and 4 leave `on-privacy` without a Compose slot (issue 695). Component `privacy-action` declares its pair, and both themes bind it.
- T0-CONTRAST-CI-CONTRACT rewrites DESIGN.md line 1388, the `require` lines and lines 1501-1502 to the measured coverage. The owner approved that rewrite on 2026-12-21.
- A test requires the pseudocode to name exactly the codes that the checker writes. Its prototype measures 48 lines.
- The CI context step is enough: it runs the checker on every pull request through `test_design_metadata_passes`. No workflow changes.
- Issue #602 stays open until T0-CONTRAST-CI-CONTRACT merges.

## Issue 695, T1-CONTRAST-ON-PRIVACY-SLOT, after card 4
- `FieldLedgerStatusColors` gains `onPrivacy`: `Color.White` light and `#35205A` dark, the DESIGN.md `on-privacy` values.
- The checker reads the line `onPrivacy = <literal>,` of the status colors only, and drops `NO_SLOT`. Parity then covers every hex token.
- The checker keeps the five status colors apart from `onPrivacy`, so the status pair check of card 3 does not change.
- The card also removes the `on-privacy` exception that card 4 writes into DESIGN.md.
- It runs after card 4, so cards 3 and 4 run on the text they were registered with. No screen builds PrivacyAction yet.
- Its prototype on the prototypes of cards 3 and 4 measures 44 lines.

## Risks
- Between the merges of T1-CONTRAST-DARK-PALETTE and T1-CONTRAST-DARK-DERIVED, the 11 derived Material roles hold old dark values. No screen applies the theme, so no user sees them.
- The Compose `notApplicable` status color puts `on-surface-variant` on `surface-container-high` (7.91:1 dark, 6.77:1 light). DESIGN.md binds that pair in neither theme. T1-CONTRAST-NA-STATUS (issue #688) remaps the content to `onSurface` before a screen applies the theme.
- T4-DESIGN-PAIR-USAGE-DUTIES (todo) may make the `usage` field a list. The decorative check of T1-CONTRAST-RATIOS compares a string, so that card extends the check.
- T1-CONTRAST-TOKEN-PARITY reads FieldLedgerTheme.kt as text. A theme declaration or line in another form, such as a chained `.copy`, a getter or a comment after it, gives THEME_UNRESOLVED. The card section Slots defines the forms it reads.
- T4-DESIGN-PAIR-USAGE-DUTIES (todo) forbids weakening the old line 1388 promise. T0-CONTRAST-CI-CONTRACT replaces that line by the owner's ruling of 2026-12-21.
- The tests edit a copy of the tracked DESIGN.md at fixed anchors. A later DESIGN.md edit that moves an anchor fails the test that uses it, by design.

## Proof
- Each card: a RED run first, its DoD and its R4 mutants.
- The checker cards, T1-CONTRAST-ON-PRIVACY-SLOT included, also run a full local selftest before merge. The dark palette cards and T0-CONTRAST-CI-CONTRACT change no meta-layer path, so they run none.
- After T1-CONTRAST-METADATA merges, the CI context step runs the tests on the tracked DESIGN.md for every pull request.
