---
id: T2-CAP2-RULINGS
title: The requirements file and the exclusion list state the owner's points of 2026-12-12 on photos, past reports, compare, drafts and defaults, as U1 to U7 of the plan
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-PHOTO-POLICY, T2-CAP2-STAGE-FORCE, T2-CAP2-REPORT-LIST]
allow_paths:
  - docs/inspection-app-requirements.md
  - docs/UI-UX-ELEMENTS.md
  - specs/tasks/T2-CAP2-RULINGS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. Section 5 shall state that EVERY_RATED_ITEM requires a photo for each recorded, applicable item, with ROOM_PANORAMA satisfied by its room photo rather than a separate item photo.
  - R2. Section 5 shall name EVERY_RATED_ITEM as the default policy and ADVERSE_ONLY as the earlier rule that a setting restores, with the room panorama rule unchanged.
  - R3. The requirements file shall replace the 15-to-30 estimate with a qualified example of 92 required photos for routine-v2 with one instance per room and all items applicable, accounting for repeats, suppression and extra photos.
  - R4. Section 6 shall state that the app lists the finalized inspections of a property by date, and that a past report opens as context/DESIGN.md states for a finalized inspection.
  - R5. Section 6 shall state that a compare mode with one switch shows the earlier photos of the same item beside the new photo, left/right or top/bottom, from one or two earlier inspections.
  - R6. Section 6 shall exclude a difference PDF and an in-app report viewer, and exclude automatic photo comparison until its corresponding stage gate in plans/capture-2.md passes.
  - R7. Section 5 shall state that leaving an inspection keeps its draft, and that a discard asks for confirmation and can be undone.
  - R8. Section 5 shall state that Settings hold a default for each function group Inspection, Capture, Compare, Notice and Report.
  - R9. Section 12 shall record the dated working interpretation and proposed details of U1 to U7, including capture/export independence and A/B/C sequencing, with plans/capture-2.md as their source.
  - R10. Section 7 of docs/UI-UX-ELEMENTS.md shall exclude the read-only report viewer, and exclude automatic photo comparison until its corresponding stage gate in plans/capture-2.md passes.
  - R11. Section 6 shall distinguish an empty report list with no finalized inspections from unavailable comparison evidence with no matching earlier item.
forbid:
  - A point that plans/capture-2.md section 1 does not record; a missing point is a follow-up issue
  - A change to context/DESIGN.md; the page-contract card of the next wave owns it
non_goals:
  - "Page contracts and element lists for the new screens (wave 2 of plans/capture-2.md)"
  - "Any code; T2-CAP2-PHOTO-POLICY implements the policy names"
acceptance:
  - "A1 [R1][R2][R3] Section 5, photo rules, makes the statements of R1 and R2 with a decision mark dated 2026-12-12, and sections 4 and 5 give the qualified example of R3 (reviewer-verified against the diff)."
  - "A2 [R4][R5][R6] Section 6 makes the statements of R4, R5 and R6 with a decision mark dated 2026-12-12, and its earlier exclusion line no longer excludes a dated list or manual compare (reviewer-verified against the diff)."
  - "A3 [R7][R8][R9] Section 5 makes the statements of R7 and R8, and section 12 makes the statement of R9 without describing a proposed detail as a separately confirmed owner decision (reviewer-verified against the diff)."
  - "A4 [R10] Section 7 of docs/UI-UX-ELEMENTS.md makes the statement of R10 with the date 2026-12-12 (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R9][R10] The DoD finds EVERY_RATED_ITEM, ADVERSE_ONLY, plans/capture-2.md and 2026-12-12 in the requirements file, finds no count of 15 to 30 there, and finds plans/capture-2.md and 2026-12-12 in docs/UI-UX-ELEMENTS.md (dod)."
  - "A6 Each new sentence is in the language of its file, and no line changes outside sections 4, 5, 6 and 12 of the requirements file and section 7 of docs/UI-UX-ELEMENTS.md (reviewer-verified against the diff)."
  - "A7 RED first - on base the DoD exits 1 with [DOD-FAIL] the requirements file lacks - EVERY_RATED_ITEM; the exit code and the line are in Attempt evidence."
  - "A8 [R11] Section 6 replaces the first-one-or-two-inspections empty-state claim with the two evidence-based empty states of R11 (reviewer-verified against the diff)."
dod_command: node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const r=fs.readFileSync('docs/inspection-app-requirements.md','utf8'),u=fs.readFileSync('docs/UI-UX-ELEMENTS.md','utf8');['EVERY_RATED_ITEM','ADVERSE_ONLY','plans/capture-2.md','2026-12-12'].forEach(s=>{if(r.indexOf(s)<0)f('the requirements file lacks - '+s)});if(r.indexOf('15'+String.fromCharCode(8211)+'30')>=0)f('the requirements file still gives a count of 15 to 30');['plans/capture-2.md','2026-12-12'].forEach(s=>{if(u.indexOf(s)<0)f('UI-UX-ELEMENTS.md lacks - '+s)});console.log('[DOD-PASS] policy names, plan reference and date 2026-12-12 present; no count of 15 to 30')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the two policy names, the plan path and the date 2026-12-12 in the requirements file, no count of 15 to 30 there, and the plan path and the date in docs/UI-UX-ELEMENTS.md. On base it exits 1 at EVERY_RATED_ITEM.
review_gate: codex {verdict:pass}
budget: 45
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. Wave 2 of plans/capture-2.md brings context/DESIGN.md in step.
---

# T2-CAP2-RULINGS

## Deliverable
`docs/inspection-app-requirements.md` and section 7 of `docs/UI-UX-ELEMENTS.md` state U1 to U7 of `plans/capture-2.md`: the owner's points of 2026-12-12 and the proposed details.
The card changes two documents and no code.

## Why
The owner gave six product points on 2026-12-12 and then replied to the session's recommendations. `plans/capture-2.md` section 1 quotes the words and lists U1 to U7, each with its proposed details.
Three of them reverse text that the requirements file marks as decided: the adverse-only photo rule, the exclusion of a history list, and the narrow compare scope.
`docs/UI-UX-ELEMENTS.md` section 7 asks for a boundary update before a new element. This card is that update.

## Facts read on 48b4bee8 (2026-12-12)
- The requirements file is in Chinese and has 14 sections. It marks a decision as `**[定]**` or `**[定,<date>]**`.
- Section 4, storage estimate (line 81), counts about 15 to 30 photos for one inspection. The two numbers are joined by an en dash (U+2013).
- Section 5, photo rules (lines 103-110), holds the two-level rule: 1 to 2 room panoramas, and a photo only for an adverse item. Line 110 repeats the count of 15 to 30.
- Section 5, drafts (lines 138-143), holds draft autosave by room and the read-only rule after finalize.
- Section 6 (lines 151-161) narrows history to "see earlier visits while shooting". Line 159 excludes a difference PDF, a read-only history report viewer and automatic photo comparison. Line 161 says the function is empty for the first one or two inspections.
- Section 12 holds a confirmed list (line 304) and a still-to-clarify list. "N_A needs no photo" is confirmed and stays true.
- `docs/UI-UX-ELEMENTS.md` section 7 (line 132) excludes a read-only report viewer and automatic photo difference comparison. Line 134 asks for a boundary update before a new element.
- Neither file holds `EVERY_RATED_ITEM`, `ADVERSE_ONLY`, `plans/capture-2.md` or `2026-12-12`.
- Template `routine-v2` defines 92 items across 8 room types: 81 with the rule `ADVERSE_ONLY`, 8 with `ROOM_PANORAMA` and 3 with no rule. `BEDROOM` is repeatable and has 8 `ADVERSE_ONLY` items and 1 `ROOM_PANORAMA` item.

## Statements by place
Write each statement in Chinese, in the form of its section. Keep policy names and the plan path in ASCII. Distinguish the working interpretation from proposed details as `plans/capture-2.md` section 1 does.

| Place | The text after this card |
|---|---|
| Section 5, photo rules | Room level: unchanged. `EVERY_RATED_ITEM`, the default, requires a photo for each recorded, applicable item; `ROOM_PANORAMA` uses the room photo. `ADVERSE_ONLY` restores the earlier item rule through a setting. With one instance per room, no suppressed items and all items applicable, `routine-v2` needs 84 item photos and 8 room photos for completeness. Repeated rooms and extra photos increase the count. |
| Section 4, storage estimate | Use the same qualified 92-photo completeness example as section 5, not a maximum per inspection. Account for repeated rooms and extra photos. Keep audio in the estimate. |
| Section 5, drafts | Two new points: leaving an inspection keeps its draft; a discard asks for confirmation and can be undone. The four existing points stay. |
| Section 5 | Settings hold a default for each function group: Inspection, Capture, Compare, Notice, Report. The photo quality default of section 4 is one of them. |
| Section 6, scope | In: the item history beside the current item (unchanged); the ghost overlay (unchanged); a dated list of the finalized inspections of a property, each opened as `context/DESIGN.md` states for a finalized inspection; a compare mode with one switch, panes left/right or top/bottom, one or two earlier inspections, matched by item identity. |
| Section 6, exclusion line | Out: a difference PDF; an in-app report viewer. Out until its stage gate of `plans/capture-2.md` passes: automatic photo alignment (stage B) and automatic change marking (stage C). |
| Section 6, cold start | The report list is empty when the property has no finalized inspection. Item comparison is unavailable when no matching earlier item evidence exists. |
| Section 12 | Record the working interpretation and proposed details of U1 to U7, dated 2026-12-12, including capture/export independence and A/B/C sequencing. Name `plans/capture-2.md` as their source; do not describe inferred details as separately confirmed owner decisions. |
| UI-UX-ELEMENTS section 7 | The read-only report viewer stays excluded. Automatic photo difference comparison stays excluded until its stage gate of `plans/capture-2.md` passes (2026-12-12). |

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| `EVERY_RATED_ITEM` to `EVERY_ITEM` in the requirements file | `[DOD-FAIL] the requirements file lacks - EVERY_RATED_ITEM` |
| line 110 keeps its count of 15 to 30 | `[DOD-FAIL] the requirements file still gives a count of 15 to 30` |
| the requirements file names the plan path nowhere | `[DOD-FAIL] the requirements file lacks - plans/capture-2.md` |
| `docs/UI-UX-ELEMENTS.md` holds the date 2026-12-12 nowhere | `[DOD-FAIL] UI-UX-ELEMENTS.md lacks - 2026-12-12` |

All four gave these lines on a sketch of this card on 48b4bee8 (2026-12-12). The unchanged sketch exited 0.

## Size estimate
A sketch on 48b4bee8 changes 31 lines: 27 in the requirements file (19 added, 8 deleted) and 4 in `docs/UI-UX-ELEMENTS.md` (3 added, 1 deleted).
The budget of 45 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] policy names, plan reference and date 2026-12-12 present; no count of 15 to 30`

## Attempt evidence

RED on base 1539199f (A7): the `dod_command` printed `[DOD-FAIL] the requirements file lacks - EVERY_RATED_ITEM` and exited 1.

| Item | Proof | Result |
|---|---|---|
| A1 | Diff of section 5, photo rules (`[定,2026-12-12]`, `EVERY_RATED_ITEM`, `ADVERSE_ONLY`, 84 + 8 = 92 example) and section 4, storage estimate | Written; R3 verifies |
| A2 | Diff of section 6: dated list, compare mode, exclusion line, `[定,2026-12-12]` | Written; R3 verifies |
| A3 | Diff of section 5, drafts and default settings, and section 12; each proposed detail is marked as not separately confirmed | Written; R3 verifies |
| A4 | Diff of section 7 of `docs/UI-UX-ELEMENTS.md` | Written; R3 verifies |
| A5 | `dod_command` on the candidate | Exit 0, `[DOD-PASS] policy names, plan reference and date 2026-12-12 present; no count of 15 to 30` |
| A6 | Diff hunks: requirements file lines 81 (section 4), 105-171 (sections 5 and 6), 317-319 (section 12); UI-UX-ELEMENTS.md lines 132-134 (section 7); all new text is Chinese | Written; R3 verifies |
| A7 | `dod_command` on base 1539199f | Exit 1, `[DOD-FAIL] the requirements file lacks - EVERY_RATED_ITEM` |
| A8 | Diff of section 6, `空状态` line replaces `冷启动` | Written; R3 verifies |

Guard sweep (hygiene), scratch copies outside the repository, one mutant each, run with the `dod_command` script:

| Copy | Mutant | Exit and line |
|---|---|---|
| m0 | none | 0, `[DOD-PASS] ...` |
| m1 | `EVERY_RATED_ITEM` to `EVERY_ITEM` in the requirements file | 1, `[DOD-FAIL] the requirements file lacks - EVERY_RATED_ITEM` |
| m2 | a line with the count 15–30 added to section 5 | 1, `[DOD-FAIL] the requirements file still gives a count of 15 to 30` |
| m3 | `plans/capture-2.md` to `plans/other.md` in the requirements file | 1, `[DOD-FAIL] the requirements file lacks - plans/capture-2.md` |
| m4 | `2026-12-12` to `2026-12-13` in `docs/UI-UX-ELEMENTS.md` | 1, `[DOD-FAIL] UI-UX-ELEMENTS.md lacks - 2026-12-12` |

## PR summary

### What
The requirements file and section 7 of the UI elements list now state U1 to U7 of `plans/capture-2.md`.
The change edits two documents and no code.

### Why / Intent
The owner gave product points on 2026-12-12 and replied "yes please" and "A B C".
Three points reverse earlier decided text: the adverse-only photo rule, the history list exclusion and the narrow compare scope.

### How / Behaviour
Section 5 names `EVERY_RATED_ITEM` as the default photo policy and `ADVERSE_ONLY` as a setting.
Sections 4 and 5 replace the count of 15 to 30 with a qualified example of 92 photos.
Section 6 adds the dated report list, the compare mode, staged exclusions and two empty states. Section 12 records the working interpretation and the proposed details.

### System impact
No code, schema or screen changes.
Wave 2 of `plans/capture-2.md` brings `context/DESIGN.md` in step.

### Security
No change. The text adds no data flow, permission or network use.

### Tests and review
The DoD checks the policy names, the plan path, the date and the removed count. It exits 1 on base and 0 on the candidate.
Four mutants each make the DoD exit 1. R3 verifies the text against the diff.

### Risk
Low. The proposed details are marked as not separately confirmed by the owner.
A wrong reading of the owner's reply is a follow-up for the owner, not a code defect.

### Ownership
Card T2-CAP2-RULINGS of `plans/capture-2.md`, wave 1.

### Docs
This change is the documentation update. It changes `docs/inspection-app-requirements.md` and `docs/UI-UX-ELEMENTS.md`.
