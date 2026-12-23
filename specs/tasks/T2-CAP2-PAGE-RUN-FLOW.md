---
id: T2-CAP2-PAGE-RUN-FLOW
title: DESIGN.md lets a photo run skip an item, starts a run from the room photo panel and keeps each compare pane at least 144dp wide
status: todo
depends_on: [T2-CAP2-PAGE-RUN-STATUS]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - plans/capture-2.md
  - specs/tasks/T2-CAP2-PAGE-RUN-FLOW.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall state that Skip in a photo run moves to the next run item without a save, changes no rating, note or photo, and leaves the item a run item.
  - R2. context/DESIGN.md shall state that Skip shows only while a photo run has a current item, and starts only when no capture, save or Retake is in progress and no failed save waits.
  - R3. context/DESIGN.md shall state the focus, the announcement, the glyph and the accessible name of Skip.
  - R4. context/DESIGN.md shall state that a photo run with a skipped item ends with the number of run items photographed out of the number of run items at its start, each item counted once.
  - R5. context/DESIGN.md shall state that the last-shot panel of a room photo offers Photograph N items outside a photo run while core lists run items for the room, and that this starts the photo run in the same camera.
  - R6. context/DESIGN.md shall state that no compare pane is narrower than 144dp, that SIDE_BY_SIDE renders as STACKED where one would be, and that the layout choice keeps its value.
  - R7. plans/capture-2.md shall state the rules of R1, R5 and R6 and that the screen cards of issue 706 wait for this card.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - Any code, and any change to docs/
non_goals:
  - "The adverse statuses on the last-shot panel, the run action of the dock, `Photo for` at setup and the 6 s Undo window (T2-CAP2-PAGE-RUN-STATUS)"
  - "The screens (issue 706)"
acceptance:
  - "A1 [R1][R2][R3][R4][R5][R6][R7] The diff from the card's execution base applies every block of Replacement text exactly. No other line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7] The DoD finds its 22 required texts in context/DESIGN.md and 2 in plans/capture-2.md, and finds the camera contract of DESIGN.md and the issue 709 block of capture-2.md equal to their registered texts by SHA-256 (dod)."
  - "A3 [R4] The DoD finds the old end-of-run sentence nowhere in context/DESIGN.md (dod)."
  - "A4 scripts/check-contrast.py reports 0 contrast findings on the changed front matter (dod)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PHOTO_RUN, PRIVACY, RETAKE]; Attempt evidence holds the exit code and the line."
  - "A6 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and the node part passes on an unchanged copy; Attempt evidence holds the count and each exception (reviewer-verified)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint;const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(C(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(C(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(C(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['actions'+C(58)+' [ADVERSE_STATUS, PHOTO_RUN, PRIVACY, RETAKE]','| Last shot '+B+'Photograph N items'+B+' | The last confirmed photo has a room target; no photo run is active; core lists at least one run item; no capture, save or '+B+'Retake'+B+' is in progress and no failed save waits | No route; start a photo run on the first run item | Same '+B+'CAMERA_CAPTURE'+B+' instance | None | Shutter |','| Camera '+B+'Skip'+B+' | An active photo run with a current item; no capture, save or '+B+'Retake'+B+' is in progress and no failed save waits | No route; the next run item becomes the target | Same '+B+'CAMERA_CAPTURE'+B+' instance | None | '+B+'Skip'+B+', or '+B+'Done'+B+' after the last run item |','| Camera '+B+'Skip'+B+' | '+B+'Skip'+B+', or '+B+'Done'+B+' after the last run item | The next item and its position, or the completion message after the last run item |','CLOSE / IMPORT / SKIP'+B,B+'SKIP'+B+' shows only while a photo run has a current item',B+'Photo added'+B+'; in a photo run also the next item and its position, or the completion message after the last run item','for a room target outside a photo run also '+B+'Photograph {N} items'+B+' while core lists run items','no pane is narrower than '+B+'144dp'+B+', and '+B+'SIDE_BY_SIDE'+B+' renders as '+B+'STACKED'+B+' where one would be','after a capture nothing advances before core confirms the save;','Outside a photo run, while core lists run items for the room, it also shows '+B+'Photograph {N} items'+B+', which starts the photo run in the same camera.',B+'Skip'+B+' also moves to the next run item, without a save.','It changes no rating, note or photo, and the skipped item stays a run item that '+B+'Photograph {N} items'+B+' counts.','its accessible name reads '+B+'Skip this item'+B,'or '+B+'{P} of {N} items photographed'+B+' when an item was skipped, and does not close by itself.',B+'{N}'+B+' is the number of run items at the start of the run, also in each position.',B+'{P}'+B+' counts the run items with a confirmed photo in this run, each item once.','until Close or the start of a photo run.','the chosen status, the run position and its counts,','of a failed save, the run position and its counts,','A pane is never narrower than '+B+'144dp'+B+'.','the panes render as '+B+'STACKED'+B+' and the layout choice keeps its value.'],['shows '+B+'All {N} items photographed'+B+' and '+B+'Done'+B+' and does']);ck('plans/capture-2.md','capture-2.md',['It saves nothing, changes no rating, note or photo, and leaves the item a run item','drafted after T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW have merged'],[]);sec('context/DESIGN.md','the camera contract of DESIGN.md','The camera view keeps the shutter as the largest control.','The shutter remains operable with TalkBack','9b5e974082bb2b75806648c6158f8e899dad8152ba2bc32451fe1552f8ab8aff');sec('plans/capture-2.md','the issue 709 block of capture-2.md','Page contract of the photo run, setup and Undo','Wave 3 operations, one line each','6081819149f84a0755a8480ca0a54a73b752a6073c2184aa5e13472f9348955b');console.log('[DOD-PASS] Skip in a photo run, run start on the room photo panel and the 144dp compare pane minimum present')" && python -B scripts/check-contrast.py
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text, the registered camera contract and the registered plan block. check-contrast.py then prints 0 contrast findings. On base the node check exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 120
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line.
doc_sync: None after merge. The registration commit adds the card rows to section 7 of plans/capture-2.md.
---

# T2-CAP2-PAGE-RUN-FLOW

## Deliverable
`context/DESIGN.md` closes gaps 3, 4 and 5 of issue #709: `Skip` in a photo run, a run start on the room photo panel, and a minimum pane width in compare mode.
`plans/capture-2.md` holds the same rules for the screen cards.

## Why
Gap 3: an item that the user cannot photograph now stops a photo run. The only exit is `Close`, and the next run starts at the same item.
Gap 4: after a room photo the user closes the camera, finds `Photograph {N} items` and opens the camera again.
Gap 5: two panes side by side on a narrow phone are too small to compare.
No capture or compare screen exists yet, so each fix is contract text now and a screen change after #706.

## Design points settled with Codex
- `Skip` is an own control. It never saves, so the item stays a run item and the next run offers it again.
- `Skip` does not start while a save fails, because it would drop the captured image or the chosen status.
- The total number of run items is fixed at its start, so the position and the completion message agree after a `Skip`.
- The room photo panel hides the run action inside a run, so a tap cannot start the run a second time.
- A narrow screen changes only the rendering of the compare panes. The stored layout choice stays for a wider window.

## Facts read on f2d04314 (2026-12-23)
- Core lists the run items from the stored photos and ratings. A skipped item has no new row, so it stays a run item with no core change.
- The issue lets fixes 3 to 5 wait for the device acceptance. This card puts them in the contract first, so the #706 screens are built once.
- No script or test reads the section hashes of the merged page-contract cards.

## Overlaps
- T2-CAP2-PAGE-RUN-STATUS changes the same rows and paragraphs. This card starts after it has merged, and its before-texts are the texts of that card.
- T0-CONTRAST-CI-CONTRACT (running) changes other lines of `context/DESIGN.md`. The plan revision of issue #703 changes other lines of `plans/capture-2.md`.

## Replacement text
The fenced block below holds 16 edit blocks. Apply them in order.
`[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
A line number is that of the file on f2d04314 with T2-CAP2-PAGE-RUN-STATUS applied.

```text
[edit 1] Front matter, component camera-last-shot, actions (line 436)
file: context/DESIGN.md
[before]
    actions: [ADVERSE_STATUS, PRIVACY, RETAKE]
[after]
    actions: [ADVERSE_STATUS, PHOTO_RUN, PRIVACY, RETAKE]
[end]

[edit 2] Page type table, row CAMERA_TASK, recreation (line 837)
file: context/DESIGN.md
[before]
the chosen status of a failed save, the run position,
[after]
the chosen status of a failed save, the run position and its counts,
[end]

[edit 3] Core routes, two new rows before the row Last shot Retake (line 1032)
file: context/DESIGN.md
[before]
| Last shot `Retake` | A confirmed photo is shown; no capture or save is in progress and no failed save waits |
[after]
| Last shot `Photograph N items` | The last confirmed photo has a room target; no photo run is active; core lists at least one run item; no capture, save or `Retake` is in progress and no failed save waits | No route; start a photo run on the first run item | Same `CAMERA_CAPTURE` instance | None | Shutter |
| Camera `Skip` | An active photo run with a current item; no capture, save or `Retake` is in progress and no failed save waits | No route; the next run item becomes the target | Same `CAMERA_CAPTURE` instance | None | `Skip`, or `Done` after the last run item |
| Last shot `Retake` | A confirmed photo is shown; no capture or save is in progress and no failed save waits |
[end]

[edit 4] Focus fallback matrix, row Camera confirms a photo save (line 1153)
file: context/DESIGN.md
[before]
`Photo added`; in a photo run also the next item and its position |
[after]
`Photo added`; in a photo run also the next item and its position, or the completion message after the last run item |
[end]

[edit 5] Focus fallback matrix, new camera row (line 1155)
file: context/DESIGN.md
[before]
| Camera Close or `Done` | Photo run:
[after]
| Camera `Skip` | `Skip`, or `Done` after the last run item | The next item and its position, or the completion message after the last run item |
| Camera Close or `Done` | Photo run:
[end]

[edit 6] Navigation and structure component matrix, row camera-capture-scaffold (line 1682)
file: context/DESIGN.md
[before]
nothing advances before core confirms the save;
[after]
after a capture nothing advances before core confirms the save;
[end]

[edit 7] Camera component matrix, row camera-control (line 1727)
file: context/DESIGN.md
[before]
`FLASH / OVERLAY / COMPARE / CLOSE / IMPORT`; `OFF / ON / PRESSED / FOCUSED / DISABLED` | Uses 64% black scrim and white icon on every frame |
[after]
`FLASH / OVERLAY / COMPARE / CLOSE / IMPORT / SKIP`; `OFF / ON / PRESSED / FOCUSED / DISABLED` | Uses 64% black scrim and white icon on every frame; `SKIP` shows only while a photo run has a current item |
[end]

[edit 8] Camera component matrix, row camera-last-shot (line 1730)
file: context/DESIGN.md
[before]
one `status-choice` for each adverse status | `HIDDEN / READY / FAILED` |
[after]
one `status-choice` for each adverse status; for a room target outside a photo run also `Photograph {N} items` while core lists run items | `HIDDEN / READY / FAILED` |
[end]

[edit 9] History, evidence, and media component matrix, row compare-panes (line 1782)
file: context/DESIGN.md
[before]
Earlier panes follow the selection order; a ready pane
[after]
Earlier panes follow the selection order; no pane is narrower than `144dp`, and `SIDE_BY_SIDE` renders as `STACKED` where one would be; a ready pane
[end]

[edit 10] Photos and camera, last-shot panel of a room photo (line 1880)
file: context/DESIGN.md
[before]
with no item status and no status choice.
[after]
with no item status and no status choice. Outside a photo run, while core lists run items for the room, it also shows `Photograph {N} items`, which starts the photo run in the same camera.
[end]

[edit 11] Photos and camera, Skip (line 1888)
file: context/DESIGN.md
[before]
The camera then moves to the next run item.
[after]
The camera then moves to the next run item. `Skip` also moves to the next run item, without a save. It changes no rating, note or photo, and the skipped item stays a run item that `Photograph {N} items` counts. Its glyph is the Material Symbols `skip_next`, and its accessible name reads `Skip this item`.
[end]

[edit 12] Photos and camera, end of a photo run (line 1888)
file: context/DESIGN.md
[before]
After the last run item the camera shows `All {N} items photographed` and `Done` and does not close by itself.
[after]
After the last run item the camera shows `Done` and `All {N} items photographed`, or `{P} of {N} items photographed` when an item was skipped, and does not close by itself. `{N}` is the number of run items at the start of the run, also in each position. `{P}` counts the run items with a confirmed photo in this run, each item once.
[end]

[edit 13] Photos and camera, shutter outside a photo run (line 1888)
file: context/DESIGN.md
[before]
and the camera stays on the same target until Close.
[after]
and the camera stays on the same target until Close or the start of a photo run.
[end]

[edit 14] Photos and camera, activity recreation (line 1890)
file: context/DESIGN.md
[before]
the captured image or the chosen status, the run position,
[after]
the captured image or the chosen status, the run position and its counts,
[end]

[edit 15] Compare mode, Reflow (line 1910)
file: context/DESIGN.md
[before]
- **Reflow.** At 200% text
[after]
- **Reflow.** A pane is never narrower than `144dp`. Where `SIDE_BY_SIDE` would make one narrower, the panes render as `STACKED` and the layout choice keeps its value. At 200% text
[end]

[edit 16] Section 6, page contract of issue 709 (line 168)
file: plans/capture-2.md
[before]
- The screen cards of issue #706 are drafted after T2-CAP2-PAGE-RUN-STATUS has merged.
[after]
- `Skip` in a photo run moves to the next run item. It saves nothing, changes no rating, note or photo, and leaves the item a run item (T2-CAP2-PAGE-RUN-FLOW).
- Outside a run, while core lists run items for the room, the room photo panel offers `Photograph {N} items`, which starts the run in the same camera.
- No compare pane is narrower than `144dp`. Where `SIDE_BY_SIDE` would make one narrower, the panes render as `STACKED` and the stored choice stays.
- The screen cards of issue #706 are drafted after T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW have merged.
[end]
```

## Mutants (hygiene)
Each mutant changes one copy of the changed documents. The DoD must exit 1, and its first output line must be the line in the table.
A "still holds" mutant adds one line at the end of the file.

| Mutant | Expected line |
|---|---|
| the panel loses `PHOTO_RUN` in the front matter | `[DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PHOTO_RUN, PRIVACY, RETAKE]` |
| the room panel closes the camera first | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot `Photograph N items` \| The last confirmed photo has a room target; no photo run is active; core lists at least one run item; no capture, save or `Retake` is in progress and no failed save waits \| No route; start a photo run on the first run item \| Same `CAMERA_CAPTURE` instance \| None \| Shutter \| `` |
| the room panel starts a run in a new camera | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot `Photograph N items` \| The last confirmed photo has a room target; no photo run is active; core lists at least one run item; no capture, save or `Retake` is in progress and no failed save waits \| No route; start a photo run on the first run item \| Same `CAMERA_CAPTURE` instance \| None \| Shutter \| `` |
| the room panel starts a second run | `` [DOD-FAIL] DESIGN.md lacks - \| Last shot `Photograph N items` \| The last confirmed photo has a room target; no photo run is active; core lists at least one run item; no capture, save or `Retake` is in progress and no failed save waits \| No route; start a photo run on the first run item \| Same `CAMERA_CAPTURE` instance \| None \| Shutter \| `` |
| Skip works during a save | `` [DOD-FAIL] DESIGN.md lacks - \| Camera `Skip` \| An active photo run with a current item; no capture, save or `Retake` is in progress and no failed save waits \| No route; the next run item becomes the target \| Same `CAMERA_CAPTURE` instance \| None \| `Skip`, or `Done` after the last run item \| `` |
| Skip announces nothing | `` [DOD-FAIL] DESIGN.md lacks - \| Camera `Skip` \| `Skip`, or `Done` after the last run item \| The next item and its position, or the completion message after the last run item \| `` |
| the scaffold row forbids Skip | `[DOD-FAIL] DESIGN.md lacks - after a capture nothing advances before core confirms the save;` |
| the room panel shows the run action inside a run | `` [DOD-FAIL] DESIGN.md lacks - Outside a photo run, while core lists run items for the room, it also shows `Photograph {N} items`, which starts the photo run in the same camera. `` |
| the total of a run changes with each photo | `` [DOD-FAIL] DESIGN.md lacks - `{N}` is the number of run items at the start of the run, also in each position. `` |
| a Retake counts as another item | `` [DOD-FAIL] DESIGN.md lacks - `{P}` counts the run items with a confirmed photo in this run, each item once. `` |
| the single capture never becomes a run | `[DOD-FAIL] DESIGN.md lacks - until Close or the start of a photo run.` |
| a recreation loses the counts | `[DOD-FAIL] DESIGN.md lacks - the chosen status, the run position and its counts,` |
| the page type table loses the counts | `[DOD-FAIL] DESIGN.md lacks - of a failed save, the run position and its counts,` |
| the last photo announces a next item | `` [DOD-FAIL] DESIGN.md lacks - `Photo added`; in a photo run also the next item and its position, or the completion message after the last run item `` |
| `SKIP` leaves the variants of `camera-control` | `` [DOD-FAIL] DESIGN.md lacks - CLOSE / IMPORT / SKIP` `` |
| `SKIP` shows in a single capture | `` [DOD-FAIL] DESIGN.md lacks - `SKIP` shows only while a photo run has a current item `` |
| the component row of a room target offers no run | `` [DOD-FAIL] DESIGN.md lacks - for a room target outside a photo run also `Photograph {N} items` while core lists run items `` |
| the pane minimum leaves the component row | `` [DOD-FAIL] DESIGN.md lacks - no pane is narrower than `144dp`, and `SIDE_BY_SIDE` renders as `STACKED` where one would be `` |
| the room panel opens a second camera | `` [DOD-FAIL] DESIGN.md lacks - Outside a photo run, while core lists run items for the room, it also shows `Photograph {N} items`, which starts the photo run in the same camera. `` |
| Skip saves an empty photo | `` [DOD-FAIL] DESIGN.md lacks - `Skip` also moves to the next run item, without a save. `` |
| Skip rates the item `Not applicable` | `` [DOD-FAIL] DESIGN.md lacks - It changes no rating, note or photo, and the skipped item stays a run item that `Photograph {N} items` counts. `` |
| a skipped item leaves the run list | `` [DOD-FAIL] DESIGN.md lacks - It changes no rating, note or photo, and the skipped item stays a run item that `Photograph {N} items` counts. `` |
| Skip has no accessible name | `` [DOD-FAIL] DESIGN.md lacks - its accessible name reads `Skip this item` `` |
| the end of a run hides the skipped items | `` [DOD-FAIL] DESIGN.md lacks - or `{P} of {N} items photographed` when an item was skipped, and does not close by itself. `` |
| the Reflow rule loses the minimum | `` [DOD-FAIL] DESIGN.md lacks - A pane is never narrower than `144dp`. `` |
| a narrow screen changes the stored layout | `` [DOD-FAIL] DESIGN.md lacks - the panes render as `STACKED` and the layout choice keeps its value. `` |
| the old end sentence is added | `` [DOD-FAIL] DESIGN.md still holds - shows `All {N} items photographed` and `Done` and does `` |
| another word of the camera contract: `skip_next` to `skip` | `[DOD-FAIL] the camera contract of DESIGN.md differs from its registered text` |
| a required sentence stands inside an HTML comment | `` [DOD-FAIL] DESIGN.md lacks - A pane is never narrower than `144dp`. `` |
| the plan lets Skip save | `[DOD-FAIL] capture-2.md lacks - It saves nothing, changes no rating, note or photo, and leaves the item a run item` |
| the plan makes the pane minimum a preference | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the plan loses the run start on the room panel | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the plan drops the subject of issue 706 | `[DOD-FAIL] the issue 709 block of capture-2.md differs from its registered text` |
| the screen cards wait for one card only | `[DOD-FAIL] capture-2.md lacks - drafted after T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW have merged` |

All 34 gave these lines on the prototype of 2026-12-23. The node part passed on an unchanged copy.

## Size estimate
The prototype on f2d04314 with T2-CAP2-PAGE-RUN-STATUS applied changes 30 lines: 25 in `context/DESIGN.md` and 5 in `plans/capture-2.md` by `git diff --numstat`.
The budget is the owner limit of 2026-12-22: 120 added plus deleted lines. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] Skip in a photo run, run start on the room photo panel and the 144dp compare pane minimum present`, then `0 contrast findings.`
- A required text counts only outside an HTML comment.
- The camera contract is the lines of `context/DESIGN.md` from the line that starts with `The camera view keeps the shutter as the largest control.` up to the next line that starts with `The shutter remains operable with TalkBack`, with LF line ends. Its SHA-256 is `9b5e974082bb2b75806648c6158f8e899dad8152ba2bc32451fe1552f8ab8aff`.
- The issue 709 block is the lines of `plans/capture-2.md` from the line that starts with `Page contract of the photo run, setup and Undo` up to the next line that starts with `Wave 3 operations, one line each`. Its SHA-256 is `6081819149f84a0755a8480ca0a54a73b752a6073c2184aa5e13472f9348955b`.

## PR summary
### What
The design adds `Skip` to a photo run and a run start to the room photo panel. It also sets a minimum compare pane width of 144dp. Part of #709.

### Why / Intent
An item that the user cannot photograph stops a photo run. After a room photo, the user must close the camera to start a run. Two panes side by side on a narrow phone are too small to compare.

### How / Behaviour
`Skip` moves to the next run item and saves nothing. The end message counts the items photographed. When side by side makes a pane too narrow, the panes stack and the layout choice keeps its value.

### System impact
The change is documentation only. The screen cards of issue 706 build on this text.

### Security
Not applicable. The change adds no input, permission or dependency.

### Tests and review
The card check failed on the base and passes on the change. All 34 mutants fail with their registered line. R3 reviews the candidate.

### Risk
Low. No capture or compare screen exists yet, so no code differs from the new text.

### Ownership
The aidlc loop owns this card.

### Docs
The change updates `context/DESIGN.md` and `plans/capture-2.md`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | A script applied the 16 edit blocks to 94f9c763 in order; it stops unless each before text occurs exactly once. `git diff --numstat 94f9c763 cc480bfd` | 16 applied. `context/DESIGN.md` 14 and 11, `plans/capture-2.md` 4 and 1: 30 lines, as in Size estimate |
| A2, A3 | the node part of the `dod_command` on the content of cc480bfd | exit 0, `[DOD-PASS] Skip in a photo run, run start on the room photo panel and the 144dp compare pane minimum present` |
| A4 | `python -B scripts/check-contrast.py` in the same `dod_command` run | exit 0, `Checked 75 bindings, 0 contrast findings.` |
| A5 | RED: the `dod_command` on the base 94f9c763, before any edit | exit 1, `[DOD-FAIL] DESIGN.md lacks - actions: [ADVERSE_STATUS, PHOTO_RUN, PRIVACY, RETAKE]` |
| A6 | the 34 mutants of the section Mutants on the content of cc480bfd, each in its own scratch copy outside the repository, with the full `dod_command` | 34 of 34 exit 1 with the registered first line; no exception. The node part exits 0 on an unchanged copy |
- The change adds no guard in code. The mutants are the guard sweep of the DoD.
