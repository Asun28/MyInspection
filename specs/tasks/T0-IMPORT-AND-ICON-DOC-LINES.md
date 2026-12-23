---
id: T0-IMPORT-AND-ICON-DOC-LINES
title: DATABASE-DESIGN.md says how an imported panorama photo is stored, and LICENSE-POLICY.md registers the icon paths of the navigation bar
status: todo
depends_on: [T3-IMPORT-PANORAMA-EXIF-TIME, T2-CAP2-DB-KEEP-DAMAGED-FILE]
parallelizable_with: []
allow_paths:
  - docs/DATABASE-DESIGN.md
  - docs/LICENSE-POLICY.md
  - specs/tasks/T0-IMPORT-AND-ICON-DOC-LINES.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. The line of docs/DATABASE-DESIGN.md that starts with "Each imported photo row stores" shall end with the sentence of the section Text, and its base text shall stay.
  - R2. The table of section 4 of docs/LICENSE-POLICY.md shall hold the row of the section Text directly after the row of the packaged font.
forbid:
  - A change to another line of the two documents, or to a file outside allow_paths
non_goals:
  - "The rule in plans/report-import-commit.md: the registration commit of T3-IMPORT-PANORAMA-EXIF-TIME added it"
  - "A change to the license scan of Gradle, or to the packaged NOTICE"
acceptance:
  - "A1 [R1] The DoD finds one line that starts with Each imported photo row stores, and its SHA-256 equals the value of the base line with the sentence added (dod)."
  - "A2 [R2] The DoD finds one icon row, its SHA-256 equals the value of the registered row, and the line above it is the font row (dod)."
  - "A3 [R1] The sentence is true for ImportDraftWriter.kt on the execution base (reviewer-verified)."
  - "A4 [R2] The row is true: FieldLedgerNavigationBar.kt names the three icons, the source commit and the license, and the packaged NOTICE holds the Apache-2.0 text (reviewer-verified)."
  - "A5 [R1][R2] The diff changes one line of docs/DATABASE-DESIGN.md and adds one line to docs/LICENSE-POLICY.md (reviewer-verified against the diff)."
  - "A6 RED first - on base the DoD exits 1 with both [DOD-FAIL] lines; Attempt evidence holds the exit code and the lines."
dod_command: node -e "const fs=require('fs'),cr=require('crypto');const bad=[];const rd=p=>fs.readFileSync(p,'utf8').split(String.fromCharCode(13)).join('').split(String.fromCharCode(10));const sha=s=>cr.createHash('sha256').update(s).digest('hex');const p=rd('docs/DATABASE-DESIGN.md').filter(x=>x.startsWith('Each imported photo row stores'));if(p.length!==1||sha(p[0])!=='32438f80449e78f6b107ee10e1adcb88381640a06e5a4378bc6fe080004652ec')bad.push('DATABASE-DESIGN.md: the imported photo line differs from the text registered in this card');const l=rd('docs/LICENSE-POLICY.md');const r=l.filter(x=>x.startsWith('| Icon paths '));if(r.length!==1||sha(r[0])!=='98730a0fa36c9b7c5093642ac35d751f126209ddfcc980a07bda81704eb45ce6')bad.push('LICENSE-POLICY.md: the icon row is missing or differs from the text registered in this card');else if(!l[l.indexOf(r[0])-1].includes('assets/fonts/DroidSansFallback.ttf'))bad.push('LICENSE-POLICY.md: the icon row does not follow the font row of section 4');if(bad.length){for(const m of bad)console.log('[DOD-FAIL] '+m);process.exit(1)}console.log('[DOD-PASS] both document lines equal the registered text')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the photo line and the icon row equal to the registered text by SHA-256, and the row directly after the font row. On base it exits 1 with both failures.
review_gate: codex {verdict:pass}
budget: 6
tdd: true
hygiene: Guard sweep in scratch copies outside the repository, one mutant per copy, each must make the DoD exit 1 with its line - the sentence missing; the base text of the photo line changed; the row missing; one word of the row changed; the row moved above the font row. An unchanged copy exits 0.
doc_sync: None after merge. The pull request closes issues 757 and 761.
---

# T0-IMPORT-AND-ICON-DOC-LINES

## Deliverable
Two document lines that two merged code cards left open.
| Issue | Document | Change |
|---|---|---|
| #757 | `docs/DATABASE-DESIGN.md` | one sentence at the end of a line |
| #761 | `docs/LICENSE-POLICY.md` | one row in the table of section 4 |

## Why
- **#757:** T3-IMPORT-PANORAMA-EXIF-TIME (PR 778) stores an imported photo on a `ROOM_PANORAMA` item as a room photo. The design document does not say so.
- **#761:** the navigation bar holds three icon paths of Material Design Icons. The Gradle license scan does not read path text in a Kotlin file, and section 5 of the policy asks for a row.

## Text
R1, after the base text of the line, with one space before it:

> A photo on a `ROOM_PANORAMA` item is stored as a room photo: `inspection_item_id` and `item_stable_id` are NULL.

R2, the whole row:

```markdown
| Icon paths `home`, `settings` and a changed `calendar_today` in `android/app/src/main/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBar.kt` (navigation bar, in every APK) | n/a (path data) | Apache-2.0. Source Material Design Icons by Google, commit `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`, `src/action`. No upstream NOTICE file. The packaged `assets/fonts/NOTICE` holds the full license text. The Kotlin file names the source, the license and the change. No Gradle or runtime dependency | ✅ |
```

## Order
`docs/DATABASE-DESIGN.md` is also changed by T2-CAP2-DB-KEEP-DAMAGED-FILE, at another line. This card starts after it.

## Size
One line changed and one line added: 3 lines by `git diff --numstat`, the card file not counted.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] both document lines equal the registered text`

## PR summary
Passed with `aidlc card attempt --pr-summary`, as the build directive asks. The pull request holds the text.

## Attempt evidence
Execution base: `1b6bc52e7cf18463f759cd0eb998ced90dabb94f`. "DoD" is the `dod_command` of this card.

| Item | Proof | Result |
|---|---|---|
| A1 | DoD on the changed files | exit 0, `[DOD-PASS] both document lines equal the registered text` |
| A2 | DoD on the changed files | exit 0, the same line |
| A3 | Read `ImportDraftWriter.kt` and `Photo.sq` on the base | True. The writer passes `inspection_item_id` NULL for a photo whose item has `photo_rule` `ROOM_PANORAMA`. The query `insert` does not name `item_stable_id`, so the column is NULL |
| A4 | Read `FieldLedgerNavigationBar.kt` L34-38 and `assets/fonts/NOTICE` on the base; listed the upstream repository at the source commit with the GitHub API | True. The comment names `home`, `calendar_today` (changed), `settings`, the commit and Apache-2.0. NOTICE L14-189 holds the license text. Upstream has the three icon directories in `src/action`, an Apache-2.0 `LICENSE` and no NOTICE file at its root |
| A5 | `git diff --numstat` against the base, this card file not counted | `1 1 docs/DATABASE-DESIGN.md`, `1 0 docs/LICENSE-POLICY.md`: 3 lines |
| A6 | DoD on the base, before the change | exit 1, the two lines below |

```text
[DOD-FAIL] DATABASE-DESIGN.md: the imported photo line differs from the text registered in this card
[DOD-FAIL] LICENSE-POLICY.md: the icon row is missing or differs from the text registered in this card
```

Guard sweep, one mutant per scratch copy outside the repository. The unchanged copy exits 0. Each mutant exits 1 with one line.

| Mutant | Line that the DoD prints |
|---|---|
| The sentence is missing | `DATABASE-DESIGN.md: the imported photo line differs` |
| The base text of the photo line is changed | `DATABASE-DESIGN.md: the imported photo line differs` |
| The photo line is there twice | `DATABASE-DESIGN.md: the imported photo line differs` |
| The row is missing | `LICENSE-POLICY.md: the icon row is missing or differs` |
| One word of the row is changed | `LICENSE-POLICY.md: the icon row is missing or differs` |
| The row is there twice | `LICENSE-POLICY.md: the icon row is missing or differs` |
| The row is above the font row | `LICENSE-POLICY.md: the icon row does not follow the font row` |
