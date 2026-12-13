---
id: T2-CAP2-PAGE-COMPARE
title: DESIGN.md defines compare mode with one toggle, date chips for one or two earlier inspections, and panes inside the item card and the camera
status: merged
depends_on: [T2-CAP2-PAGE-PHOTO-RUN]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - docs/inspection-app-requirements.md
  - specs/tasks/T2-CAP2-PAGE-COMPARE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall place one Compare toggle in the capture top app bar and on the camera, shown only while core lists an earlier inspection.
  - R2. context/DESIGN.md shall define a compare bar with one date chip for each earlier inspection, one or two of them selected, and the layout choice Side by side or Stacked.
  - R3. context/DESIGN.md shall define the component compare-panes inside the item card and beside the camera preview, and add no Compare page.
  - R4. context/DESIGN.md shall state that core lists the earlier inspections as the finalized inspections of the same property that are scheduled before the current inspection.
  - R5. context/DESIGN.md shall state that core pairs a room by room key and instance number and an item also by its stable ID, and that the UI never pairs by name or position.
  - R6. context/DESIGN.md shall give each earlier pane its full absolute date, a relation label that core names, and exactly one of five stated outcomes.
  - R7. context/DESIGN.md shall state the first selection with and without a listed baseline, the restore rule, and that compare state never changes a saved status, note or photo.
  - R8. context/DESIGN.md shall state that the ghost overlay uses only the ready photo of the first-selected inspection, and clears with a stated reason when that photo is absent.
  - R9. context/DESIGN.md shall state that, while compare mode is on, every content state of the item card uses compare-panes, whose new pane keeps the evidence actions of that state.
  - R10. context/DESIGN.md shall name the glyph of the Compare toggle and define the comparison-date chips as a bounded selection of one or two in the filter-chip-group row.
  - R11. docs/UI-UX-ELEMENTS.md shall list compare-panes in its catalogue and in the page rows INSPECTION_CAPTURE and CAMERA_CAPTURE.
  - R12. docs/inspection-app-requirements.md shall mark the limit of one or two earlier inspections as confirmed by the owner, with the date of the answer, in sections 6 and 12.
  - R13. The session shall record the owner's answer to each question of the section Owner approval before it changes a line of a document.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - Any automatic comparison, alignment or change mark; stages B and C of plans/capture-2.md own them
  - Any code
non_goals:
  - "The core queries that the contract names (wave 3 of plans/capture-2.md, as a rewrite of T3-HISTORY-COMPARE)"
  - "Compose code for the toggle, the bar and the panes (wave 2b of plans/capture-2.md)"
  - "The stored defaults Start with compare and Layout (T2-CAP2-PAGE-DEFAULTS)"
acceptance:
  - "A1 [R13] Attempt evidence holds each question of the section Owner approval as asked, the owner's answer in the owner's words, its time and the session id, all recorded before the first document edit (reviewer-verified)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10][R11][R12] The diff from the card's execution base applies every block of Replacement text exactly, with the date of the owner's answer in place of each {date}. No other document line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10][R11][R12] The DoD finds its 27 required texts and none of its 3 removed texts in context/DESIGN.md; its 3 required texts in docs/UI-UX-ELEMENTS.md; its 1 required text and none of its 2 removed texts in docs/inspection-app-requirements.md; the Compare mode section of DESIGN.md equal to the registered text by SHA-256; and its 2 dated statements in docs/inspection-app-requirements.md, all with one answer date (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - compare-panes:; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
  - "A6 [R12] The DoD requires active owner-confirmation statements in sections 6 and 12 with matching YYYY-MM-DD dates. Removing, relocating or commenting out either statement, or adding a conflicting dated duplicate, fails. Each confirmation date must be a complete ten-character YYYY-MM-DD token. An extra digit adjoining the date fails. An adjoining Unicode decimal digit, Unicode letter or ASCII hyphen invalidates the date token. The section 12 statement must be a complete line. A date that is no calendar date, or that is before 2026-12-12, fails (dod)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint,N=C(10);const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(String.fromCharCode(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(String.fromCharCode(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['compare-panes'+C(58),'codeName'+C(58)+' ComparePanes','variants'+C(58)+' [SIDE_BY_SIDE, STACKED]','COMPARE_BAR','EARLIER_PANES',C(35)+'## Compare mode','the app marks no difference and aligns no photo','Core lists them'+C(58)+' the finalized inspections of the same property that are scheduled before the current inspection.','The UI never builds this list from the '+B+'Past inspections'+B+' of the property hub.','One or two chips are selected. A third selection clears the chip that was selected first; the last selected chip cannot be cleared.','An Exit inspection starts on the baseline that core names, when that baseline is in the list.','An Exit inspection without such a baseline also starts on the newest one, and the bar then reads '+B+'No baseline for this tenancy'+B+'.','For a room-photo target, core pairs rooms by room key and instance number and returns the room photo of the selected inspection.','For an item target, core also matches the item stable ID and names one photo for each pane','The UI never pairs by name or position and never invents an item association.','An earlier pane states exactly one of'+C(58)+' the photo; '+B+'No matching item'+B+' or '+B+'No matching room'+B+'; '+B+'No earlier photo for this item'+B+' or '+B+'No earlier photo for this room'+B+'; archived; failed to load.','It reads '+B+'Previous'+B+' or '+B+'Baseline'+B+' only where core names that relation, and '+B+'Earlier'+B+' otherwise.','the ghost overlay uses only the ready photo that the first-selected inspection has for the current target','When that pane has no ready photo, the overlay clears and states the reason; it never takes the photo of another inspection.','A restored selection keeps only the inspections that core still lists; when none of them remains and the list is not empty, the first-selection rule applies again.','When core lists none, the mode turns off and the stored default stays.','Compare state never changes a saved status, note or photo.','they are not a second navigation pane','FLASH / OVERLAY / COMPARE / CLOSE / IMPORT','While compare mode is on, every content state uses '+B+'compare-panes'+B+' under the title; its new pane takes the place of the ordinary photo tile and keeps the evidence actions of that state.','the comparison-date chips are a bounded selection of one or two, where a third selection clears the first-selected chip and the last selection cannot be cleared','Both use the Material Symbols '+B+'compare'+B+' glyph.'],['| Current room | Overflow only |','| Flash only during preview |','exposes Back plus one overflow menu']);ck('docs/UI-UX-ELEMENTS.md','UI-UX-ELEMENTS.md',[B+'history-evidence-strip'+B+C(12289)+B+'compare-panes'+B+C(12289)+B+'review-gap-row'+B,B+'history-evidence-strip'+B+', '+B+'compare-panes'+B+', '+B+'filter-chip-group'+B+', '+B+'segmented-control'+B+', '+B+'phrase-sheet'+B,B+'camera-overlay-control'+B+', '+B+'compare-panes'+B+', '+B+'privacy-action'+B],[]);ck('docs/inspection-app-requirements.md','the requirements file',['T2-CAP2-PAGE-COMPARE'],['{date}',C(27425)+C(25968)+C(26159)+C(24314)+C(35758)+C(32454)+C(33410)]);sec('context/DESIGN.md','the Compare mode section of DESIGN.md',C(35)+'## Compare mode',C(35)+'## Product language contract','331d01e92d0c029d2b6b2559228b2954b70ffd129f0b23475c5093f835c6dba8');const z=(a,b)=>a-b*Math.floor(a/b);const isD=d=>{if(d.length===10){}else return false;if([...d].every((c,k)=>(k===4?true:k===7)?c==='-':(c>='0'?c<='9':false))){}else return false;if(d<'2026-12-12')return false;const y=+d.slice(0,4),m=+d.slice(5,7),a=+d.slice(8,10);if(m<1)return false;if(m>12)return false;const p=z(y,4)===0?(z(y,100)===0?z(y,400)===0:true):false;const q=[31,p?29:28,31,30,31,30,31,31,30,31,30,31][m-1];return a>=1?a<=q:false};const tr=new RegExp('['+C(92)+'p{Nd}'+C(92)+'p{L}-]','u');const tk=x=>x===''?false:tr.test(x);const bf=(t,s)=>{if(s<1)return '';const a=t.charCodeAt(s-1);if(a>=56320){if(a<=57343){if(s>=2){const b=t.codePointAt(s-2);if(b>65535)return C(b)}}}return t[s-1]};const af=(t,e)=>e<t.length?C(t.codePointAt(e)):'';const ln=(t,a,e)=>{if(a>0){if(t[a-1]===N){}else return false}if(e<t.length){if(t[e]===N){}else return false}return true};const occ=(t,u,v,o)=>{const k=u.length?u:v,r=[];let i=t.indexOf(k);while(i>=0){const s=u.length?i+u.length:i-10;const c=s>=0?t.slice(s,s+10):'';if(isD(c)){if(t.slice(s-u.length,s+10+v.length)===u+c+v){if(tk(bf(t,s))){}else if(tk(af(t,s+10))){}else if(o?ln(t,s-u.length,s+10+v.length):true)r.push([s-u.length,c])}}i=t.indexOf(k,i+1)}return r};const dt=(p,n,L)=>{const t=act(rd(p));let d0='';L.forEach(a=>{const u=a[0],v=a[1],h=a[2],g=a[3],w=u+'YYYY-MM-DD'+v,k=u.length?u:v,r=occ(t,u,v,a[4]);if(r.length===0)f(n+' lacks - '+w);if(t.split(k).length>2)f(n+' holds more than once - '+w);if(t.split(N+h).length===2){}else f(n+' holds no single heading of '+g);const s0=t.indexOf(N+h),e=t.indexOf(N+C(35)+C(35)+C(32),s0+1),s1=e<0?t.length:e;if(r[0][0]<s0)f(n+' holds outside '+g+' - '+w);if(r[0][0]>=s1)f(n+' holds outside '+g+' - '+w);const d=r[0][1];if(d0==='')d0=d;else if(d===d0){}else f(n+' holds two answer dates - '+d0+' and '+d)})};dt('docs/inspection-app-requirements.md','the requirements file',[[C(21462)+C(26089)+C(21069)+C(19968)+C(27425)+C(25110)+C(20004)+C(27425)+C(24033)+C(26816)+C(65288)+C(19994)+C(20027)+C(30830)+C(35748)+C(65292),C(65289),C(35)+'# 6. ','section 6',0],['',' '+C(19994)+C(20027)+C(30830)+C(35748)+C(65288)+C(21345)+' T2-CAP2-PAGE-COMPARE'+C(65289)+C(65306)+C(23545)+C(27604)+C(27169)+C(24335)+C(21462)+C(26089)+C(21069)+C(19968)+C(27425)+C(25110)+C(20004)+C(27425)+C(24033)+C(26816)+C(12290),C(35)+'# 12. ','section 12',1]]);console.log('[DOD-PASS] compare toggle, bar, panes, pairing, overlay and state rules present; requirements file marks the earlier-inspection count confirmed')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text, the registered section text and the dated owner-confirmation statements in context/DESIGN.md, docs/UI-UX-ELEMENTS.md and docs/inspection-app-requirements.md. On base it exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 80
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-CAP2-PAGE-DRAFT continues the page contracts of wave 2a.
---

# T2-CAP2-PAGE-COMPARE

## Deliverable
`context/DESIGN.md` defines compare mode: one toggle, a bar with date chips and a layout choice, and panes inside each item card and beside the camera preview.
`docs/UI-UX-ELEMENTS.md` lists the new component. The requirements file marks the limit of one or two earlier inspections as confirmed.
The card changes three documents and no code.

## Why
The owner's points 3 and 4 of 2026-12-12 are U3 of `plans/capture-2.md`: a compare mode with one switch, old photos left and right or top and bottom.
`T2-CAP2-RULINGS` put the scope in section 6 of the requirements file and marked "one or two earlier inspections" as not confirmed.
`context/DESIGN.md` has a history strip and a ghost overlay. It has no compare switch, no panes and no rule for pairing.
Compare stays manual in stage A. The app marks no difference and aligns no photo.

## Owner approval (A1)
The session that runs this card asks the owner the questions below before it edits a line.
It shows the owner prototype v3 (`_local/prototype/myinspection-v1-prototype.html` in the main checkout) and the section Replacement text.
It records each question as asked, the owner's answer in the owner's words, the time and the session id in Attempt evidence.
Without the owner's words the card stops. An answer given before this card was registered does not count.
An answer that changes a rule is an owner amendment of this card (`aidlc card amend`), recorded before the edit.

1. Is there one `Compare` toggle, in the capture top bar and on the camera?
2. Does compare show one or two earlier inspections, chosen with date chips, where a third choice clears the first one?
3. Is the layout choice `Side by side` or `Stacked`?
4. Do the panes sit inside each item card and beside the camera preview, with no separate Compare screen?
5. Does an Exit inspection start on its baseline, and every other inspection on the newest earlier one?
6. May comparison include earlier finalized inspections of another type or tenancy, including for Ingoing, with the toggle hidden only when no eligible inspection exists? Prototype v3 turns the switch off for Ingoing.
7. Does the overlay follow the first-selected inspection and become unavailable when that target has no usable photo?

## Facts read on d61fc9bb (2026-12-13)
- The requirements file, section 6, line 166, marks the count of earlier inspections as a proposed detail. Section 12, line 318, lists it as not confirmed.
- `context/DESIGN.md` line 1499 keeps Compact and Medium widths in a single pane. Compare panes are photo regions of one card, so the rule stays.
- The components `filter-chip-group` and `segmented-control` exist. The compare bar uses them; `compare-panes` is the one new component.
- The `filter-chip-group` row allows multi-select only for independent filters. This card adds the bounded selection of the comparison-date chips to that row.
- Toolbar rule 5 allows two trailing icons in a bar. The capture bar then holds the `Compare` toggle and the overflow menu.
- The symbol-only chrome rules need a declared glyph, an authored accessible name, a tooltip and an announced state. The Switch bullet states all four.
- `PastInspections.finalizedFor(propertyId)` lists the finalized inspections of a property. It does not filter by the date of the current inspection.
- `InspectionRepository.kt` lines 343 and 352 pair a current item with its baseline item by room key, instance number and stable ID, for the wear-or-damage answer.
- No operation returns that pair, with its photos, for a chosen earlier inspection.
- Prototype v3 shows the switch, date chips for one or two inspections, and the layouts `Side by side` and `Stacked`.

## What the blocks state
- **Toggle.** One `Compare` toggle in the capture top app bar and on the camera, shown only while core lists an earlier inspection. Both places use the Material Symbols `compare` glyph.
- **Earlier inspections.** Core lists the finalized inspections of the same property that are scheduled before the current one. The list is not limited to one type or one tenancy.
- **Bar.** Date chips, one or two selected, and the layout choice. A third selection clears the first-selected chip, and the last selected chip cannot be cleared.
- **First selection.** An Exit inspection starts on its baseline when the list holds it. Every other case starts on the newest earlier inspection.
- **Panes.** While compare mode is on, every content state of the item card uses `compare-panes` under the title. Its new pane keeps the evidence actions of that state.
- **Pairing.** Core pairs a room by room key and instance number, and an item also by its stable ID. The UI never pairs and never invents an item association.
- **Outcomes.** A pane states exactly one of five outcomes: the photo, no match, no earlier photo, archived, or failed to load.
- **Overlay.** It uses only the ready photo of the first-selected inspection. Without one it clears and states the reason.
- **State.** Mode, layout and selection belong to the capture route. A restored selection that lost every inspection starts again by the first-selection rule. Compare state never changes saved data.

## Core operations that the contract names
None of these exists on d61fc9bb. Wave 3 of `plans/capture-2.md` owns them, as a rewrite of `T3-HISTORY-COMPARE`.
- The earlier inspections of the current inspection: finalized, same property, scheduled before it.
- The relation of each earlier inspection to the current one: `Previous`, `Baseline` or neither.
- The pair of each current room in a chosen earlier inspection, by room key and instance number, and its room photo.
- The pair of each current item in a chosen earlier inspection, also by stable ID, and the one photo that the pane shows.
- One of the five pane outcomes for each pair, so that the UI derives none of them.

## Replacement text
The fenced block below holds 23 edit blocks. Apply them in order.
- `[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
- `[after-line]` to `[insert]` is one full line that occurs exactly once. Put the lines from `[insert]` to `[end]` after it.
- A line number is that of the named file after the cards before this one, applied to d61fc9bb. A block without one follows an earlier block of this card.
- Write the date of the owner's answer, as `YYYY-MM-DD`, in place of each `{date}`.

```text
[edit 1] Front matter, component inspection-capture-scaffold, regions (line 209)
file: context/DESIGN.md
[before]
    regions: [TOP_APP_BAR, MISSING_EVIDENCE_STRIP, ROOM_PROGRESS_STRIP, CONTENT, CAPTURE_ACTION_DOCK]
[after]
    regions: [TOP_APP_BAR, MISSING_EVIDENCE_STRIP, ROOM_PROGRESS_STRIP, COMPARE_BAR, CONTENT, CAPTURE_ACTION_DOCK]
[end]

[edit 2] Front matter, component camera-capture-scaffold, regions (line 215)
file: context/DESIGN.md
[before]
    regions: [LIVE_PREVIEW, TOP_CONTROLS, OVERLAY_CONTROL, SHUTTER, LAST_SHOT_PANEL]
[after]
    regions: [LIVE_PREVIEW, EARLIER_PANES, TOP_CONTROLS, OVERLAY_CONTROL, SHUTTER, LAST_SHOT_PANEL]
[end]

[edit 3] Front matter, new component compare-panes before review-gap-row (line 593)
file: context/DESIGN.md
[before]
  review-gap-row:
[after]
  compare-panes:
    compose: Row or Column
    codeName: ComparePanes
    variants: [SIDE_BY_SIDE, STACKED]
    states: [READY, NO_MATCH, NO_PHOTO, ARCHIVED, FAILED]
  review-gap-row:
[end]

[edit 4] Top app bar contract, row STREAM_CAPTURE, trailing actions (line 888)
file: context/DESIGN.md
[before]
| Current room | Overflow only |
[after]
| Current room | `Compare` toggle while core lists an earlier inspection, then overflow |
[end]

[edit 5] Top app bar contract, row CAMERA_TASK, trailing actions (line 890)
file: context/DESIGN.md
[before]
| Flash only during preview |
[after]
| Flash, and `Compare` while core lists an earlier inspection, only during preview |
[end]

[edit 6] Core routes, new row after Room segment (line 993)
file: context/DESIGN.md
[after-line]
| Room segment | Target room exists | No route; persist current room then select | Same `INSPECTION_CAPTURE` instance | `150ms` content crossfade | Focus selected room heading |
[insert]
| `Compare` toggle | Core lists at least one earlier inspection | No route; switch compare mode | Same `INSPECTION_CAPTURE` or `CAMERA_CAPTURE` instance | `150ms` content crossfade | Focus stays on the toggle |
[end]

[edit 7] Layout, bullet on window width (line 1502)
file: context/DESIGN.md
[before]
Reading order remains room then items at every width.
[after]
Reading order remains room then items at every width. Compare panes are photo regions inside one item card or the camera; they are not a second navigation pane.
[end]

[edit 8] Layout, camera paragraph (line 1523)
file: context/DESIGN.md
[before]
with only capture-critical controls over it. Room panoramas
[after]
with only capture-critical controls over it. With compare mode on, the earlier panes take one side of the screen and the live preview takes the rest. Room panoramas
[end]

[edit 9] Navigation and structure component matrix, row inspection-capture-scaffold, anatomy (line 1643)
file: context/DESIGN.md
[before]
app bar, missing strip, room strip, item list, capture dock
[after]
app bar, missing strip, room strip, compare bar while compare mode is on, item list, capture dock
[end]

[edit 10] Navigation and structure component matrix, row camera-capture-scaffold, anatomy (line 1644)
file: context/DESIGN.md
[before]
live preview, top controls, overlay, shutter, last-shot panel
[after]
live preview, earlier panes while compare mode is on, top controls, overlay, shutter, last-shot panel
[end]

[edit 11] Evidence and input component matrix, row inspection-item-card, anatomy (line 1665)
file: context/DESIGN.md
[before]
6dp rail, title, compact photo tile, prior evidence, status choices, note/photo actions
[after]
6dp rail, title, compact photo tile or compare panes, prior evidence, status choices, note/photo actions
[end]

[edit 12] Camera component matrix, row camera-control, variants (line 1689)
file: context/DESIGN.md
[before]
`FLASH / OVERLAY / CLOSE / IMPORT`
[after]
`FLASH / OVERLAY / COMPARE / CLOSE / IMPORT`
[end]

[edit 13] Form and selection component matrix, row filter-chip-group, behaviour (line 1713)
file: context/DESIGN.md
[before]
Multi-select only when filters are independent; single-select uses selected semantics |
[after]
Multi-select only when filters are independent; single-select uses selected semantics; the comparison-date chips are a bounded selection of one or two, where a third selection clears the first-selected chip and the last selection cannot be cleared |
[end]

[edit 14] History, evidence, and media component matrix, new row before review-gap-row (line 1744)
file: context/DESIGN.md
[before]
| `review-gap-row` |
[after]
| `compare-panes` | one or two earlier panes, each with a reduced preview, the full absolute date and a relation label, then the new pane | `SIDE_BY_SIDE / STACKED`; each earlier pane `READY / NO_MATCH / NO_PHOTO / ARCHIVED / FAILED` | Earlier panes follow the selection order; a ready pane opens the full photo in `MEDIA_PREVIEW`; an archived pane names its archived state and a failed pane names its cause; the new pane keeps every `photo-evidence-tile` rule and the evidence actions of the card state | One traversal group; each earlier pane is one node that announces target, relation, absolute date and state | `Row` or `Column` |
| `review-gap-row` |
[end]

[edit 15] Inspection item card, new paragraph on compare mode (line 1817)
file: context/DESIGN.md
[before]
`{N}` is the number of run items that core lists for the room.
[after]
`{N}` is the number of run items that core lists for the room.

The photo placements above apply while compare mode is off. While compare mode is on, every content state uses `compare-panes` under the title; its new pane takes the place of the ordinary photo tile and keeps the evidence actions of that state. `SAVE_FAILED` keeps the active layout.
[end]

[edit 16] App bars and progress, first paragraph (line 1787)
file: context/DESIGN.md
[before]
exposes Back plus one overflow menu.
[after]
exposes Back, the `Compare` toggle while core lists an earlier inspection, and one overflow menu.
[end]

[edit 17] New section Compare mode before Product language contract (line 1853)
file: context/DESIGN.md
[before]
### Product language contract
[after]
### Compare mode

Compare mode shows earlier photos of the same room or item beside the new photo. It is manual: the app marks no difference and aligns no photo.

- **Switch.** One `Compare` toggle sits in the capture top app bar and on the camera. It appears only while core lists at least one earlier inspection for the current inspection. In the bar it is an `icon-button` under the symbol-only chrome rules; on the camera it is the `COMPARE` variant of `camera-control`. Both use the Material Symbols `compare` glyph. Its accessible name and its tooltip read `Compare with earlier photos`, and it announces `on` or `off` as its selected state, which does not depend on color.
- **Earlier inspections.** Core lists them: the finalized inspections of the same property that are scheduled before the current inspection. The list is not limited to one inspection type or one tenancy. The UI never builds this list from the `Past inspections` of the property hub.
- **Compare bar.** While the mode is on, a bar under the room strip holds one chip for each earlier inspection, labelled with its absolute date, and the layout choice `Side by side` or `Stacked`. One or two chips are selected. A third selection clears the chip that was selected first; the last selected chip cannot be cleared.
- **First selection.** An Exit inspection starts on the baseline that core names, when that baseline is in the list. Every other inspection starts on the newest earlier inspection. An Exit inspection without such a baseline also starts on the newest one, and the bar then reads `No baseline for this tenancy`.
- **Panes.** `compare-panes` fills a full-width evidence region under the title of every item card and takes the place of the compact photo tile: one earlier pane for each selected inspection in selection order, then the new pane, which is the photo tile of the item. `SIDE_BY_SIDE` puts the earlier panes left of the new pane; `STACKED` puts them above it. On the camera the earlier panes sit beside or above the live preview in the same way.
- **Pairing.** For a room-photo target, core pairs rooms by room key and instance number and returns the room photo of the selected inspection. For an item target, core also matches the item stable ID and names one photo for each pane; an item whose photo is the room photo uses the photo of its paired room. The other photos of that target stay reachable through `MEDIA_PREVIEW`. The UI never pairs by name or position and never invents an item association.
- **Outcomes.** An earlier pane states exactly one of: the photo; `No matching item` or `No matching room`; `No earlier photo for this item` or `No earlier photo for this room`; archived; failed to load.
- **Labels.** Each earlier pane shows its absolute date in full. It reads `Previous` or `Baseline` only where core names that relation, and `Earlier` otherwise. Privacy and archived states show as on a photo tile.
- **Overlay.** With compare mode on, the ghost overlay uses only the ready photo that the first-selected inspection has for the current target, and names its date. A changed selection or target changes the overlay photo at once. When that pane has no ready photo, the overlay clears and states the reason; it never takes the photo of another inspection.
- **State.** The mode starts off and the layout starts `Side by side`, unless a stored default says otherwise. Mode, layout and selection belong to the capture route and are restored with it. A restored selection keeps only the inspections that core still lists; when none of them remains and the list is not empty, the first-selection rule applies again. When core lists none, the mode turns off and the stored default stays. Compare state never changes a saved status, note or photo.
- **Reflow.** At 200% text and with two earlier panes, every date wraps in full and `SIDE_BY_SIDE` may stack. No pane hides the shutter, `Retake` or a date.

### Product language contract
[end]

[edit 18] Section 2.4, element list (line 39)
file: docs/UI-UX-ELEMENTS.md
[before]
`history-evidence-strip`、`review-gap-row`
[after]
`history-evidence-strip`、`compare-panes`、`review-gap-row`
[end]

[edit 19] Section 3, row INSPECTION_CAPTURE, conditional elements (line 56)
file: docs/UI-UX-ELEMENTS.md
[before]
| `history-evidence-strip`, `phrase-sheet`, `media-source-sheet`,
[after]
| `history-evidence-strip`, `compare-panes`, `filter-chip-group`, `segmented-control`, `phrase-sheet`, `media-source-sheet`,
[end]

[edit 20] Section 3, row CAMERA_CAPTURE, conditional elements (line 72)
file: docs/UI-UX-ELEMENTS.md
[before]
| `camera-overlay-control`, `privacy-action`, `recovery-panel`;
[after]
| `camera-overlay-control`, `compare-panes`, `privacy-action`, `recovery-panel`;
[end]

[edit 21] Section 6, item 7 (line 124)
file: docs/UI-UX-ELEMENTS.md
[before]
Compact/Medium 保持单列；
[after]
Compact/Medium 保持单列（对比窗格是单个项目卡片或相机内的照片区域，不算第二列）；
[end]

[edit 22] Section 6, compare mode (line 166)
file: docs/inspection-app-requirements.md
[before]
取早前一次或两次巡检（次数是建议细节，未逐项确认）
[after]
取早前一次或两次巡检（业主确认，{date}）
[end]

[edit 23] Section 12, unconfirmed details (line 318)
file: docs/inspection-app-requirements.md
[before]
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门；早前一次或两次巡检；
[after]
{date} 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门；
[end]
```

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.
In an expected line, `{answer-date}` stands for the date of the owner's answer. The trial used 2026-12-13.

| Mutant | Expected line |
|---|---|
| `compare-panes:` to `compare-pane:` in the front matter | `[DOD-FAIL] DESIGN.md lacks - compare-panes:` |
| the earlier inspections become all inspections of the property | `[DOD-FAIL] DESIGN.md lacks - Core lists them: the finalized inspections of the same property that are scheduled before the current inspection.` |
| the UI may build the list from the property hub | `` [DOD-FAIL] DESIGN.md lacks - The UI never builds this list from the `Past inspections` of the property hub. `` |
| the third-selection rule to "A third selection is added." | `[DOD-FAIL] DESIGN.md lacks - One or two chips are selected. A third selection clears the chip that was selected first; the last selected chip cannot be cleared.` |
| an Exit inspection starts on a baseline that is not in the list | `[DOD-FAIL] DESIGN.md lacks - An Exit inspection starts on the baseline that core names, when that baseline is in the list.` |
| the missing-baseline text removed | `` [DOD-FAIL] DESIGN.md lacks - An Exit inspection without such a baseline also starts on the newest one, and the bar then reads `No baseline for this tenancy`. `` |
| room pairing loses room key and instance number | `[DOD-FAIL] DESIGN.md lacks - For a room-photo target, core pairs rooms by room key and instance number and returns the room photo of the selected inspection.` |
| item pairing by name in place of the stable ID | `[DOD-FAIL] DESIGN.md lacks - For an item target, core also matches the item stable ID and names one photo for each pane` |
| "The UI never pairs by name or position" to "The UI pairs by name" | `[DOD-FAIL] DESIGN.md lacks - The UI never pairs by name or position and never invents an item association.` |
| the pane outcomes lose the no-match outcome | `` [DOD-FAIL] DESIGN.md lacks - An earlier pane states exactly one of: the photo; `No matching item` or `No matching room`; `No earlier photo for this item` or `No earlier photo for this room`; archived; failed to load. `` |
| the relation label no longer needs core | `` [DOD-FAIL] DESIGN.md lacks - It reads `Previous` or `Baseline` only where core names that relation, and `Earlier` otherwise. `` |
| the overlay may use a photo that is not ready | `[DOD-FAIL] DESIGN.md lacks - the ghost overlay uses only the ready photo that the first-selected inspection has for the current target` |
| the overlay takes the photo of another inspection | `[DOD-FAIL] DESIGN.md lacks - When that pane has no ready photo, the overlay clears and states the reason; it never takes the photo of another inspection.` |
| a restored selection may stay empty | `[DOD-FAIL] DESIGN.md lacks - A restored selection keeps only the inspections that core still lists; when none of them remains and the list is not empty, the first-selection rule applies again.` |
| "the stored default stays" to "the stored default turns off" | `[DOD-FAIL] DESIGN.md lacks - When core lists none, the mode turns off and the stored default stays.` |
| the item card keeps its ordinary tile in compare mode | `` [DOD-FAIL] DESIGN.md lacks - While compare mode is on, every content state uses `compare-panes` under the title; its new pane takes the place of the ordinary photo tile and keeps the evidence actions of that state. `` |
| the bounded selection removed from the `filter-chip-group` row | `[DOD-FAIL] DESIGN.md lacks - the comparison-date chips are a bounded selection of one or two, where a third selection clears the first-selected chip and the last selection cannot be cleared` |
| the glyph of the toggle removed | `` [DOD-FAIL] DESIGN.md lacks - Both use the Material Symbols `compare` glyph. `` |
| another word of the Compare mode section: 200% to 150% | `[DOD-FAIL] the Compare mode section of DESIGN.md differs from its registered text` |
| a required sentence of `context/DESIGN.md` put inside an HTML comment: "Compare state never changes a saved status, note or photo." | `[DOD-FAIL] DESIGN.md lacks - Compare state never changes a saved status, note or photo.` |
| the old `STREAM_CAPTURE` actions "Overflow only" added | `[DOD-FAIL] DESIGN.md still holds - \| Current room \| Overflow only \|` |
| `compare-panes` removed from the element list of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `history-evidence-strip`、`compare-panes`、`review-gap-row` `` |
| `compare-panes` removed from the `INSPECTION_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `history-evidence-strip`, `compare-panes`, `filter-chip-group`, `segmented-control`, `phrase-sheet` `` |
| `compare-panes` removed from the `CAMERA_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `camera-overlay-control`, `compare-panes`, `privacy-action` `` |
| the card id removed from section 12 of the requirements file | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-COMPARE` |
| the confirmation of section 6 removed from the requirements file | `[DOD-FAIL] the requirements file lacks - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| the date of the section 6 confirmation removed | `[DOD-FAIL] the requirements file lacks - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| the date of the section 6 confirmation changed to 2999-12-31 | `[DOD-FAIL] the requirements file holds two answer dates - 2999-12-31 and {answer-date}` |
| the statement of section 12 cut after its colon | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| the date of the section 12 statement removed | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| the line of the section 12 statement deleted | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-COMPARE` |
| the statement of section 6 put inside an HTML comment (取早前一次或两次巡检（业主确认，YYYY-MM-...) | `[DOD-FAIL] the requirements file lacks - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| the line of the statement of section 6 moved to the end of the file (取早前一次或两次巡检（业主确认，YYYY-MM-...) | `[DOD-FAIL] the requirements file holds outside section 6 - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| a second copy of the statement of section 6 added with the date 2999-12-31 (取早前一次或两次巡检（业主确认，YYYY-MM-...) | `[DOD-FAIL] the requirements file holds more than once - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| the statement of section 12 put inside an HTML comment (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-COMPARE` |
| the line of the statement of section 12 moved to the end of the file (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file holds outside section 12 - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a second copy of the statement of section 12 added with the date 2999-12-31 (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file holds more than once - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| the date of the section 12 statement written as 2026-13-45 | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| the date of the section 12 statement written as 2027-02-30, a day that does not exist | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| the date of the section 12 statement written as 1999-01-01, a day before the card was registered | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| one more digit before the date of the section 12 statement (a year of five digits) | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a full-width digit (U+FF11) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| an Arabic-Indic digit (U+0661) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a letter with an accent (U+00E9) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a mathematical bold digit (U+1D7CF, outside the basic plane) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a bracket before the section 12 statement on its line | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| a text after the section 12 statement on its line | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。` |
| one more digit before the date of the statement of section 6 (取早前一次或两次巡检（业主确认，YYYY-MM-...) | `[DOD-FAIL] the requirements file lacks - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| a second copy of the statement of section 6 added without a date (取早前一次或两次巡检（业主确认，YYYY-MM-...) | `[DOD-FAIL] the requirements file holds more than once - 取早前一次或两次巡检（业主确认，YYYY-MM-DD）` |
| a second heading line of section 12 added at the end of the file | `[DOD-FAIL] the requirements file holds no single heading of section 12` |
| a `{date}` left in the requirements file | `[DOD-FAIL] the requirements file still holds - {date}` |
| the mark 次数是建议细节 added to the requirements file | `[DOD-FAIL] the requirements file still holds - 次数是建议细节` |

All 52 gave these lines on a sketch of this card on d61fc9bb (2026-12-13). The unchanged sketch exited 0.
The trial wrote 2026-12-13 in place of each `{date}`.
The trial also read the blocks back from this card file and applied them to the documents before this card. The result equals the sketch byte for byte.

## Size estimate
A complete sketch on d61fc9bb changes 62 lines: 49 in `context/DESIGN.md` (37 added, 12 deleted), 8 in `docs/UI-UX-ELEMENTS.md` (4 added, 4 deleted), 5 in `docs/inspection-app-requirements.md` (3 added, 2 deleted).
The sketch applies this card after the sketches of the cards before it.
The budget of 80 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] compare toggle, bar, panes, pairing, overlay and state rules present; requirements file marks the earlier-inspection count confirmed`
- A required text and a dated statement count only outside an HTML comment. The check reads `<!--` as the start of a comment wherever it stands, also inside a code span or a code fence, up to the next `-->`. On d61fc9bb no document of this card holds `<!--`.
- The DoD also compares the Compare mode section of DESIGN.md with its registered text by SHA-256 (`331d01e92d0c029d2b6b2559228b2954b70ffd129f0b23475c5093f835c6dba8`). The text is the lines of `context/DESIGN.md` from the line that starts with `### Compare mode` up to the next line that starts with `### Product language contract`, with LF line ends.
- The DoD also finds each statement below in `docs/inspection-app-requirements.md`, with one date of the form YYYY-MM-DD in place of `{date}`. Each must occur exactly once, outside an HTML comment, between the heading line of its section and the next line that starts with `## `. That heading line must occur exactly once. A date is a complete token of ten characters and a calendar date; a Unicode decimal digit, a Unicode letter or an ASCII hyphen directly beside it makes it no date. A statement marked as a whole line must be its complete line, with nothing before it and nothing after it on that line. A date before 2026-12-12 is no date, because an answer given before this card was registered does not count. Every statement must hold the same date.
  - In section 6 (heading line starts with `## 6.` and a space): 取早前一次或两次巡检（业主确认，{date}）
  - In section 12 (heading line starts with `## 12.` and a space), as a whole line: {date} 业主确认（卡 T2-CAP2-PAGE-COMPARE）：对比模式取早前一次或两次巡检。
- A statement that is absent, inside an HTML comment, without a valid date, or not a whole line where it must be one, gives `[DOD-FAIL] the requirements file lacks - ` and the statement with `YYYY-MM-DD`. A second copy of the statement, with or without a date, gives `holds more than once - `. A heading that is absent or occurs twice gives `holds no single heading of ` and the section. A statement in another section gives `holds outside `, the section and the statement. Two dates give `holds two answer dates - ` and both dates.

## Attempt evidence

### Owner approval A1 (recorded before the first document edit)
Session: 462b5ede-134c-4cb5-9979-2899f1eac675. Time of all answers: 2026-12-13T20:22:42Z, asked in two rounds (questions 1 to 4, then 5 to 7).
Before asking, the session pointed the owner to prototype v3 (`_local/prototype/myinspection-v1-prototype.html`) and to the section Replacement text.
The card was registered before these answers. Each answer is the option the owner chose, in its words; the owner added no note. No answer changes a rule, so no amendment is recorded.

| # | Question as asked | Owner's answer |
|---|---|---|
| 1 | is there one `Compare` toggle, in the capture top bar and on the camera? | "Yes, as drafted" |
| 2 | does compare show one or two earlier inspections, chosen with date chips, where a third choice clears the first one? | "Yes, as drafted" |
| 3 | is the layout choice `Side by side` or `Stacked`? | "Yes, as drafted" |
| 4 | do the panes sit inside each item card and beside the camera preview, with no separate Compare screen? | "Yes, as drafted" |
| 5 | does an Exit inspection start on its baseline, and every other inspection on the newest earlier one? | "Yes, as drafted" |
| 6 | (differs from prototype v3): may comparison include earlier finalized inspections of another type or tenancy, including for Ingoing, with the toggle hidden only when no eligible inspection exists? Prototype v3 turns the switch off for Ingoing. | "Yes, as drafted" (the other option offered was "No, as prototype v3") |
| 7 | does the overlay follow the first-selected inspection and become unavailable when that target has no usable photo? | "Yes, as drafted" |

### RED (A4)
On base bf6afcfb the DoD exits 1 with `[DOD-FAIL] DESIGN.md lacks - compare-panes:`.

### Edit
A script applied the 23 blocks of Replacement text in order, with 2026-12-13, the date of the owner's answer, in place of each `{date}`; each [before] and [after-line] text occurred exactly once. The diff is 44 added and 18 deleted lines: 37/12 in `context/DESIGN.md`, 4/4 in `docs/UI-UX-ELEMENTS.md`, 3/2 in `docs/inspection-app-requirements.md`, as the sketch.

### Guard sweep (A5)
Each mutant ran in its own scratch copy of the three candidate documents outside the repository. The unchanged copy exits 0 with `[DOD-PASS]`. Each mutant exits 1 with the line that the section Mutants names, with 2026-12-13 for `{answer-date}`; the script compared each line exactly.

| # | Mutant | Exit | Line |
|---|---|---|---|
| 1 | `compare-panes:` to `compare-pane:` in the front matter | 1 | as the section Mutants names, matched exactly |
| 2 | the earlier inspections become all inspections of the property | 1 | as the section Mutants names, matched exactly |
| 3 | the UI may build the list from the property hub | 1 | as the section Mutants names, matched exactly |
| 4 | the third-selection rule to "A third selection is added." | 1 | as the section Mutants names, matched exactly |
| 5 | an Exit inspection starts on a baseline that is not in the list | 1 | as the section Mutants names, matched exactly |
| 6 | the missing-baseline text removed | 1 | as the section Mutants names, matched exactly |
| 7 | room pairing loses room key and instance number | 1 | as the section Mutants names, matched exactly |
| 8 | item pairing by name in place of the stable ID | 1 | as the section Mutants names, matched exactly |
| 9 | "The UI never pairs by name or position" to "The UI pairs by name" | 1 | as the section Mutants names, matched exactly |
| 10 | the pane outcomes lose the no-match outcome | 1 | as the section Mutants names, matched exactly |
| 11 | the relation label no longer needs core | 1 | as the section Mutants names, matched exactly |
| 12 | the overlay may use a photo that is not ready | 1 | as the section Mutants names, matched exactly |
| 13 | the overlay takes the photo of another inspection | 1 | as the section Mutants names, matched exactly |
| 14 | a restored selection may stay empty | 1 | as the section Mutants names, matched exactly |
| 15 | "the stored default stays" to "the stored default turns off" | 1 | as the section Mutants names, matched exactly |
| 16 | the item card keeps its ordinary tile in compare mode | 1 | as the section Mutants names, matched exactly |
| 17 | the bounded selection removed from the `filter-chip-group` row | 1 | as the section Mutants names, matched exactly |
| 18 | the glyph of the toggle removed | 1 | as the section Mutants names, matched exactly |
| 19 | another word of the Compare mode section: 200% to 150% | 1 | as the section Mutants names, matched exactly |
| 20 | a required sentence of `context/DESIGN.md` put inside an HTML comment: "Compare state never changes a saved status, note or photo." | 1 | as the section Mutants names, matched exactly |
| 21 | the old `STREAM_CAPTURE` actions "Overflow only" added | 1 | as the section Mutants names, matched exactly |
| 22 | `compare-panes` removed from the element list of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 23 | `compare-panes` removed from the `INSPECTION_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 24 | `compare-panes` removed from the `CAMERA_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 25 | the card id removed from section 12 of the requirements file | 1 | as the section Mutants names, matched exactly |
| 26 | the confirmation of section 6 removed from the requirements file | 1 | as the section Mutants names, matched exactly |
| 27 | the date of the section 6 confirmation removed | 1 | as the section Mutants names, matched exactly |
| 28 | the date of the section 6 confirmation changed to 2999-12-31 | 1 | as the section Mutants names, matched exactly |
| 29 | the statement of section 12 cut after its colon | 1 | as the section Mutants names, matched exactly |
| 30 | the date of the section 12 statement removed | 1 | as the section Mutants names, matched exactly |
| 31 | the line of the section 12 statement deleted | 1 | as the section Mutants names, matched exactly |
| 32 | the statement of section 6 put inside an HTML comment (取早前一次或两次巡检（业主确认，YYYY-MM-...) | 1 | as the section Mutants names, matched exactly |
| 33 | the line of the statement of section 6 moved to the end of the file (取早前一次或两次巡检（业主确认，YYYY-MM-...) | 1 | as the section Mutants names, matched exactly |
| 34 | a second copy of the statement of section 6 added with the date 2999-12-31 (取早前一次或两次巡检（业主确认，YYYY-MM-...) | 1 | as the section Mutants names, matched exactly |
| 35 | the statement of section 12 put inside an HTML comment (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 36 | the line of the statement of section 12 moved to the end of the file (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 37 | a second copy of the statement of section 12 added with the date 2999-12-31 (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 38 | the date of the section 12 statement written as 2026-13-45 | 1 | as the section Mutants names, matched exactly |
| 39 | the date of the section 12 statement written as 2027-02-30, a day that does not exist | 1 | as the section Mutants names, matched exactly |
| 40 | the date of the section 12 statement written as 1999-01-01, a day before the card was registered | 1 | as the section Mutants names, matched exactly |
| 41 | one more digit before the date of the section 12 statement (a year of five digits) | 1 | as the section Mutants names, matched exactly |
| 42 | a full-width digit (U+FF11) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 43 | an Arabic-Indic digit (U+0661) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 44 | a letter with an accent (U+00E9) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 45 | a mathematical bold digit (U+1D7CF, outside the basic plane) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 46 | a bracket before the section 12 statement on its line | 1 | as the section Mutants names, matched exactly |
| 47 | a text after the section 12 statement on its line | 1 | as the section Mutants names, matched exactly |
| 48 | one more digit before the date of the statement of section 6 (取早前一次或两次巡检（业主确认，YYYY-MM-...) | 1 | as the section Mutants names, matched exactly |
| 49 | a second copy of the statement of section 6 added without a date (取早前一次或两次巡检（业主确认，YYYY-MM-...) | 1 | as the section Mutants names, matched exactly |
| 50 | a second heading line of section 12 added at the end of the file | 1 | as the section Mutants names, matched exactly |
| 51 | a `{date}` left in the requirements file | 1 | as the section Mutants names, matched exactly |
| 52 | the mark 次数是建议细节 added to the requirements file | 1 | as the section Mutants names, matched exactly |

### DoD
`dod_command` from the worktree root: exit 0, `[DOD-PASS] compare toggle, bar, panes, pairing, overlay and state rules present; requirements file marks the earlier-inspection count confirmed`.

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | Section Owner approval A1 above, committed in 4a288ac0 before the first document edit | Recorded |
| A2 | A script applied the 23 blocks read from this card; each [before] or [after-line] text occurred exactly once. `git diff bf6afcfb -- context docs`: 44 added, 18 deleted, as the sketch | Applied, 62 lines |
| A3 | `dod_command` on the candidate | exit 0, `[DOD-PASS] ...` |
| A4 | `dod_command` on base bf6afcfb | exit 1, `[DOD-FAIL] DESIGN.md lacks - compare-panes:` |
| A5 | Guard sweep table above, one copy each outside the repository | 52 of 52 exit 1 with the named line; unchanged copy exits 0 |
| A6 | Guard sweep mutants 25 to 52 remove, move, comment out, duplicate or corrupt the dated statements | Each exits 1 with the named line |
