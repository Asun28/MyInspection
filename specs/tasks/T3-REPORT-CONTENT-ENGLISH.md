---
id: T3-REPORT-CONTENT-ENGLISH
title: The projection keeps the English text only, so no translation is in the content of a report or in its fingerprint
status: todo
depends_on: [T3-REPORT-HTML-ENGLISH]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContent.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/content/ReportContentProjector.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportContentAdapterTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/ReportContentProjectorTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixture.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfDeviceFixtureTest.kt
  - docs/spike/PDF-DEVICE-FIXTURE.md
  - specs/tasks/T3-REPORT-CONTENT-ENGLISH.md
sweep: a search for the old fingerprints, for the short form zh and for equal texts of the content over android/ and docs/ found these files; the recorded evidence in PDF-DEVICE-ACCEPTANCE.md, ADR-0007 and T3-PDF-DEVICE-FIXTURE.md stays
plan_ref: plans/report-language.md
requirements:
  - R1. ReportContentProjector shall put the English text of each fixed text into the content, and no translation.
  - R2. WHEN only a translation of a fixed text is added, changed or removed, and the snapshot and the template stay the same, the semantic fingerprint shall stay the same.
  - R3. The native data_hash and contract_version 1 shall stay the same.
forbid:
  - A change to the canonical JSON code or to InspectionSnapshot
  - A new fingerprint literal that was read from a failing test instead of derived from the old canonical JSON
  - A change to the recorded results in docs/spike/PDF-DEVICE-ACCEPTANCE.md or docs/adr/0007-report-interchange.md
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "A parameter for the language of a report"
  - "A new device run: the recorded run printed both languages and stays as evidence of its date"
acceptance:
  - "A1 [R1][R2] ReportContentProjectorTest - for each audience the same report with its Chinese texts, without them and with other ones gives one fingerprint, and no text of the content holds a translation (dod)."
  - "A2 [R1][R3] ReportContentProjectorTest - the two new fingerprint literals pass, and the data hash literal and contract version 1 pass unchanged (dod)."
  - "A3 [R1][R3] PdfDeviceFixtureTest - the fixture holds the new semantic literal and the old native literal. The run on the approved photos follows docs/spike/PDF-DEVICE-FIXTURE.md: MYINSPECTION_REAL80_DIR is set, and Gradle gets --rerun-tasks --no-build-cache; Attempt evidence holds its [REAL80-FIXTURE] line with both digests (dod)."
  - "A4 [R2] ReportHtmlStreamTest - the four file digests equal the files of T3-REPORT-HTML-ENGLISH with only the fingerprint replaced (dod)."
  - "A5 RED first - the test commit changes only the tests. The DoD command with --continue exits 1, and the tests of A1, A2, A3 and A4 fail on their assertions in both modules; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.Report*" --tests "nz.myinspection.core.report.content.*" --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest" --tests "nz.myinspection.app.export.pdf.PdfDeviceFixtureTest"
dod_exit: 0
dod_assert: every report test and both fixture literals pass. With the old projection the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the projection keeps the translation of one of these: room label, item label, remediation, glossary label, glossary meaning, disclaimer, tenant agreement (A1); the report language is zh (A2); the contract version is 2 (A2)
doc_sync: docs/spike/PDF-DEVICE-FIXTURE.md in this card.
---

# T3-REPORT-CONTENT-ENGLISH

## Deliverable
`ReportContentProjector` settles the language of the content in one place, `REPORT_LANGUAGE`. The short form `zh` of `ReportText` goes.

## Why
The fingerprint covers the Chinese disclaimer and each Chinese label that nobody sees. The file name of an export holds the fingerprint. An app update that corrects one translation would then change the name of an English report, and an exact repeat would be refused.

## Design notes
- The PDF writer and the HTML renderer exist, but no product code joins them to a stored inspection, and no table stores a fingerprint. The new values break no stored report. This card must merge before T3-REPORT-EXPORT-CORE.
- Values of the prototype: landlord `d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde`, tenant `08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3`, device fixture `5d49f0121254cb055a828861c53637bdf9c14a94fab009fcefb1372b15ed9992` (20,159 bytes).
- Each value is the SHA-256 of the old canonical JSON without its `zh` keys: a text now writes `en` only. A Python script without application code derives it; the same script first reproduces the old value.
- File digests of the HTML test: `cab7aa6b83e5d674`, `04d804299a9c60d5`, `b7c89981207e7c82`, `5983a5d1e8208e5c`.
- `docs/spike/PDF-DEVICE-FIXTURE.md` gets the new semantic digest and its byte count, and names the old value, which the recorded device acceptance used.

## Order
- Last card of `plans/report-language.md`. T3-REPORT-EXPORT-CORE needs it.

## Size estimate
A prototype changes 102 lines: the product and debug files 29, the test files 70 and the document 3.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportContentProjectorTest`: `a translation reaches neither the content nor its fingerprint, and a missing one changes nothing`. The third report has other Chinese texts and a text in a further language | Pass for both audiences. Mutants M1 to M8 fail it. |
| A2 | `ReportContentProjectorTest`: `golden fingerprints and named mutations cover the complete semantic contract`, `native integrity always attests the full canonical snapshot not the visible photo subset` and `projects one ordered semantic report with separately labelled provenance` | Pass. The data hash literal `ea9cd02e...` and contract version 1 are unchanged. Mutants M8 and M9 fail the first test. |
| A3 | `PdfDeviceFixtureTest`, and its run on the approved photos below | Pass. The native literal `f8573b32...` is unchanged. |
| A4 | `ReportHtmlStreamTest`: `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`, and the derivation below | Pass. |
| A5 | The `dod_command` with `--continue` on the test commit d342996b, which changes only the five test files | Exit 1. Core: 182 tests, 7 failed. App: 13 tests, 3 failed, 1 skipped (the photo run, not requested there). Each failure is an assertion. The messages are below. |

Messages of the RED run, shortened (`...`):
- `ReportContentProjectorTest`
  - `a translation reaches neither the content nor its fingerprint, and a missing one changes nothing`: `a translation reached the content of LANDLORD expected [[]] but found [[ReportText(en=Good, translations={zh=良好}), ...`
  - `golden fingerprints and named mutations cover the complete semantic contract`: `expected [d76654d9...] but found [bf723b08...]`
  - `audience and privacy are removed before content reaches either renderer`: `expected [ReportText(en=Tenant agreement / signature, translations={})] but found [ReportText(en=Tenant agreement / signature, translations={zh=租客同意 / 签名})]`
  - `projects one ordered semantic report with separately labelled provenance`: `expected [[StatusDefinition(status=GOOD, label=ReportText(en=Good, translations={}), ...`
- `ReportHtmlStreamTest`
  - `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`: `case 0 expected [[cab7aa6b83e5d674, cab7aa6b83e5d674]] but found [[8f9a7c475a4d8408, 8f9a7c475a4d8408]]`
- `ReportComposerGoldenTest`
  - `bilingual text is one indivisible block rather than separate language rows`: `a translation reached the plan`
  - `audience types prevent tenant remediation leakage and retain tenant agreement`: `Expected value to be true.`
- `PdfDeviceFixtureTest`
  - `expected digests are distinct literals and drift is refused by name`: `expected [5d49f012...] but found [af17258a...]`
  - `builder places exactly eighty photos across the four fixed groups`: `expected [[ReportText(en=Panoramas, translations={}), ...`
  - `canonical items follow template order while rooms follow group order`: `expected [[(ReportText(en=Lighting samples, translations={}), Test fixture only / 仅供测试), ...`

Derivation of the literals, before any new expectation ran. The old projection wrote the canonical JSON of each report of the two core tests. The old canonical JSON of the device fixture comes from the oracle that `docs/spike/PDF-DEVICE-FIXTURE.md` names, and the four pages from T3-REPORT-HTML-ENGLISH. Each input is proved by its digest: the script stops when an old value is not reproduced.
```python
"""Imports no application code. derive.py <folder of old canonical JSON> <old device canonical JSON> <folder of old HTML files>"""
import hashlib, json, os, sys
folder, device, pages = sys.argv[1:]
sha = lambda b: hashlib.sha256(b).hexdigest()
canon = lambda v: json.dumps(v, ensure_ascii=False, separators=(',', ':'), sort_keys=True).encode('utf-8')
removed = 0
def english(v):
    global removed
    if isinstance(v, list): return [english(x) for x in v]
    if not isinstance(v, dict): return v
    if 'zh' in v:
        assert set(v) == {'en', 'zh'}, 'zh outside a text'
        removed += 1
    return {k: english(x) for k, x in v.items() if k != 'zh'}
new = {}
def derive(path):
    global removed
    raw = open(path, 'rb').read(); value = json.loads(raw); removed = 0
    assert canon(value) == raw, 'this script does not reproduce the old canonical bytes'
    out = canon(english(value)); new[sha(raw)] = sha(out)
    assert json.loads(out)['native_data_hash'] == value['native_data_hash'] and json.loads(out)['contract_version'] == 1
    return sha(raw), len(raw), removed, sha(out), len(out)
for name in sorted(os.listdir(folder)):
    assert derive(os.path.join(folder, name))[0] + '.json' == name, 'the old fingerprint is not reproduced'
OLD = {'landlord': 'bf723b08cf75fa0357666cec63af223d566fb2984c5aacd6638636159bce6e9a',
       'tenant': 'bc92f38d2685c048ee07b1582f9b8e9d67a30bde684a438a2861f85d954cc662',
       'device': 'af17258a955afaa0dc73bab853db8ed9fa2424b043274f31bafa01c974a7287c'}
for name, old in OLD.items():
    got = derive(device if name == 'device' else os.path.join(folder, old + '.json')); assert got[0] == old
    print(f'{name}: old {got[0]} ({got[1]} bytes) reproduced; {got[2]} zh keys removed; new {got[3]} ({got[4]} bytes)')
for i, old in enumerate(['8f9a7c475a4d8408', '974863af9f8430e3', '6f1b30324b9d1216', '6b0df9165d50b1c6']):
    page = open(os.path.join(pages, f'case{i}.html'), 'rb').read(); assert sha(page)[:16] == old
    hits = [k for k in new if k.encode() in page]; assert len(hits) == 1 and page.count(hits[0].encode()) == 1
    print(f'page {i}: old file {old} reproduced; fingerprint {hits[0][:16]} -> {new[hits[0]][:16]}; new file {sha(page.replace(hits[0].encode(), new[hits[0]].encode()))[:16]}')
```
Its output:
```text
landlord: old bf723b08cf75fa0357666cec63af223d566fb2984c5aacd6638636159bce6e9a (3065 bytes) reproduced; 14 zh keys removed; new d76654d9e71acf0a4f602d164ad173721dec30a6a4f93551c3a5ebe8e6d56dde (2602 bytes)
tenant: old bc92f38d2685c048ee07b1582f9b8e9d67a30bde684a438a2861f85d954cc662 (3034 bytes) reproduced; 14 zh keys removed; new 08e06bc473142dd361f01a324b2895484e6f8c87d9381d3741831ffb812cabd3 (2562 bytes)
device: old af17258a955afaa0dc73bab853db8ed9fa2424b043274f31bafa01c974a7287c (20711 bytes) reproduced; 18 zh keys removed; new 5d49f0121254cb055a828861c53637bdf9c14a94fab009fcefb1372b15ed9992 (20159 bytes)
page 0: old file 8f9a7c475a4d8408 reproduced; fingerprint f38d048c42fa999c -> 775a043fdf7ed3ac; new file cab7aa6b83e5d674
page 1: old file 974863af9f8430e3 reproduced; fingerprint 63ae7f0d7fde14d9 -> 59d00d0fee340493; new file 04d804299a9c60d5
page 2: old file 6f1b30324b9d1216 reproduced; fingerprint 2b38c6bd2ab0c0b2 -> e49847af04539c00; new file b7c89981207e7c82
page 3: old file 6b0df9165d50b1c6 reproduced; fingerprint 2b38c6bd2ab0c0b2 -> e49847af04539c00; new file 5983a5d1e8208e5c
```

Run on the approved photos, with `MYINSPECTION_REAL80_DIR` set and `--rerun-tasks --no-build-cache`, on 260795b4: exit 0, 11 tests of `PdfDeviceFixtureTest`, 0 failed, 0 skipped.
```text
[REAL80-FIXTURE] manifest=8721160680e73a2ce3570666ac416e31515bbd16fefb2a106e180790884ccad5 photos=80 native=f8573b3252196b7ac36201755a2e6dbb9fcd91b2485899679aa5230c32751023 semantic=5d49f0121254cb055a828861c53637bdf9c14a94fab009fcefb1372b15ed9992
```

The check of the Chinese text in `ReportComposerGoldenTest` is replaced, not removed. The section titles, which the composer writes itself, must still have both texts. Each other fixed text of the plan must have an English text and no translation.

Mutants of the projector ran in one Gradle run beside an unchanged copy that passed, each against the 9 tests of `ReportContentProjectorTest`:
- The projection keeps the translation of one text: M1 room label, M2 item label, M3 remediation, M4 glossary label, M5 glossary meaning, M6 disclaimer, M7 tenant agreement. 2 tests fail for each, the A1 test among them.
- M8 the report language is zh: 4 tests fail, those of A1 and A2 among them.
- M9 the contract version is 2: 2 tests fail, the fingerprint test of A2 among them.

The change adds no guard.

Changed lines without the card file: 120 (four product and debug files 32, five test files 85, the document 3). The budget is 120.
