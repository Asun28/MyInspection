---
id: T2-CAP2-PAGE-PHOTO-RUN
title: DESIGN.md replaces the camera review step with a one-tap save, a last-shot panel and a photo run of one room
status: merged
depends_on: [T2-CAP2-PAGE-ITEM-PHOTO]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - specs/tasks/T2-CAP2-PAGE-PHOTO-RUN.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall state that the shutter starts one single-flight save to the camera target, with no review step and no advance before core confirms the save.
  - R2. context/DESIGN.md shall state that a failed save keeps the target and the captured image and offers Try again.
  - R3. context/DESIGN.md shall define the photo run of one room, started by Photograph N items under EVERY_RATED_ITEM, over the run items that core lists in template order.
  - R4. context/DESIGN.md shall state that, when Rate OK on photo was on at the start of a photo run, one core operation attaches the photo and rates an unrated item OK, and never changes an existing rating.
  - R5. context/DESIGN.md shall state that, with Rate OK on photo off, a confirmed save attaches the photo and leaves an unrated item unrated, and that the shutter never changes a rating outside a photo run.
  - R6. context/DESIGN.md shall state that Retake keeps the target type and identity, the saved photo, the rating, the notes and the other photos of the target until core confirms the replacement.
  - R7. context/DESIGN.md shall state that Needs attention on the last-shot panel ends the photo run and opens that item in ATTENTION_EXPANDED with its photo kept.
  - R8. context/DESIGN.md shall state that the camera shows All N items photographed and Done after the last run item and does not close by itself.
  - R9. context/DESIGN.md shall state that the last-shot panel names its room or item target, and shows no item status and no Needs attention action for a room photo.
  - R10. context/DESIGN.md shall state that Close or Back during capture or save records a pending exit, which a confirmed save completes and a failed save cancels.
  - R11. context/DESIGN.md shall state that one imported photo in a photo run follows the rating rule and the advance of the shutter, and that a cancelled or failed import keeps the item.
  - R12. context/DESIGN.md shall state what activity recreation keeps without a second save, that a process restart restores confirmed evidence only, and where focus returns on Close and on Done.
  - R13. context/DESIGN.md and docs/UI-UX-ELEMENTS.md shall hold no CAMERA_REVIEW page, no DISCARD_CAPTURE overlay, no camera-review-bar component and no Use photo action.
  - R14. The session shall record the owner's answer to each question of the section Owner approval before it changes a line of a document.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - Any code, and any change to docs/inspection-app-requirements.md
non_goals:
  - "The core operations that the contract names (wave 3 of plans/capture-2.md)"
  - "Compose and CameraX code (wave 2b of plans/capture-2.md)"
  - "Compare panes on the camera (T2-CAP2-PAGE-COMPARE)"
acceptance:
  - "A1 [R14] Attempt evidence holds each question of the section Owner approval as asked, the owner's answer in the owner's words, its time and the session id, all recorded before the first document edit (reviewer-verified)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10][R11][R12][R13] The diff from the card's execution base applies every block of Replacement text exactly. No other document line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R5][R6][R7][R8][R9][R10][R11][R12][R13] The DoD finds its 28 required texts and none of its 12 removed texts in context/DESIGN.md; its 2 required texts and none of its 4 removed texts in docs/UI-UX-ELEMENTS.md; the camera contract of DESIGN.md equal to the registered text by SHA-256 (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - camera-last-shot:; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
  - "A6 [R13] The DoD rejects CAMERA_REVIEW, DISCARD_CAPTURE, camera-review-bar and Use photo in either document (dod)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint,N=C(10);const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(String.fromCharCode(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(String.fromCharCode(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['camera-last-shot'+C(58),'codeName'+C(58)+' CameraLastShot','LAST_SHOT_PANEL','SAVING, RUN_COMPLETE','actions'+C(58)+' [NEEDS_ATTENTION, PRIVACY, RETAKE]','The shutter starts one single-flight save of the photo to its evidence target, a room or an item; there is no review step.','If the save fails, the camera keeps the target and the captured image and offers '+B+'Try again'+B+'; nothing advances.','with no item status and no '+B+'Needs attention'+B,'Close or Back during capture or save records a pending exit.','Failure cancels it, keeps the target and the captured image, and focuses '+B+'Try again'+B+'.','with the same target type and identity','It keeps the saved photo and every other photo of the target, and for an item also its rating and its notes.','the replaced photo leaves the draft in the same core operation','Closing before a replacement starts keeps the old photo; a failed save keeps it too; a confirmed replacement stays saved.','It exists only under '+B+'EVERY_RATED_ITEM'+B+' and starts from '+B+'Photograph {N} items'+B+'.','Core lists the run items in template order'+C(58)+' the items of the room that are not suppressed, have no photo, are not rated '+B+'Not applicable'+B+' and do not use the room photo; unrated items are included.','When '+B+'Rate OK on photo'+B+' was on at the start of the run, each confirmed save attaches the photo and rates an unrated item '+B+'OK'+B+' in one core operation; it never changes an existing rating','With that default off, a confirmed save attaches the photo and leaves an unrated item unrated.',B+'Needs attention'+B+' on the last-shot panel ends the run and opens that item in '+B+'ATTENTION_EXPANDED'+B+' with its photo kept.','saves one imported photo to the current item under the same rating rule and the same advance; a cancelled or failed import keeps the item','After the last run item the camera shows '+B+'All {N} items photographed'+B+' and '+B+'Done'+B+' and does not close by itself.','Outside a photo run the shutter never changes a rating, and the camera stays on the same target until Close.','Activity recreation in the same process keeps the single-flight save, the captured image, the run position, the last confirmed photo and the Retake return target; it never submits the save again.','A process restart restores confirmed evidence only','For a photo run, Close and '+B+'Done'+B+' focus '+B+'Photograph {N} items'+B+', or the dock action when no run item remains.','For a single capture, Close focuses the control that opened the camera.',B+'Needs attention'+B+' on the last-shot panel focuses the detailed status of that item.','which starts the photo run'],['camera-review-bar','CameraReviewBar','CAMERA_REVIEW','DISCARD_CAPTURE','DISCARD_TEMP_PHOTO','Use photo','Use Photo','USE_PHOTO','tempAssetId','REVIEW_BAR','camera review','temporary captures are easy to undo']);ck('docs/UI-UX-ELEMENTS.md','UI-UX-ELEMENTS.md',[B+'camera-overlay-control'+B+C(12289)+B+'camera-last-shot'+B+C(12289)+B+'privacy-action'+B,B+'camera-shutter'+B+', '+B+'camera-last-shot'+B+' |'],['camera-review-bar','CAMERA_REVIEW','DISCARD_CAPTURE','Use photo']);sec('context/DESIGN.md','the camera contract of DESIGN.md','The camera view keeps the shutter as the largest control.','The shutter remains operable with TalkBack','d9abddcf483e30ab9ec3a30164459388d2de92f32edec1049ebb299e8543a346');console.log('[DOD-PASS] one-tap save, last-shot panel, photo run, Retake, exit and restore rules present; no camera review step')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text and the registered section text in context/DESIGN.md and docs/UI-UX-ELEMENTS.md. On base it exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 95
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-CAP2-PAGE-COMPARE continues the page contracts of wave 2a.
---

# T2-CAP2-PAGE-PHOTO-RUN

## Deliverable
`context/DESIGN.md` and `docs/UI-UX-ELEMENTS.md` state a camera that saves on one tap.
The review step, its page, its dialog and its component leave both documents.
A photo run takes one photo for each item of a room. The card changes two documents and no code.

## Why
U1 of `plans/capture-2.md` raises the required photos of one inspection from a few to about 92.
The deep review of 2026-12-12 sets the targets: 1 tap for a good item, and 1 s or less from the shutter to the next item.
`context/DESIGN.md` today needs three steps for each photo: the shutter, a review page and `Use photo`.
Prototype v3 shows the one-tap flow, and the owner answered "yes please" to the recommendations that held it.

## Owner approval (A1)
The session that runs this card asks the owner the questions below before it edits a line.
It shows the owner prototype v3 (`_local/prototype/myinspection-v1-prototype.html` in the main checkout) and the section Replacement text.
It records each question as asked, the owner's answer in the owner's words, the time and the session id in Attempt evidence.
Without the owner's words the card stops. An answer given before this card was registered does not count.
An answer that changes a rule is an owner amendment of this card (`aidlc card amend`), recorded before the edit.

1. Does one tap on the shutter save the photo, with no `Use photo` step?
2. Does `Photograph {N} items` start a photo run that takes the items of one room in template order?
3. Do only `Photograph {N} items` runs auto-advance and optionally rate `OK`, while single-item capture never rates and stays open until Close?
4. In a run, does a saved photo rate an unrated item `OK` while the default `Rate OK on photo` is on, and leave it unrated while the default is off?
5. Does importing one photo during a run apply the same automatic-rating rule as the shutter?
6. Does `Retake` replace the last photo, and does `Needs attention` on the last photo end the run and open that item?
7. After the last item, does the camera show `All {N} items photographed` and `Done` and stay open?

## Facts read on d61fc9bb (2026-12-13)
- `context/DESIGN.md` names the review step as the component `camera-review-bar`, the page `CAMERA_REVIEW`, the overlay `DISCARD_CAPTURE` and the dialog variant `DISCARD_TEMP_PHOTO`.
- It also names the step in the routes, the exit guards, the focus matrix and the camera prose. The removed texts of the DoD cover each place.
- `docs/UI-UX-ELEMENTS.md` names it in section 2.4 and in the page row `CAMERA_REVIEW`.
- `MainActivity` renders `SkeletonScreen`. Production camera capture and navigation wiring is absent. Camera ingestion already exists in `CameraPhotoIngestPipeline` of `:app`.
- `PhotoTarget` in `media/PhotoAssociation.kt` of `:core` separates a room target from an item target.
- An `inspection_item` row is created at the first `setItemStatus`, and `inspection_item.status` is `NOT NULL`. The insert of `Photo.sq` needs an existing item row or a `NULL` item id, which is a room photo.
- Prototype v3 rates an item `Good` on the shutter also outside a run, and returns to the room after one photo. This card does not keep either rule.
- `specs/android-module-boundaries.md` lines 25 and 30 name two separate commands: `InspectionCommands.save` for a room and `EvidenceCommands.attach` for a photo.
- No command attaches a photo and rates an item in one transaction. No command replaces a photo. No query lists run items.
- The tile state `TEMPORARY` of `photo-evidence-tile` stays. It covers a save in progress, and its rule "never appears as persisted evidence" stays true.

## What the blocks state
- **Save.** The shutter starts one single-flight save. Nothing advances before core confirms it. A failed save keeps the target and the image and offers `Try again`.
- **Exit during a save.** Close or Back records a pending exit. A confirmed save completes it. A failed save cancels it and focuses `Try again`.
- **Last-shot panel.** The new component `camera-last-shot` shows the last confirmed photo and names its target. An item photo has `Needs attention`; a room photo has none.
- **Photo run.** It exists only under `EVERY_RATED_ITEM`. Core lists the run items in template order, unrated items included.
- **Rating.** With `Rate OK on photo` on at the start of the run, one core operation attaches the photo and rates an unrated item `OK`. With it off, the item stays unrated.
- **Single capture.** Outside a photo run the shutter never changes a rating, and the camera stays on its target until Close.
- **Retake.** It replaces the last photo on the same target. The saved photo, the rating and the notes stay until core confirms the replacement.
- **Import in a run.** One imported photo counts for the current item under the same rating rule and the same advance.
- **End.** The camera shows `All {N} items photographed` and `Done` and does not close by itself.
- **Restore and focus.** Recreation keeps the save in progress and never submits it again. A process restart restores confirmed evidence only. Close returns focus to the control that opened the camera.
- **Removed.** `CAMERA_REVIEW`, `DISCARD_CAPTURE`, `DISCARD_TEMP_PHOTO`, `camera-review-bar` and `Use photo`.

## Core operations that the contract names
None of these exists on d61fc9bb. Wave 3 of `plans/capture-2.md` owns them, and a UI card of wave 2b depends on its wave 3 card.
- One command that attaches a photo to its target and, in a photo run with `Rate OK on photo` on, rates an unrated item in the same transaction.
- One command that replaces a photo of a room or an item on the same target, and removes the replaced photo from the draft in the same transaction.
- One query for the run items of a room, in template order.

The current model cannot persist an item photo before a rating exists.
Wave 3 must provide durable attachment by inspection, room instance and stable item ID.
That attachment must not invent a rating and must not turn the photo into room evidence.
A change that it needs in a frozen contract receives its version review before implementation.

## Replacement text
The fenced block below holds 29 edit blocks. Apply them in order.
- `[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
- `[after-line]` to `[insert]` is one full line that occurs exactly once. Put the lines from `[insert]` to `[end]` after it.
- `[delete-line]` to `[end]` is one full line that occurs exactly once. Remove it.
- A line number is that of the named file after the cards before this one, applied to d61fc9bb. A block without one follows an earlier block of this card.

```text
[edit 1] Front matter, component camera-capture-scaffold, regions (line 215)
file: context/DESIGN.md
[before]
    regions: [LIVE_PREVIEW, TOP_CONTROLS, OVERLAY_CONTROL, SHUTTER, REVIEW_BAR]
[after]
    regions: [LIVE_PREVIEW, TOP_CONTROLS, OVERLAY_CONTROL, SHUTTER, LAST_SHOT_PANEL]
[end]

[edit 2] Front matter, component camera-capture-scaffold, states (line 217)
file: context/DESIGN.md
[before]
    states: [OPENING, PREVIEW_READY, CAPTURING, REVIEW, COMMITTING, ERROR]
[after]
    states: [OPENING, PREVIEW_READY, CAPTURING, SAVING, RUN_COMPLETE, ERROR]
[end]

[edit 3] Front matter, component confirmation-dialog, variants (line 399)
file: context/DESIGN.md
[before]
    variants: [FINALIZE, DISCARD_TEMP_PHOTO, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]
[after]
    variants: [FINALIZE, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]
[end]

[edit 4] Front matter, component camera-review-bar becomes camera-last-shot (line 431)
file: context/DESIGN.md
[before]
  camera-review-bar:
    compose: Surface
    codeName: CameraReviewBar
[after]
  camera-last-shot:
    compose: Surface
    codeName: CameraLastShot
[end]

[edit 5] Front matter, component camera-last-shot, actions and states (line 436)
file: context/DESIGN.md
[before]
    actions: [RETAKE, PRIVACY, USE_PHOTO]
    states: [READY, COMMITTING, ERROR]
[after]
    actions: [NEEDS_ATTENTION, PRIVACY, RETAKE]
    states: [HIDDEN, READY, FAILED]
[end]

[edit 6] Experience principles, principle 5 (line 710)
file: context/DESIGN.md
[before]
Draft edits, inserted phrases, and temporary captures are easy to undo.
[after]
Draft edits, inserted phrases, and the last photo are easy to undo.
[end]

[edit 7] Page inventory, row CAMERA_REVIEW (line 816)
file: context/DESIGN.md
[delete-line]
| 3 | `CAMERA_REVIEW` | `inspections/{inspectionId}/camera-review/{tempAssetId}` | `CAMERA_TASK` | `CAMERA_CAPTURE` | Hidden | `T2-CAPTURE-UI` |
[end]

[edit 8] Page type contract, row CAMERA_TASK, persistent state and exit rule (line 831)
file: context/DESIGN.md
[before]
Persist temp asset ID only | Use Photo Pops to Capture; discard returns Preview; Close Pops to Capture |
[after]
Recreation keeps the target, the save in progress, the run position, the last confirmed photo and the Retake return target; a process restart restores confirmed evidence only | Close and `Done` Pop to Capture; an exit during a save waits for its result, and a failed save cancels the exit |
[end]

[edit 9] Core screen composition contract, row INSPECTION_CAPTURE, main content (line 851)
file: context/DESIGN.md
[before]
Room panorama, the safe bulk action under `ADVERSE_ONLY`, then the item stream
[after]
Room panorama, then `Photograph {N} items` under `EVERY_RATED_ITEM` or the safe bulk action under `ADVERSE_ONLY`, then the item stream
[end]

[edit 10] Core routes, row Take photo, return focus (line 995)
file: context/DESIGN.md
[before]
| Camera fade | Close → original Take photo button |
[after]
| Camera fade | Close → the control that opened the camera |
[end]

[edit 11] Core routes, new row after Take photo
file: context/DESIGN.md
[after-line]
| `Take photo` | Camera permission granted and the target accepts a photo | `PUSH` | `CAMERA_CAPTURE(targetType,targetId)` | Camera fade | Close → the control that opened the camera |
[insert]
| `Photograph N items` | Photo policy `EVERY_RATED_ITEM`; camera permission granted; core lists at least one run item | `PUSH` | `CAMERA_CAPTURE(targetType,targetId)` on the first run item, as a photo run | Camera fade | Close or `Done` → `Photograph N items`, or the dock action when no run item remains |
[end]

[edit 12] Core routes, row Camera shutter, and two new rows (line 996)
file: context/DESIGN.md
[before]
| Camera shutter | Camera state `PREVIEW_READY` | `PUSH` | `CAMERA_REVIEW(tempAssetId)` | Camera fade | Retake → shutter; Use photo → evidence thumbnail |
[after]
| Camera shutter | Camera state `PREVIEW_READY` | No route; save the photo, then show the last-shot panel | Same `CAMERA_CAPTURE` instance; in a photo run the next run item becomes the target after the confirmed save | None | Focus stays on the shutter |
| Last shot `Needs attention` | The last confirmed save has an item target | End an active photo run, then `POP` | `INSPECTION_CAPTURE` with the item of that photo in `ATTENTION_EXPANDED` | Camera fade | Detailed status of that item |
| Last shot `Retake` | The last save is confirmed | No route; the room or item of that photo becomes the camera target again | Same `CAMERA_CAPTURE` instance | None | Shutter |
[end]

[edit 13] Supporting routes and overlays, row Camera review Back (line 1033)
file: context/DESIGN.md
[delete-line]
| Camera review Back | `SHOW_DIALOG` | `DISCARD_CAPTURE` | Keep returns to review; Discard returns to shutter | Camera review Keep action |
[end]

[edit 14] Overlay and system-surface registry, row DISCARD_CAPTURE (line 1055)
file: context/DESIGN.md
[delete-line]
| `DISCARD_CAPTURE` | `ALERT_DIALOG` | `CAMERA_REVIEW` | `T2-CAPTURE-UI` | Keep restores camera review; discard focuses shutter | `dialog:discard-capture:keep` |
[end]

[edit 15] Overlay dismissal and interception, camera row (line 1081)
file: context/DESIGN.md
[before]
| Camera with uncommitted photo | No effect | Not applicable | Show `DISCARD_CAPTURE` dialog | Discard deletes temp bytes; Keep returns to review |
[after]
| Camera during capture or save | No effect | Not applicable | Records a pending exit | Close records a pending exit; success completes it; failure cancels it and focuses `Try again` |
[end]

[edit 16] Overlay dismissal and interception, order of exit guards (line 1084)
file: context/DESIGN.md
[before]
`COMMITTING` block → temporary camera bytes → unsaved task payload
[after]
`COMMITTING` block → a photo save in progress → unsaved task payload
[end]

[edit 17] Focus fallback matrix, camera rows (line 1116)
file: context/DESIGN.md
[before]
| Camera Use photo | New evidence thumbnail | `Photo added` |
[after]
| Camera confirms a photo save | The shutter | `Photo added`; in a photo run also the next item and its position |
| Camera Close or `Done` | Photo run: `Photograph {N} items`, or the dock action when no run item remains. Single capture: the control that opened the camera | None unless context changed |
[end]

[edit 18] Routine fast path, lead sentence (line 1152)
file: context/DESIGN.md
[before]
Routine uses an anomaly-first rhythm without weakening evidence rules:
[after]
Routine uses a photo-first rhythm under `EVERY_RATED_ITEM` and an anomaly-first rhythm under `ADVERSE_ONLY`, without weakening evidence rules:
[end]

[edit 19] Routine fast path, steps 2 to 4 (line 1155)
file: context/DESIGN.md
[before]
2. Review visible item names and mark exceptions `Needs attention`.
3. Under `ADVERSE_ONLY`, use `Mark {N} remaining items OK` for the still-unrated eligible items.
4. Complete the photo and note evidence that core reports as missing.
[after]
2. Under `EVERY_RATED_ITEM`, start the photo run with `Photograph {N} items` and take one photo for each item.
3. Review visible item names and mark exceptions `Needs attention`.
4. Under `ADVERSE_ONLY`, use `Mark {N} remaining items OK` for the still-unrated eligible items.
5. Complete the photo and note evidence that core reports as missing.
[end]

[edit 20] Navigation and structure component matrix, row camera-capture-scaffold (line 1642)
file: context/DESIGN.md
[before]
live preview, top controls, overlay, shutter, review bar | `OPENING / PREVIEW_READY / CAPTURING / REVIEW / COMMITTING / ERROR` | Preview is edge-to-edge; capture and commit are single-flight; error keeps Import or Retake available
[after]
live preview, top controls, overlay, shutter, last-shot panel | `OPENING / PREVIEW_READY / CAPTURING / SAVING / RUN_COMPLETE / ERROR` | Preview is edge-to-edge; capture and save are single-flight; nothing advances before core confirms the save; a failed save keeps the target and the captured image and offers `Try again` or Import; an exit during a save waits for its result
[end]

[edit 21] Feedback and decision component matrix, row confirmation-dialog, variants (line 1680)
file: context/DESIGN.md
[before]
`FINALIZE / DISCARD_TEMP_PHOTO / CLEAR_CONTACT / REMOVE_LOCAL_MEDIA`
[after]
`FINALIZE / CLEAR_CONTACT / REMOVE_LOCAL_MEDIA`
[end]

[edit 22] Camera component matrix, row camera-review-bar becomes camera-last-shot (line 1690)
file: context/DESIGN.md
[before]
| `camera-review-bar` | Retake, privacy, Use photo | `READY / COMMITTING / ERROR` | Use photo is primary; commit error retains temp and exposes Retry | Entry focuses preview heading; success focuses new evidence tile | `Surface` |
[after]
| `camera-last-shot` | thumbnail, target name, privacy action, `Retake`; for an item target also the recorded status and `Needs attention` | `HIDDEN / READY / FAILED` | Shows the photo of the last confirmed save and names its room or item; `FAILED` keeps the captured image and offers `Try again`; `Needs attention` and `Retake` act on the target of that photo only | One group after the shutter in focus order; a confirmed save announces `Photo added` once | `Surface` |
[end]

[edit 23] Inspection item card, new paragraph after the photo policy paragraph (line 1813)
file: context/DESIGN.md
[before]
`Mark remaining items OK` is offered only under `ADVERSE_ONLY`.
[after]
`Mark remaining items OK` is offered only under `ADVERSE_ONLY`.

Under `EVERY_RATED_ITEM` the place of the bulk action holds `Photograph {N} items`, which starts the photo run. `{N}` is the number of run items that core lists for the room.
[end]

[edit 24] Buttons and selection controls, button labels (line 1821)
file: context/DESIGN.md
[before]
`Take room photo`, `Mark remaining items OK`,
[after]
`Take room photo`, `Photograph 12 items`, `Mark remaining items OK`,
[end]

[edit 25] Photos and camera, camera paragraph and four new paragraphs (line 1835)
file: context/DESIGN.md
[before]
Capture first creates a temporary asset. The review step then shows the rotation-correct preview, source/time, `Retake`, privacy flag, and `Use photo`; only `Use photo` associates it with evidence. System Back from this review confirms discarding the temporary capture.
[after]
The shutter starts one single-flight save of the photo to its evidence target, a room or an item; there is no review step. When core confirms the save, the last-shot panel shows the saved photo and names its target. For an item photo it shows the item name, the recorded status, `Needs attention`, the privacy flag, and `Retake`. For a room photo it shows the room name, the privacy flag, and `Retake`, with no item status and no `Needs attention`. If the save fails, the camera keeps the target and the captured image and offers `Try again`; nothing advances.

Close or Back during capture or save records a pending exit. Success completes the exit. Failure cancels it, keeps the target and the captured image, and focuses `Try again`.

`Retake` replaces the photo of the last confirmed save. It makes the room or item of that photo the camera target again, with the same target type and identity. It keeps the saved photo and every other photo of the target, and for an item also its rating and its notes. When core confirms the replacement, the replaced photo leaves the draft in the same core operation, and a photo run continues at the item it had reached. Closing before a replacement starts keeps the old photo; a failed save keeps it too; a confirmed replacement stays saved.

A **photo run** takes one photo for each item of the current room that still needs an item photo. It exists only under `EVERY_RATED_ITEM` and starts from `Photograph {N} items`. Core lists the run items in template order: the items of the room that are not suppressed, have no photo, are not rated `Not applicable` and do not use the room photo; unrated items are included. The camera names the current item and its position, such as `Oven, 3 of 12`. When `Rate OK on photo` was on at the start of the run, each confirmed save attaches the photo and rates an unrated item `OK` in one core operation; it never changes an existing rating, and core chooses the stored status that `OK` stands for under the inspection type. With that default off, a confirmed save attaches the photo and leaves an unrated item unrated. The camera then moves to the next run item. `Needs attention` on the last-shot panel ends the run and opens that item in `ATTENTION_EXPANDED` with its photo kept. `Import` in a run saves one imported photo to the current item under the same rating rule and the same advance; a cancelled or failed import keeps the item. After the last run item the camera shows `All {N} items photographed` and `Done` and does not close by itself. Outside a photo run the shutter never changes a rating, and the camera stays on the same target until Close.

Activity recreation in the same process keeps the single-flight save, the captured image, the run position, the last confirmed photo and the Retake return target; it never submits the save again. A process restart restores confirmed evidence only: the app returns through `Continue inspection`, the room shows the photos that core confirmed, and `Photograph {N} items` counts the run items that remain. For a photo run, Close and `Done` focus `Photograph {N} items`, or the dock action when no run item remains. For a single capture, Close focuses the control that opened the camera. `Needs attention` on the last-shot panel focuses the detailed status of that item. Without camera permission `Photograph {N} items` follows the fixed permission flow, and Import on each photo tile stays available.
[end]

[edit 26] Accessibility contract, focus bullet (line 1886)
file: context/DESIGN.md
[before]
after sheets, dialogs, camera review, and error correction
[after]
after sheets, dialogs, the camera, and error correction
[end]

[edit 27] Section 2.4, element list (line 39)
file: docs/UI-UX-ELEMENTS.md
[before]
`camera-overlay-control`、`camera-review-bar`、`privacy-action`
[after]
`camera-overlay-control`、`camera-last-shot`、`privacy-action`
[end]

[edit 28] Section 3, row CAMERA_CAPTURE (line 72)
file: docs/UI-UX-ELEMENTS.md
[before]
| `camera-capture-scaffold`, `camera-control`, `camera-shutter` | `camera-overlay-control`, `recovery-panel`;
[after]
| `camera-capture-scaffold`, `camera-control`, `camera-shutter`, `camera-last-shot` | `camera-overlay-control`, `privacy-action`, `recovery-panel`;
[end]

[edit 29] Section 3, row CAMERA_REVIEW (line 73)
file: docs/UI-UX-ELEMENTS.md
[delete-line]
| `CAMERA_REVIEW` | 审核临时照片再提交为证据 | `camera-capture-scaffold`, `media-preview`, `camera-review-bar`, `privacy-action`, `metadata-row` | `task-progress-card`, `recovery-panel`, `confirmation-dialog`（丢弃临时照片） | `T2-CAPTURE-UI` |
[end]
```

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| `camera-last-shot:` to `camera-shot:` in the front matter | `[DOD-FAIL] DESIGN.md lacks - camera-last-shot:` |
| "there is no review step" to "there is a review step" | `[DOD-FAIL] DESIGN.md lacks - The shutter starts one single-flight save of the photo to its evidence target, a room or an item; there is no review step.` |
| a failed save discards the captured image | `` [DOD-FAIL] DESIGN.md lacks - If the save fails, the camera keeps the target and the captured image and offers `Try again`; nothing advances. `` |
| the room-photo panel no longer excludes item status and `Needs attention` | `` [DOD-FAIL] DESIGN.md lacks - with no item status and no `Needs attention` `` |
| Close during a save closes the camera at once | `[DOD-FAIL] DESIGN.md lacks - Close or Back during capture or save records a pending exit.` |
| a failed save no longer cancels a pending exit | `` [DOD-FAIL] DESIGN.md lacks - Failure cancels it, keeps the target and the captured image, and focuses `Try again`. `` |
| Retake loses "with the same target type and identity" | `[DOD-FAIL] DESIGN.md lacks - with the same target type and identity` |
| Retake deletes the saved photo first | `[DOD-FAIL] DESIGN.md lacks - It keeps the saved photo and every other photo of the target, and for an item also its rating and its notes.` |
| "a confirmed replacement stays saved" to "is undone" | `[DOD-FAIL] DESIGN.md lacks - Closing before a replacement starts keeps the old photo; a failed save keeps it too; a confirmed replacement stays saved.` |
| the photo run also exists under `ADVERSE_ONLY` | `` [DOD-FAIL] DESIGN.md lacks - It exists only under `EVERY_RATED_ITEM` and starts from `Photograph {N} items`. `` |
| "unrated items are included" to "unrated items are excluded" | `` [DOD-FAIL] DESIGN.md lacks - Core lists the run items in template order: the items of the room that are not suppressed, have no photo, are not rated `Not applicable` and do not use the room photo; unrated items are included. `` |
| run items "in template order" to "in any order" | `` [DOD-FAIL] DESIGN.md lacks - Core lists the run items in template order: the items of the room that are not suppressed, have no photo, are not rated `Not applicable` and do not use the room photo; unrated items are included. `` |
| the rating no longer depends on `Rate OK on photo` | `` [DOD-FAIL] DESIGN.md lacks - When `Rate OK on photo` was on at the start of the run, each confirmed save attaches the photo and rates an unrated item `OK` in one core operation; it never changes an existing rating `` |
| "it never changes an existing rating" to "it replaces an existing rating" | `` [DOD-FAIL] DESIGN.md lacks - When `Rate OK on photo` was on at the start of the run, each confirmed save attaches the photo and rates an unrated item `OK` in one core operation; it never changes an existing rating `` |
| with the default off a save still rates the item | `[DOD-FAIL] DESIGN.md lacks - With that default off, a confirmed save attaches the photo and leaves an unrated item unrated.` |
| `Needs attention` on the last shot continues the run | `` [DOD-FAIL] DESIGN.md lacks - `Needs attention` on the last-shot panel ends the run and opens that item in `ATTENTION_EXPANDED` with its photo kept. `` |
| Import in a run follows another rule | `[DOD-FAIL] DESIGN.md lacks - saves one imported photo to the current item under the same rating rule and the same advance; a cancelled or failed import keeps the item` |
| "does not close by itself" to "closes by itself" | `` [DOD-FAIL] DESIGN.md lacks - After the last run item the camera shows `All {N} items photographed` and `Done` and does not close by itself. `` |
| the shutter rates an item outside a photo run | `[DOD-FAIL] DESIGN.md lacks - Outside a photo run the shutter never changes a rating, and the camera stays on the same target until Close.` |
| recreation submits the save again | `[DOD-FAIL] DESIGN.md lacks - Activity recreation in the same process keeps the single-flight save, the captured image, the run position, the last confirmed photo and the Retake return target; it never submits the save again.` |
| a process restart restores the captured image | `[DOD-FAIL] DESIGN.md lacks - A process restart restores confirmed evidence only` |
| the photo run returns focus to the shutter | `` [DOD-FAIL] DESIGN.md lacks - For a photo run, Close and `Done` focus `Photograph {N} items`, or the dock action when no run item remains. `` |
| a single capture returns focus to the page heading | `[DOD-FAIL] DESIGN.md lacks - For a single capture, Close focuses the control that opened the camera.` |
| `Needs attention` on the last shot returns focus to the shutter | `` [DOD-FAIL] DESIGN.md lacks - `Needs attention` on the last-shot panel focuses the detailed status of that item. `` |
| another word of the camera contract: `Oven, 3 of 12` to `Oven` | `[DOD-FAIL] the camera contract of DESIGN.md differs from its registered text` |
| a required sentence of `context/DESIGN.md` put inside an HTML comment: "Close or Back during capture or save records a pending exit." | `[DOD-FAIL] DESIGN.md lacks - Close or Back during capture or save records a pending exit.` |
| a page row for `CAMERA_REVIEW` added | `[DOD-FAIL] DESIGN.md still holds - CAMERA_REVIEW` |
| a line with "Use photo" added | `[DOD-FAIL] DESIGN.md still holds - Use photo` |
| `camera-last-shot` removed from the element list of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `camera-overlay-control`、`camera-last-shot`、`privacy-action` `` |
| `camera-last-shot` removed from the `CAMERA_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `camera-shutter`, `camera-last-shot` \| `` |
| a row for `CAMERA_REVIEW` added to `docs/UI-UX-ELEMENTS.md` | `[DOD-FAIL] UI-UX-ELEMENTS.md still holds - CAMERA_REVIEW` |
| a line with `DISCARD_CAPTURE` added to `docs/UI-UX-ELEMENTS.md` | `[DOD-FAIL] UI-UX-ELEMENTS.md still holds - DISCARD_CAPTURE` |
| a line with "Use photo" added to `docs/UI-UX-ELEMENTS.md` | `[DOD-FAIL] UI-UX-ELEMENTS.md still holds - Use photo` |
| a line with `camera-review-bar` added to `context/DESIGN.md` | `[DOD-FAIL] DESIGN.md still holds - camera-review-bar` |
| a line with `DISCARD_CAPTURE` added to `context/DESIGN.md` | `[DOD-FAIL] DESIGN.md still holds - DISCARD_CAPTURE` |
| a line with `camera-review-bar` added to `docs/UI-UX-ELEMENTS.md` | `[DOD-FAIL] UI-UX-ELEMENTS.md still holds - camera-review-bar` |

All 36 gave these lines on a sketch of this card on d61fc9bb (2026-12-13). The unchanged sketch exited 0.
The trial also read the blocks back from this card file and applied them to the documents before this card. The result equals the sketch byte for byte.

## Size estimate
A complete sketch on d61fc9bb changes 73 lines: 68 in `context/DESIGN.md` (40 added, 28 deleted), 5 in `docs/UI-UX-ELEMENTS.md` (2 added, 3 deleted).
The sketch applies this card after the sketches of the cards before it.
The budget of 95 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] one-tap save, last-shot panel, photo run, Retake, exit and restore rules present; no camera review step`
- A required text and a dated statement count only outside an HTML comment. The check reads `<!--` as the start of a comment wherever it stands, also inside a code span or a code fence, up to the next `-->`. On d61fc9bb no document of this card holds `<!--`.
- The DoD also compares the camera contract of DESIGN.md with its registered text by SHA-256 (`d9abddcf483e30ab9ec3a30164459388d2de92f32edec1049ebb299e8543a346`). The text is the lines of `context/DESIGN.md` from the line that starts with `The camera view keeps the shutter as the largest control.` up to the next line that starts with `The shutter remains operable with TalkBack`, with LF line ends.

## PR summary
### What
`context/DESIGN.md` and `docs/UI-UX-ELEMENTS.md` state a camera that saves on one tap. The review step, its page, its dialog and its component leave both documents.

### Why / Intent
U1 of `plans/capture-2.md` asks for a photo of every rated item. One tap for a good item keeps that work fast.

### How / Behaviour
The card applies 29 fixed text blocks. A photo run of one room takes one photo for each item in template order. With `Rate OK on photo` on, a saved photo rates an unrated item `OK`.

### System impact
Two documents change. No code, screen or data changes.

### Security
No security impact. The last-shot panel keeps the privacy action.

### Tests and review
The DoD finds 30 required texts and no removed text, and checks the camera contract by SHA-256. It failed on the base and passes on the candidate. Thirty-six mutants each made it fail with the expected line.

### Risk
Low. The contract names core operations that wave 3 supplies later.

### Ownership
The owner answered the seven questions of the card on 2026-12-13. No answer changed a rule.

### Docs
The two documents are the deliverable. The next page-contract card is T2-CAP2-PAGE-COMPARE.

## Attempt evidence

### Owner approval A1 (recorded before the first document edit)
Session: 462b5ede-134c-4cb5-9979-2899f1eac675. Time of all answers: 2026-12-13T20:12:07Z, asked in two rounds (questions 1 to 4, then 5 to 7).
Before asking, the session pointed the owner to prototype v3 (`_local/prototype/myinspection-v1-prototype.html`) and to the section Replacement text.
The card was registered before these answers. The owner added no note. No answer changes a rule, so no amendment is recorded.

| # | Question as asked | Owner's answer |
|---|---|---|
| 1 | does one tap on the shutter save the photo, with no `Use photo` step? | "Yes, as drafted" |
| 2 | does `Photograph {N} items` start a photo run that takes the items of one room in template order? | "Yes, as drafted" |
| 3 | do only `Photograph {N} items` runs auto-advance and optionally rate `OK`, while single-item capture never rates and stays open until Close? | "Yes, as drafted" |
| 4 | in a run, does a saved photo rate an unrated item `OK` while the default `Rate OK on photo` is on, and leave it unrated while the default is off? | "Yes, as drafted" |
| 5 | does importing one photo during a run apply the same automatic-rating rule as the shutter? | "Yes, as drafted" |
| 6 | does `Retake` replace the last photo, and does `Needs attention` on the last photo end the run and open that item? | "Yes, as drafted" |
| 7 | after the last item, does the camera show `All {N} items photographed` and `Done` and stay open? | "Yes, as drafted" |

### RED (A4)
On base aecf31e4 the DoD exits 1 with `[DOD-FAIL] DESIGN.md lacks - camera-last-shot:`.

### Edit
A script applied the 29 blocks of Replacement text in order; each [before], [after-line] and [delete-line] text occurred exactly once. The diff is 42 added and 31 deleted lines: 40/28 in `context/DESIGN.md`, 2/3 in `docs/UI-UX-ELEMENTS.md`.

### Guard sweep (A5)
Each mutant ran in its own scratch copy of both candidate documents outside the repository. The unchanged copy exits 0 with `[DOD-PASS]`. Each mutant exits 1 with the line that the section Mutants names; the script compared each line exactly.

| # | Mutant | Exit | Line |
|---|---|---|---|
| 1 | `camera-last-shot:` to `camera-shot:` in the front matter | 1 | as the section Mutants names, matched exactly |
| 2 | "there is no review step" to "there is a review step" | 1 | as the section Mutants names, matched exactly |
| 3 | a failed save discards the captured image | 1 | as the section Mutants names, matched exactly |
| 4 | the room-photo panel no longer excludes item status and `Needs attention` | 1 | as the section Mutants names, matched exactly |
| 5 | Close during a save closes the camera at once | 1 | as the section Mutants names, matched exactly |
| 6 | a failed save no longer cancels a pending exit | 1 | as the section Mutants names, matched exactly |
| 7 | Retake loses "with the same target type and identity" | 1 | as the section Mutants names, matched exactly |
| 8 | Retake deletes the saved photo first | 1 | as the section Mutants names, matched exactly |
| 9 | "a confirmed replacement stays saved" to "is undone" | 1 | as the section Mutants names, matched exactly |
| 10 | the photo run also exists under `ADVERSE_ONLY` | 1 | as the section Mutants names, matched exactly |
| 11 | "unrated items are included" to "unrated items are excluded" | 1 | as the section Mutants names, matched exactly |
| 12 | run items "in template order" to "in any order" | 1 | as the section Mutants names, matched exactly |
| 13 | the rating no longer depends on `Rate OK on photo` | 1 | as the section Mutants names, matched exactly |
| 14 | "it never changes an existing rating" to "it replaces an existing rating" | 1 | as the section Mutants names, matched exactly |
| 15 | with the default off a save still rates the item | 1 | as the section Mutants names, matched exactly |
| 16 | `Needs attention` on the last shot continues the run | 1 | as the section Mutants names, matched exactly |
| 17 | Import in a run follows another rule | 1 | as the section Mutants names, matched exactly |
| 18 | "does not close by itself" to "closes by itself" | 1 | as the section Mutants names, matched exactly |
| 19 | the shutter rates an item outside a photo run | 1 | as the section Mutants names, matched exactly |
| 20 | recreation submits the save again | 1 | as the section Mutants names, matched exactly |
| 21 | a process restart restores the captured image | 1 | as the section Mutants names, matched exactly |
| 22 | the photo run returns focus to the shutter | 1 | as the section Mutants names, matched exactly |
| 23 | a single capture returns focus to the page heading | 1 | as the section Mutants names, matched exactly |
| 24 | `Needs attention` on the last shot returns focus to the shutter | 1 | as the section Mutants names, matched exactly |
| 25 | another word of the camera contract: `Oven, 3 of 12` to `Oven` | 1 | as the section Mutants names, matched exactly |
| 26 | a required sentence of `context/DESIGN.md` put inside an HTML comment: "Close or Back during capture or save records a pending exit." | 1 | as the section Mutants names, matched exactly |
| 27 | a page row for `CAMERA_REVIEW` added | 1 | as the section Mutants names, matched exactly |
| 28 | a line with "Use photo" added | 1 | as the section Mutants names, matched exactly |
| 29 | `camera-last-shot` removed from the element list of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 30 | `camera-last-shot` removed from the `CAMERA_CAPTURE` row of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 31 | a row for `CAMERA_REVIEW` added to `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 32 | a line with `DISCARD_CAPTURE` added to `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 33 | a line with "Use photo" added to `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 34 | a line with `camera-review-bar` added to `context/DESIGN.md` | 1 | as the section Mutants names, matched exactly |
| 35 | a line with `DISCARD_CAPTURE` added to `context/DESIGN.md` | 1 | as the section Mutants names, matched exactly |
| 36 | a line with `camera-review-bar` added to `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |

### DoD
`dod_command` from the worktree root: exit 0, `[DOD-PASS] one-tap save, last-shot panel, photo run, Retake, exit and restore rules present; no camera review step`.

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | Section Owner approval A1 above, committed in 0e28f44f before the first document edit | Recorded |
| A2 | A script applied the 29 blocks read from this card; each [before], [after-line] or [delete-line] text occurred exactly once. `git diff aecf31e4 -- context docs`: 42 added, 31 deleted, as the sketch | Applied, 73 lines |
| A3 | `dod_command` on the candidate | exit 0, `[DOD-PASS] one-tap save, last-shot panel, photo run, Retake, exit and restore rules present; no camera review step` |
| A4 | `dod_command` on base aecf31e4 | exit 1, `[DOD-FAIL] DESIGN.md lacks - camera-last-shot:` |
| A5 | Guard sweep table above, one copy each outside the repository | 36 of 36 exit 1 with the named line; unchanged copy exits 0 |
| A6 | Guard sweep mutants 27, 28 and 31 to 36 add CAMERA_REVIEW, DISCARD_CAPTURE, camera-review-bar or Use photo to either document | Each exits 1 with the `still holds` line |
