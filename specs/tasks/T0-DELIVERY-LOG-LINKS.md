---
id: T0-DELIVERY-LOG-LINKS
title: The three relative links of the moved history block in docs/DELIVERY-LOG.md resolve from docs/
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - docs/DELIVERY-LOG.md
  - specs/tasks/T0-DELIVERY-LOG-LINKS.md
requirements:
  - R1. Each relative link in docs/DELIVERY-LOG.md shall resolve to an existing file when it is read from docs/.
  - R2. Apart from the link targets on lines 101, 105 and 107, docs/DELIVERY-LOG.md shall equal its text at 9241f258 line for line.
forbid:
  - A translation, reorder or edit of any historical entry, including the link text
  - A change to any other file, to CLAUDE.md, or to the link targets that are absolute URLs
non_goals:
  - Links in other documents
acceptance:
  - "A1 [R1, R2] Line 101 links to SCAFFOLD-UPSTREAM-ADOPTION-20260910.md, line 105 to spike/PLATFORM-SPIKE.md and line 107 to ../specs/archive/tasks/T4-SYMBOL-MARKDOWN-PARSER.md; each line is otherwise its 9241f258 text (dod). Issue 515."
  - "A2 [R1] Every link of the form ](target) whose target has no URL scheme and does not start with a fragment resolves to an existing path under docs/ (dod)."
  - "A3 [R2] Every other line equals its 9241f258 text and the line count is unchanged (dod)."
  - "A4 RED first - on base the DoD exits 1 with [DOD-FAIL] line 101 differs from the expected text; the output is in Attempt evidence."
dod_command: node -e "const fs=require('fs'),path=require('path'),cp=require('child_process');const F='docs/DELIVERY-LOG.md';const fail=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const base=cp.execFileSync('git',['show','9241f258a4eb59de1633a46beffec61024c08199:'+F],{encoding:'utf8'}).split(/\r?\n/);const cur=fs.readFileSync(F,'utf8').split(/\r?\n/);const want={101:['](docs/SCAFFOLD-UPSTREAM-ADOPTION-20260910.md)','](SCAFFOLD-UPSTREAM-ADOPTION-20260910.md)'],105:['](docs/spike/PLATFORM-SPIKE.md)','](spike/PLATFORM-SPIKE.md)'],107:['](specs/archive/tasks/T4-SYMBOL-MARKDOWN-PARSER.md)','](../specs/archive/tasks/T4-SYMBOL-MARKDOWN-PARSER.md)']};for(const k of Object.keys(want)){if(base[k-1].split(want[k][0]).length!==2)fail('base line '+k+' does not hold its link once')}if(base.length!==cur.length)fail('line count changed');for(let i=0;i<cur.length;i++){const w=want[i+1];const exp=w?base[i].split(w[0]).join(w[1]):base[i];if(cur[i]!==exp)fail('line '+(i+1)+' differs from the expected text')}const bad=[];cur.forEach((l,i)=>{for(const m of l.matchAll(/\]\(([^)\s]+)\)/g)){const t=m[1];if(/^[a-z][a-z0-9+.-]*:/i.test(t)||t.startsWith('\x23'))continue;if(!fs.existsSync(path.join('docs',t.split('\x23')[0])))bad.push((i+1)+':'+t)}});if(bad.length)fail('unresolved relative links '+bad.join(' '));console.log('[DOD-PASS] three link targets fixed, every other line verbatim, every relative link resolves')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] - the three link targets equal the expected repository-relative paths, every other line equals docs/DELIVERY-LOG.md at 9241f258, and every relative link resolves from docs/. On base it exits 1 with [DOD-FAIL] line 101 differs from the expected text.
review_gate: codex {verdict:pass}
budget: 20
hygiene: R4 by hand in a scratch copy, each must make the node check exit 1 - change one character of another history line; leave line 107 at specs/...; rename docs/spike/PLATFORM-SPIKE.md; append a line. All four were run by the card author on a scratch repository on 2026-12-09 and each exited 1.
doc_sync: None.
---

# T0-DELIVERY-LOG-LINKS

## Deliverable
Three link targets in `docs/DELIVERY-LOG.md` change; nothing else changes:
- line 101: `docs/SCAFFOLD-UPSTREAM-ADOPTION-20260910.md` becomes `SCAFFOLD-UPSTREAM-ADOPTION-20260910.md`
- line 105: `docs/spike/PLATFORM-SPIKE.md` becomes `spike/PLATFORM-SPIKE.md`
- line 107: `specs/archive/tasks/T4-SYMBOL-MARKDOWN-PARSER.md` becomes `../specs/archive/tasks/T4-SYMBOL-MARKDOWN-PARSER.md`

## Why
Issue 515, a review follow-up of T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG (PR 514). That card moved the history block from
CLAUDE.md into `docs/` verbatim, so links written relative to the repository root now resolve under `docs/docs/` and
`docs/specs/`. R1 of that card required verbatim text, so the fix needed its own card. The three targets exist on
master. The Chinese history text stays as it is.

## Design notes
- No plan file: this is a T0 card with one file and one change.
- The DoD runs `git show` on the pinned commit 9241f258, the last commit that changed the file. The payload has no
  dollar sign, backtick, percent sign, number sign or double quote, so cmd.exe runs it and check-cards parses it.
- Keep the line endings of the file as they are.

## Size estimate
Three changed lines are 6 lines of diff. Attempt evidence about 6. Total about 12; budget 20. The card text is
registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
node -e "<the check in dod_command>"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1, A2, A3 | dod_command through cmd.exe on the candidate | exit 0, [DOD-PASS] |
| A4 | dod_command through cmd.exe on base a026e94c | exit 1, [DOD-FAIL] line 101 differs from the expected text |
| Guard sweep | The change adds no guard; it edits three link targets | Not applicable |
