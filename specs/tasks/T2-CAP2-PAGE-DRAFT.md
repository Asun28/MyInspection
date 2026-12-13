---
id: T2-CAP2-PAGE-DRAFT
title: DESIGN.md adds the Past inspections section and Discard draft, with confirmation and Undo, to the property hub
status: merged
depends_on: [T2-CAP2-PAGE-COMPARE]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - docs/inspection-app-requirements.md
  - specs/tasks/T2-CAP2-PAGE-DRAFT.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall list the finalized inspections of a property, newest first, in a Past inspections section of PROPERTY_HUB, and add no page and no tab.
  - R2. context/DESIGN.md shall open each Past inspections row through the route Finalized inspection row, with no in-app report viewer.
  - R3. context/DESIGN.md shall place Discard draft as a tertiary action on the primary card of PROPERTY_HUB while a draft exists.
  - R4. context/DESIGN.md shall define DISCARD_DRAFT_CONFIRMATION, where Keep draft holds the initial focus and a failed discard keeps Continue inspection.
  - R5. context/DESIGN.md shall offer Undo through undo-snackbar after a discard, restore every rating, note and photo of the draft, and state each event that ends the Undo window.
  - R6. context/DESIGN.md shall state that core serializes discard, restore and draft creation, and keeps the photo files of a discarded draft until the Undo window has ended.
  - R7. context/DESIGN.md shall state that leaving capture keeps the draft.
  - R8. docs/inspection-app-requirements.md shall mark the draft details and the handling of a past report as confirmed by the owner, with the date of the answer, in sections 5, 6 and 12.
  - R9. context/DESIGN.md shall state the outcome of a restore after the Undo window, the outcome of a restore that fails for another cause, and the focus after a successful Undo.
  - R10. The session shall record the owner's answer to each question of the section Owner approval before it changes a line of a document.
forbid:
  - A rule that Replacement text does not hold; a missing point is a follow-up issue
  - A Reports tab, a Reports page or an in-app report viewer
  - Any code
non_goals:
  - "Draft discard and restore in core (wave 3 of plans/capture-2.md)"
  - "Compose code for the section, the action and the dialog (wave 2b of plans/capture-2.md)"
  - "The report actions of a finalized inspection (T3-REPORT-EXPORT-UI owns REPORT_ACTION_SHEET)"
acceptance:
  - "A1 [R10] Attempt evidence holds each question of the section Owner approval as asked, the owner's answer in the owner's words, its time and the session id, all recorded before the first document edit (reviewer-verified)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7][R8][R9] The diff from the card's execution base applies every block of Replacement text exactly, with the date of the owner's answer in place of each {date}. No other document line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R5][R6][R7][R8][R9] The DoD finds its 20 required texts in context/DESIGN.md; its 1 required text in docs/UI-UX-ELEMENTS.md; its 1 required text and none of its 4 removed texts in docs/inspection-app-requirements.md; the past inspections and draft discard contract of DESIGN.md equal to the registered text by SHA-256; and its 4 dated statements in docs/inspection-app-requirements.md, all with one answer date (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - variants: [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
  - "A6 [R8] The DoD requires active draft and past-report confirmation statements in their specified sections 5, 6 and 12 with matching YYYY-MM-DD dates. Removing, relocating or commenting out any statement, or adding a conflicting dated duplicate, fails. Each confirmation date must be a complete ten-character YYYY-MM-DD token. An extra digit adjoining the date fails. An adjoining Unicode decimal digit, Unicode letter or ASCII hyphen invalidates the date token. The section 12 statement must be a complete line. A date that is no calendar date, or that is before 2026-12-12, fails (dod)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint,N=C(10);const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(String.fromCharCode(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(String.fromCharCode(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['variants'+C(58)+' [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]','FINALIZE / DISCARD_DRAFT / CLEAR_CONTACT / REMOVE_LOCAL_MEDIA','DISCARD_DRAFT_CONFIRMATION','dialog:discard-draft:keep',C(35)+'### Past inspections and draft discard contract','The '+B+'Past inspections'+B+' section lists the finalized inspections of the property that core returns, newest first.','performs the one intent of the '+B+'Finalized inspection row'+B+' route','A draft never appears in this section.',B+'Keep draft'+B+' is the cancel action, holds the initial focus and changes nothing.','If it fails, the dialog stays and names the cause, and the primary card still reads '+B+'Continue inspection'+B+'.','If it succeeds, the primary card reads '+B+'Start inspection'+B+' and takes focus, and '+B+'undo-snackbar'+B+' shows '+B+'Draft discarded'+B+' with '+B+'Undo'+B+'.',B+'Undo'+B+' restores the draft with every rating, note and photo; the primary card reads '+B+'Continue inspection'+B+' again and takes focus.','Core serializes discard, restore and draft creation, so a property never holds two drafts.','reads '+B+'This draft can no longer be restored'+B,'The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it.','Core keeps the photo files of a discarded draft until the window has ended.','Leaving capture never discards'+C(58)+' Back saves and keeps the draft.','it adds no page and no tab','No finalized inspections yet','the same card holds '+B+'Discard draft'+B+' as a tertiary action'],[]);ck('docs/UI-UX-ELEMENTS.md','UI-UX-ELEMENTS.md',[B+'confirmation-dialog'+B+C(65288)+C(20002)+C(24323)+C(33609)+C(31295)+C(65289)+', '+B+'undo-snackbar'+B+' | '+B+'T2-CAPTURE-UI'+B+' |'],[]);ck('docs/inspection-app-requirements.md','the requirements file',['T2-CAP2-PAGE-DRAFT'],['{date}',C(20445)+C(30041)+C(33609)+C(31295)+C(65288)+C(24314)+C(35758)+C(32454)+C(33410),C(21487)+C(25764)+C(38144)+C(65288)+C(24314)+C(35758)+C(32454)+C(33410),C(35268)+C(23450)+C(22788)+C(29702)+C(65288)+C(24314)+C(35758)+C(32454)+C(33410)]);sec('context/DESIGN.md','the past inspections and draft discard contract of DESIGN.md',C(35)+'### Past inspections and draft discard contract',C(35)+'### Report import state','a8a4ef8dfad019a13caa365d5a8a96f5943f983286d6cf0a645a7a83f2c48f38');const z=(a,b)=>a-b*Math.floor(a/b);const isD=d=>{if(d.length===10){}else return false;if([...d].every((c,k)=>(k===4?true:k===7)?c==='-':(c>='0'?c<='9':false))){}else return false;if(d<'2026-12-12')return false;const y=+d.slice(0,4),m=+d.slice(5,7),a=+d.slice(8,10);if(m<1)return false;if(m>12)return false;const p=z(y,4)===0?(z(y,100)===0?z(y,400)===0:true):false;const q=[31,p?29:28,31,30,31,30,31,31,30,31,30,31][m-1];return a>=1?a<=q:false};const tr=new RegExp('['+C(92)+'p{Nd}'+C(92)+'p{L}-]','u');const tk=x=>x===''?false:tr.test(x);const bf=(t,s)=>{if(s<1)return '';const a=t.charCodeAt(s-1);if(a>=56320){if(a<=57343){if(s>=2){const b=t.codePointAt(s-2);if(b>65535)return C(b)}}}return t[s-1]};const af=(t,e)=>e<t.length?C(t.codePointAt(e)):'';const ln=(t,a,e)=>{if(a>0){if(t[a-1]===N){}else return false}if(e<t.length){if(t[e]===N){}else return false}return true};const occ=(t,u,v,o)=>{const k=u.length?u:v,r=[];let i=t.indexOf(k);while(i>=0){const s=u.length?i+u.length:i-10;const c=s>=0?t.slice(s,s+10):'';if(isD(c)){if(t.slice(s-u.length,s+10+v.length)===u+c+v){if(tk(bf(t,s))){}else if(tk(af(t,s+10))){}else if(o?ln(t,s-u.length,s+10+v.length):true)r.push([s-u.length,c])}}i=t.indexOf(k,i+1)}return r};const dt=(p,n,L)=>{const t=act(rd(p));let d0='';L.forEach(a=>{const u=a[0],v=a[1],h=a[2],g=a[3],w=u+'YYYY-MM-DD'+v,k=u.length?u:v,r=occ(t,u,v,a[4]);if(r.length===0)f(n+' lacks - '+w);if(t.split(k).length>2)f(n+' holds more than once - '+w);if(t.split(N+h).length===2){}else f(n+' holds no single heading of '+g);const s0=t.indexOf(N+h),e=t.indexOf(N+C(35)+C(35)+C(32),s0+1),s1=e<0?t.length:e;if(r[0][0]<s0)f(n+' holds outside '+g+' - '+w);if(r[0][0]>=s1)f(n+' holds outside '+g+' - '+w);const d=r[0][1];if(d0==='')d0=d;else if(d===d0){}else f(n+' holds two answer dates - '+d0+' and '+d)})};dt('docs/inspection-app-requirements.md','the requirements file',[[C(31163)+C(24320)+C(24033)+C(26816)+C(26102)+C(20445)+C(30041)+C(33609)+C(31295)+C(65288)+C(19994)+C(20027)+C(30830)+C(35748)+C(65292),C(65289),C(35)+'# 5. ','section 5',0],[C(20002)+C(24323)+C(33609)+C(31295)+C(21069)+C(39035)+C(30830)+C(35748)+C(65292)+C(20002)+C(24323)+C(21518)+C(21487)+C(25764)+C(38144)+C(65288)+C(19994)+C(20027)+C(30830)+C(35748)+C(65292),C(65307)+C(26469)+C(28304)+' '+B+'plans/capture-2.md'+B+' '+C(31532)+' 1 '+C(33410)+' U6'+C(65289),C(35)+'# 5. ','section 5',0],[C(25353)+' '+B+'context/DESIGN.md'+B+' '+C(23545)+C(24050)+' finalize '+C(24033)+C(26816)+C(30340)+C(35268)+C(23450)+C(22788)+C(29702)+C(65288)+C(19994)+C(20027)+C(30830)+C(35748)+C(65292),C(65289),C(35)+'# 6. ','section 6',0],['',' '+C(19994)+C(20027)+C(30830)+C(35748)+C(65288)+C(21345)+' T2-CAP2-PAGE-DRAFT'+C(65289)+C(65306)+C(36807)+C(24448)+C(25253)+C(21578)+C(25353)+' '+B+'context/DESIGN.md'+B+' '+C(25171)+C(24320)+C(19988)+C(19981)+C(26032)+C(22686)+C(24212)+C(29992)+C(20869)+C(26597)+C(30475)+C(22120)+C(65307)+C(31163)+C(24320)+C(20445)+C(30041)+C(33609)+C(31295)+C(12289)+C(20002)+C(24323)+C(20808)+C(30830)+C(35748)+C(19988)+C(21487)+C(25764)+C(38144)+C(12290),C(35)+'# 12. ','section 12',1]]);console.log('[DOD-PASS] past inspections section and draft discard with Undo present; requirements file marks the draft details confirmed')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text, the registered section text and the dated owner-confirmation statements in context/DESIGN.md, docs/UI-UX-ELEMENTS.md and docs/inspection-app-requirements.md. On base it exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 45
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. T2-CAP2-PAGE-DEFAULTS ends the page contracts of wave 2a.
---

# T2-CAP2-PAGE-DRAFT

## Deliverable
`context/DESIGN.md` gives `PROPERTY_HUB` a `Past inspections` section and a `Discard draft` action with a confirmation dialog and Undo.
`docs/UI-UX-ELEMENTS.md` lists the two elements of the discard. The requirements file marks the details as confirmed.
The card changes three documents and no code.

## Why
The owner's point 2 of 2026-12-12 is U2 of `plans/capture-2.md`: view the reports of earlier inspections.
The owner's point on drafts is U6: save an inspection as a draft, and discard a draft.
`context/DESIGN.md` already opens a finalized inspection through `REPORT_ACTION_SHEET`. It names no dated list and no way to discard a draft.
`T2-CAP2-RULINGS` marked three details as not confirmed: how a past report opens, the draft kept on leaving, and the confirmation with Undo.

## Owner approval (A1)
The session that runs this card asks the owner the questions below before it edits a line.
It shows the owner prototype v3 (`_local/prototype/myinspection-v1-prototype.html` in the main checkout) and the section Replacement text.
It records each question as asked, the owner's answer in the owner's words, the time and the session id in Attempt evidence.
Without the owner's words the card stops. An answer given before this card was registered does not count.
An answer that changes a rule is an owner amendment of this card (`aidlc card amend`), recorded before the edit.

1. Are past inspections a section of the property page, with no Reports tab? Prototype v3 shows a Reports screen.
2. Does a row open the report actions of that inspection, with no in-app report viewer?
3. Is `Discard draft` an action on the inspection card of the property page, with a dialog before the discard?
4. Is `Undo` available for up to five seconds, ending earlier when a new draft for this property is saved or the process ends, while merely opening setup or import does not end it? Prototype v3 shows 6 seconds.
5. Does leaving capture always keep the draft?

## Facts read on d61fc9bb (2026-12-13)
- `context/DESIGN.md` line 713 excludes a Reports tab, and line 819 excludes an in-app report viewer. Both stay.
- The route `Finalized inspection row` (line 1000) opens `REPORT_ACTION_SHEET`. Its guard needs a verified report artifact or a renderable finalized record. `T3-REPORT-EXPORT-UI` owns the sheet.
- `PastInspections(db).finalizedFor(propertyId)` of `:core` returns the finalized inspections of a property, newest first. `T2-CAP2-REPORT-LIST` added it.
- The component `undo-snackbar` has a timeout of 5000 ms. Prototype v3 shows an Undo toast of 6000 ms.
- The requirements file marks the three details as proposed in lines 143, 144 and 165, and lists them in line 318.
- `:core` has no operation that discards or restores a draft. No query sets `inspection.deleted_at`.

## What the blocks state
- **Past inspections.** A section of `PROPERTY_HUB` with one row for each finalized inspection, newest first. A row performs the `Finalized inspection row` route.
- **Discard draft.** A tertiary action on the primary card, shown while a draft exists.
- **Dialog.** `DISCARD_DRAFT_CONFIRMATION` names the type, the date and the counts. `Keep draft` holds the initial focus.
- **Outcomes.** A failed discard keeps `Continue inspection`. A discard shows `Start inspection` and `Draft discarded` with `Undo`.
- **Undo.** It restores every rating, note and photo, and `Continue inspection` takes focus.
- **Undo window.** It ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends. Opening setup or import does not end it.
- **Restore failure.** A restore after the window reads `This draft can no longer be restored`. Another failure keeps the discarded state and offers `Try again` while the window is open.
- **Core.** Core serializes discard, restore and draft creation. It keeps the photo files until the window has ended.
- **Leaving.** Leaving capture never discards a draft.

## Core operations that the contract names
None of these exists on d61fc9bb. Wave 3 of `plans/capture-2.md` owns them.
- One command that discards a draft, and one that restores it, serialized with draft creation.
- The authoritative counts of ratings, photos and notes of a draft, for the dialog.
- A restore result that separates an ended window from a failure that the user can try again.
- Photo cleanup of a discarded draft, eligible only after the Undo window has ended.

## Integration point of U2
U2 is delivered when a `Past inspections` row opens working report actions.
That needs `REPORT_ACTION_SHEET`, which `T3-REPORT-EXPORT-UI` owns. The revision that registers the UI cards names the dependency.

## Replacement text
The fenced block below holds 16 edit blocks. Apply them in order.
- `[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
- `[after-line]` to `[insert]` is one full line that occurs exactly once. Put the lines from `[insert]` to `[end]` after it.
- A line number is that of the named file after the cards before this one, applied to d61fc9bb. A block without one follows an earlier block of this card.
- Write the date of the owner's answer, as `YYYY-MM-DD`, in place of each `{date}`.

```text
[edit 1] Front matter, component confirmation-dialog, variants (line 399)
file: context/DESIGN.md
[before]
    variants: [FINALIZE, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]
[after]
    variants: [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]
[end]

[edit 2] Experience principles, principle 5 (line 715)
file: context/DESIGN.md
[before]
Finalize, contact clearing, and local-byte removal use explicit review and confirmation.
[after]
Finalize, draft discard, contact clearing, and local-byte removal use explicit review and confirmation.
[end]

[edit 3] Page inventory, paragraph on finalized inspections (line 824)
file: context/DESIGN.md
[before]
This preserves the explicit exclusion of an in-app read-only history/report viewer.
[after]
This preserves the explicit exclusion of an in-app read-only history/report viewer. The dated list of the finalized inspections of a property is the `Past inspections` section of `PROPERTY_HUB`; it adds no page and no tab.
[end]

[edit 4] Page type contract, paragraph on the property hub (line 841)
file: context/DESIGN.md
[before]
Its primary card is `Continue inspection` when a draft exists and `Start inspection` otherwise.
[after]
Its primary card is `Continue inspection` when a draft exists and `Start inspection` otherwise. While a draft exists, the same card holds `Discard draft` as a tertiary action.
[end]

[edit 5] Core screen composition contract, row PROPERTY_HUB, main content (line 853)
file: context/DESIGN.md
[before]
and notice status; history is a dated list, not dashboard metrics |
[after]
and notice status; then the `Past inspections` section, one `result-list-row` for each finalized inspection of the property, newest first; history is a dated list, not dashboard metrics |
[end]

[edit 6] Core screen composition contract, row PROPERTY_HUB, empty state (line 853)
file: context/DESIGN.md
[before]
is explained beside the affected inspection type; no generic empty illustration |
[after]
is explained beside the affected inspection type; a property without a finalized inspection shows `No finalized inspections yet`; no generic empty illustration |
[end]

[edit 7] Core screen composition contract, new subsection before the report import contract (line 860)
file: context/DESIGN.md
[before]
#### Report import state, confirmation, and recovery contract
[after]
#### Past inspections and draft discard contract

The `Past inspections` section lists the finalized inspections of the property that core returns, newest first. Each row shows the absolute inspection date and the inspection type and performs the one intent of the `Finalized inspection row` route. A draft never appears in this section.

`Discard draft` opens `DISCARD_DRAFT_CONFIRMATION`. The dialog reads `Discard draft?` and names the inspection type and date and the counts of ratings, photos and notes that the draft holds. `Keep draft` is the cancel action, holds the initial focus and changes nothing. `Discard draft` runs one core command. If it fails, the dialog stays and names the cause, and the primary card still reads `Continue inspection`. If it succeeds, the primary card reads `Start inspection` and takes focus, and `undo-snackbar` shows `Draft discarded` with `Undo`.

`Undo` restores the draft with every rating, note and photo; the primary card reads `Continue inspection` again and takes focus. Core serializes discard, restore and draft creation, so a property never holds two drafts. A restore after the window has ended, or after a new draft was saved, reads `This draft can no longer be restored`. A restore that fails for another cause keeps the discarded state and offers `Try again` while the Undo window is open. The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it. Core keeps the photo files of a discarded draft until the window has ended. Leaving capture never discards: Back saves and keeps the draft.

#### Report import state, confirmation, and recovery contract
[end]

[edit 8] Supporting routes and overlays, new row after Dirty task Cancel/Back (line 1040)
file: context/DESIGN.md
[after-line]
| Dirty task Cancel/Back | `SHOW_DIALOG` | `DISCARD_CHANGES` | Cancel keeps task; Discard exits | Original Cancel/Back action |
[insert]
| Property hub `Discard draft` | `SHOW_DIALOG` | `DISCARD_DRAFT_CONFIRMATION` | `Keep draft` keeps the draft; `Discard draft` runs one discard command and then offers Undo | `Discard draft` action; after a discard, `Start inspection` |
[end]

[edit 9] Overlay and system-surface registry, new row after DISCARD_CHANGES (line 1054)
file: context/DESIGN.md
[after-line]
| `DISCARD_CHANGES` | `ALERT_DIALOG` | Dirty `FULLSCREEN_TASK` | Owning task | Cancel restores triggering Back/Cancel action | `dialog:discard-changes:cancel` |
[insert]
| `DISCARD_DRAFT_CONFIRMATION` | `ALERT_DIALOG` | `Discard draft` in `PROPERTY_HUB` | `T2-CAPTURE-UI` | `Keep draft` restores the `Discard draft` action; a discard focuses `Start inspection` | `dialog:discard-draft:keep` |
[end]

[edit 10] Overlay dismissal and interception, paragraph on exit guards (line 1090)
file: context/DESIGN.md
[before]
Capture uses the autosave barrier and never shows a generic unsaved-changes dialog.
[after]
Capture uses the autosave barrier and never shows a generic unsaved-changes dialog. Leaving capture keeps the draft; only `Discard draft` on the property hub removes one.
[end]

[edit 11] Feedback and decision component matrix, row confirmation-dialog, variants (line 1688)
file: context/DESIGN.md
[before]
`FINALIZE / CLEAR_CONTACT / REMOVE_LOCAL_MEDIA`
[after]
`FINALIZE / DISCARD_DRAFT / CLEAR_CONTACT / REMOVE_LOCAL_MEDIA`
[end]

[edit 12] Section 3, row PROPERTY_HUB, conditional elements (line 54)
file: docs/UI-UX-ELEMENTS.md
[before]
| `compliance-block`, `backup-health-card`, `notice-delivery-row`, `empty-state-panel`, `feedback-banner` | `T2-CAPTURE-UI` |
[after]
| `compliance-block`, `backup-health-card`, `notice-delivery-row`, `empty-state-panel`, `feedback-banner`, `confirmation-dialog`（丢弃草稿）, `undo-snackbar` | `T2-CAPTURE-UI` |
[end]

[edit 13] Section 5, drafts, leaving an inspection (line 143)
file: docs/inspection-app-requirements.md
[before]
离开巡检时保留草稿（建议细节，未逐项确认）
[after]
离开巡检时保留草稿（业主确认，{date}）
[end]

[edit 14] Section 5, drafts, discard (line 144)
file: docs/inspection-app-requirements.md
[before]
丢弃草稿前须确认，丢弃后可撤销（建议细节，未逐项确认；来源
[after]
丢弃草稿前须确认，丢弃后可撤销（业主确认，{date}；来源
[end]

[edit 15] Section 6, list of finalized inspections (line 165)
file: docs/inspection-app-requirements.md
[before]
对已 finalize 巡检的规定处理（建议细节，未逐项确认）
[after]
对已 finalize 巡检的规定处理（业主确认，{date}）
[end]

[edit 16] Section 12, unconfirmed details (line 319)
file: docs/inspection-app-requirements.md
[before]
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门；过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销；
[after]
{date} 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门；
[end]
```

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.
In an expected line, `{answer-date}` stands for the date of the owner's answer. The trial used 2026-12-13.

| Mutant | Expected line |
|---|---|
| `DISCARD_DRAFT` removed from the front matter variants | `[DOD-FAIL] DESIGN.md lacks - variants: [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]` |
| past inspections "newest first" to "oldest first" in the contract | `` [DOD-FAIL] DESIGN.md lacks - The `Past inspections` section lists the finalized inspections of the property that core returns, newest first. `` |
| a row opens an in-app report viewer | `` [DOD-FAIL] DESIGN.md lacks - performs the one intent of the `Finalized inspection row` route `` |
| a draft may appear in the section | `[DOD-FAIL] DESIGN.md lacks - A draft never appears in this section.` |
| `Keep draft` loses the initial focus | `` [DOD-FAIL] DESIGN.md lacks - `Keep draft` is the cancel action, holds the initial focus and changes nothing. `` |
| a failed discard no longer keeps `Continue inspection` | `` [DOD-FAIL] DESIGN.md lacks - If it fails, the dialog stays and names the cause, and the primary card still reads `Continue inspection`. `` |
| Undo restores ratings only | `` [DOD-FAIL] DESIGN.md lacks - `Undo` restores the draft with every rating, note and photo; the primary card reads `Continue inspection` again and takes focus. `` |
| the serialization rule to "Core runs discard and restore." | `[DOD-FAIL] DESIGN.md lacks - Core serializes discard, restore and draft creation, so a property never holds two drafts.` |
| the Undo window no longer ends at the snackbar timeout | `[DOD-FAIL] DESIGN.md lacks - The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it.` |
| the Undo window no longer ends when a new draft is saved | `[DOD-FAIL] DESIGN.md lacks - The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it.` |
| the Undo window no longer ends when the process ends | `[DOD-FAIL] DESIGN.md lacks - The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it.` |
| "opening setup or import does not end it" to "ends it" | `[DOD-FAIL] DESIGN.md lacks - The Undo window ends at the snackbar timeout, when a new draft of the property is saved, or when the process ends, whichever comes first; opening setup or import does not end it.` |
| core removes the photo files at once | `[DOD-FAIL] DESIGN.md lacks - Core keeps the photo files of a discarded draft until the window has ended.` |
| "Leaving capture never discards" to "Leaving capture discards" | `[DOD-FAIL] DESIGN.md lacks - Leaving capture never discards: Back saves and keeps the draft.` |
| another word of the contract: the dialog no longer names the counts | `[DOD-FAIL] the past inspections and draft discard contract of DESIGN.md differs from its registered text` |
| `undo-snackbar` removed from the `PROPERTY_HUB` row of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `confirmation-dialog`（丢弃草稿）, `undo-snackbar` \| `T2-CAPTURE-UI` \| `` |
| the card id removed from section 12 of the requirements file | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-DRAFT` |
| the line that keeps the draft on leaving deleted (section 5) | `[DOD-FAIL] the requirements file lacks - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| the line on discard confirmation and Undo deleted (section 5) | `` [DOD-FAIL] the requirements file lacks - 丢弃草稿前须确认，丢弃后可撤销（业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U6） `` |
| the line on the finalized inspection list deleted (section 6) | `` [DOD-FAIL] the requirements file lacks - 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，YYYY-MM-DD） `` |
| the Undo part removed from the section 5 statement | `` [DOD-FAIL] the requirements file lacks - 丢弃草稿前须确认，丢弃后可撤销（业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U6） `` |
| the past-report confirmation of section 6 removed | `` [DOD-FAIL] the requirements file lacks - 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，YYYY-MM-DD） `` |
| the statement of section 12 cut after the past-report part | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| the date of the section 12 statement removed | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| the date of the leave statement changed to 2999-12-31 | `[DOD-FAIL] the requirements file holds two answer dates - 2999-12-31 and {answer-date}` |
| the statement of section 5 put inside an HTML comment (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | `[DOD-FAIL] the requirements file lacks - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| the line of the statement of section 5 moved to the end of the file (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | `[DOD-FAIL] the requirements file holds outside section 5 - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| a second copy of the statement of section 5 added with the date 2999-12-31 (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | `[DOD-FAIL] the requirements file holds more than once - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| the statement of section 5 put inside an HTML comment (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | `` [DOD-FAIL] the requirements file lacks - 丢弃草稿前须确认，丢弃后可撤销（业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U6） `` |
| the line of the statement of section 5 moved to the end of the file (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | `` [DOD-FAIL] the requirements file holds outside section 5 - 丢弃草稿前须确认，丢弃后可撤销（业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U6） `` |
| a second copy of the statement of section 5 added with the date 2999-12-31 (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | `` [DOD-FAIL] the requirements file holds more than once - 丢弃草稿前须确认，丢弃后可撤销（业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U6） `` |
| the statement of section 6 put inside an HTML comment (按 `context/DESIGN.md` 对已...) | `` [DOD-FAIL] the requirements file lacks - 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，YYYY-MM-DD） `` |
| the line of the statement of section 6 moved to the end of the file (按 `context/DESIGN.md` 对已...) | `` [DOD-FAIL] the requirements file holds outside section 6 - 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，YYYY-MM-DD） `` |
| a second copy of the statement of section 6 added with the date 2999-12-31 (按 `context/DESIGN.md` 对已...) | `` [DOD-FAIL] the requirements file holds more than once - 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，YYYY-MM-DD） `` |
| the statement of section 12 put inside an HTML comment (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-DRAFT` |
| the line of the statement of section 12 moved to the end of the file (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `` [DOD-FAIL] the requirements file holds outside section 12 - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a second copy of the statement of section 12 added with the date 2999-12-31 (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `` [DOD-FAIL] the requirements file holds more than once - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| the date of the section 12 statement written as 2026-13-45 | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| the date of the section 12 statement written as 2027-02-30, a day that does not exist | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| the date of the section 12 statement written as 1999-01-01, a day before the card was registered | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| one more digit before the date of the section 12 statement (a year of five digits) | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a full-width digit (U+FF11) before the date of the section 12 statement | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| an Arabic-Indic digit (U+0661) before the date of the section 12 statement | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a letter with an accent (U+00E9) before the date of the section 12 statement | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a mathematical bold digit (U+1D7CF, outside the basic plane) before the date of the section 12 statement | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a bracket before the section 12 statement on its line | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| a text after the section 12 statement on its line | `` [DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。 `` |
| one more digit before the date of the statement of section 5 (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | `[DOD-FAIL] the requirements file lacks - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| a second copy of the statement of section 5 added without a date (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | `[DOD-FAIL] the requirements file holds more than once - 离开巡检时保留草稿（业主确认，YYYY-MM-DD）` |
| a second heading line of section 12 added at the end of the file | `[DOD-FAIL] the requirements file holds no single heading of section 12` |
| a `{date}` left in the requirements file | `[DOD-FAIL] the requirements file still holds - {date}` |
| a required sentence of `context/DESIGN.md` put inside an HTML comment: "A draft never appears in this section." | `[DOD-FAIL] DESIGN.md lacks - A draft never appears in this section.` |
| the mark 保留草稿（建议细节 added to the requirements file | `[DOD-FAIL] the requirements file still holds - 保留草稿（建议细节` |

All 53 gave these lines on a sketch of this card on d61fc9bb (2026-12-13). The unchanged sketch exited 0.
The trial wrote 2026-12-13 in place of each `{date}`.
The trial also read the blocks back from this card file and applied them to the documents before this card. The result equals the sketch byte for byte.

## Size estimate
A complete sketch on d61fc9bb changes 35 lines: 24 in `context/DESIGN.md` (17 added, 7 deleted), 2 in `docs/UI-UX-ELEMENTS.md` (1 added, 1 deleted), 9 in `docs/inspection-app-requirements.md` (5 added, 4 deleted).
The sketch applies this card after the sketches of the cards before it.
The budget of 45 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] past inspections section and draft discard with Undo present; requirements file marks the draft details confirmed`
- A required text and a dated statement count only outside an HTML comment. The check reads `<!--` as the start of a comment wherever it stands, also inside a code span or a code fence, up to the next `-->`. On d61fc9bb no document of this card holds `<!--`.
- The DoD also compares the past inspections and draft discard contract of DESIGN.md with its registered text by SHA-256 (`a8a4ef8dfad019a13caa365d5a8a96f5943f983286d6cf0a645a7a83f2c48f38`). The text is the lines of `context/DESIGN.md` from the line that starts with `#### Past inspections and draft discard contract` up to the next line that starts with `#### Report import state`, with LF line ends.
- The DoD also finds each statement below in `docs/inspection-app-requirements.md`, with one date of the form YYYY-MM-DD in place of `{date}`. Each must occur exactly once, outside an HTML comment, between the heading line of its section and the next line that starts with `## `. That heading line must occur exactly once. A date is a complete token of ten characters and a calendar date; a Unicode decimal digit, a Unicode letter or an ASCII hyphen directly beside it makes it no date. A statement marked as a whole line must be its complete line, with nothing before it and nothing after it on that line. A date before 2026-12-12 is no date, because an answer given before this card was registered does not count. Every statement must hold the same date.
  - In section 5 (heading line starts with `## 5.` and a space): 离开巡检时保留草稿（业主确认，{date}）
  - In section 5 (heading line starts with `## 5.` and a space): 丢弃草稿前须确认，丢弃后可撤销（业主确认，{date}；来源 `plans/capture-2.md` 第 1 节 U6）
  - In section 6 (heading line starts with `## 6.` and a space): 按 `context/DESIGN.md` 对已 finalize 巡检的规定处理（业主确认，{date}）
  - In section 12 (heading line starts with `## 12.` and a space), as a whole line: {date} 业主确认（卡 T2-CAP2-PAGE-DRAFT）：过往报告按 `context/DESIGN.md` 打开且不新增应用内查看器；离开保留草稿、丢弃先确认且可撤销。
- A statement that is absent, inside an HTML comment, without a valid date, or not a whole line where it must be one, gives `[DOD-FAIL] the requirements file lacks - ` and the statement with `YYYY-MM-DD`. A second copy of the statement, with or without a date, gives `holds more than once - `. A heading that is absent or occurs twice gives `holds no single heading of ` and the section. A statement in another section gives `holds outside `, the section and the statement. Two dates give `holds two answer dates - ` and both dates.

## Attempt evidence

### Owner approval A1 (recorded before the first document edit)
Session: 462b5ede-134c-4cb5-9979-2899f1eac675. Time of all answers: 2026-12-13T20:39:26Z, asked in two rounds (questions 1 to 4, then 5).
Before asking, the session pointed the owner to prototype v3 (`_local/prototype/myinspection-v1-prototype.html`) and to the section Replacement text.
The card was registered before these answers. Each answer is the option the owner chose, in its words; the owner added no note. No answer changes a rule, so no amendment is recorded.

| # | Question as asked | Owner's answer |
|---|---|---|
| 1 | (property hub in DESIGN.md; differs from prototype v3): are past inspections a section of the property page, with no Reports tab? Prototype v3 shows a Reports screen. | "Yes, as drafted" (the other option offered was "No, as prototype v3") |
| 2 | does a row open the report actions of that inspection, with no in-app report viewer? | "Yes, as drafted" |
| 3 | is `Discard draft` an action on the inspection card of the property page, with a dialog before the discard? | "Yes, as drafted" |
| 4 | (differs from prototype v3, which shows 6 s): is `Undo` available for up to five seconds, ending earlier when a new draft for this property is saved or the process ends, while merely opening setup or import does not end it? | "Yes, as drafted" (the other option offered was "No, 6 s as prototype") |
| 5 | does leaving capture always keep the draft? | "Yes, as drafted" |

### RED (A4)
On base 5f071429 the DoD exits 1 with `[DOD-FAIL] DESIGN.md lacks - variants: [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]`.

### Edit
A script applied the 16 blocks of Replacement text in order, with 2026-12-13, the date of the owner's answer, in place of each `{date}`; each [before] and [after-line] text occurred exactly once. The diff is 23 added and 12 deleted lines: 17/7 in `context/DESIGN.md`, 1/1 in `docs/UI-UX-ELEMENTS.md`, 5/4 in `docs/inspection-app-requirements.md`, as the sketch.

### Guard sweep (A5)
Each mutant ran in its own scratch copy of the three candidate documents outside the repository. The unchanged copy exits 0 with `[DOD-PASS]`. Each mutant exits 1 with the line that the section Mutants names, with 2026-12-13 for `{answer-date}`; the script compared each line exactly.

| # | Mutant | Exit | Line |
|---|---|---|---|
| 1 | `DISCARD_DRAFT` removed from the front matter variants | 1 | as the section Mutants names, matched exactly |
| 2 | past inspections "newest first" to "oldest first" in the contract | 1 | as the section Mutants names, matched exactly |
| 3 | a row opens an in-app report viewer | 1 | as the section Mutants names, matched exactly |
| 4 | a draft may appear in the section | 1 | as the section Mutants names, matched exactly |
| 5 | `Keep draft` loses the initial focus | 1 | as the section Mutants names, matched exactly |
| 6 | a failed discard no longer keeps `Continue inspection` | 1 | as the section Mutants names, matched exactly |
| 7 | Undo restores ratings only | 1 | as the section Mutants names, matched exactly |
| 8 | the serialization rule to "Core runs discard and restore." | 1 | as the section Mutants names, matched exactly |
| 9 | the Undo window no longer ends at the snackbar timeout | 1 | as the section Mutants names, matched exactly |
| 10 | the Undo window no longer ends when a new draft is saved | 1 | as the section Mutants names, matched exactly |
| 11 | the Undo window no longer ends when the process ends | 1 | as the section Mutants names, matched exactly |
| 12 | "opening setup or import does not end it" to "ends it" | 1 | as the section Mutants names, matched exactly |
| 13 | core removes the photo files at once | 1 | as the section Mutants names, matched exactly |
| 14 | "Leaving capture never discards" to "Leaving capture discards" | 1 | as the section Mutants names, matched exactly |
| 15 | another word of the contract: the dialog no longer names the counts | 1 | as the section Mutants names, matched exactly |
| 16 | `undo-snackbar` removed from the `PROPERTY_HUB` row of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 17 | the card id removed from section 12 of the requirements file | 1 | as the section Mutants names, matched exactly |
| 18 | the line that keeps the draft on leaving deleted (section 5) | 1 | as the section Mutants names, matched exactly |
| 19 | the line on discard confirmation and Undo deleted (section 5) | 1 | as the section Mutants names, matched exactly |
| 20 | the line on the finalized inspection list deleted (section 6) | 1 | as the section Mutants names, matched exactly |
| 21 | the Undo part removed from the section 5 statement | 1 | as the section Mutants names, matched exactly |
| 22 | the past-report confirmation of section 6 removed | 1 | as the section Mutants names, matched exactly |
| 23 | the statement of section 12 cut after the past-report part | 1 | as the section Mutants names, matched exactly |
| 24 | the date of the section 12 statement removed | 1 | as the section Mutants names, matched exactly |
| 25 | the date of the leave statement changed to 2999-12-31 | 1 | as the section Mutants names, matched exactly |
| 26 | the statement of section 5 put inside an HTML comment (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | 1 | as the section Mutants names, matched exactly |
| 27 | the line of the statement of section 5 moved to the end of the file (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | 1 | as the section Mutants names, matched exactly |
| 28 | a second copy of the statement of section 5 added with the date 2999-12-31 (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | 1 | as the section Mutants names, matched exactly |
| 29 | the statement of section 5 put inside an HTML comment (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | 1 | as the section Mutants names, matched exactly |
| 30 | the line of the statement of section 5 moved to the end of the file (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | 1 | as the section Mutants names, matched exactly |
| 31 | a second copy of the statement of section 5 added with the date 2999-12-31 (丢弃草稿前须确认，丢弃后可撤销（业主确认，YYY...) | 1 | as the section Mutants names, matched exactly |
| 32 | the statement of section 6 put inside an HTML comment (按 `context/DESIGN.md` 对已...) | 1 | as the section Mutants names, matched exactly |
| 33 | the line of the statement of section 6 moved to the end of the file (按 `context/DESIGN.md` 对已...) | 1 | as the section Mutants names, matched exactly |
| 34 | a second copy of the statement of section 6 added with the date 2999-12-31 (按 `context/DESIGN.md` 对已...) | 1 | as the section Mutants names, matched exactly |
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
| 48 | one more digit before the date of the statement of section 5 (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | 1 | as the section Mutants names, matched exactly |
| 49 | a second copy of the statement of section 5 added without a date (离开巡检时保留草稿（业主确认，YYYY-MM-D...) | 1 | as the section Mutants names, matched exactly |
| 50 | a second heading line of section 12 added at the end of the file | 1 | as the section Mutants names, matched exactly |
| 51 | a `{date}` left in the requirements file | 1 | as the section Mutants names, matched exactly |
| 52 | a required sentence of `context/DESIGN.md` put inside an HTML comment: "A draft never appears in this section." | 1 | as the section Mutants names, matched exactly |
| 53 | the mark 保留草稿（建议细节 added to the requirements file | 1 | as the section Mutants names, matched exactly |

### DoD
`dod_command` from the worktree root: exit 0, `[DOD-PASS] past inspections section and draft discard with Undo present; requirements file marks the draft details confirmed`.

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | Section Owner approval A1 above, committed in 8917b2da before the first document edit | Recorded |
| A2 | A script applied the 16 blocks read from this card; each [before] or [after-line] text occurred exactly once. `git diff 5f071429 -- context docs`: 23 added, 12 deleted, as the sketch | Applied, 35 lines |
| A3 | `dod_command` on the candidate | exit 0, `[DOD-PASS] ...` |
| A4 | `dod_command` on base 5f071429 | exit 1, `[DOD-FAIL] DESIGN.md lacks - variants: [FINALIZE, DISCARD_DRAFT, CLEAR_CONTACT, REMOVE_LOCAL_MEDIA]` |
| A5 | Guard sweep table above, one copy each outside the repository | 53 of 53 exit 1 with the named line; unchanged copy exits 0 |
| A6 | Guard sweep mutants 17 to 53 remove, move, comment out, duplicate or corrupt the dated statements | Each exits 1 with the named line |
