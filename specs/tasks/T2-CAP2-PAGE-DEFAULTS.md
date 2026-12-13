---
id: T2-CAP2-PAGE-DEFAULTS
title: DESIGN.md adds the Defaults page with seven settings in five groups and names the moment when the app reads each default
status: merged
depends_on: [T2-CAP2-PAGE-DRAFT]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/UI-UX-ELEMENTS.md
  - docs/inspection-app-requirements.md
  - specs/tasks/T2-CAP2-PAGE-DEFAULTS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. context/DESIGN.md shall add the page DEFAULTS_SETTINGS at settings/defaults, opened from the Defaults row of SETTINGS_ROOT.
  - R2. context/DESIGN.md shall list exactly seven settings in the groups Inspection, Capture, Compare, Notice and Report, each with its control, its choices and its first value.
  - R3. context/DESIGN.md shall name, for each setting, the one moment when the app reads it, and state that open or restored work keeps the value it read.
  - R4. context/DESIGN.md shall state that a default never changes recorded data and that the notice suggestion records no delivery.
  - R5. context/DESIGN.md shall state that a change saves at once and that a failed save keeps the stored value.
  - R6. docs/UI-UX-ELEMENTS.md shall list the elements of the page DEFAULTS_SETTINGS and start the format of REPORT_EXPORT on the default Report format.
  - R7. docs/inspection-app-requirements.md shall mark the five settings groups as confirmed by the owner, with the date of the answer, in sections 5 and 12.
  - R8. context/DESIGN.md shall state the entry focus, the scroll container, the read-failure outcome, the single-flight write, the Back rule for a pending write and the restore rule of DEFAULTS_SETTINGS.
  - R9. The session shall record the owner's answer to each question of the section Owner approval before it changes a line of a document.
forbid:
  - A setting that the registry of Replacement text does not list; a new setting is an owner amendment
  - A change to QUALITY_SETTINGS or to the photo quality default
  - Any code
non_goals:
  - "The typed defaults store in core (wave 3 of plans/capture-2.md)"
  - "Compose code for the page (wave 2b of plans/capture-2.md)"
  - "The screens that read a default; each reads it under its own card"
acceptance:
  - "A1 [R9] Attempt evidence holds each question of the section Owner approval as asked, the owner's answer in the owner's words, its time and the session id, all recorded before the first document edit (reviewer-verified)."
  - "A2 [R1][R2][R3][R4][R5][R6][R7][R8] The diff from the card's execution base applies every block of Replacement text exactly, with the date of the owner's answer in place of each {date}. No other document line changes, and no other file changes except this card file (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4][R5][R6][R7][R8] The DoD finds its 14 required texts and none of its 1 removed text in context/DESIGN.md; its 3 required texts and none of its 1 removed text in docs/UI-UX-ELEMENTS.md; its 1 required text and none of its 2 removed texts in docs/inspection-app-requirements.md; the Defaults registry of DESIGN.md equal to the registered text by SHA-256; and its 2 dated statements in docs/inspection-app-requirements.md, all with one answer date (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] DESIGN.md lacks - DEFAULTS_SETTINGS; the exit code and the line are in Attempt evidence."
  - "A5 Guard sweep - each mutant of the section Mutants, in a scratch copy outside the repository, makes the DoD exit 1 with the line that section names, and an unchanged copy exits 0; Attempt evidence holds the table (reviewer-verified)."
  - "A6 [R7] The DoD requires active five-group confirmation statements in sections 5 and 12 with matching YYYY-MM-DD dates. Removing, relocating or commenting out either statement, changing the five-group statement, or adding a conflicting dated duplicate, fails. Each confirmation date must be a complete ten-character YYYY-MM-DD token. An extra digit adjoining the date fails. An adjoining Unicode decimal digit, Unicode letter or ASCII hyphen invalidates the date token. The section 12 statement must be a complete line. A date that is no calendar date, or that is before 2026-12-12, fails (dod)."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const B=String.fromCharCode(96),C=String.fromCodePoint,N=C(10);const act=t=>{const o='<'+C(33)+'--';let r='',i=0;for(;;){const a=t.indexOf(o,i);if(a<0){r+=t.slice(i);break}r+=t.slice(i,a);const b=t.indexOf('-->',a);if(b<0)break;i=b+3}return r};const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('');const ck=(p,n,h,x)=>{const t=rd(p),q=act(t);h.forEach(s=>{if(q.indexOf(s)<0)f(n+' lacks - '+s)});x.forEach(s=>{if(t.indexOf(s)>=0)f(n+' still holds - '+s)})};const sec=(p,n,a,z,h)=>{const L=rd(p).split(String.fromCharCode(10));const i=L.findIndex(l=>l.indexOf(a)===0);if(i<0)f(n+' is missing');let j=i+1;while(j<L.length){if(L[j].indexOf(z)===0)break;j++}const g=cr.createHash('sha256').update(L.slice(i,j).join(String.fromCharCode(10))).digest('hex');if(g===h){}else f(n+' differs from its registered text')};ck('context/DESIGN.md','DESIGN.md',['DEFAULTS_SETTINGS','settings/defaults','ST --> DF[Defaults','| Settings '+B+'Defaults'+B+' | '+B+'PUSH'+B+' | '+B+'DEFAULTS_SETTINGS'+B+' | Back Pop | Defaults row |',C(35)+'### Defaults registry','It holds exactly these settings'+C(58),'A change saves at once; the page has no save action.','A failed save keeps the stored value, returns the control to it and shows one '+B+'feedback-banner'+B+' with '+B+'Try again'+B+'.','A setting is read only at the moment its row names; work that is open or restored keeps the value it read.','A default never changes recorded data','the notice suggestion records no delivery','A read failure shows a persistent '+B+'Try again'+B+' action and neither shows nor writes first values in place of the stored ones.','Back waits for a pending write; a failed write keeps the page and focuses '+B+'Try again'+B+'.','except from a default that the user stored in'],['when a conscious decision is required |']);ck('docs/UI-UX-ELEMENTS.md','UI-UX-ELEMENTS.md',['| '+B+'DEFAULTS_SETTINGS'+B+' |',C(26684)+C(24335)+C(25353)+' '+B+'Report format'+B+' '+C(40664)+C(35748)+C(20540)+C(21021)+C(22987)+C(21270)+C(65307)+C(20165)+' PDF '+C(26174)+C(31034)+C(36136)+C(37327)+C(36873)+C(25321)+C(65292)+'HTML '+C(19981)+C(26174)+C(31034)+C(36136)+C(37327)+C(65307),B+'detail-scaffold'+B+', '+B+'section-header'+B+', '+B+'radio-group'+B+', '+B+'segmented-control'+B+', '+B+'switch-row'+B+' | '+B+'feedback-banner'+B],['PDF '+C(40664)+C(35748)+C(24182)+C(26174)+C(31034)+C(36136)+C(37327)+C(36873)+C(25321)]);ck('docs/inspection-app-requirements.md','the requirements file',['T2-CAP2-PAGE-DEFAULTS'],['{date}',C(20116)+C(20010)+C(20998)+C(32452)+C(26159)+C(24314)+C(35758)+C(32454)+C(33410)]);sec('context/DESIGN.md','the Defaults registry of DESIGN.md',C(35)+'### Defaults registry',C(35)+'### Past inspections and draft discard contract','e424432211a55f152ce44130562c030ab917f8f9cfe3b7467238b8ebb1c5b8c7');const z=(a,b)=>a-b*Math.floor(a/b);const isD=d=>{if(d.length===10){}else return false;if([...d].every((c,k)=>(k===4?true:k===7)?c==='-':(c>='0'?c<='9':false))){}else return false;if(d<'2026-12-12')return false;const y=+d.slice(0,4),m=+d.slice(5,7),a=+d.slice(8,10);if(m<1)return false;if(m>12)return false;const p=z(y,4)===0?(z(y,100)===0?z(y,400)===0:true):false;const q=[31,p?29:28,31,30,31,30,31,31,30,31,30,31][m-1];return a>=1?a<=q:false};const tr=new RegExp('['+C(92)+'p{Nd}'+C(92)+'p{L}-]','u');const tk=x=>x===''?false:tr.test(x);const bf=(t,s)=>{if(s<1)return '';const a=t.charCodeAt(s-1);if(a>=56320){if(a<=57343){if(s>=2){const b=t.codePointAt(s-2);if(b>65535)return C(b)}}}return t[s-1]};const af=(t,e)=>e<t.length?C(t.codePointAt(e)):'';const ln=(t,a,e)=>{if(a>0){if(t[a-1]===N){}else return false}if(e<t.length){if(t[e]===N){}else return false}return true};const occ=(t,u,v,o)=>{const k=u.length?u:v,r=[];let i=t.indexOf(k);while(i>=0){const s=u.length?i+u.length:i-10;const c=s>=0?t.slice(s,s+10):'';if(isD(c)){if(t.slice(s-u.length,s+10+v.length)===u+c+v){if(tk(bf(t,s))){}else if(tk(af(t,s+10))){}else if(o?ln(t,s-u.length,s+10+v.length):true)r.push([s-u.length,c])}}i=t.indexOf(k,i+1)}return r};const dt=(p,n,L)=>{const t=act(rd(p));let d0='';L.forEach(a=>{const u=a[0],v=a[1],h=a[2],g=a[3],w=u+'YYYY-MM-DD'+v,k=u.length?u:v,r=occ(t,u,v,a[4]);if(r.length===0)f(n+' lacks - '+w);if(t.split(k).length>2)f(n+' holds more than once - '+w);if(t.split(N+h).length===2){}else f(n+' holds no single heading of '+g);const s0=t.indexOf(N+h),e=t.indexOf(N+C(35)+C(35)+C(32),s0+1),s1=e<0?t.length:e;if(r[0][0]<s0)f(n+' holds outside '+g+' - '+w);if(r[0][0]>=s1)f(n+' holds outside '+g+' - '+w);const d=r[0][1];if(d0==='')d0=d;else if(d===d0){}else f(n+' holds two answer dates - '+d0+' and '+d)})};dt('docs/inspection-app-requirements.md','the requirements file',[[C(35774)+C(32622)+C(20026)+C(27599)+C(20010)+C(21151)+C(33021)+C(32452)+C(20445)+C(23384)+C(40664)+C(35748)+C(20540)+C(65306)+'Inspection'+C(12289)+'Capture'+C(12289)+'Compare'+C(12289)+'Notice'+C(12289)+'Report'+C(65288)+C(20116)+C(20010)+C(20998)+C(32452)+C(32463)+C(19994)+C(20027)+C(30830)+C(35748)+C(65292),C(65307)+C(26469)+C(28304)+' '+B+'plans/capture-2.md'+B+' '+C(31532)+' 1 '+C(33410)+' U7'+C(65289),C(35)+'# 5. ','section 5',0],['',' '+C(19994)+C(20027)+C(30830)+C(35748)+C(65288)+C(21345)+' T2-CAP2-PAGE-DEFAULTS'+C(65289)+C(65306)+C(20116)+C(20010)+C(35774)+C(32622)+C(20998)+C(32452)+C(12290),C(35)+'# 12. ','section 12',1]]);console.log('[DOD-PASS] Defaults page, its seven settings and the default rules present; requirements file marks the five groups confirmed')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds every required text outside an HTML comment, no removed text, the registered section text and the dated owner-confirmation statements in context/DESIGN.md, docs/UI-UX-ELEMENTS.md and docs/inspection-app-requirements.md. On base it exits 1 at its first required text.
review_gate: codex {verdict:pass}
budget: 40
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge. Wave 3 of plans/capture-2.md supplies the core operations that the five page contracts name.
---

# T2-CAP2-PAGE-DEFAULTS

## Deliverable
`context/DESIGN.md` gains the page `DEFAULTS_SETTINGS` with a registry of seven settings in five groups.
The registry names the control, the choices, the first value and the read moment of each setting.
`docs/UI-UX-ELEMENTS.md` lists the page. The requirements file marks the five groups as confirmed. The card changes three documents and no code.

## Why
The owner's point 5 of 2026-12-12 is U7 of `plans/capture-2.md`: settings hold defaults for the app functions, to save time.
`T2-CAP2-RULINGS` named the five groups in section 5 of the requirements file and marked them as not confirmed.
`context/DESIGN.md` has one stored default, the photo quality, on `QUALITY_SETTINGS`. It has no Defaults page.
The cards before this one name three of the defaults: the photo policy, `Rate OK on photo` and the compare start state.

## Owner approval (A1)
The session that runs this card asks the owner the questions below before it edits a line.
It shows the owner prototype v3 (`_local/prototype/myinspection-v1-prototype.html` in the main checkout) and the section Replacement text.
It records each question as asked, the owner's answer in the owner's words, the time and the session id in Attempt evidence.
Without the owner's words the card stops. An answer given before this card was registered does not count.
An answer that changes a rule is an owner amendment of this card (`aidlc card amend`), recorded before the edit.

1. Is there one Defaults page under Settings, with the groups Inspection, Capture, Compare, Notice and Report?
2. Does it hold these seven settings and no other: `Inspection type`, `Photo for`, `Rate OK on photo`, `Start with compare`, `Layout`, `Delivery method`, `Report format`?
3. Are the first values `Routine`, `Every item`, on, off, `Side by side`, `Ask each time` and `PDF`?
4. Do the five other settings of prototype v3 stay out, as the section Facts lists them?
5. Does a default never change data that is already recorded?
6. Do you approve each `Read when` entry in the registry, including keeping the captured values for open or restored work rather than rereading changed defaults?

## Facts read on d61fc9bb (2026-12-13)
- Prototype v3 shows 12 settings in five rows of a `Defaults` group. The registry keeps seven of them.
- Left out: `On leaving`, because leaving always keeps the draft (`T2-CAP2-PAGE-DRAFT`). `After a photo`, because a photo run always moves to the next item.
- Left out: `Camera overlay`, because the overlay keeps its own control. `Quality`, because `QUALITY_SETTINGS` holds it.
- Left out: `Report for`, because the landlord report and the tenant report both generate after finalize (`context/DESIGN.md` line 1172).
- Changed: the notice method starts on `Ask each time`. Prototype v3 starts on `Text`.
- `:core` has the inspection types `ROUTINE`, `INGOING`, `EXIT` and `ANNUAL`, and defines `NoticeDeliveryMethod { SMS, EMAIL, LETTER }`.
- `NoticeScreens.kt` of `:app` supplies the labels `Text message (SMS)`, `Email` and `Letter`.
- `docs/UI-UX-ELEMENTS.md` line 59 starts the format of `REPORT_EXPORT` on PDF. This card makes it start on the default `Report format`.
- The element completeness gate of `context/DESIGN.md` has seven points. A state that cannot occur is marked `NOT_APPLICABLE` with its invariant.
- `Ask each time` is no value of `NoticeDeliveryMethod`. It means that the app suggests no method.
- `:app` has one stored preference, `PhotoQualityPreferenceStore`. No defaults store exists.
- The components `detail-scaffold`, `section-header`, `radio-group`, `segmented-control`, `switch-row` and `feedback-banner` exist.
- The requirements file marks the five groups as proposed in line 154 and lists them in line 318.

## What the blocks state
- **Page.** `DEFAULTS_SETTINGS` at `settings/defaults`, a `PUSH_DETAIL` page under `SETTINGS_ROOT`, with five groups in fixed order.
- **Registry.** Exactly seven settings. Each row names the control, the choices, the first value and the read moment.
- **Read moment.** The app reads a setting only at the moment its row names. Open or restored work keeps the value it read.
- **Recorded data.** A default never changes a rating, a note, a photo, the photo policy of an existing inspection, a recorded delivery or a generated report.
- **Notice.** The method is a suggestion on the delivery form. It records no delivery.
- **Saving.** A change saves at once. A failed save keeps the stored value and shows one banner.
- **Completeness.** Entry focus, scroll container, first values, read failure, single-flight write, Back with a pending write, and restore. Provider and permission states are `NOT_APPLICABLE`.
- **Report export.** The format of `REPORT_EXPORT` starts on the default `Report format`. Only PDF shows the quality choice.
- **Conscious choice.** `radio-group` may start on a value only when the user stored it as a default.

## Core operations that the contract names
None of these exists on d61fc9bb. Wave 3 of `plans/capture-2.md` owns them.
- A typed defaults store with the seven settings and their first values.
- The photo policy stored with each inspection at creation, and read by completeness and by finalize.

## Replacement text
The fenced block below holds 9 edit blocks. Apply them in order.
- `[before]` to `[after]` is a text that occurs exactly once in the named file. Replace it with the text from `[after]` to `[end]`.
- A line number is that of the named file after the cards before this one, applied to d61fc9bb. A block without one follows an earlier block of this card.
- Write the date of the owner's answer, as `YYYY-MM-DD`, in place of each `{date}`.

```text
[edit 1] Global sitemap, new node before the quality page (line 784)
file: context/DESIGN.md
[before]
    ST --> QS[Photo and PDF quality · L2 PUSH_DETAIL]
[after]
    ST --> DF[Defaults · L2 PUSH_DETAIL]
    ST --> QS[Photo and PDF quality · L2 PUSH_DETAIL]
[end]

[edit 2] Page inventory, new row before QUALITY_SETTINGS (line 813)
file: context/DESIGN.md
[before]
| 2 | `QUALITY_SETTINGS` | `settings/quality` |
[after]
| 2 | `DEFAULTS_SETTINGS` | `settings/defaults` | `PUSH_DETAIL` | `SETTINGS_ROOT` | Hidden | Defaults card of `plans/capture-2.md` |
| 2 | `QUALITY_SETTINGS` | `settings/quality` |
[end]

[edit 3] Core screen composition contract, new subsection Defaults registry before the past inspections contract (line 860)
file: context/DESIGN.md
[before]
#### Past inspections and draft discard contract
[after]
#### Defaults registry

`DEFAULTS_SETTINGS` has the title `Defaults` and holds five `section-header` groups in fixed order: Inspection, Capture, Compare, Notice, Report. It holds exactly these settings:

| Group | Setting | Control | Choices | First value | Read when |
| --- | --- | --- | --- | --- | --- |
| Inspection | `Inspection type` | `radio-group` | `Routine`, `Ingoing`, `Exit`, `Annual` | `Routine` | `INSPECTION_SETUP` opens: the type it starts on |
| Capture | `Photo for` | `segmented-control` | `Every item`, `Issues only` | `Every item` | An inspection is created: its photo policy, `EVERY_RATED_ITEM` or `ADVERSE_ONLY` |
| Capture | `Rate OK on photo` | `switch-row` | on, off | on | A photo run starts |
| Compare | `Start with compare` | `switch-row` | on, off | off | The capture route of an inspection first opens |
| Compare | `Layout` | `segmented-control` | `Side by side`, `Stacked` | `Side by side` | The capture route of an inspection first opens |
| Notice | `Delivery method` | `radio-group` | `Ask each time`, `Text message (SMS)`, `Email`, `Letter` | `Ask each time` | A delivery form opens: the method it suggests; `Ask each time` suggests none |
| Report | `Report format` | `segmented-control` | `PDF`, `HTML` | `PDF` | An export task opens: the format it starts on |

A change saves at once; the page has no save action. A failed save keeps the stored value, returns the control to it and shows one `feedback-banner` with `Try again`. A setting is read only at the moment its row names; work that is open or restored keeps the value it read. A default never changes recorded data: a rating, a note, a photo, the photo policy of an existing inspection, a recorded notice delivery or a generated report. A suggested value stays visible and editable where it is used, and the notice suggestion records no delivery. Photo quality and PDF quality stay on `QUALITY_SETTINGS`.

Entry focuses `page:defaults-settings:title`. The page scrolls within `FieldLedgerDetailScaffold`. A setting that was never stored uses its first value. A read failure shows a persistent `Try again` action and neither shows nor writes first values in place of the stored ones. Writes are single-flight. Back waits for a pending write; a failed write keeps the page and focuses `Try again`. Recreation keeps the pending write; a process restart reloads the stored values. Provider and permission states are `NOT_APPLICABLE`, because the store is local.

#### Past inspections and draft discard contract
[end]

[edit 4] Section 3, row REPORT_EXPORT, format default (line 59)
file: docs/UI-UX-ELEMENTS.md
[before]
PDF 默认并显示质量选择；HTML 不显示质量；
[after]
格式按 `Report format` 默认值初始化；仅 PDF 显示质量选择，HTML 不显示质量；
[end]

[edit 5] Supporting routes and overlays, new row before the quality row (line 1036)
file: context/DESIGN.md
[before]
| Settings `Photo and PDF quality` | `PUSH` | `QUALITY_SETTINGS` | Back Pop | Quality row |
[after]
| Settings `Defaults` | `PUSH` | `DEFAULTS_SETTINGS` | Back Pop | Defaults row |
| Settings `Photo and PDF quality` | `PUSH` | `QUALITY_SETTINGS` | Back Pop | Quality row |
[end]

[edit 6] Form and selection component matrix, row radio-group, behaviour (line 1732)
file: context/DESIGN.md
[before]
no option is preselected when a conscious decision is required |
[after]
no option is preselected when a conscious decision is required, except from a default that the user stored in `DEFAULTS_SETTINGS` |
[end]

[edit 7] Section 3, new row after QUALITY_SETTINGS (line 66)
file: docs/UI-UX-ELEMENTS.md
[before]
| `LOCAL_MEDIA_SETTINGS` |
[after]
| `DEFAULTS_SETTINGS` | 设定各功能的默认值 | `detail-scaffold`, `section-header`, `radio-group`, `segmented-control`, `switch-row` | `feedback-banner`; 五个分组顺序固定，改动即时保存 | `plans/capture-2.md` 的默认值卡 |
| `LOCAL_MEDIA_SETTINGS` |
[end]

[edit 8] Section 5, default settings (line 154)
file: docs/inspection-app-requirements.md
[before]
（五个分组是建议细节，未逐项确认；来源
[after]
（五个分组经业主确认，{date}；来源
[end]

[edit 9] Section 12, unconfirmed details (line 320)
file: docs/inspection-app-requirements.md
[before]
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门；五个设置分组。
[after]
{date} 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。
以下是建议细节，业主未逐项确认，不得当作已确认决定：A→B→C 顺序及 B、C 前的阶段门。
[end]
```

## Mutants (hygiene)
Each mutant changes one text of a copy of the candidate documents. The DoD must exit 1 with the line shown.
In an expected line, `{answer-date}` stands for the date of the owner's answer. The trial used 2026-12-13.

| Mutant | Expected line |
|---|---|
| `settings/defaults` to `settings/default` | `[DOD-FAIL] DESIGN.md lacks - settings/defaults` |
| the `Defaults` route row removed | `` [DOD-FAIL] DESIGN.md lacks - \| Settings `Defaults` \| `PUSH` \| `DEFAULTS_SETTINGS` \| Back Pop \| Defaults row \| `` |
| "It holds exactly these settings:" to "It holds these settings and others:" | `[DOD-FAIL] DESIGN.md lacks - It holds exactly these settings:` |
| a failed save no longer returns the control to the stored value | `` [DOD-FAIL] DESIGN.md lacks - A failed save keeps the stored value, returns the control to it and shows one `feedback-banner` with `Try again`. `` |
| open work reads a changed default again | `[DOD-FAIL] DESIGN.md lacks - A setting is read only at the moment its row names; work that is open or restored keeps the value it read.` |
| "A default never changes recorded data" to "A default may change recorded data" | `[DOD-FAIL] DESIGN.md lacks - A default never changes recorded data` |
| "the notice suggestion records no delivery" to "records a delivery" | `[DOD-FAIL] DESIGN.md lacks - the notice suggestion records no delivery` |
| a read failure shows first values | `` [DOD-FAIL] DESIGN.md lacks - A read failure shows a persistent `Try again` action and neither shows nor writes first values in place of the stored ones. `` |
| Back no longer waits for a pending write | `` [DOD-FAIL] DESIGN.md lacks - Back waits for a pending write; a failed write keeps the page and focuses `Try again`. `` |
| the registry row `Inspection type` deleted | `[DOD-FAIL] the Defaults registry of DESIGN.md differs from its registered text` |
| a registry row `Quality` added | `[DOD-FAIL] the Defaults registry of DESIGN.md differs from its registered text` |
| a wrong choice: `Issues only` to `No items` | `[DOD-FAIL] the Defaults registry of DESIGN.md differs from its registered text` |
| a wrong first value: `Inspection type` starts on `Exit` | `[DOD-FAIL] the Defaults registry of DESIGN.md differs from its registered text` |
| a changed read moment: `Rate OK on photo` read at each photo | `[DOD-FAIL] the Defaults registry of DESIGN.md differs from its registered text` |
| a required sentence of `context/DESIGN.md` put inside an HTML comment: "A change saves at once; the page has no save action." | `[DOD-FAIL] DESIGN.md lacks - A change saves at once; the page has no save action.` |
| the old `radio-group` rule without its exception added | `[DOD-FAIL] DESIGN.md still holds - when a conscious decision is required \|` |
| `DEFAULTS_SETTINGS` to `DEFAULT_SETTINGS` in `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - \| `DEFAULTS_SETTINGS` \| `` |
| `switch-row` removed from the `DEFAULTS_SETTINGS` row of `docs/UI-UX-ELEMENTS.md` | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - `detail-scaffold`, `section-header`, `radio-group`, `segmented-control`, `switch-row` \| `feedback-banner` `` |
| the `REPORT_EXPORT` row shows the quality choice for HTML too | `` [DOD-FAIL] UI-UX-ELEMENTS.md lacks - 格式按 `Report format` 默认值初始化；仅 PDF 显示质量选择，HTML 不显示质量； `` |
| the `REPORT_EXPORT` row of `docs/UI-UX-ELEMENTS.md` keeps "PDF 默认" | `[DOD-FAIL] UI-UX-ELEMENTS.md still holds - PDF 默认并显示质量选择` |
| the card id removed from section 12 of the requirements file | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-DEFAULTS` |
| the line of the five settings groups deleted (section 5) | `` [DOD-FAIL] the requirements file lacks - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| the five-group statement changed: `Compare` removed | `` [DOD-FAIL] the requirements file lacks - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| the confirmation of section 5 removed | `` [DOD-FAIL] the requirements file lacks - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| the statement of section 12 cut after its colon | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| the date of the section 12 statement removed | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| the date of the section 5 confirmation changed to 2999-12-31 | `[DOD-FAIL] the requirements file holds two answer dates - 2999-12-31 and {answer-date}` |
| the statement of section 5 put inside an HTML comment (设置为每个功能组保存默认值：Inspection...) | `` [DOD-FAIL] the requirements file lacks - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| the line of the statement of section 5 moved to the end of the file (设置为每个功能组保存默认值：Inspection...) | `` [DOD-FAIL] the requirements file holds outside section 5 - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| a second copy of the statement of section 5 added with the date 2999-12-31 (设置为每个功能组保存默认值：Inspection...) | `` [DOD-FAIL] the requirements file holds more than once - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| the statement of section 12 put inside an HTML comment (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file lacks - T2-CAP2-PAGE-DEFAULTS` |
| the line of the statement of section 12 moved to the end of the file (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file holds outside section 12 - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a second copy of the statement of section 12 added with the date 2999-12-31 (YYYY-MM-DD 业主确认（卡 T2-CAP...) | `[DOD-FAIL] the requirements file holds more than once - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| the date of the section 12 statement written as 2026-13-45 | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| the date of the section 12 statement written as 2027-02-30, a day that does not exist | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| the date of the section 12 statement written as 1999-01-01, a day before the card was registered | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| one more digit before the date of the section 12 statement (a year of five digits) | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a full-width digit (U+FF11) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| an Arabic-Indic digit (U+0661) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a letter with an accent (U+00E9) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a mathematical bold digit (U+1D7CF, outside the basic plane) before the date of the section 12 statement | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a bracket before the section 12 statement on its line | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| a text after the section 12 statement on its line | `[DOD-FAIL] the requirements file lacks - YYYY-MM-DD 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。` |
| one more digit before the date of the statement of section 5 (设置为每个功能组保存默认值：Inspection...) | `` [DOD-FAIL] the requirements file lacks - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| a second copy of the statement of section 5 added without a date (设置为每个功能组保存默认值：Inspection...) | `` [DOD-FAIL] the requirements file holds more than once - 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，YYYY-MM-DD；来源 `plans/capture-2.md` 第 1 节 U7） `` |
| a second heading line of section 12 added at the end of the file | `[DOD-FAIL] the requirements file holds no single heading of section 12` |
| a `{date}` left in the requirements file | `[DOD-FAIL] the requirements file still holds - {date}` |
| the mark 五个分组是建议细节 added to the requirements file | `[DOD-FAIL] the requirements file still holds - 五个分组是建议细节` |

All 48 gave these lines on a sketch of this card on d61fc9bb (2026-12-13). The unchanged sketch exited 0.
The trial wrote 2026-12-13 in place of each `{date}`.
The trial also read the blocks back from this card file and applied them to the documents before this card. The result equals the sketch byte for byte.

## Size estimate
A complete sketch on d61fc9bb changes 31 lines: 23 in `context/DESIGN.md` (22 added, 1 deleted), 3 in `docs/UI-UX-ELEMENTS.md` (2 added, 1 deleted), 5 in `docs/inspection-app-requirements.md` (3 added, 2 deleted).
The sketch applies this card after the sketches of the cards before it.
The budget of 40 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] Defaults page, its seven settings and the default rules present; requirements file marks the five groups confirmed`
- A required text and a dated statement count only outside an HTML comment. The check reads `<!--` as the start of a comment wherever it stands, also inside a code span or a code fence, up to the next `-->`. On d61fc9bb no document of this card holds `<!--`.
- The DoD also compares the Defaults registry of DESIGN.md with its registered text by SHA-256 (`e424432211a55f152ce44130562c030ab917f8f9cfe3b7467238b8ebb1c5b8c7`). The text is the lines of `context/DESIGN.md` from the line that starts with `#### Defaults registry` up to the next line that starts with `#### Past inspections and draft discard contract`, with LF line ends.
- The DoD also finds each statement below in `docs/inspection-app-requirements.md`, with one date of the form YYYY-MM-DD in place of `{date}`. Each must occur exactly once, outside an HTML comment, between the heading line of its section and the next line that starts with `## `. That heading line must occur exactly once. A date is a complete token of ten characters and a calendar date; a Unicode decimal digit, a Unicode letter or an ASCII hyphen directly beside it makes it no date. A statement marked as a whole line must be its complete line, with nothing before it and nothing after it on that line. A date before 2026-12-12 is no date, because an answer given before this card was registered does not count. Every statement must hold the same date.
  - In section 5 (heading line starts with `## 5.` and a space): 设置为每个功能组保存默认值：Inspection、Capture、Compare、Notice、Report（五个分组经业主确认，{date}；来源 `plans/capture-2.md` 第 1 节 U7）
  - In section 12 (heading line starts with `## 12.` and a space), as a whole line: {date} 业主确认（卡 T2-CAP2-PAGE-DEFAULTS）：五个设置分组。
- A statement that is absent, inside an HTML comment, without a valid date, or not a whole line where it must be one, gives `[DOD-FAIL] the requirements file lacks - ` and the statement with `YYYY-MM-DD`. A second copy of the statement, with or without a date, gives `holds more than once - `. A heading that is absent or occurs twice gives `holds no single heading of ` and the section. A statement in another section gives `holds outside `, the section and the statement. Two dates give `holds two answer dates - ` and both dates.

## Attempt evidence

### Owner approval A1 (recorded before the first document edit)
Session: 462b5ede-134c-4cb5-9979-2899f1eac675. Time of all answers: 2026-12-13T21:06:20Z, asked in two rounds (questions 1 to 4, then 5 and 6).
Before asking, the session pointed the owner to prototype v3 (`_local/prototype/myinspection-v1-prototype.html`) and to the section Replacement text. Q4 and Q6 were asked with the card's lists written out (section Facts and the registry's Read when column).
The card was registered before these answers. Each answer is the option the owner chose, in its words; the owner added no note. No answer changes a rule, so no amendment is recorded.

| # | Question as asked | Owner's answer |
|---|---|---|
| 1 | (Defaults page in DESIGN.md): is there one Defaults page under Settings, with the groups Inspection, Capture, Compare, Notice and Report? | "Yes, as drafted" |
| 2 | does it hold these seven settings and no other: `Inspection type`, `Photo for`, `Rate OK on photo`, `Start with compare`, `Layout`, `Delivery method`, `Report format`? | "Yes, as drafted" |
| 3 | (Delivery method differs from prototype v3, which starts on Text): are the first values `Routine`, `Every item`, on, off, `Side by side`, `Ask each time` and `PDF`? | "Yes, as drafted" |
| 4 | do the five other settings of prototype v3 stay out? They are `On leaving` (leaving always keeps the draft), `After a photo` (a run always advances), `Camera overlay` (has its own control), `Quality` (QUALITY_SETTINGS holds it) and `Report for` (both reports generate after finalize). | "Yes, as drafted" |
| 5 | does a default never change data that is already recorded? | "Yes, as drafted" |
| 6 | do you approve each `Read when` entry: Inspection type when setup opens; Photo for when an inspection is created; Rate OK when a photo run starts; Start with compare and Layout when an inspection's capture route first opens; Delivery method when a delivery form opens (Ask each time suggests none); Report format when an export task opens? Open or restored work keeps its captured values and does not reread changed defaults. | "Yes, as drafted" |

### RED (A4)
On base c95c7956 the DoD exits 1 with `[DOD-FAIL] DESIGN.md lacks - DEFAULTS_SETTINGS`.

### Edit
A script applied the 9 blocks of Replacement text in order, with 2026-12-13, the date of the owner's answer, in place of each `{date}`; each [before] text occurred exactly once. The diff is 27 added and 4 deleted lines: 22/1 in `context/DESIGN.md`, 2/1 in `docs/UI-UX-ELEMENTS.md`, 3/2 in `docs/inspection-app-requirements.md`, as the sketch.

### Guard sweep (A5)
Each mutant ran in its own scratch copy of the three candidate documents outside the repository. The unchanged copy exits 0 with `[DOD-PASS]`. Each mutant exits 1 with the line that the section Mutants names, with 2026-12-13 for `{answer-date}`; the script compared each line exactly.

| # | Mutant | Exit | Line |
|---|---|---|---|
| 1 | `settings/defaults` to `settings/default` | 1 | as the section Mutants names, matched exactly |
| 2 | the `Defaults` route row removed | 1 | as the section Mutants names, matched exactly |
| 3 | "It holds exactly these settings:" to "It holds these settings and others:" | 1 | as the section Mutants names, matched exactly |
| 4 | a failed save no longer returns the control to the stored value | 1 | as the section Mutants names, matched exactly |
| 5 | open work reads a changed default again | 1 | as the section Mutants names, matched exactly |
| 6 | "A default never changes recorded data" to "A default may change recorded data" | 1 | as the section Mutants names, matched exactly |
| 7 | "the notice suggestion records no delivery" to "records a delivery" | 1 | as the section Mutants names, matched exactly |
| 8 | a read failure shows first values | 1 | as the section Mutants names, matched exactly |
| 9 | Back no longer waits for a pending write | 1 | as the section Mutants names, matched exactly |
| 10 | the registry row `Inspection type` deleted | 1 | as the section Mutants names, matched exactly |
| 11 | a registry row `Quality` added | 1 | as the section Mutants names, matched exactly |
| 12 | a wrong choice: `Issues only` to `No items` | 1 | as the section Mutants names, matched exactly |
| 13 | a wrong first value: `Inspection type` starts on `Exit` | 1 | as the section Mutants names, matched exactly |
| 14 | a changed read moment: `Rate OK on photo` read at each photo | 1 | as the section Mutants names, matched exactly |
| 15 | a required sentence of `context/DESIGN.md` put inside an HTML comment: "A change saves at once; the page has no save action." | 1 | as the section Mutants names, matched exactly |
| 16 | the old `radio-group` rule without its exception added | 1 | as the section Mutants names, matched exactly |
| 17 | `DEFAULTS_SETTINGS` to `DEFAULT_SETTINGS` in `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 18 | `switch-row` removed from the `DEFAULTS_SETTINGS` row of `docs/UI-UX-ELEMENTS.md` | 1 | as the section Mutants names, matched exactly |
| 19 | the `REPORT_EXPORT` row shows the quality choice for HTML too | 1 | as the section Mutants names, matched exactly |
| 20 | the `REPORT_EXPORT` row of `docs/UI-UX-ELEMENTS.md` keeps "PDF 默认" | 1 | as the section Mutants names, matched exactly |
| 21 | the card id removed from section 12 of the requirements file | 1 | as the section Mutants names, matched exactly |
| 22 | the line of the five settings groups deleted (section 5) | 1 | as the section Mutants names, matched exactly |
| 23 | the five-group statement changed: `Compare` removed | 1 | as the section Mutants names, matched exactly |
| 24 | the confirmation of section 5 removed | 1 | as the section Mutants names, matched exactly |
| 25 | the statement of section 12 cut after its colon | 1 | as the section Mutants names, matched exactly |
| 26 | the date of the section 12 statement removed | 1 | as the section Mutants names, matched exactly |
| 27 | the date of the section 5 confirmation changed to 2999-12-31 | 1 | as the section Mutants names, matched exactly |
| 28 | the statement of section 5 put inside an HTML comment (设置为每个功能组保存默认值：Inspection...) | 1 | as the section Mutants names, matched exactly |
| 29 | the line of the statement of section 5 moved to the end of the file (设置为每个功能组保存默认值：Inspection...) | 1 | as the section Mutants names, matched exactly |
| 30 | a second copy of the statement of section 5 added with the date 2999-12-31 (设置为每个功能组保存默认值：Inspection...) | 1 | as the section Mutants names, matched exactly |
| 31 | the statement of section 12 put inside an HTML comment (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 32 | the line of the statement of section 12 moved to the end of the file (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 33 | a second copy of the statement of section 12 added with the date 2999-12-31 (YYYY-MM-DD 业主确认（卡 T2-CAP...) | 1 | as the section Mutants names, matched exactly |
| 34 | the date of the section 12 statement written as 2026-13-45 | 1 | as the section Mutants names, matched exactly |
| 35 | the date of the section 12 statement written as 2027-02-30, a day that does not exist | 1 | as the section Mutants names, matched exactly |
| 36 | the date of the section 12 statement written as 1999-01-01, a day before the card was registered | 1 | as the section Mutants names, matched exactly |
| 37 | one more digit before the date of the section 12 statement (a year of five digits) | 1 | as the section Mutants names, matched exactly |
| 38 | a full-width digit (U+FF11) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 39 | an Arabic-Indic digit (U+0661) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 40 | a letter with an accent (U+00E9) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 41 | a mathematical bold digit (U+1D7CF, outside the basic plane) before the date of the section 12 statement | 1 | as the section Mutants names, matched exactly |
| 42 | a bracket before the section 12 statement on its line | 1 | as the section Mutants names, matched exactly |
| 43 | a text after the section 12 statement on its line | 1 | as the section Mutants names, matched exactly |
| 44 | one more digit before the date of the statement of section 5 (设置为每个功能组保存默认值：Inspection...) | 1 | as the section Mutants names, matched exactly |
| 45 | a second copy of the statement of section 5 added without a date (设置为每个功能组保存默认值：Inspection...) | 1 | as the section Mutants names, matched exactly |
| 46 | a second heading line of section 12 added at the end of the file | 1 | as the section Mutants names, matched exactly |
| 47 | a `{date}` left in the requirements file | 1 | as the section Mutants names, matched exactly |
| 48 | the mark 五个分组是建议细节 added to the requirements file | 1 | as the section Mutants names, matched exactly |

### DoD
`dod_command` from the worktree root: exit 0, `[DOD-PASS] Defaults page, its seven settings and the default rules present; requirements file marks the five groups confirmed`.

### Acceptance
| Item | Proof | Result |
|---|---|---|
| A1 | Section Owner approval A1 above, committed in 5fb5d5ca before the first document edit | Recorded |
| A2 | A script applied the 9 blocks read from this card; each [before] text occurred exactly once. `git diff c95c7956 -- context docs`: 27 added, 4 deleted, as the sketch | Applied, 31 lines |
| A3 | `dod_command` on the candidate | exit 0, `[DOD-PASS] ...` |
| A4 | `dod_command` on base c95c7956 | exit 1, `[DOD-FAIL] DESIGN.md lacks - DEFAULTS_SETTINGS` |
| A5 | Guard sweep table above, one copy each outside the repository | 48 of 48 exit 1 with the named line; unchanged copy exits 0 |
| A6 | Guard sweep mutants 22 to 48 remove, move, comment out, duplicate or corrupt the dated statements | Each exits 1 with the named line |
