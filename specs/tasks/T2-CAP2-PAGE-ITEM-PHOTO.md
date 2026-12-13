---
id: T2-CAP2-PAGE-ITEM-PHOTO
title: DESIGN.md puts a compact photo tile on every item card and makes the photo requirement follow the photo policy of the inspection
status: merged
depends_on: [T2-CAP2-RULINGS]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - specs/tasks/T2-CAP2-PAGE-ITEM-PHOTO.md
plan_ref: plans/capture-2.md
requirements:
  - R1. The item card contract of context/DESIGN.md shall show one photo tile of the item in every card state, compact in the title row or full in ATTENTION_EXPANDED.
  - R2. context/DESIGN.md shall make a photo tile required only where core reports a photo gap under the photo policy of the inspection, and optional in every other case.
  - R3. context/DESIGN.md shall offer Mark remaining items OK only under the photo policy ADVERSE_ONLY.
  - R4. context/DESIGN.md shall show the room photo, labelled Room photo, in the tile of an item whose photo is the room photo, with no item-photo requirement.
  - R5. context/DESIGN.md shall keep the state mark, the privacy state and the archived state on a compact tile, and its source and capture time in its accessible description and in MEDIA_PREVIEW.
  - R6. context/DESIGN.md shall open the camera from an editable empty tile for its evidence target, the room for a ROOM_PANORAMA item and otherwise the item, and MEDIA_PREVIEW from a filled tile.
  - R7. context/DESIGN.md shall offer no capture and no import on a READ_ONLY tile.
  - R8. The session shall record the owner's answer to each question of the section Owner approval before it changes a line of context/DESIGN.md.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - Any code, and any change to docs/UI-UX-ELEMENTS.md or docs/inspection-app-requirements.md
non_goals:
  - "The camera and the photo run (T2-CAP2-PAGE-PHOTO-RUN)"
  - "Compose code for the tile (wave 2b of plans/capture-2.md)"
acceptance:
  - "A1 [R8] Attempt evidence holds each question of the section Owner approval as asked, the owner's answer in the owner's words, its time and the session id, all recorded before the first document edit (reviewer-verified)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7] The diff from the card's execution base applies every block of Replacement text exactly. No other line of context/DESIGN.md changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R5][R6][R7] The DoD finds its 19 required texts and none of its 3 removed texts in context/DESIGN.md; the photo policy paragraph of DESIGN.md equal to the registered text by SHA-256 (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - variants: [FULL, COMPACT]; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint,N=C(10);const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(String.fromCharCode(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(String.fromCharCode(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['variants'+C(58)+' [FULL, COMPACT]','FULL / COMPACT','Every card state shows the photo of the item'+C(58)+' one compact '+B+'photo-evidence-tile'+B+' at the trailing edge of the title row, or the full photo tiles in '+B+'ATTENTION_EXPANDED'+B+'.','core reports a photo gap for each recorded, applicable item without a photo, also when it is rated '+B+'OK'+B,'Under '+B+'ADVERSE_ONLY'+B+', only an adverse item reports a photo gap.','A tile shows '+B+'EMPTY_REQUIRED'+B+' only where core reports a photo gap; every other empty tile shows '+B+'EMPTY_OPTIONAL'+B+'.','it never shows an item-photo requirement','A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in '+B+'MEDIA_PREVIEW'+B+'.','An editable empty tile opens the camera for its evidence target'+C(58)+' the room for a '+B+'ROOM_PANORAMA'+B+' item, otherwise the item.','A '+B+'READ_ONLY'+B+' tile offers no capture and no import.',B+'Mark remaining items OK'+B+' is offered only under '+B+'ADVERSE_ONLY'+B+'.','compact photo tile labelled optional','the tile opens the preview only','missing-evidence sentence while core reports a gap','the target accepts a photo','Complete the photo and note evidence that core reports as missing.','an item photo or a defect close-up is missing','Under '+B+'ADVERSE_ONLY'+B+', use '+B+'Mark {N} remaining items OK'+B,'A '+B+'FULL'+B+' tile shows source and capture time; a '+B+'COMPACT'+B+' tile keeps them in its accessible description and in '+B+'MEDIA_PREVIEW'+B+'.'],['target requires evidence','only for exceptions required by core','panorama, rate items']);sec('context/DESIGN.md','the photo policy paragraph of DESIGN.md','The photo policy of the inspection decides which photo tile is required.','','80f955583efbe66e1ee4a372085280281cbbb850e375599de78f07052f8762be');console.log('[DOD-PASS] photo tile on every item card, requirement by photo policy, no adverse-only fast path')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text and the registered section text in context/DESIGN.md. On base it exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 50
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-CAP2-PAGE-PHOTO-RUN continues the page contracts of wave 2a.
---

# T2-CAP2-PAGE-ITEM-PHOTO

## Deliverable
`context/DESIGN.md` shows the photo of an item on every item card.
The photo policy of the inspection decides whether that photo is required.
The card changes one document and no code.

## Why
The owner's point 1 of 2026-12-12 is U1 of `plans/capture-2.md`: every recorded, applicable item needs a photo, also when it is rated good.
`T2-CAP2-RULINGS` put the rule in the requirements file. `T2-CAP2-PHOTO-POLICY` put it in `:core` as `ItemPhotoPolicy`.
`context/DESIGN.md` still shows photo controls "only when relevant" and a fast path that adds photos "only for exceptions".
This card is the first of the five page-contract cards of wave 2a. No UI card can be written before the page contracts exist.

## Owner approval (A1)
The session that runs this card asks the owner the questions below before it edits a line.
It shows the owner prototype v3 (`_local/prototype/myinspection-v1-prototype.html` in the main checkout) and the section Replacement text.
It records each question as asked, the owner's answer in the owner's words, the time and the session id in Attempt evidence.
Without the owner's words the card stops. An answer given before this card was registered does not count.
An answer that changes a rule is an owner amendment of this card (`aidlc card amend`), recorded before the edit.

1. Do collapsed states show a compact title-row tile, while `ATTENTION_EXPANDED` shows full photo tiles?
2. Does tapping a filled tile open its preview, rather than immediately retake it as prototype v3 does?
3. Do the two status buttons stay `OK` and `Needs attention`?
4. Is `Mark {N} remaining items OK` offered only when the photo policy is `Issues only` (`ADVERSE_ONLY`)?

## Facts read on d61fc9bb (2026-12-13)
- `context/DESIGN.md` has 1,913 lines with LF line ends. Its front matter is lines 1 to 687; `components:` is lines 187 to 686.
- No test, script or workflow reads the file. Three comments in `ScheduleModels.kt` and one skill text name it.
- `ItemPhotoPolicy { ADVERSE_ONLY, EVERY_RATED_ITEM }` and `computeMissingPhotos` are in `capture/Completeness.kt` of `:core`.
- Under `EVERY_RATED_ITEM` a recorded item without a photo has a gap, unless it is rated `NOT_APPLICABLE` or its photo rule is `ROOM_PANORAMA`. An item that is not recorded never has a gap.
- The density table of the item card has six content states (`UNRATED`, `OK_COMPACT`, `ATTENTION_EXPANDED`, `ATTENTION_COMPACT`, `NOT_APPLICABLE`, `READ_ONLY`) plus a `SAVE_FAILED` row.
- Prototype v3 retakes a photo when its filled tile is tapped. `context/DESIGN.md` opens `MEDIA_PREVIEW` from a filled tile, and this card keeps that rule.
- The status control stays `OK` and `Needs attention`. Prototype v3 rates an item when its photo is saved. `T2-CAP2-PAGE-PHOTO-RUN` states the rating rule of a photo run.

## What the blocks state
- Every card state shows the photo of the item: one compact `photo-evidence-tile` in the title row, or the full tiles in `ATTENTION_EXPANDED`.
- `photo-evidence-tile` gains the variants `FULL` and `COMPACT`.
- A tile is `EMPTY_REQUIRED` only where core reports a photo gap. The UI does not compute the requirement. An item that is not rated reports no gap.
- An editable empty tile opens the camera for its evidence target: the room for a `ROOM_PANORAMA` item, otherwise the item. A filled tile opens `MEDIA_PREVIEW`.
- A compact tile keeps the state mark, the privacy state and the archived state. Source and capture time stay in its accessible description and in `MEDIA_PREVIEW`.
- An item whose photo is the room photo shows the room photo and no item-photo requirement.
- A `READ_ONLY` card keeps the tile. The tile opens the preview only and offers no capture and no import.
- `Mark remaining items OK` is offered only under `ADVERSE_ONLY`. The fast path no longer limits photos to exceptions.

## Replacement text
The fenced block below holds 19 edit blocks. Apply them in order.
- `[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
- `[after-line]` to `[insert]` is one full line that occurs exactly once. Put the lines from `[insert]` to `[end]` after it.
- A line number is that of the named file on d61fc9bb. A block without one follows an earlier block of this card.

```text
[edit 1] Primary inspection journey, step 3 (line 1126)
file: context/DESIGN.md
[before]
3. **Room capture:** select room, take required panorama, rate items, and add evidence.
[after]
3. **Room capture:** select room, take required panorama, photograph and rate items, and add evidence.
[end]

[edit 2] Routine fast path, steps 3 and 4 (line 1155)
file: context/DESIGN.md
[before]
3. Use `Mark {N} remaining items OK` for the still-unrated eligible items.
4. Complete photo/note evidence only for exceptions required by core.
[after]
3. Under `ADVERSE_ONLY`, use `Mark {N} remaining items OK` for the still-unrated eligible items.
4. Complete the photo and note evidence that core reports as missing.
[end]

[edit 3] Core screen composition contract, row INSPECTION_CAPTURE, main content (line 850)
file: context/DESIGN.md
[before]
Room panorama, safe bulk action, then the item stream
[after]
Room panorama, the safe bulk action under `ADVERSE_ONLY`, then the item stream
[end]

[edit 4] Core routes, row Take photo, guard (line 994)
file: context/DESIGN.md
[before]
Camera permission granted and target requires evidence
[after]
Camera permission granted and the target accepts a photo
[end]

[edit 5] Layout, bullet on item cards (line 1496)
file: context/DESIGN.md
[before]
name and current status first; note, phrase, photo, and history controls only when relevant.
[after]
name, current status and the compact photo tile first; note, phrase, full photo tiles, and history controls only when relevant.
[end]

[edit 6] Layout, core capture shape, title row of the first card (line 1508)
file: context/DESIGN.md
[before]
│ ▌Bench top                 │
[after]
│ ▌Bench top         [photo] │
[end]

[edit 7] Component contract schema, anatomy of the example (line 1592)
file: context/DESIGN.md
[before]
"anatomy": ["evidenceRail", "title", "history", "statusChoices", "evidenceActions"],
[after]
"anatomy": ["evidenceRail", "title", "photoTile", "history", "statusChoices", "evidenceActions"],
[end]

[edit 8] Front matter, component photo-evidence-tile (line 355)
file: context/DESIGN.md
[after-line]
    codeName: PhotoEvidenceTile
[insert]
    variants: [FULL, COMPACT]
[end]

[edit 9] Evidence and input component matrix, row inspection-item-card, anatomy (line 1662)
file: context/DESIGN.md
[before]
6dp rail, title, prior evidence, status choices, note/photo actions
[after]
6dp rail, title, compact photo tile, prior evidence, status choices, note/photo actions
[end]

[edit 10] Evidence and input component matrix, row photo-evidence-tile, variants and behaviour (line 1667)
file: context/DESIGN.md
[before]
| `EMPTY_OPTIONAL / EMPTY_REQUIRED / TEMPORARY / PRESENT / PRIVACY / ARCHIVED / FAILED` | Required empty names reason;
[after]
| `FULL / COMPACT`; `EMPTY_OPTIONAL / EMPTY_REQUIRED / TEMPORARY / PRESENT / PRIVACY / ARCHIVED / FAILED` | `COMPACT` shows the image or placeholder, its state mark and one action, and the card states the reason; Required empty names reason;
[end]

[edit 11] Inspection item card, first paragraph (line 1790)
file: context/DESIGN.md
[before]
and two equal-width primary choices: `OK` and `Needs attention`. `Needs attention` reveals
[after]
and two equal-width primary choices: `OK` and `Needs attention`. Every card state shows the photo of the item: one compact `photo-evidence-tile` at the trailing edge of the title row, or the full photo tiles in `ATTENTION_EXPANDED`. `Needs attention` reveals
[end]

[edit 12] Card density and interaction contract, row UNRATED (line 1802)
file: context/DESIGN.md
[before]
| `UNRATED` | Rail, item title, optional prior-status summary,
[after]
| `UNRATED` | Rail, item title, compact photo tile, optional prior-status summary,
[end]

[edit 13] Card density and interaction contract, row OK_COMPACT (line 1803)
file: context/DESIGN.md
[before]
| `OK_COMPACT` | Check, `OK`, retained photo/note counts, `Change` |
[after]
| `OK_COMPACT` | Check, `OK`, compact photo tile, missing-evidence sentence while core reports a gap, retained photo/note counts, `Change` |
[end]

[edit 14] Card density and interaction contract, row ATTENTION_COMPACT (line 1805)
file: context/DESIGN.md
[before]
| `ATTENTION_COMPACT` | Attention label, detailed status, missing/complete evidence sentence, `Review` |
[after]
| `ATTENTION_COMPACT` | Attention label, detailed status, compact photo tile, missing/complete evidence sentence, `Review` |
[end]

[edit 15] Card density and interaction contract, row NOT_APPLICABLE (line 1806)
file: context/DESIGN.md
[before]
| `NOT_APPLICABLE` | Dash, explicit label, `Change` |
[after]
| `NOT_APPLICABLE` | Dash, explicit label, compact photo tile labelled optional, `Change` |
[end]

[edit 16] Card density and interaction contract, row READ_ONLY (line 1808)
file: context/DESIGN.md
[before]
| `READ_ONLY` | Sealed status/evidence summary and finalized timestamp | Editing affordances are removed rather than rendered as dead controls;
[after]
| `READ_ONLY` | Sealed status/evidence summary, compact photo tile and finalized timestamp | Editing affordances are removed rather than rendered as dead controls; the tile opens the preview only;
[end]

[edit 17] Inspection item card, new paragraph after the status-change paragraph (line 1810)
file: context/DESIGN.md
[after-line]
Status changes follow a preservation rule: changing `Needs attention` to `OK` or `Not applicable` never deletes evidence; changing to an adverse status immediately recomputes and states the newly required photo/note. `Mark remaining items OK` names the exact count, affects only eligible unrated items in the current room, requires confirmation, and offers Undo. It never overwrites an existing status or a suppressed property item.
[insert]

The photo policy of the inspection decides which photo tile is required. Under `EVERY_RATED_ITEM`, the default policy, core reports a photo gap for each recorded, applicable item without a photo, also when it is rated `OK`; the tile then shows `EMPTY_REQUIRED` and the missing-evidence sentence of the card reads `Photo needed`. Under `ADVERSE_ONLY`, only an adverse item reports a photo gap. An item that is not rated reports no gap under either policy. A tile shows `EMPTY_REQUIRED` only where core reports a photo gap; every other empty tile shows `EMPTY_OPTIONAL`. An item whose photo is the room photo shows that photo in its tile, labelled `Room photo`, or the missing room photo; it never shows an item-photo requirement. A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in `MEDIA_PREVIEW`. An editable empty tile opens the camera for its evidence target: the room for a `ROOM_PANORAMA` item, otherwise the item. A filled tile opens `MEDIA_PREVIEW`. A `READ_ONLY` tile offers no capture and no import. `Mark remaining items OK` is offered only under `ADVERSE_ONLY`.
[end]

[edit 18] Photos and camera, first paragraph, source and time (line 1830)
file: context/DESIGN.md
[before]
Photo slots use a 4:3 thumbnail, source label (`Camera` or `Imported`), capture time, and privacy state.
[after]
Photo slots use a 4:3 thumbnail, source label (`Camera` or `Imported`), capture time, and privacy state. A `FULL` tile shows source and capture time; a `COMPACT` tile keeps them in its accessible description and in `MEDIA_PREVIEW`.
[end]

[edit 19] Photos and camera, first paragraph (line 1830)
file: context/DESIGN.md
[before]
whether a room panorama or defect close-up is missing.
[after]
whether a room panorama, an item photo or a defect close-up is missing.
[end]
```

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate document. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| `variants: [FULL, COMPACT]` to `variants: [FULL]` in the front matter | `[DOD-FAIL] DESIGN.md lacks - variants: [FULL, COMPACT]` |
| "Every card state shows" to "Some card states show" | `` [DOD-FAIL] DESIGN.md lacks - Every card state shows the photo of the item: one compact `photo-evidence-tile` at the trailing edge of the title row, or the full photo tiles in `ATTENTION_EXPANDED`. `` |
| the `EVERY_RATED_ITEM` gap rule loses "also when it is rated `OK`" | `` [DOD-FAIL] DESIGN.md lacks - core reports a photo gap for each recorded, applicable item without a photo, also when it is rated `OK` `` |
| the required tile no longer depends on a gap that core reports | `` [DOD-FAIL] DESIGN.md lacks - A tile shows `EMPTY_REQUIRED` only where core reports a photo gap; every other empty tile shows `EMPTY_OPTIONAL`. `` |
| "it never shows an item-photo requirement" to "it shows an item-photo requirement" | `[DOD-FAIL] DESIGN.md lacks - it never shows an item-photo requirement` |
| the compact tile loses the state mark | `` [DOD-FAIL] DESIGN.md lacks - A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in `MEDIA_PREVIEW`. `` |
| the compact tile loses the privacy state | `` [DOD-FAIL] DESIGN.md lacks - A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in `MEDIA_PREVIEW`. `` |
| the compact tile loses the archived state | `` [DOD-FAIL] DESIGN.md lacks - A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in `MEDIA_PREVIEW`. `` |
| the compact tile loses source and capture time | `` [DOD-FAIL] DESIGN.md lacks - A compact tile keeps the state mark, the privacy state and the archived state of the full tile; source and capture time stay in its accessible description and in `MEDIA_PREVIEW`. `` |
| an empty tile of a `ROOM_PANORAMA` item opens the camera for the item | `` [DOD-FAIL] DESIGN.md lacks - An editable empty tile opens the camera for its evidence target: the room for a `ROOM_PANORAMA` item, otherwise the item. `` |
| `Mark remaining items OK` offered under `EVERY_RATED_ITEM` | `` [DOD-FAIL] DESIGN.md lacks - `Mark remaining items OK` is offered only under `ADVERSE_ONLY`. `` |
| the `READ_ONLY` row loses "the tile opens the preview only" | `[DOD-FAIL] DESIGN.md lacks - the tile opens the preview only` |
| another word of the photo policy paragraph: `Room photo` to `Room` | `[DOD-FAIL] the photo policy paragraph of DESIGN.md differs from its registered text` |
| a required sentence of `context/DESIGN.md` put inside an HTML comment: "A READ_ONLY tile offers no capture and no import." | `` [DOD-FAIL] DESIGN.md lacks - A `READ_ONLY` tile offers no capture and no import. `` |
| a line with "target requires evidence" added | `[DOD-FAIL] DESIGN.md still holds - target requires evidence` |
| a line with "only for exceptions required by core" added | `[DOD-FAIL] DESIGN.md still holds - only for exceptions required by core` |

All 16 gave these lines on a sketch of this card on d61fc9bb (2026-12-13). The unchanged sketch exited 0.
The trial also read the blocks back from this card file and applied them to the document of d61fc9bb. The result equals the sketch byte for byte.

## Size estimate
A complete sketch on d61fc9bb changes 37 lines: 37 in `context/DESIGN.md` (20 added, 17 deleted).
The budget of 50 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] photo tile on every item card, requirement by photo policy, no adverse-only fast path`
- A required text and a dated statement count only outside an HTML comment. The check reads `<!--` as the start of a comment wherever it stands, also inside a code span or a code fence, up to the next `-->`. On d61fc9bb no document of this card holds `<!--`.
- The DoD also compares the photo policy paragraph of DESIGN.md with its registered text by SHA-256 (`80f955583efbe66e1ee4a372085280281cbbb850e375599de78f07052f8762be`). The text is the lines of `context/DESIGN.md` from the line that starts with `The photo policy of the inspection decides which photo tile is required.` alone, with LF line ends.

## Attempt evidence

### A1 owner approval (recorded before the first edit of context/DESIGN.md)
Session: 462b5ede-134c-4cb5-9979-2899f1eac675. Time of the answers: 2026-12-13T10:11:29Z.
Before asking, the session pointed the owner to prototype v3 (`_local/prototype/myinspection-v1-prototype.html`) and to the section Replacement text.
Source record: `_local/lanes/T2-CAP2-PAGE-ITEM-PHOTO/owner-answers-A1.md` in the main checkout (gitignored).

| # | Question as asked | Owner's answer (owner's words) |
|---|---|---|
| 1 | "do collapsed item states show a compact title-row photo tile, while ATTENTION_EXPANDED shows full photo tiles?" | "Yes, as drafted" |
| 2 | "does tapping a filled photo tile open its preview, rather than immediately retaking it (prototype v3 retakes on tap)?" | "Yes, open preview" |
| 3 | "do the two item status buttons stay `OK` and `Needs attention`?" | "Yes, keep both" |
| 4 | "is `Mark {N} remaining items OK` offered only when the inspection's photo policy is `Issues only` (ADVERSE_ONLY)?" | "Yes, ADVERSE_ONLY only" |

No answer changes a rule of the card, so no amendment is needed.

### Execution base and RED
Execution base: ac2e05e5 (origin/master). The A1 record commit is 9c2f4b6f and changes only this card file.
RED (A4): the DoD on the base document exits 1 with `[DOD-FAIL] DESIGN.md lacks - variants: [FULL, COMPACT]`.

### Acceptance table
| Item | Proof | Result |
|---|---|---|
| A1 | Section A1 owner approval above, committed in 9c2f4b6f before the DESIGN.md edit | Recorded |
| A2 | A script applied the 19 blocks read from this card; each [before] or [after-line] text occurred exactly once. `git diff ac2e05e5 -- context/DESIGN.md`: 20 added, 17 deleted, as the sketch | Applied, 37 lines |
| A3 | `dod_command` on the candidate | exit 0, `[DOD-PASS] photo tile on every item card, requirement by photo policy, no adverse-only fast path` |
| A4 | `dod_command` on the base document | exit 1, `[DOD-FAIL] DESIGN.md lacks - variants: [FULL, COMPACT]` |
| A5 | Mutant table below, one copy each outside the repository | 16 of 16 exit 1 with the named line; unchanged copy exits 0 |

### Guard sweep (A5)
Each copy is the candidate `context/DESIGN.md` with one change, in a scratch directory outside the repository.

| Mutant | Exit | Line |
|---|---|---|
| unchanged copy | 0 | `[DOD-PASS] ...` |
| 1 `variants: [FULL]` | 1 | `[DOD-FAIL] DESIGN.md lacks - variants: [FULL, COMPACT]` |
| 2 "Some card states show" | 1 | lacks - Every card state shows the photo of the item ... |
| 3 no "also when it is rated `OK`" | 1 | lacks - core reports a photo gap ... also when it is rated `OK` |
| 4 required tile by adverse item | 1 | lacks - A tile shows `EMPTY_REQUIRED` only where core reports a photo gap ... |
| 5 "it shows an item-photo requirement" | 1 | lacks - it never shows an item-photo requirement |
| 6 to 9 compact tile loses state mark, privacy state, archived state, source and capture time | 1 each | lacks - A compact tile keeps the state mark ... |
| 10 `ROOM_PANORAMA` camera for the item | 1 | lacks - An editable empty tile opens the camera for its evidence target ... |
| 11 fast path under `EVERY_RATED_ITEM` | 1 | lacks - `Mark remaining items OK` is offered only under `ADVERSE_ONLY`. |
| 12 `READ_ONLY` row loses "the tile opens the preview only" | 1 | lacks - the tile opens the preview only |
| 13 `Room photo` to `Room` | 1 | the photo policy paragraph of DESIGN.md differs from its registered text |
| 14 READ_ONLY sentence in an HTML comment | 1 | lacks - A `READ_ONLY` tile offers no capture and no import. |
| 15 line "target requires evidence" added | 1 | still holds - target requires evidence |
| 16 line "only for exceptions required by core" added | 1 | still holds - only for exceptions required by core |

## PR summary
### What
`context/DESIGN.md` shows one photo tile on every item card. The photo policy of the inspection decides if the photo is required.

### Why / Intent
The owner wants a photo of every recorded item, also when it is rated OK. This is U1 of `plans/capture-2.md`.

### How / Behaviour
The card applies 19 fixed text blocks to the design contract. A tile is required only where core reports a photo gap. The fast path `Mark remaining items OK` is offered only under `ADVERSE_ONLY`.

### System impact
One document changes. No code, screen or data changes.

### Security
No security impact. The text keeps the privacy state on the compact tile.

### Tests and review
The DoD finds 19 required texts and no removed text, and checks one paragraph by SHA-256. It failed on the base and passes on the candidate. Sixteen mutants each made it fail with the expected line.

### Risk
Low. The design contract names core operations that wave 3 supplies later.

### Ownership
The owner answered the four questions of the card on 2026-12-13. No answer changed a rule.

### Docs
`context/DESIGN.md` is the only document. The next page-contract card is T2-CAP2-PAGE-PHOTO-RUN.
