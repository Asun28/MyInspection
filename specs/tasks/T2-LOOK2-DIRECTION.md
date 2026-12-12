---
id: T2-LOOK2-DIRECTION
title: DESIGN.md states the look 2 depth and shape rules, with larger radii, three shadow levels and a press scale, on the owner's recorded approval
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - specs/tasks/T2-LOOK2-DIRECTION.md
plan_ref: plans/field-ledger-look-2.md
requirements:
  - R1. The run shall take the approval of the look from the owner's words in the session.
  - R2. The rounded block of context/DESIGN.md shall hold none 0px, sm 8px, md 16px, lg 24px, xl 28px and full 9999px.
  - R3. The front matter of context/DESIGN.md shall hold an elevation block with flat 0px, raised 4px, floating 12px and shadowColor {colors.on-surface}, and the key motion.pressScale with the value 0.97.
  - R4. The sections Elevation & Depth, Shapes and the Don't list of context/DESIGN.md shall hold the After text of the section Replacement text.
  - R5. Lines 17 and 18 of docs/UI-UX-ELEMENTS.md shall hold the After text of the section Replacement text.
  - R6. The colors and dark-colors blocks of context/DESIGN.md shall keep the bytes they have on base.
forbid:
  - An approval the owner did not give in the session; a missing approval stops the card
  - A change to a color value, a contrast pair, a touch target, a spacing token, a component block or the typography block
  - A change outside allow_paths; a finding against another file becomes a follow-up issue
non_goals:
  - "The typography change (T2-LOOK2-TYPE-DOC) and the Compose theme (T2-LOOK2-THEME-SHAPES)"
  - "Component forms such as a navigation bar that floats or a card cover; a revision of the plan covers them"
  - "A build gate that compares DESIGN.md with the Compose theme"
acceptance:
  - "A1 [R1] Attempt evidence quotes the owner's words that approve the look, with their time and the session id (reviewer-verified against the diff)."
  - "A2 [R2][R3][R6] The DoD finds the rounded block and the elevation block with the values of R2 and R3, finds pressScale 0.97 in the motion block, and finds the SHA-256 of the colors and dark-colors blocks equal to the value it names (dod)."
  - "A3 [R4][R5] The DoD finds each of its 12 rule texts in context/DESIGN.md and none of the 3 replaced phrases; in docs/UI-UX-ELEMENTS.md it finds 16dp, 24dp, 28dp, elevation.raised and elevation.floating, and no 12dp (dod)."
  - "A4 [R2][R3][R4][R5][R6] The diff from the card's execution base applies every replacement and insertion in Replacement text exactly. No other document line changes; this card file may also change (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] rounded is none: 0px|sm: 4px|md: 8px|lg: 12px|xl: 16px|full: 9999px, expected none: 0px|sm: 8px|md: 16px|lg: 24px|xl: 28px|full: 9999px; the exit code and the line are in Attempt evidence."
  - "A6 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const N=String.fromCharCode(10),Q=String.fromCharCode(34),B=String.fromCharCode(96);const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const d=rd('context/DESIGN.md'),u=rd('docs/UI-UX-ELEMENTS.md');const blk=k=>{const a=d.indexOf(N+k+':'+N);if(a<0)f('the front matter has no '+k+' block');const o=[];for(const l of d.slice(a+k.length+3).split(N)){if(l.slice(0,2)!=='  ')break;o.push(l.trim())}return o.join('|')};const eq=(k,w)=>{if(blk(k)!==w)f(k+' is '+blk(k)+', expected '+w)};eq('rounded','none: 0px|sm: 8px|md: 16px|lg: 24px|xl: 28px|full: 9999px');eq('elevation','flat: 0px|raised: 4px|floating: 12px|shadowColor: '+Q+'{colors.on-surface}'+Q);if(blk('motion').split('|').indexOf('pressScale: 0.97')<0)f('motion has no pressScale: 0.97');const a=d.indexOf(N+'colors:'+N),b=d.indexOf(N+'typography:'+N);if(a<0||b<0||cr.createHash('sha256').update(d.slice(a+1,b+1)).digest('hex')!=='3ae8101662ba794bb81066acabba0604744779fbf1f1969560b526bf6b40a792')f('the colors and dark-colors blocks differ from their registered text');const has=(t,s,n)=>{if(t.indexOf(s)<0)f(n+' lacks - '+s)},not=(t,s,n)=>{if(t.indexOf(s)>=0)f(n+' still has - '+s)};['a shadow is never the only separator','elevation.raised','elevation.floating','also differs in tone from the surface under it','The dark theme draws no shadow','including on dialogs and bottom sheets','motion.pressScale','Reduced-motion mode removes the scale','Do not animate cards upward',B+'16dp'+B+' for controls, '+B+'24dp'+B+' for cards, and '+B+'28dp'+B+' for large sheets','a card or a button is never a pill','glass effects, or decorative illustrations in the capture flow'].forEach(s=>has(d,s,'DESIGN.md'));['not floating-card shadows','sturdy and measured','soft floating shadows'].forEach(s=>not(d,s,'DESIGN.md'));['16dp','24dp','28dp','elevation.raised','elevation.floating'].forEach(s=>has(u,s,'UI-UX-ELEMENTS.md'));not(u,'12dp','UI-UX-ELEMENTS.md');console.log('[DOD-PASS] rounded 8/16/24/28, elevation 0/4/12, pressScale 0.97, depth and shape rules stated, colors unchanged')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the rounded block 0/8/16/24/28/9999, the elevation block 0/4/12 with shadowColor {colors.on-surface}, pressScale 0.97, the 12 rule texts, none of the 3 replaced phrases, the unchanged colors blocks by SHA-256, and the radii and elevation names in docs/UI-UX-ELEMENTS.md. On base it exits 1 at the rounded block.
review_gate: codex {verdict:pass}
budget: 40
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-LOOK2-THEME-SHAPES brings the Compose theme in step.
---

# T2-LOOK2-DIRECTION

## Deliverable
One change to `context/DESIGN.md` and `docs/UI-UX-ELEMENTS.md`.
After it, DESIGN.md holds larger corner radii, three shadow levels, a press scale, and the depth and shape rules of look 2.
The card records the owner's approval of the look before it changes a line.

## Why
The owner rejected prototype v1 in session on 2026-12-11: the pages read as a ported web form.
Prototype v2 answers that with larger radii, soft shadows in the light theme, one font family and a press scale.
DESIGN.md is normative and forbids two of these today: it names 8dp, 12dp and 16dp radii and forbids shadows on cards.
Earlier cards could not change the approved visual direction of DESIGN.md. This card changes it, so it needs the owner's approval.
Plan: `plans/field-ledger-look-2.md`.

## Owner approval (A1)
The session that runs this card shows the owner prototype v2: `_local/prototype/myinspection-v1-prototype.html` in the main checkout, with screenshots in `_local/prototype/shots/`.
It asks one question: does the owner approve this look for the app?
It records the owner's words, their time and the session id in Attempt evidence, then edits the documents.
Without the owner's words the card stops. A changed token value is an owner amendment of this card (`aidlc card amend`).

## Facts read on 0655c60d (2026-12-11)
- `context/DESIGN.md` has 1904 lines. Its front matter holds `rounded` at lines 130-136 and `motion` at lines 171-179. It has no `elevation` block.
- The prose: Elevation & Depth at lines 1515-1522, Shapes at lines 1524-1528, the Don't line on shadows at line 1891.
- Lines 1336-1337 already say that dark elevation is tonal and that shadows do not carry hierarchy in the dark theme. They stay. Line 1521 gives dialogs and bottom sheets standard Material 3 modal elevation; it stays, and the new dark bullet says what that means in the dark theme.
- 19 component blocks name a `rounded` key: 9 `md`, 6 `lg`, 1 `xl`, 2 `full`, 1 `none`. None names `sm`. They take the new values with no edit.
- `docs/UI-UX-ELEMENTS.md` has 140 lines; lines 17 and 18 hold the radii and the shadow rule, in Chinese.
- No script, workflow or test of this repository parses `context/DESIGN.md`. `FieldLedgerThemeContractTest` pins the code values and reads no document.
- The text from the line `colors:` up to the line `typography:` (58 lines, CR removed) has SHA-256 `3ae8101662ba794bb81066acabba0604744779fbf1f1969560b526bf6b40a792`.

## Replacement text
Front matter of `context/DESIGN.md`:

| Place | Before | After |
|---|---|---|
| `rounded` | `sm: 4px`, `md: 8px`, `lg: 12px`, `xl: 16px` | `sm: 8px`, `md: 16px`, `lg: 24px`, `xl: 28px` |
| after the `rounded` block | (none) | the `elevation` block below |
| `motion`, after `pressFeedbackMs: 100` | (none) | `pressScale: 0.97` |

```yaml
elevation:
  flat: 0px
  raised: 4px
  floating: 12px
  shadowColor: "{colors.on-surface}"
```

Prose of `context/DESIGN.md`; each After paragraph replaces its Before paragraph whole:

1. Elevation & Depth, first paragraph.
   Before: Use **tonal layers and rails**, not floating-card shadows, to express hierarchy. The app will often be used in bright conditions where subtle shadows disappear.
   After: Use **tone first, then a soft shadow** to express hierarchy. The app will often be used in bright conditions where subtle shadows disappear, so a shadow is never the only separator.
2. Elevation & Depth, two new bullets after the three-layer stack bullet (base line 1519):
   - In the light theme a grouped region or a card may add the `elevation.raised` shadow. A control that stays over scrolling content may add the `elevation.floating` shadow. Every surface with a shadow also differs in tone from the surface under it.
   - The dark theme draws no shadow, including on dialogs and bottom sheets. Standard modal elevation in the dark theme means the tonal level and scrim specified by the dark palette rules.
3. Elevation & Depth, the pressed-state bullet.
   Before: - Pressed state is a darker tonal container plus immediate haptic feedback where Android conventions allow it. Do not animate cards upward.
   After: - Pressed state is a darker tonal container, a scale to `motion.pressScale`, and immediate haptic feedback where Android conventions allow it. Reduced-motion mode removes the scale. Do not animate cards upward.
4. Shapes, first paragraph.
   Before: Shapes are **sturdy and measured**: `8dp` for controls, `12dp` for cards, and `16dp` only for large sheets. Avoid pill-shaped containers except compact tags such as privacy or source labels.
   After: Shapes are **soft and measured**: `16dp` for controls, `24dp` for cards, and `28dp` for large sheets. Pill-shaped containers are for compact tags such as privacy or source labels and for a bar that floats over content; a card or a button is never a pill.
5. The Don't list.
   Before: - Don't use gradients, glass effects, decorative illustrations, or soft floating shadows in the capture flow.
   After: - Don't use gradients, glass effects, or decorative illustrations in the capture flow.

`docs/UI-UX-ELEMENTS.md`, lines 17 and 18:

- Before 17: - 控件默认 8dp、卡片 12dp、大型 sheet 16dp 圆角；除标签和相机快门外不使用胶囊/圆形容器。
- After 17: - 控件默认 16dp、卡片 24dp、大型 sheet 28dp 圆角；胶囊形只用于标签和悬浮在内容之上的栏，相机快门保持圆形，卡片和按钮不用胶囊形。
- Before 18: - 普通页面靠 tonal surface、边线和 evidence rail 建立层级，不用悬浮卡片阴影。
- After 18: - 普通页面先靠 tonal surface、边线和 evidence rail 建立层级；浅色主题可再加 `elevation.raised` 或 `elevation.floating` 阴影，阴影不作唯一分隔，深色主题不画阴影。

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| `md: 16px` back to `md: 8px` | `[DOD-FAIL] rounded is none: 0px\|sm: 8px\|md: 8px\|lg: 24px\|xl: 28px\|full: 9999px, expected ...` |
| "The dark theme draws no shadow" to "draws a shadow" | `[DOD-FAIL] DESIGN.md lacks - The dark theme draws no shadow` |
| light `primary` `#0B5D52` to `#0B5D53` | `[DOD-FAIL] the colors and dark-colors blocks differ from their registered text` |
| `24dp` to `12dp` in UI-UX-ELEMENTS.md | `[DOD-FAIL] UI-UX-ELEMENTS.md lacks - 24dp` |
| `pressScale: 0.97` to `pressScale: 1` | `[DOD-FAIL] motion has no pressScale: 0.97` |
| the Don't line names soft floating shadows again | `[DOD-FAIL] DESIGN.md lacks - glass effects, or decorative illustrations in the capture flow` |
| the dark bullet loses ", including on dialogs and bottom sheets" | `[DOD-FAIL] DESIGN.md lacks - including on dialogs and bottom sheets` |

All seven gave these lines on a sketch of this card on 0655c60d (2026-12-11). The unchanged sketch exited 0.

## Size estimate
The sketch changes 28 lines: 16 added and 8 deleted in DESIGN.md, 2 added and 2 deleted in UI-UX-ELEMENTS.md.
The budget of 40 leaves 12 lines. The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] rounded 8/16/24/28, elevation 0/4/12, pressScale 0.97, depth and shape rules stated, colors unchanged`

## PR summary
### What
`context/DESIGN.md` takes larger corner radii, three shadow levels, a press scale, and new depth and shape rules. `docs/UI-UX-ELEMENTS.md` lines 17 and 18 follow.

### Why / Intent
The owner rejected a prototype that read as a ported web form and approved the look of prototype v2. DESIGN.md is normative and forbade its radii and shadows.

### How / Behaviour
Four `rounded` values change, an `elevation` block and `motion.pressScale` are new, and five prose places are replaced. Colors, contrast pairs, targets, spacing, components and typography do not change.

### System impact
Documents only. Every component block that names a `rounded` key takes the new value. No code reads these files.

### Security
No secrets and no code.

### Tests and review
The DoD node check and seven mutants. R3 reviews the candidate.

### Risk
A shadow fades in bright light. The rules keep tone as the first separator, and the dark theme draws no shadow.

### Ownership
The aidlc loop owns this card. The repository owner approves the look.

### Docs
The two documents are the change. T2-LOOK2-THEME-SHAPES brings the Compose theme in step.

## Attempt evidence

### Owner approval (A1), recorded before any document edit
- Session: aidlc-2d (Claude Code transcript b47864d3-8c29-4311-8002-f2bc0042b98a).
- The question that session asked the owner. The line before the last: "Reply `go A` to accept solution A with the four recommendations above, or name what to change." Last line: "Is the look itself approved? `T2-LOOK2-DIRECTION` still waits for those words."
- The owner's whole answer, 2026-12-12 about 05:00Z (18:00 NZDT), two lines: "yes please" and "A B C".
- Relayed to the orchestrator session aidlc-7a by aidlc-2d by cross-session message on 2026-12-12. The orchestrator's Codex agreement (gpt-6-astra, AGREE) judged that "yes please" answers the look-approval question just before it; R1/A1 need approval, not the word "look".
- The prototype is now v3 at D:/Projects/MyInspection/_local/prototype/myinspection-v1-prototype.html (gitignored), screenshots in _local/prototype/shots/v3/. Its look tokens are those of v2. Codex noted the prototype CSS also has other scales and composite shadows; that is not a changed card token. Do not change any token value: the card's values are binding.
- This run (orchestrator lane, AIDLC_SESSION 1ab77b90-9c74-4ac4-bff6-da7f3917abe1, goal g-20261212052234-8dbfde) changes no token value of the card.

### RED (A5)
On base `45134bdf`, the DoD run from the worktree root exits 1 with this line:
`[DOD-FAIL] rounded is none: 0px|sm: 4px|md: 8px|lg: 12px|xl: 16px|full: 9999px, expected none: 0px|sm: 8px|md: 16px|lg: 24px|xl: 28px|full: 9999px`

### Guard sweep (A6)
Each row is one scratch copy of the candidate's two documents, outside the repository, with one mutant. The DoD ran in each copy.

| Mutant | Exit | Line |
|---|---|---|
| none (unchanged copy) | 0 | `[DOD-PASS] rounded 8/16/24/28, elevation 0/4/12, pressScale 0.97, depth and shape rules stated, colors unchanged` |
| `md: 16px` back to `md: 8px` | 1 | `[DOD-FAIL] rounded is none: 0px\|sm: 8px\|md: 8px\|lg: 24px\|xl: 28px\|full: 9999px, expected none: 0px\|sm: 8px\|md: 16px\|lg: 24px\|xl: 28px\|full: 9999px` |
| "The dark theme draws no shadow" to "draws a shadow" | 1 | `[DOD-FAIL] DESIGN.md lacks - The dark theme draws no shadow` |
| light `primary` `#0B5D52` to `#0B5D53` | 1 | `[DOD-FAIL] the colors and dark-colors blocks differ from their registered text` |
| `24dp` to `12dp` in UI-UX-ELEMENTS.md | 1 | `[DOD-FAIL] UI-UX-ELEMENTS.md lacks - 24dp` |
| `pressScale: 0.97` to `pressScale: 1` | 1 | `[DOD-FAIL] motion has no pressScale: 0.97` |
| the Don't line names soft floating shadows again | 1 | `[DOD-FAIL] DESIGN.md lacks - glass effects, or decorative illustrations in the capture flow` |
| the dark bullet loses ", including on dialogs and bottom sheets" | 1 | `[DOD-FAIL] DESIGN.md lacks - including on dialogs and bottom sheets` |

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | Owner approval above: the owner's words "yes please" and "A B C", 2026-12-12 about 05:00Z, session aidlc-2d (transcript b47864d3-8c29-4311-8002-f2bc0042b98a), committed before the document edit | recorded |
| A2 | `dod_command`: rounded and elevation blocks, `pressScale: 0.97`, colors SHA-256 | exit 0, `[DOD-PASS]` |
| A3 | `dod_command`: 12 rule texts present, 3 replaced phrases absent, UI-UX-ELEMENTS.md names | exit 0, `[DOD-PASS]` |
| A4 | Diff from base: 24 lines in DESIGN.md (16 added, 8 deleted) and 4 in UI-UX-ELEMENTS.md (2 added, 2 deleted), each from Replacement text | 28 lines, no other document line |
| A5 | RED above | exit 1 with the named line |
| A6 | Guard sweep table above | 7 mutants exit 1 with their lines; unchanged copy exits 0 |
