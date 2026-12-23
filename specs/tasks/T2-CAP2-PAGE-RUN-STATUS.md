---
id: T2-CAP2-PAGE-RUN-STATUS
title: DESIGN.md puts the adverse statuses on the last-shot panel so a flag is stored with one tap, adds the run action to the dock, shows Photo for at setup and sets the Undo window to 6 s
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - plans/capture-2.md
  - specs/tasks/T2-CAP2-PAGE-RUN-STATUS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall state that the last-shot panel of an item photo offers one choice for each adverse status that core allows for the item, and that a room photo offers none.
  - R2. context/DESIGN.md shall state that one tap saves the status to the item of the shown photo in one core operation, replaces the recorded status, and keeps the photos and the note of the item.
  - R3. context/DESIGN.md shall state that after a status choice the camera keeps its target, a photo run continues, and core reports each gap of the adverse item.
  - R4. context/DESIGN.md shall state that the panel takes no status choice during a capture or a save or while a failed save waits, and that no capture, import, Retake or other save starts during a status save.
  - R5. If core does not confirm a status save, context/DESIGN.md shall state that the panel reads the recorded status again. If it matches the chosen status, the save counts as confirmed. Otherwise the panel keeps the item and the chosen status, offers Try again and Keep recorded status, and keeps the camera open until the user takes one of them.
  - R6. context/DESIGN.md shall state that an exit waits for a status save as for a photo save, and that a process restart shows the statuses that core confirmed.
  - R7. context/DESIGN.md shall state that the dock also offers Photograph N items as a secondary action while core lists run items for the room, and that Close and Done of a photo run focus that action.
  - R8. context/DESIGN.md shall state that the setup form shows Photo for as an editable value that starts on its default and sets the photo policy of that inspection only.
  - R9. context/DESIGN.md shall state an Undo window of 6 s in the front matter, the undo-snackbar row and the draft discard contract.
  - R10. plans/capture-2.md shall state (a) the page contract of R1, R7 and R8, (b) that the status save passes the stored note, (c) the 6 s window and the card that changes the code, and (d) that the screen cards of issue 706 wait for this card.
  - R11. context/DESIGN.md shall hold no Needs attention action on the last-shot panel and no 5000 ms timeout.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - Any code, and any change to docs/inspection-app-requirements.md
non_goals:
  - "The code of the 6 s window. The code card T2-CAP2-UNDO-WINDOW-6S changes `DraftDiscard.kt` lines 9, 37 and 66, its tests and section 5 of the plan."
  - "Gaps 3, 4 and 5 of issue 709: Skip in a photo run, a run start on the room photo panel and the 144dp pane minimum (T2-CAP2-PAGE-RUN-FLOW)"
  - "The screens (issue 706) and the service cards (issue 703)"
  - "`OK`, `Not applicable` or a note on the last-shot panel; the item card owns them"
acceptance:
  - "A1 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10][R11] The diff from the card's execution base applies every block of Replacement text exactly. No other line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10] The DoD finds its 44 required texts in context/DESIGN.md, 1 in docs/UI-UX-ELEMENTS.md and 5 in plans/capture-2.md, and finds the camera contract of DESIGN.md and the issue 709 block of capture-2.md equal to their registered texts by SHA-256 (dod)."
  - "A3 [R11] The DoD finds none of its 11 removed texts in context/DESIGN.md and none of its 2 removed texts in plans/capture-2.md (dod)."
  - "A4 scripts/check-contrast.py reports 0 contrast findings on the changed front matter (dod)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PRIVACY, RETAKE]; Attempt evidence holds the exit code and the line."
  - "A6 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and the node part passes on an unchanged copy; Attempt evidence holds the count and each exception (reviewer-verified)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint;const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(C(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(C(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(C(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['actions'+C(58)+' [ADVERSE_STATUS, PRIVACY, RETAKE]','timeoutMs'+C(58)+' 6000','timeout '+B+'6000ms'+B,'The Undo window ends at the snackbar timeout of 6 s,',B+'Photo for'+B+' starts on its default, stays editable, and sets the photo policy of this inspection only',B+'INSPECTION_SETUP'+B+' opens'+C(58)+' the photo policy it starts on','a report import reads it when it creates its draft','date, template, and '+B+'Photo for'+B+';','template, '+B+'Photo for'+B+', and any non-blocking warning','Dock shows one primary action'+C(58),'it also offers '+B+'Photograph {N} items'+B+' as a secondary action','and, while run items remain, '+B+'Photograph {N} items'+B+'.',B+'Photograph {N} items'+B+' shows only while core lists run items for the room',C(8594)+' '+B+'Photograph N items'+B+' in the dock, or the primary dock action when no run item remains','Photo run'+C(58)+' '+B+'Photograph {N} items'+B+' in the dock,','| Last shot adverse status | The last confirmed photo has an item target; no capture or save is in progress and no failed save waits | No route; save that status on the item of that photo | Same '+B+'CAMERA_CAPTURE'+B+' instance; the camera target and the run position stay | None | The chosen status |','| Camera confirms a status save | The chosen status |','a photo or status save in progress','one tap on the last-shot panel gives an item an adverse status',B+'camera-last-shot'+B+' shows each adverse status as one choice and opens no sheet','one '+B+'status-choice'+B+' for each adverse status','keeps the captured image or the chosen status and offers '+B+'Try again'+B+', for a status also '+B+'Keep recorded status'+B,'a confirmed photo save announces '+B+'Photo added'+B+' once','| Last shot '+B+'Retake'+B+' | A confirmed photo is shown; no capture or save is in progress and no failed save waits |','Shows the last confirmed photo and names its room or item',B+'Retake'+B+' replaces the last confirmed photo.','a failed photo save keeps the target and the captured image','a failed status save waits on '+B+'camera-last-shot'+B,'one choice for each adverse status that core allows for the item','with no item status and no status choice','saves that status to the item of the shown photo in one core operation','It replaces the recorded status, also the '+B+'OK'+B+' that a photo run saved, and keeps the photos and the note of the item.','a photo run continues at the item it had reached. Core then reports each gap of an adverse item','The panel takes no status choice during a capture or a save, or while a failed save waits,','While a status save is in progress no capture, import, '+B+'Retake'+B+' or other save starts.','the panel reads the recorded status from core again. When that is the chosen status, the save counts as confirmed.','offers '+B+'Try again'+B+' and '+B+'Keep recorded status'+B,'No capture or other save starts until a retry succeeds or the user takes '+B+'Keep recorded status'+B+', which drops the choice and writes nothing.','While a failed status save waits, Close, Back and '+B+'Done'+B+' focus '+B+'Try again'+B+' and do not close the camera.','each confirmed photo save of a run item attaches the photo and rates','the captured image or the chosen status, the run position','the photo or the chosen status of a failed save','A status choice on the last-shot panel neither ends the run nor moves it.','the photos and the statuses that core confirmed'],['NEEDS_ATTENTION','Last shot '+B+'Needs attention'+B,B+'Needs attention'+B+' on the last-shot panel','timeoutMs'+C(58)+' 5000','5000ms','Dock shows only','An inspection is created','offers only the next room','or the dock action when','last confirmed save','The last save is confirmed']);ck('docs/UI-UX-ELEMENTS.md','UI-UX-ELEMENTS.md',[B+'camera-last-shot'+B+', '+B+'status-choice'+B+' |'],[]);ck('plans/capture-2.md','capture-2.md',['in place of '+B+'Needs attention'+B+' (option A)','the screen passes the stored note; a null note deletes it','The setup form shows '+B+'Photo for'+B+' as an editable value that starts on the default.','The Undo window is 6 s.','The dock also offers '+B+'Photograph {N} items'+B+' while core lists run items for the room'],['an Undo window of 5 s where it shows 6 s','A process death inside 5 s']);sec('context/DESIGN.md','the camera contract of DESIGN.md','The camera view keeps the shutter as the largest control.','The shutter remains operable with TalkBack','6b858da93a3b5f0f496af1f3c4915094fe190bb3b5ee6f8e66a43b612edcde5b');sec('plans/capture-2.md','the issue 709 block of capture-2.md','Page contract of the photo run, setup and Undo','Wave 3 operations, one line each','0873ba876e21116a7d822b86842fe3719bea687e1349ab4856eda49dea559a5c');console.log('[DOD-PASS] adverse statuses on the last-shot panel, run action in the dock, Photo for at setup and a 6 s Undo window present')" && python -B scripts/check-contrast.py
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text, the registered camera contract and the registered plan block. check-contrast.py then prints 0 contrast findings. On base the node check exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 120
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line.
doc_sync: None after merge. The registration commit adds the card rows to section 7 of plans/capture-2.md.
---

# T2-CAP2-PAGE-RUN-STATUS

## Deliverable
`context/DESIGN.md` stores a flagged item with one tap on the last-shot panel, and the photo run continues (issue #709, fixes 1 and 2).
It also states the owner's two decisions of 2026-12-22: `Photo for` on the setup form, and an Undo window of 6 s.
`docs/UI-UX-ELEMENTS.md` lists `status-choice` on the camera page. `plans/capture-2.md` holds the same contract for the screen cards.
The `Needs attention` action of the panel is removed. The `Needs attention` choice of the item card stays.

## Why
Issue #709, gap 1: a run photo rates the item `OK`. A tap on `Needs attention` then records nothing.
After a process death at that moment the item is complete as `OK`, so a flagged defect can be finalized as `OK`.
Gap 2: the tap also ends the run, and `Photograph {N} items` is off screen after each attention item.
No capture screen exists yet, so the fix is contract text now and a screen change after #706.

## Owner decisions
The owner recorded these on issue #709 on 2026-12-22 at 17:40Z. This card reopens none of them, and its run asks the owner nothing.
- "Undo window: 6 s Undo (as prototype v3), in place of the 5 s in DESIGN.md L886."
- "Photo policy at setup: yes, the setup form shows 'Photo for' as an editable value, with the default preselected."
- "Gaps 1 and 2: option A (the last-shot panel offers the adverse statuses; no new core state), and fix 1 lands in DESIGN.md and plans/capture-2.md before the screen cards of #706 are drafted."

## Design points settled with Codex
- The panel offers adverse statuses only. `OK` and `Not applicable` stay on the item card, which also corrects a mistaken tap.
- The panel works in the same way outside a photo run, because an explicit tap states the user's choice under either photo policy.
- A failed status save has an explicit way out, `Keep recorded status`. Close does not drop the choice, because the item would then read `OK` again, which is the defect of gap 1.
- The panel reads the status again after a failed save, because `RoomSaver.save` can throw after its commit.
- The panel needs no `DISCARD_CHANGES` dialog. The exit rules say that Capture never shows a generic unsaved-changes dialog.
- The dock run action is secondary, so the dock keeps one primary action, and the action in the item stream stays.
- `Photo for` is the last setup field, and `Ready to inspect` repeats it.
- Gaps 3, 4 and 5 are in T2-CAP2-PAGE-RUN-FLOW, which changes the same rows and runs after this card.

## Facts read on f2d04314 (2026-12-23)
- `AdverseStatuses` in `Completeness.kt` names `FAIR` and `POOR` for the rental types, and `MONITOR`, `MAINTENANCE_ITEM` and `SIGNIFICANT_DEFECT` for `ANNUAL`. A template can allow fewer for an item.
- `RoomSaver.save` accepts one `ItemAnswer`. `setItemStatus` writes the note of the answer, so a null note deletes the stored note.
- A scratch test on f2d04314 ran both operations on real SQLite. After a run photo rated the item `GOOD`, `RoomSaver.save` with `POOR` kept the photo link, and `missingEvidence` reported the gap `NOTE`. A later save with the stored note kept it, and a save with a null note deleted it.
- `DESIGN.md` line 886 names no number. The 5 s stood at line 405 (`timeoutMs: 5000`) and line 1718 (`5000ms`). The `undo-snackbar` component serves every Undo, so each Undo now lasts 6 s, as in prototype v3.
- `DraftDiscard.kt` compares with `5_000` at lines 37 and 66. No screen calls it yet.
- No script or test reads the section hashes of the merged page-contract cards. `scripts/check-contrast.py` and `tests/test_context_contrast.py` read the front matter and the contrast tables only.

## Overlaps
- T0-CONTRAST-CI-CONTRACT (running) changes `context/DESIGN.md` lines 1388, 1489 to 1492 and 1501 to 1502. This card changes none of them.
- The plan revision of issue #703 changes other lines of `plans/capture-2.md`. It rewrites line 118, which keeps "5 s" until the code card, so this card leaves line 118 unchanged.
- The card that merges second takes master first. The DoD reads text and one section hash, so moved line numbers do not break it.

## Replacement text
The fenced block below holds 36 edit blocks. Apply them in order.
`[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
A line number is that of the file on f2d04314.

```text
[edit 1] Front matter, component undo-snackbar, timeout (line 405)
file: context/DESIGN.md
[before]
    timeoutMs: 5000
[after]
    timeoutMs: 6000
[end]

[edit 2] Front matter, component camera-last-shot, actions (line 436)
file: context/DESIGN.md
[before]
    actions: [NEEDS_ATTENTION, PRIVACY, RETAKE]
[after]
    actions: [ADVERSE_STATUS, PRIVACY, RETAKE]
[end]

[edit 3] Page type table, row CAMERA_TASK, recreation (line 837)
file: context/DESIGN.md
[before]
Recreation keeps the target, the save in progress, the run position,
[after]
Recreation keeps the target, the save in progress, the photo or the chosen status of a failed save, the run position,
[end]

[edit 4] Core screen composition contract, row INSPECTION_SETUP, main content (line 856)
file: context/DESIGN.md
[before]
type → tenancy/baseline → date/time → template; conditional fields appear directly after their cause |
[after]
type → tenancy/baseline → date/time → template → `Photo for`; conditional fields appear directly after their cause; `Photo for` starts on its default, stays editable, and sets the photo policy of this inspection only |
[end]

[edit 5] Core screen composition contract, row INSPECTION_CAPTURE, persistent action (line 857)
file: context/DESIGN.md
[before]
Dock shows only `Next room`, `Review {N} missing items`, or `Review inspection` |
[after]
Dock shows one primary action: `Next room`, `Review {N} missing items`, or `Review inspection`; while core lists run items for the room, it also offers `Photograph {N} items` as a secondary action |
[end]

[edit 6] Defaults registry, row Photo for, read moment (line 869)
file: context/DESIGN.md
[before]
| An inspection is created: its photo policy, `EVERY_RATED_ITEM` or `ADVERSE_ONLY` |
[after]
| `INSPECTION_SETUP` opens: the photo policy it starts on, `EVERY_RATED_ITEM` or `ADVERSE_ONLY`; a report import reads it when it creates its draft |
[end]

[edit 7] Past inspections and draft discard contract, end of the Undo window (line 886)
file: context/DESIGN.md
[before]
The Undo window ends at the snackbar timeout, when
[after]
The Undo window ends at the snackbar timeout of 6 s, when
[end]

[edit 8] Core routes, row Photograph N items, return focus (line 1029)
file: context/DESIGN.md
[before]
| Close or `Done` → `Photograph N items`, or the dock action when no run item remains |
[after]
| Close or `Done` → `Photograph N items` in the dock, or the primary dock action when no run item remains |
[end]

[edit 9] Core routes, row Last shot (line 1031)
file: context/DESIGN.md
[before]
| Last shot `Needs attention` | The last confirmed save has an item target | End an active photo run, then `POP` | `INSPECTION_CAPTURE` with the item of that photo in `ATTENTION_EXPANDED` | Camera fade | Detailed status of that item |
[after]
| Last shot adverse status | The last confirmed photo has an item target; no capture or save is in progress and no failed save waits | No route; save that status on the item of that photo | Same `CAMERA_CAPTURE` instance; the camera target and the run position stay | None | The chosen status |
[end]

[edit 10] Core routes, row Last shot Retake (line 1032)
file: context/DESIGN.md
[before]
| Last shot `Retake` | The last save is confirmed |
[after]
| Last shot `Retake` | A confirmed photo is shown; no capture or save is in progress and no failed save waits |
[end]

[edit 11] Overlay dismissal and interception, order of exit guards (line 1121)
file: context/DESIGN.md
[before]
`COMMITTING` block → a photo save in progress → unsaved task payload
[after]
`COMMITTING` block → a photo or status save in progress → unsaved task payload
[end]

[edit 12] Focus fallback matrix, camera rows (line 1154)
file: context/DESIGN.md
[before]
| Camera Close or `Done` | Photo run: `Photograph {N} items`, or the dock action when no run item remains.
[after]
| Camera confirms a status save | The chosen status | The item, its new status and any newly required evidence |
| Camera Close or `Done` | Photo run: `Photograph {N} items` in the dock, or the primary dock action when no run item remains.
[end]

[edit 13] Primary inspection journey, step 2 (line 1164)
file: context/DESIGN.md
[before]
2. **Setup:** choose type, tenancy/baseline, date, and template;
[after]
2. **Setup:** choose type, tenancy/baseline, date, template, and `Photo for`;
[end]

[edit 14] Primary inspection journey, step 3 (line 1165)
file: context/DESIGN.md
[before]
The bottom dock offers only the next room or review action.
[after]
The bottom dock offers the next room or review action and, while run items remain, `Photograph {N} items`.
[end]

[edit 15] Pre-inspection readiness (line 1186)
file: context/DESIGN.md
[before]
local date/time, template, and any non-blocking warning.
[after]
local date/time, template, `Photo for`, and any non-blocking warning.
[end]

[edit 16] Routine fast path, step 2 (line 1193)
file: context/DESIGN.md
[before]
start the photo run with `Photograph {N} items` and take one photo for each item.
[after]
start the photo run with `Photograph {N} items` and take one photo for each item; one tap on the last-shot panel gives an item an adverse status.
[end]

[edit 17] Navigation and structure component matrix, row camera-capture-scaffold (line 1681)
file: context/DESIGN.md
[before]
a failed save keeps the target and the captured image and offers `Try again` or Import;
[after]
a failed photo save keeps the target and the captured image and offers `Try again` or Import; a failed status save waits on `camera-last-shot`;
[end]

[edit 18] Navigation and structure component matrix, row bottom-action-dock (line 1690)
file: context/DESIGN.md
[before]
| `bottom-action-dock` | primary action, optional progress summary | `NEXT_ROOM / REVIEW_MISSING / FINALIZE_READY / BUSY` | State derives only from core completeness; list reserves
[after]
| `bottom-action-dock` | primary action, optional secondary `Photograph {N} items`, optional progress summary | `NEXT_ROOM / REVIEW_MISSING / FINALIZE_READY / BUSY` | State derives only from core completeness; `Photograph {N} items` shows only while core lists run items for the room; actions that do not fit side by side stack; list reserves
[end]

[edit 19] Evidence and input component matrix, row status-choice (line 1704)
file: context/DESIGN.md
[before]
detailed states open a visible sheet |
[after]
detailed states open a visible sheet; `camera-last-shot` shows each adverse status as one choice and opens no sheet |
[end]

[edit 20] Feedback and decision component matrix, row undo-snackbar (line 1718)
file: context/DESIGN.md
[before]
timeout `5000ms`;
[after]
timeout `6000ms`;
[end]

[edit 21] Camera component matrix, row camera-last-shot (line 1729)
file: context/DESIGN.md
[before]
for an item target also the recorded status and `Needs attention` | `HIDDEN / READY / FAILED` | Shows the photo of the last confirmed save and names its room or item; `FAILED` keeps the captured image and offers `Try again`; `Needs attention` and `Retake` act on the target of that photo only |
[after]
for an item target also the recorded status and one `status-choice` for each adverse status | `HIDDEN / READY / FAILED` | Shows the last confirmed photo and names its room or item; `FAILED` keeps the captured image or the chosen status and offers `Try again`, for a status also `Keep recorded status`; a status choice and `Retake` act on the target of that photo only |
[end]

[edit 22] Camera component matrix, row camera-last-shot, announcement (line 1729)
file: context/DESIGN.md
[before]
a confirmed save announces `Photo added` once
[after]
a confirmed photo save announces `Photo added` once
[end]

[edit 23] Photos and camera, last-shot panel (line 1879)
file: context/DESIGN.md
[before]
For an item photo it shows the item name, the recorded status, `Needs attention`, the privacy flag, and `Retake`. For a room photo it shows the room name, the privacy flag, and `Retake`, with no item status and no `Needs attention`. If the save fails, the camera keeps the target and the captured image and offers `Try again`; nothing advances.
[after]
For an item photo it shows the item name, the recorded status, one choice for each adverse status that core allows for the item, the privacy flag, and `Retake`. For a room photo it shows the room name, the privacy flag, and `Retake`, with no item status and no status choice. If the save fails, the camera keeps the target and the captured image and offers `Try again`; nothing advances.

One tap on an adverse status, such as `Fair` or `Poor`, saves that status to the item of the shown photo in one core operation. It replaces the recorded status, also the `OK` that a photo run saved, and keeps the photos and the note of the item. The camera stays open on its target, and a photo run continues at the item it had reached. Core then reports each gap of an adverse item, such as a missing note, and the user adds the note from the item card or from Review. The panel takes no status choice during a capture or a save, or while a failed save waits, so a tap never rates the item of the photo before. While a status save is in progress no capture, import, `Retake` or other save starts. If core does not confirm the status save, the panel reads the recorded status from core again. When that is the chosen status, the save counts as confirmed. Otherwise the panel keeps the item and the chosen status and offers `Try again` and `Keep recorded status`. No capture or other save starts until a retry succeeds or the user takes `Keep recorded status`, which drops the choice and writes nothing.
[end]

[edit 24] Photos and camera, exit during a save (line 1881)
file: context/DESIGN.md
[before]
Failure cancels it, keeps the target and the captured image, and focuses `Try again`.
[after]
Failure cancels it, keeps the target and the captured image or the chosen status, and focuses `Try again`. While a failed status save waits, Close, Back and `Done` focus `Try again` and do not close the camera.
[end]

[edit 25] Photos and camera, Retake (line 1883)
file: context/DESIGN.md
[before]
`Retake` replaces the photo of the last confirmed save.
[after]
`Retake` replaces the last confirmed photo.
[end]

[edit 26] Photos and camera, photo run, rating with the photo (line 1885)
file: context/DESIGN.md
[before]
each confirmed save attaches the photo and rates
[after]
each confirmed photo save of a run item attaches the photo and rates
[end]

[edit 27] Photos and camera, photo run, photo without a rating (line 1885)
file: context/DESIGN.md
[before]
a confirmed save attaches the photo and leaves
[after]
that photo save attaches the photo and leaves
[end]

[edit 28] Photos and camera, photo run (line 1885)
file: context/DESIGN.md
[before]
`Needs attention` on the last-shot panel ends the run and opens that item in `ATTENTION_EXPANDED` with its photo kept. `Import` in a run
[after]
A status choice on the last-shot panel neither ends the run nor moves it. `Import` in a run
[end]

[edit 29] Photos and camera, activity recreation (line 1887)
file: context/DESIGN.md
[before]
keeps the single-flight save, the captured image, the run position
[after]
keeps the single-flight save, the captured image or the chosen status, the run position
[end]

[edit 30] Photos and camera, restore and focus (line 1887)
file: context/DESIGN.md
[before]
the room shows the photos that core confirmed,
[after]
the room shows the photos and the statuses that core confirmed,
[end]

[edit 31] Photos and camera, return focus of a photo run (line 1887)
file: context/DESIGN.md
[before]
For a photo run, Close and `Done` focus `Photograph {N} items`, or the dock action when no run item remains.
[after]
For a photo run, Close and `Done` focus `Photograph {N} items` in the dock, or the primary dock action when no run item remains.
[end]

[edit 32] Photos and camera, focus after a status choice (line 1887)
file: context/DESIGN.md
[before]
`Needs attention` on the last-shot panel focuses the detailed status of that item.
[after]
A status choice on the last-shot panel keeps the focus.
[end]

[edit 33] Page row CAMERA_CAPTURE, core elements (line 73)
file: docs/UI-UX-ELEMENTS.md
[before]
`camera-shutter`, `camera-last-shot` |
[after]
`camera-shutter`, `camera-last-shot`, `status-choice` |
[end]

[edit 34] Section 6, page contract of issue 709, before the wave 3 operations (line 162)
file: plans/capture-2.md
[before]
Wave 3 operations, one line each; each card holds the exact signature:
[after]
Page contract of the photo run, setup and Undo, changed by issue #709 (owner decisions of 2026-12-22, recorded on the issue; T2-CAP2-PAGE-RUN-STATUS):
- The last-shot panel offers each adverse status that core allows for the item, in place of `Needs attention` (option A). One tap saves the status, and the photo run continues. Core gains no state.
- The status save is `RoomSaver.save` with one `ItemAnswer`. It writes the note of that answer, so the screen passes the stored note; a null note deletes it.
- The dock also offers `Photograph {N} items` while core lists run items for the room, so a run restarts without a scroll.
- The setup form shows `Photo for` as an editable value that starts on the default. The draft creation takes the chosen policy.
- The Undo window is 6 s. `DraftDiscard` and section 5 keep 5 s until the code card T2-CAP2-UNDO-WINDOW-6S changes both. That card merges before a screen offers Undo.
- The screen cards of issue #706 are drafted after T2-CAP2-PAGE-RUN-STATUS has merged.

Wave 3 operations, one line each; each card holds the exact signature:
[end]

[edit 35] Risks, Undo window in memory (line 281)
file: plans/capture-2.md
[before]
A process death inside 5 s ends it, as the page contract states, and the draft stays discarded. A second discard inside 5 s ends the first window in the same way.
[after]
A process death inside the window ends it, as the page contract states, and the draft stays discarded. A second discard inside the window ends the first one in the same way.
[end]

[edit 36] Risks, differences from prototype v3 (line 283)
file: plans/capture-2.md
[before]
seven default settings where the prototype shows twelve, an Undo window of 5 s where it shows 6 s, and the status buttons `OK` and `Needs attention`.
[after]
seven default settings where the prototype shows twelve, the item card buttons `OK` and `Needs attention`, and a last-shot panel without `Good`.
[end]
```

## Mutants (hygiene)
Each mutant changes one copy of the changed documents. The DoD must exit 1, and its first output line must be the line in the table.
A "still holds" mutant adds one line at the end of the file.

| Mutant | Expected line |
|---|---|
| the plan loses the name of the code card | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the plan drafts the screen cards first | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the plan offers `OK` in place of the adverse statuses | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the panel action goes back to `NEEDS_ATTENTION` in the front matter | `[DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PRIVACY, RETAKE]` |
| the front matter timeout goes back to 5000 | `[DOD-FAIL] DESIGN.md lacks - timeoutMs: 6000` |
| the matrix timeout goes back to 5000ms | `` [DOD-FAIL] DESIGN.md lacks - timeout `6000ms` `` |
| the draft contract loses the 6 s | `[DOD-FAIL] DESIGN.md lacks - The Undo window ends at the snackbar timeout of 6 s,` |
| `Photo for` is read only at setup | `` [DOD-FAIL] DESIGN.md lacks - `Photo for` starts on its default, stays editable, and sets the photo policy of this inspection only `` |
| setup changes the stored default | `` [DOD-FAIL] DESIGN.md lacks - `Photo for` starts on its default, stays editable, and sets the photo policy of this inspection only `` |
| the registry reads `Photo for` at creation | `` [DOD-FAIL] DESIGN.md lacks - `INSPECTION_SETUP` opens: the photo policy it starts on `` |
| a report import has no read moment | `[DOD-FAIL] DESIGN.md lacks - a report import reads it when it creates its draft` |
| the journey omits `Photo for` | `` [DOD-FAIL] DESIGN.md lacks - date, template, and `Photo for`; `` |
| the readiness summary omits `Photo for` | `` [DOD-FAIL] DESIGN.md lacks - template, `Photo for`, and any non-blocking warning `` |
| the dock has two primary actions | `[DOD-FAIL] DESIGN.md lacks - Dock shows one primary action:` |
| the dock offers no run action | `` [DOD-FAIL] DESIGN.md lacks - it also offers `Photograph {N} items` as a secondary action `` |
| the journey omits the run action of the dock | `` [DOD-FAIL] DESIGN.md lacks - and, while run items remain, `Photograph {N} items`. `` |
| the dock always shows the run action | `` [DOD-FAIL] DESIGN.md lacks - `Photograph {N} items` shows only while core lists run items for the room `` |
| the route returns the focus to the item stream | `` [DOD-FAIL] DESIGN.md lacks - → `Photograph N items` in the dock, or the primary dock action when no run item remains `` |
| the focus matrix returns the focus to the item stream | `` [DOD-FAIL] DESIGN.md lacks - Photo run: `Photograph {N} items` in the dock, `` |
| the route of the adverse status ends the run | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot adverse status \| The last confirmed photo has an item target; no capture or save is in progress and no failed save waits \| No route; save that status on the item of that photo \| Same `CAMERA_CAPTURE` instance; the camera target and the run position stay \| None \| The chosen status \| `` |
| a status choice works during a capture | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot adverse status \| The last confirmed photo has an item target; no capture or save is in progress and no failed save waits \| No route; save that status on the item of that photo \| Same `CAMERA_CAPTURE` instance; the camera target and the run position stay \| None \| The chosen status \| `` |
| the focus matrix loses the status save | `[DOD-FAIL] DESIGN.md lacks - \| Camera confirms a status save \| The chosen status \|` |
| the exit guards ignore a status save | `[DOD-FAIL] DESIGN.md lacks - a photo or status save in progress` |
| the fast path omits the adverse status | `[DOD-FAIL] DESIGN.md lacks - one tap on the last-shot panel gives an item an adverse status` |
| the panel opens the status sheet | `` [DOD-FAIL] DESIGN.md lacks - `camera-last-shot` shows each adverse status as one choice and opens no sheet `` |
| the component row offers one choice for all adverse statuses | `` [DOD-FAIL] DESIGN.md lacks - one `status-choice` for each adverse status `` |
| a failed status save drops the chosen status | `` [DOD-FAIL] DESIGN.md lacks - keeps the captured image or the chosen status and offers `Try again`, for a status also `Keep recorded status` `` |
| the panel row has no way to keep the recorded status | `` [DOD-FAIL] DESIGN.md lacks - keeps the captured image or the chosen status and offers `Try again`, for a status also `Keep recorded status` `` |
| Retake works during a status save | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot `Retake` \| A confirmed photo is shown; no capture or save is in progress and no failed save waits \| `` |
| the panel row shows no photo after a status save | `[DOD-FAIL] DESIGN.md lacks - Shows the last confirmed photo and names its room or item` |
| Retake replaces the last save | `` [DOD-FAIL] DESIGN.md lacks - `Retake` replaces the last confirmed photo. `` |
| a line with "last confirmed save" is added | `[DOD-FAIL] DESIGN.md still holds - last confirmed save` |
| a line with "The last save is confirmed" is added | `[DOD-FAIL] DESIGN.md still holds - The last save is confirmed` |
| a status save announces a photo | `` [DOD-FAIL] DESIGN.md lacks - a confirmed photo save announces `Photo added` once `` |
| the scaffold row covers a photo save only in part | `[DOD-FAIL] DESIGN.md lacks - a failed photo save keeps the target and the captured image` |
| the scaffold row says nothing about a failed status save | `` [DOD-FAIL] DESIGN.md lacks - a failed status save waits on `camera-last-shot` `` |
| the panel offers every status | `[DOD-FAIL] DESIGN.md lacks - one choice for each adverse status that core allows for the item` |
| a room photo offers a status choice | `[DOD-FAIL] DESIGN.md lacks - with no item status and no status choice` |
| the tap saves the status when the camera closes | `[DOD-FAIL] DESIGN.md lacks - saves that status to the item of the shown photo in one core operation` |
| the status save deletes the note | `` [DOD-FAIL] DESIGN.md lacks - It replaces the recorded status, also the `OK` that a photo run saved, and keeps the photos and the note of the item. `` |
| the adverse status ends the run | `[DOD-FAIL] DESIGN.md lacks - a photo run continues at the item it had reached. Core then reports each gap of an adverse item` |
| a tap during a photo save rates the item before | `[DOD-FAIL] DESIGN.md lacks - The panel takes no status choice during a capture or a save, or while a failed save waits,` |
| a photo save starts during a status save | `` [DOD-FAIL] DESIGN.md lacks - While a status save is in progress no capture, import, `Retake` or other save starts. `` |
| an uncertain status save is not read again | `[DOD-FAIL] DESIGN.md lacks - the panel reads the recorded status from core again. When that is the chosen status, the save counts as confirmed.` |
| a rejected status save offers a retry only | `` [DOD-FAIL] DESIGN.md lacks - offers `Try again` and `Keep recorded status` `` |
| the next photo replaces a failed status save | `` [DOD-FAIL] DESIGN.md lacks - No capture or other save starts until a retry succeeds or the user takes `Keep recorded status`, which drops the choice and writes nothing. `` |
| `Keep recorded status` writes the recorded status | `` [DOD-FAIL] DESIGN.md lacks - No capture or other save starts until a retry succeeds or the user takes `Keep recorded status`, which drops the choice and writes nothing. `` |
| Close drops a failed status without a choice | `` [DOD-FAIL] DESIGN.md lacks - While a failed status save waits, Close, Back and `Done` focus `Try again` and do not close the camera. `` |
| a status save rates the run item | `[DOD-FAIL] DESIGN.md lacks - each confirmed photo save of a run item attaches the photo and rates` |
| the page type table loses a failed save | `[DOD-FAIL] DESIGN.md lacks - the photo or the chosen status of a failed save` |
| a recreation loses the chosen status | `[DOD-FAIL] DESIGN.md lacks - the captured image or the chosen status, the run position` |
| a status choice ends the run in the run paragraph | `[DOD-FAIL] DESIGN.md lacks - A status choice on the last-shot panel neither ends the run nor moves it.` |
| a restart restores the photos only | `[DOD-FAIL] DESIGN.md lacks - the photos and the statuses that core confirmed` |
| another word of the camera contract: `Oven, 3 of 12` to `Oven` | `[DOD-FAIL] the camera contract of DESIGN.md differs from its registered text` |
| a required sentence stands inside an HTML comment | `` [DOD-FAIL] DESIGN.md lacks - While a status save is in progress no capture, import, `Retake` or other save starts. `` |
| a line with `NEEDS_ATTENTION` is added | `[DOD-FAIL] DESIGN.md still holds - NEEDS_ATTENTION` |
| the old route row is added | `` [DOD-FAIL] DESIGN.md still holds - Last shot `Needs attention` `` |
| the old run sentence is added | `` [DOD-FAIL] DESIGN.md still holds - `Needs attention` on the last-shot panel `` |
| a line with `timeoutMs: 5000` is added | `[DOD-FAIL] DESIGN.md still holds - timeoutMs: 5000` |
| a line with `5000ms` is added | `[DOD-FAIL] DESIGN.md still holds - 5000ms` |
| a line with "Dock shows only" is added | `[DOD-FAIL] DESIGN.md still holds - Dock shows only` |
| a line with "An inspection is created" is added | `[DOD-FAIL] DESIGN.md still holds - An inspection is created` |
| a line with "offers only the next room" is added | `[DOD-FAIL] DESIGN.md still holds - offers only the next room` |
| a line with "or the dock action when" is added | `[DOD-FAIL] DESIGN.md still holds - or the dock action when` |
| `status-choice` leaves the camera row of the element index | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `camera-last-shot`, `status-choice` \| `` |
| the plan adds the choices beside `Needs attention` | `` [DOD-FAIL] capture-2.md lacks - in place of `Needs attention` (option A) `` |
| the plan loses the note rule | `[DOD-FAIL] capture-2.md lacks - the screen passes the stored note; a null note deletes it` |
| the plan loses the setup value | `` [DOD-FAIL] capture-2.md lacks - The setup form shows `Photo for` as an editable value that starts on the default. `` |
| the plan says 5 s | `[DOD-FAIL] capture-2.md lacks - The Undo window is 6 s.` |
| the plan loses the dock action | `` [DOD-FAIL] capture-2.md lacks - The dock also offers `Photograph {N} items` while core lists run items for the room `` |
| the old prototype difference is added to the plan | `[DOD-FAIL] capture-2.md still holds - an Undo window of 5 s where it shows 6 s` |
| the old process-death sentence is added to the plan | `[DOD-FAIL] capture-2.md still holds - A process death inside 5 s` |

All 72 gave these lines on the prototype of 2026-12-23. The node part passed on an unchanged copy.

## Size estimate
The prototype on f2d04314 changes 69 lines: 55 in `context/DESIGN.md`, 2 in `docs/UI-UX-ELEMENTS.md` and 12 in `plans/capture-2.md` by `git diff --numstat`.
The budget is the owner limit of 2026-12-22: 120 added plus deleted lines. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] adverse statuses on the last-shot panel, run action in the dock, Photo for at setup and a 6 s Undo window present`, then `0 contrast findings.`
- A required text counts only outside an HTML comment.
- The camera contract is the lines of `context/DESIGN.md` from the line that starts with `The camera view keeps the shutter as the largest control.` up to the next line that starts with `The shutter remains operable with TalkBack`, with LF line ends. Its SHA-256 is `6b858da93a3b5f0f496af1f3c4915094fe190bb3b5ee6f8e66a43b612edcde5b`.
- The issue 709 block is the lines of `plans/capture-2.md` from the line that starts with `Page contract of the photo run, setup and Undo` up to the next line that starts with `Wave 3 operations, one line each`. Its SHA-256 is `0873ba876e21116a7d822b86842fe3719bea687e1349ab4856eda49dea559a5c`.

## PR summary
### What
The design now stores an adverse status with one tap on the last-shot panel. It also adds the run action to the dock, `Photo for` to setup, and a 6 s Undo window. Part of #709.

### Why / Intent
A run photo rates the item `OK`. A tap on `Needs attention` then recorded nothing, so a flagged defect could stay `OK`.

### How / Behaviour
The panel offers each adverse status that core allows, and the photo run continues after a choice. If the save fails, the user takes `Try again` or `Keep recorded status`. Close and `Done` of a run focus the dock action.

### System impact
The change is documentation only. The screen cards of issue 706 build on this text.

### Security
Not applicable. The change adds no input, permission or dependency.

### Tests and review
The card check failed on the base and passes on the change. All 72 mutants fail with their registered line. R3 reviews the candidate.

### Risk
Low. The code keeps an Undo window of 5 s until T2-CAP2-UNDO-WINDOW-6S changes it. No screen offers Undo yet.

### Ownership
The aidlc loop owns this card.

### Docs
The change updates `context/DESIGN.md`, `docs/UI-UX-ELEMENTS.md` and `plans/capture-2.md`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | A script applied the 36 edit blocks to bfb80f7a in order; it stops unless each before text occurs exactly once. `git diff --numstat bfb80f7a 24957c3f` | 36 applied. `context/DESIGN.md` 29 and 26, `docs/UI-UX-ELEMENTS.md` 1 and 1, `plans/capture-2.md` 10 and 2: 69 lines, as in Size estimate |
| A2, A3 | the node part of the `dod_command` on 24957c3f | exit 0, `[DOD-PASS] adverse statuses on the last-shot panel, run action in the dock, Photo for at setup and a 6 s Undo window present` |
| A4 | `python -B scripts/check-contrast.py` in the same `dod_command` run | exit 0, `Checked 75 bindings, 0 contrast findings.` |
| A5 | RED: the `dod_command` on the base bfb80f7a, before any edit | exit 1, `[DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PRIVACY, RETAKE]` |
| A6 | the 72 mutants of the section Mutants on 24957c3f, each in its own scratch copy outside the repository, with the full `dod_command` | 72 of 72 exit 1 with the registered first line; no exception. The node part exits 0 on an unchanged copy |
- The mutant "the plan offers `OK` in place of the adverse statuses" changes the bullet of the issue 709 block. Master has since added a second sentence with the same words in another section of the plan.
- The change adds no guard in code. The mutants are the guard sweep of the DoD.
