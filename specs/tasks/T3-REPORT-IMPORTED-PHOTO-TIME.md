---
id: T3-REPORT-IMPORTED-PHOTO-TIME
title: The caption of an imported photo without an EXIF time shows no time, in both report formats
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/DocumentPlan.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContentProjector.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-IMPORTED-PHOTO-TIME.md
plan_ref: plans/report-export-core.md
sweep: "On 29ea09a1, git grep -n capturedAt under android/core/src/main/kotlin/nz/myinspection/core/report finds these places. ReportModel.kt holds the row time. ReportContentProjector.kt chooses the time (:122), checks it (:138) and puts it into the fingerprint (:258). ReportComposer.kt:347 and ReportHtmlRenderer.kt:208 print it. No code of the app module reads ReportContentPhoto.capturedAt."
diagnosis: "Issue #836: ImportDraftWriter stores an imported photo with exif_time_ms NULL and with the time of the import in created_at. ReportPhotos.kt:27 passes created_at as capturedAt, and ReportContentProjector.kt:122 takes it for each photo without an EXIF time."
requirements:
  - R1. WHERE a photo has no EXIF time and its source is not CAMERA, the report content shall hold no time for it.
  - R2. WHERE a photo has an EXIF time, or its source is CAMERA, the report content shall hold the same time as before.
  - R3. The PDF and the HTML shall print one caption from the report content, which leaves out a time that the content does not hold.
forbid:
  - A change to the canonical data, to its hash, or to the canonical vector in ReportTestFixtures.kt
  - A new expected fingerprint or digest that was read from a failing test instead of derived from the old bytes
  - A weaker check of the photo time in ReportContentProjector.kt:138
  - A change under android/core/src/main/sqldelight/ or to another frozen path
non_goals:
  - "A text for a time that nobody knows, such as Time unknown: the source IMPORTED stands in the caption"
  - "The time of a camera photo without an EXIF time: see Decisions"
  - "The order of photos on the compare page, which uses created_at and shows no time"
acceptance:
  - "A1 [R1][R2][R3] ReportComposerLayoutContractTest, without an EXIF time only a camera photo shows the time of its row, inline and in the appendix - four photos have the exact captions, inline and in the appendix. They are item and room photos, from CAMERA and IMPORTED, with and without an EXIF time (dod)."
  - "A2 [R1][R3] ReportHtmlRendererTest, identity timestamps are spelled as the composer spells them - an imported photo without an EXIF time has its exact caption, without a time (dod)."
  - "A3 [R1][R2] ReportContentProjectorTest - the photo of the canonical vector has no time, and the two fingerprints are those of section Derived values (dod)."
  - "A4 [R2][R3] ReportHtmlStreamTest - file 1 has the new digest, and files 2 to 4 keep theirs (dod)."
  - "A5 The new values come from a script that imports no application code. It first gives the old pinned values from the old bytes. Attempt evidence holds its output (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the nullable fields and the shared caption, and the projector still gives each photo the time of its row. The seven tests of section Drafting evidence fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: every test of the report packages passes, the four classes of A1 to A4 and ReportSourcePurityTest among them. With the stub of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - each source gets the time of its row (A1); a camera photo loses that time (A1); an imported photo loses its EXIF time (A1); the caption prints the word null (A1)
doc_sync: None after merge.
---

# T3-REPORT-IMPORTED-PHOTO-TIME

## Deliverable
`ReportContentPhoto.capturedAt` is empty when nobody knows the time. Both formats print `ReportContentPhoto.caption`.
An imported photo without an EXIF time has the caption `1.2.1 · IMPORTED`.

## Why
Issue #836. A report is evidence. Today it dates the photos of an old report to the day of the import.

## Decisions
- Only `CAMERA` gets the time of its row. An unknown source gets none, so the rule fails to the safe side.
- The camera case stays as it is. `PhotoAssociation` reads the clock after it processed the file, so the row time is an approximation of the capture. The caption does not say so.
- The check of the photo time stays: the EXIF time, or the row time without one, must be above 0. It also covers a photo whose time is not shown.
- The canonical vector in `ReportTestFixtures.kt` writes its source as `imported`, in lower case. It stays: it equals golden vector 1 of the canonical hash, and upper case would change the pinned data hash. The database allows only `CAMERA` and `IMPORTED`.
- The rule compares with `CAMERA`, so this lower-case photo loses its time too. The fixtures then follow the rule, and their assertions stay exact.

## Derived values
| Value | Old | New |
|---|---|---|
| Fingerprint, landlord | `d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde` | `ebf1b402c629d4b008e78d564cdd595e1e119440d2f69bd5dd8002314306f874` |
| Fingerprint, tenant | `08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3` | `ab3ca3483c569d133c093633309c593edf7b7284dc22474ad5ece3cdb4f5d677` |
| HTML file 1 | `7159157ace1d3a90` | `d6e32a9d0f813855` |

Derivation:
1. Write the text that the fingerprint covers and the four HTML files with the old code. Their SHA-256 must be the old pinned values.
2. In the text of the fingerprint, replace the time of the imported photo with `null`. Take the SHA-256.
3. In file 1, remove ` · 2025-08-16T12:13:20+12` from the one caption, and replace the old fingerprint with the new one. Take the SHA-256 and its first 16 characters.
4. Files 2 to 4 print no imported photo, so they do not change.

## Not proven
- No test runs an import and then an export through the app, because no page makes a report file yet.
- The Android PDF writer was not run. The tests read the drawn text of the page plan.

## Order
T3-REPORT-PDF-COVER-FACTS changes another part of `ReportComposer.kt`. The two cards do not run at the same time, and either can go first. This one is recommended first.
This card merges before a page exports a report.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG. One Gradle run held the prototypes of four cards: the three of this review and T5-BACKUP-INSPECTION-COUNT. It passed 793 core tests, 6 e2e tests and 90 app tests. Four core tests, which need symbolic links, and one app test were skipped. The `dod_command` was not run on its own.
- RED, the stub of A6: 7 tests failed on their assertions, and 413 passed.
  - ReportComposerLayoutContractTest: `without an EXIF time only a camera photo shows the time of its row, inline and in the appendix`, `photo captions render reference, source and a fixed ISO-8601 instant`, `known fixture requests keep their independent language at every entry`
  - ReportContentProjectorTest: `golden fingerprints and named mutations cover the complete semantic contract`, `projects one ordered semantic report with separately labelled provenance`
  - ReportHtmlRendererTest: `identity timestamps are spelled as the composer spells them`
  - ReportHtmlStreamTest: `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`
- GREEN, the prototype: 420 of 420 tests passed. This run left out the four classes that read Gradle resources. The Gradle run has them.
- Mutants: 4 of 4 failed A1, and the unchanged control passed.
- The code wrote the derived values byte for byte.

## Size estimate
A prototype changes 59 lines by `git diff --numstat`, added/deleted: `DocumentPlan.kt` 1/1, `ReportComposer.kt` 2/4, `ReportContent.kt` 7/2, `ReportContentProjector.kt` 2/1, `ReportHtmlRenderer.kt` 1/1, `ReportComposerLayoutContractTest.kt` 20/5, `ReportContentProjectorTest.kt` 3/3, `ReportHtmlRendererTest.kt` 2/0, `ReportHtmlStreamTest.kt` 2/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerLayoutContractTest`: `without an EXIF time only a camera photo shows the time of its row, inline and in the appendix` | Pass. Mutants M1 to M4 fail it. |
| A2 | `ReportHtmlRendererTest`: `identity timestamps are spelled as the composer spells them` | Pass. |
| A3 | `ReportContentProjectorTest`: `projects one ordered semantic report with separately labelled provenance` and `golden fingerprints and named mutations cover the complete semantic contract` | Pass. |
| A4 | `ReportHtmlStreamTest`: `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound` | Pass. The digests of files 2 to 4 are unchanged. |
| A5 | The derivation below | The script reproduces each old pinned value and gives each new one. |
| A6 | The `dod_command` on the test commit e4d3db41 | Exit 1. Core: 428 tests, 7 failed. `e2eTest`: 6 tests, 0 failed. Each failure is an assertion. The messages are below. |

GREEN: the `dod_command` on 0b6529f9 exits 0. Core: 428 tests, 0 failed, 0 skipped. `e2eTest`: 6 tests, 0 failed, 0 skipped.

Messages of the RED run, shortened (`...`):
- `ReportComposerLayoutContractTest`
  - `without an EXIF time only a camera photo shows the time of its row, inline and in the appendix`: `INLINE expected [[1.2.1 · CAMERA · 2027-02-03T13:00:00+13, 1.2.2 · IMPORTED, 1.R.1 · IMPORTED, 1.R.2 · IMPORTED · 2025-08-16T12:10:00+12]] but found [[1.R.1 · IMPORTED · 2027-02-03T13:00:00+13, ...`
  - `photo captions render reference, source and a fixed ISO-8601 instant`: `expected [1.R.1 · imported] but found [1.R.1 · imported · 2025-08-16T12:13:20+12]`
  - `known fixture requests keep their independent language at every entry`: `missing fixed request: MeasureRequest(text=1.R.1 · imported, language=NEUTRAL, style=CAPTION, widthMm=180)`
- `ReportContentProjectorTest`
  - `golden fingerprints and named mutations cover the complete semantic contract`: `expected [ebf1b402...] but found [d76654d9...]`
  - `projects one ordered semantic report with separately labelled provenance`: `expected [[ReportContentPhoto(id=photo-room, ..., capturedAt=null, privacy=false)]] but found [[ReportContentPhoto(id=photo-room, ...`
- `ReportHtmlRendererTest`
  - `identity timestamps are spelled as the composer spells them`: `Expected the char sequence to contain the substring. ...`
- `ReportHtmlStreamTest`
  - `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`: `case 0 expected [[d6e32a9d0f813855, d6e32a9d0f813855]] but found [[7159157ace1d3a90, 7159157ace1d3a90]]`

Derivation of the new values. The old bytes are the fingerprint texts and the four HTML files that the old code wrote during the draft. The script proves each one by its old pinned digest and stops when a digest differs.
```js
// Derives the new pinned values from the old bytes. It imports no application code.
import fs from 'fs'
import {createHash} from 'crypto'
const D='D:/Projects/MyInspection/_local/orch-2026-12-23/review-chains/derive/old/'
const read=n=>fs.readFileSync(D+n,'utf8'), sha=t=>createHash('sha256').update(t,'utf8').digest('hex')
const once=(t,a,b)=>{const n=t.split(a).length-1;if(n!==1)throw new Error(`${a} occurs ${n} times`);return t.replace(a,()=>b)}
const is=(got,want,what)=>{if(got!==want)throw new Error(`${what}: ${got} is not ${want}`);console.log(`old ${what} is the pinned ${want}`)}
// 1. The golden fingerprints: the one photo with source imported loses its time.
const old={LANDLORD:'d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde',TENANT:'08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3'}
for(const a of ['LANDLORD','TENANT']){const j=read(`golden-${a}.json`);is(sha(j),old[a],`fingerprint ${a}`)
  if(j.split('"source":"imported"').length!==2)throw new Error('one imported photo expected')
  console.log(`new fingerprint ${a}: ${sha(once(j,'"captured_at":1755303200000','"captured_at":null'))}`)}
// 2. The four HTML files. Only file 1 shows the private photo, which has the source imported.
const base=['7159157ace1d3a90','c69ca8471ae8b2d0','ee728b340a815d08','77f76a72b9758573']
for(let i=1;i<=4;i++){let h=read(`file${i}.html`);const j=read(`file${i}.json`);is(sha(h).slice(0,16),base[i-1],`file ${i}`);const f=sha(j)
  if(h.split(f).length!==2)throw new Error('the file must hold its fingerprint once')
  const n=j.split('"source":"imported"').length-1
  if(n===0){console.log(`file ${i}: no imported photo, so no change`);continue}
  const at=/"captured_at":(\d+),"content_hash":"ph-hash-2"/.exec(j)[1]
  h=once(h,f,sha(once(j,`"captured_at":${at},"content_hash":"ph-hash-2"`,'"captured_at":null,"content_hash":"ph-hash-2"')))
  const time=/ · imported( · [0-9T:+-]+)</.exec(h);console.log(`file ${i}: the caption loses "${time[1]}"`);h=once(h,time[0],' · imported<')
  console.log(`new file ${i}: ${sha(h).slice(0,16)}`)}
```
Its output in this lane:
```text
old fingerprint LANDLORD is the pinned d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde
new fingerprint LANDLORD: ebf1b402c629d4b008e78d564cdd595e1e119440d2f69bd5dd8002314306f874
old fingerprint TENANT is the pinned 08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3
new fingerprint TENANT: ab3ca3483c569d133c093633309c593edf7b7284dc22474ad5ece3cdb4f5d677
old file 1 is the pinned 7159157ace1d3a90
file 1: the caption loses " · 2025-08-16T12:13:20+12"
new file 1: d6e32a9d0f813855
old file 2 is the pinned c69ca8471ae8b2d0
file 2: no imported photo, so no change
old file 3 is the pinned ee728b340a815d08
file 3: no imported photo, so no change
old file 4 is the pinned 77f76a72b9758573
file 4: no imported photo, so no change
```

Guards of the change, and the mutants that loosen them. All ran in one Gradle run against `ReportComposerLayoutContractTest`, beside an unchanged copy that passed:
- M1, each source gets the time of its row: 3 of 23 tests fail, the A1 test among them.
- M2, a camera photo loses the time of its row: 1 of 23 tests fails, the A1 test.
- M3, a photo that is not from `CAMERA` loses its EXIF time: 4 of 23 tests fail, the A1 test among them.
- M4, the caption prints the word null for an absent time: 3 of 23 tests fail, the A1 test among them. `photo captions render reference, source and a fixed ISO-8601 instant` found `1.R.1 · imported · null`.

Changed lines without the card file: 63. The budget is 120.
