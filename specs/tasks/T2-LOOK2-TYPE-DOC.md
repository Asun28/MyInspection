---
id: T2-LOOK2-TYPE-DOC
title: DESIGN.md typography uses the one system font family, with larger display type and tabular figures for data
status: merged
depends_on: [T2-LOOK2-DIRECTION]
parallelizable_with: [T2-LOOK2-THEME-SHAPES]
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - specs/tasks/T2-LOOK2-TYPE-DOC.md
plan_ref: plans/field-ledger-look-2.md
requirements:
  - R1. The typography block of context/DESIGN.md shall equal the base block with the 14 line changes of the section Replacement text applied, and with no other change.
  - R2. No line of context/DESIGN.md or docs/UI-UX-ELEMENTS.md shall name a condensed font family.
  - R3. The Typography section of context/DESIGN.md shall hold the two After paragraphs of the section Replacement text.
  - R4. The colors and dark-colors blocks of context/DESIGN.md shall keep the bytes they have on base.
forbid:
  - A change to a font size, weight or line height that the section Replacement text does not name; title-lg keeps weight 700 and title-md keeps weight 600
  - A change to a color value, a contrast pair, the rounded, elevation, spacing or motion blocks, or a component block
  - A change outside allow_paths; a finding against another file becomes a follow-up issue
non_goals:
  - "The Compose typography (T2-LOOK2-THEME-TYPE)"
  - "A bundled font; the app keeps the Android system family"
acceptance:
  - "A1 [R1] The DoD finds the SHA-256 of the text from the line typography: up to the line rounded: equal to 81467ec81298a69c39bf6aef44e9ec4e225e0fe59aab07b257dc6e442365a0bb, the value of the block with the 14 line changes applied (dod)."
  - "A2 [R2][R3] The DoD finds the four prose texts it names in context/DESIGN.md and finds the word condensed, in any letter case, in neither document (dod)."
  - "A3 [R4] The DoD finds the SHA-256 of the colors and dark-colors blocks equal to the value it names (dod)."
  - "A4 [R1][R2][R3][R4] The diff from the card's execution base applies every replacement and insertion in Replacement text exactly, including UI-UX-ELEMENTS.md line 14. No other document line changes; this card file may also change (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] the typography block differs from the text registered in this card; the exit code and the line are in Attempt evidence."
  - "A6 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const N=String.fromCharCode(10);const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const d=rd('context/DESIGN.md'),u=rd('docs/UI-UX-ELEMENTS.md');const sha=(x,y)=>{const a=d.indexOf(N+x+':'+N),b=d.indexOf(N+y+':'+N);if(a<0||b<0)f('the front matter has no '+x+' block followed by a '+y+' block');return cr.createHash('sha256').update(d.slice(a+1,b+1)).digest('hex')};if(sha('typography','rounded')!=='81467ec81298a69c39bf6aef44e9ec4e225e0fe59aab07b257dc6e442365a0bb')f('the typography block differs from the text registered in this card');if(sha('colors','typography')!=='3ae8101662ba794bb81066acabba0604744779fbf1f1969560b526bf6b40a792')f('the colors and dark-colors blocks differ from their registered text');const has=(t,s,n)=>{if(t.indexOf(s)<0)f(n+' lacks - '+s)},not=(t,s,n)=>{if(t.toLowerCase().indexOf(s)>=0)f(n+' still has - '+s)};['Use the Android system family','use tabular figures','Labels use the declared tracking token','This avoids a bundled-font dependency'].forEach(s=>has(d,s,'DESIGN.md'));not(d,'condensed','DESIGN.md');not(u,'condensed','UI-UX-ELEMENTS.md');console.log('[DOD-PASS] the typography block equals the registered text, one font family, colors unchanged')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the typography block equal to the registered text by SHA-256, the four prose texts, no condensed family in either document, and the unchanged colors blocks by SHA-256. On base it exits 1 at the typography block.
review_gate: codex {verdict:pass}
budget: 45
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-LOOK2-THEME-TYPE brings the Compose typography in step.
---

# T2-LOOK2-TYPE-DOC

## Deliverable
One change to `context/DESIGN.md` and `docs/UI-UX-ELEMENTS.md`.
After it, every typography token names the family `sans-serif`. Display type is larger and tighter, labels are SemiBold, and the data style uses tabular figures.

## Why
Prototype v2 uses one font family. The condensed family on labels, the display style and the data style gave prototype v1 the look of a form.
The owner approves the look in T2-LOOK2-DIRECTION, which merges first.
Plan: `plans/field-ledger-look-2.md`.

## Facts read on 0655c60d (2026-12-11)
- The typography block of `context/DESIGN.md` is lines 63-129: 12 tokens. Three name `sans-serif-condensed`: `display-md`, `label-md` and `data-lg`.
- T2-LOOK2-DIRECTION adds 6 lines after this block and none inside it, so the block has the same text on this card's base.
- The Typography prose names the condensed family at base lines 1473 and 1477. `docs/UI-UX-ELEMENTS.md` names it at line 14.
- `title-lg` is 20px at weight 700 and `title-md` has weight 600. No title token changes.
- The block has no key for font features today. This card adds `fontFeatureSettings`, the name of the Compose `TextStyle` field that T2-LOOK2-THEME-TYPE sets. No tool of this repository reads the block.
- The base block (67 lines, CR removed) has SHA-256 `d72064f0d9bcfa4cd44ffe5296f7b3bb77c4bbbae083d43dfbc60dfa4c20b476`. With the changes below it has 68 lines and SHA-256 `81467ec81298a69c39bf6aef44e9ec4e225e0fe59aab07b257dc6e442365a0bb`.

## Replacement text
Typography block of `context/DESIGN.md`; a key that the table does not name keeps its value:

| Token | Key | Before | After |
|---|---|---|---|
| `display-md` | `fontFamily` | `sans-serif-condensed` | `sans-serif` |
| `display-md` | `fontSize` | `32px` | `34px` |
| `display-md` | `lineHeight` | `38px` | `40px` |
| `display-md` | `letterSpacing` | `-0.01em` | `-0.02em` |
| `headline-lg` | `letterSpacing` | `-0.01em` | `-0.02em` |
| `label-lg` | `fontWeight` | `700` | `600` |
| `label-lg` | `lineHeight` | `20px` | `22px` |
| `label-lg` | `letterSpacing` | `0.01em` | `0em` |
| `label-md` | `fontFamily` | `sans-serif-condensed` | `sans-serif` |
| `label-md` | `fontWeight` | `700` | `600` |
| `label-md` | `letterSpacing` | `0.04em` | `0.01em` |
| `data-lg` | `fontFamily` | `sans-serif-condensed` | `sans-serif` |
| `data-lg` | `letterSpacing` | `-0.01em` | `-0.02em` |
| `data-lg` | new last key | (none) | `fontFeatureSettings: tnum` |

The table has 14 rows: 13 changed lines and 1 new line.

Prose of `context/DESIGN.md`:

1. Typography, first paragraph (base line 1473).
   Before: Use Android system families only: `sans-serif` for readable prose and controls, and `sans-serif-condensed` for room labels, counts, timestamps, and evidence metadata. This avoids a bundled-font dependency while giving field data a compact, instrument-like voice.
   After: Use the Android system family `sans-serif` only, for prose, controls, room labels, counts, timestamps, and evidence metadata. Counts and dates that stand in a column use tabular figures. This avoids a bundled-font dependency.
2. Typography, the Labels bullet (base line 1477).
   Before: - **Labels:** buttons remain sentence case. Condensed labels use the declared tracking token; sentences never use all caps.
   After: - **Labels:** buttons remain sentence case. Labels use the declared tracking token; sentences never use all caps.

`docs/UI-UX-ELEMENTS.md`, line 14:

- Before: - 字体只使用 Android `sans-serif` / `sans-serif-condensed` 和已声明 typography token。
- After: - 字体只使用 Android `sans-serif` 和已声明 typography token。

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| `label-md` `fontFamily` back to `sans-serif-condensed` | `[DOD-FAIL] the typography block differs from the text registered in this card` |
| light `error` `#B3261E` to `#B3261F` | `[DOD-FAIL] the colors and dark-colors blocks differ from their registered text` |
| `display-md` `fontSize` `34px` to `32px` | `[DOD-FAIL] the typography block differs from the text registered in this card` |
| the Labels bullet says "Condensed labels" again | `[DOD-FAIL] DESIGN.md lacks - Labels use the declared tracking token` |
| UI-UX-ELEMENTS.md line 14 names `sans-serif-condensed` again | `[DOD-FAIL] UI-UX-ELEMENTS.md still has - condensed` |

All five gave these lines on a sketch of this card on 0655c60d (2026-12-11). The unchanged sketch exited 0. The DoD also exited 1 on the sketch of T2-LOOK2-DIRECTION alone.

## Size estimate
The sketch changes 33 lines: 16 added and 15 deleted in DESIGN.md, 1 added and 1 deleted in UI-UX-ELEMENTS.md.
The budget of 45 leaves 12 lines. The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] the typography block equals the registered text, one font family, colors unchanged`

## PR summary
### What
The typography tokens of `context/DESIGN.md` use the one family `sans-serif`. Display type is 34/40, labels are SemiBold, and the data style uses tabular figures.

### Why / Intent
Look 2 uses one font family. The condensed family made the pages read as a form.

### How / Behaviour
Five tokens change in the typography block, two prose paragraphs follow, and line 14 of `docs/UI-UX-ELEMENTS.md` drops the condensed family. Title weights and every color stay.

### System impact
Documents only. No code reads these files.

### Security
No secrets and no code.

### Tests and review
The DoD node check and five mutants. R3 reviews the candidate.

### Risk
Text in the regular family is wider than condensed text. DESIGN.md already requires each screen to reflow at 200% text.

### Ownership
The aidlc loop owns this card.

### Docs
The two documents are the change. T2-LOOK2-THEME-TYPE brings the Compose typography in step.

## Attempt evidence

### RED (A5)
On base `48b4bee8`, the DoD run from the worktree root exits 1 with this line:
`[DOD-FAIL] the typography block differs from the text registered in this card`

### Execution base
The base is `48b4bee8` (closure of T2-LOOK2-DIRECTION, PR 553). The typography block is still lines 63-129. The two prose targets are at lines 1479 and 1483 with the Before text of this card; the edits were applied by text.

### Guard sweep (A6)
Each row is one scratch copy of the candidate's two documents, outside the repository, with one mutant. The DoD ran in each copy.

| Mutant | Exit | Line |
|---|---|---|
| none (unchanged copy) | 0 | `[DOD-PASS] the typography block equals the registered text, one font family, colors unchanged` |
| `label-md` `fontFamily` back to `sans-serif-condensed` | 1 | `[DOD-FAIL] the typography block differs from the text registered in this card` |
| light `error` `#B3261E` to `#B3261F` | 1 | `[DOD-FAIL] the colors and dark-colors blocks differ from their registered text` |
| `display-md` `fontSize` `34px` to `32px` | 1 | `[DOD-FAIL] the typography block differs from the text registered in this card` |
| the Labels bullet says "Condensed labels" again | 1 | `[DOD-FAIL] DESIGN.md lacks - Labels use the declared tracking token` |
| UI-UX-ELEMENTS.md line 14 names `sans-serif-condensed` again | 1 | `[DOD-FAIL] UI-UX-ELEMENTS.md still has - condensed` |

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command`: SHA-256 of the typography block | exit 0, `[DOD-PASS]` |
| A2 | `dod_command`: four prose texts present, no `condensed` in either document | exit 0, `[DOD-PASS]` |
| A3 | `dod_command`: SHA-256 of the colors and dark-colors blocks | exit 0, `[DOD-PASS]` |
| A4 | Diff from base: 31 lines in DESIGN.md (16 added, 15 deleted) and 2 in UI-UX-ELEMENTS.md (1 added, 1 deleted), each from Replacement text | 33 lines, no other document line |
| A5 | RED above | exit 1 with the named line |
| A6 | Guard sweep table above | 5 mutants exit 1 with their lines; unchanged copy exits 0 |
