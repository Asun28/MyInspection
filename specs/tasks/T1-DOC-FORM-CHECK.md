---
id: T1-DOC-FORM-CHECK
title: A script checks that the five documents of selftest gates 14a, 14b and 15s(r) use only listed Markdown forms, and names the file, the line and the form to write instead
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/check-doc-form.ps1
  - scripts/selftest.ps1
  - specs/tasks/T1-DOC-FORM-CHECK.md
requirements:
  - R1. The Get-DocBlock function shall return the Markdown blocks of a text that uses only the forms in Accepted forms, one string for each block, as that section defines a block.
  - R2. IF a line has a form that is not in Accepted forms, THEN Get-DocBlock shall return no block and throw an error with the file name, the line number, the form to write instead and the start of the line. For a block that is never closed, the error names the line where the text ends and the closing line to write.
  - R3. WHEN an author runs scripts/check-doc-form.ps1 with files, the script shall print the first refused line of each file and exit 1, or print [DOC-FORM-PASS] with the number of files and exit 0.
  - R4. IF no file is given, THEN the script shall print its usage and exit 2.
  - R5. IF a document that gate 14a, 14b or 15s(r) reads has a refused line, THEN gate 14b shall fail and print the message of the script.
forbid:
  - A change to CLAUDE.md, the task-loop skill, docs/DELIVERY-CHAINS.md, docs/LOOP-ENGINEERING.md or the triage skill
  - A removed or weaker assertion in scripts/selftest.ps1
  - A new package, a network call, or a write outside a temporary directory
non_goals:
  - "A Markdown parser. A correct form that is not in Accepted forms is refused on purpose, and the message says what to write."
  - "The facts in the documents. T1-SELFTEST-DOC-SEMANTICS changes the count and clause checks and calls Get-DocBlock."
  - "Other documents. An author can run the script on any file, but no gate requires it. TEMPLATE-README.md is in the list of gate 14b on base. This repository does not have it, and a downstream project that has it gets the check too."
  - "Text inside a comment line or a code block. Each such line is a block of its own, so the later checks still read it as they do on base."
  - "Inline Markdown, such as links, code spans and emphasis inside a block. It does not move a block boundary."
  - "A run of the script in ci.yml or a git hook. The full selftest runs it."
acceptance:
  - "A1 [R1] The 29 accepted cases of gate 14b give the number of blocks that each case states (dod)."
  - "A2 [R2] The 52 refused cases of gate 14b give an error with the stated line and form. They include the inputs of R3 decisions 1 to 3 of T1-SELFTEST-DOC-SEMANTICS (dod)."
  - "A3 [R3] [R4] Gate 14b runs the script on a file with a refused second line and gets exit 1 with that line. Without a file it gets exit 2 (dod)."
  - "A4 [R3] [R5] Gate 14b runs the script on each listed document that exists, five in this repository, and prints 14b document forms: 81 cases OK, 5 documents OK (dod)."
  - "A5 Gates 1 and 7 pass: both scripts parse, and PSScriptAnalyzer reports no error for them (dod)."
  - "A6 RED first: with the stub of section RED in place of the script, gate 14b fails 69 of the 81 cases and both checks of A3. Attempt evidence holds the first and last failing lines."
  - "A7 The full local selftest completed on the candidate commit under the rules of Selftest before merge. Attempt evidence records the commit, the command and the result line."
dod_command: pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,14 && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gate 14 prints 14b document forms, 81 cases OK, 5 documents OK. The run prints [SELFTEST-ONLY-PASS] gates=1,7,14, and the command prints [DOD-PASS]. The RED build of A6 exits 1.
review_gate: codex {verdict:pass}
budget: 130
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, as the section Mutants lists. Each must make a form case or a document check fail, and an unchanged copy must pass.
doc_sync: None after merge. The gate 14 note in the header of scripts/selftest.ps1 names the script.
---

# T1-DOC-FORM-CHECK

## Deliverable
`scripts/check-doc-form.ps1` accepts a closed list of Markdown forms and refuses every other line (issue #604).
Its function `Get-DocBlock` returns the blocks of an accepted text. T1-SELFTEST-DOC-SEMANTICS calls it.
Gate 14b runs the script on the five documents that gates 14a, 14b and 15s(r) read.

## Why
Three R3 decisions on T1-SELFTEST-DOC-SEMANTICS each found a Markdown form that its block reader misread.
None of these forms is in the five documents.
Owner ruling of 2026-12-23: "limit each rules to make down and then make some linter scripts if we can".
The session read "make down" as "Markdown". The linter is this card.

## Accepted forms
Lines on master 04b0f735, counted by form. The five documents hold no other form.

| Form | CLAUDE.md | DELIVERY-CHAINS | LOOP-ENGINEERING | triage skill | task-loop skill | Sum |
|---|---|---|---|---|---|---|
| Front matter block | 0 | 0 | 0 | 1 | 1 | 2 |
| Heading | 24 | 4 | 14 | 4 | 7 | 53 |
| List item `- ` at column 1 | 121 | 5 | 22 | 5 | 33 | 186 |
| Nested item `- ` | 1 | 0 | 0 | 14 | 6 | 21 |
| Numbered item `1. ` | 26 | 0 | 0 | 3 | 0 | 29 |
| Item continuation line | 47 | 0 | 1 | 11 | 16 | 75 |
| Quote line `> ` | 20 | 6 | 15 | 0 | 4 | 45 |
| Table row | 19 | 27 | 13 | 0 | 0 | 59 |
| Paragraph line | 34 | 5 | 41 | 4 | 8 | 92 |
| Code block | 0 | 1 | 0 | 0 | 0 | 1 |
| One-line comment, rule `---`, line that starts with `<sub>` | 3 | 0 | 0 | 0 | 0 | 3 |

What each form requires, and what is one block:
- **Front matter:** `---` on line 1, then lines `key: text` or `key:`, each with any number of indented lines below it, then `---`. The key holds letters, digits, `_` and `-` only. A key with its indented lines is a block.
- **Heading:** one to six `#` at column 1, a space and text. The line is a block.
- **Item:** `-`, one space and text, indented by at most 3 spaces. Or a number of at most 9 ASCII digits, `.`, one space and text at column 1. A numbered item does not follow a paragraph line directly.
- **Quote:** `>`, one space and plain text, one level deep, indented by at most 3 spaces. Each marked line of one quote has the same indent.
- **Table:** at column 1, not directly below an open block. It has a header row, a `|---|` row and any body rows. A cell of the `|---|` row holds one or more hyphens, with or without a colon at each end. Each row has as many cells as the header and an unescaped `|` at both ends. A blank line, a heading, an item, a quote, a comment or a code block ends it. Each row is a block, the `|---|` row included.
- **Paragraph:** its first line starts at column 1.
- **Continuation:** a line of plain text directly below an item, quote or paragraph line belongs to that block, whatever its indent. Markdown reads it so.
- **Code:** a line of three backticks at column 1, with an optional info text that holds no backtick, and a closing line of three or more backticks, indented by at most 3 spaces. Each line between them is a block.
- **Comment:** `<!-- text -->` on one line at column 1. The line is a block. **Rule:** `---` at column 1 after a blank line, a heading, a comment, a code block or another rule, but not on line 1. It is no block.
- No line of a paragraph, item or quote has text that starts like another form or with `<`, or that holds only `=`, `-`, `:`, `|` and spaces. `<sub>` directly before text is accepted.
- No such block starts with `[text]:`. Markdown reads that as a link definition. Inside a block it is plain text.
- A tab or another control character (U+0000 to U+001F, U+007F to U+009F) is refused outside a code block. Lines end with a line feed, a carriage return or both.

An author is likely to try some refused forms. The message names what to write:

| Refused | Write instead |
|---|---|
| `* text`, `+ text`, an item indented by 4 or more | `- text`, indented by 3 spaces at most |
| `1) text`, a nested numbered item, a number directly below a paragraph | `1. text` at column 1, after a blank line or an item |
| a second paragraph in an item | join it to the item without a blank line, or start it at column 1 |
| `>> text`, an empty `>` line, a list or heading in a quote | `> text`, plain text, one level deep |
| a table without outer pipes, directly below text, or with a row that has other cells than the header | a blank line, then rows with as many cells and `\|` at both ends |
| a heading underlined with `===` or `---` | `# text` |
| `~~~`, an indented code block or an indented fence | two lines of three backticks at column 1 |
| `[text]: address` | `[text](address)` |
| `<div>`, a comment over two lines | a one-line comment, or the tag in backticks |

## How
- One pass reads the lines. It knows the open block and either adds a block, joins the line to it, or throws.
- No caller gets a block of a text with a refused line, so the block reader has to be right only for the accepted forms.
- `ConvertFrom-Markdown` stays unused. It gave wrong spans after tables and link definitions, and each repair of T1-SELFTEST-DOC-SEMANTICS around it missed a form.
- `scripts/check-context.py` checks paths and Gradle declarations, and PSScriptAnalyzer reads PowerShell only. Neither reads Markdown blocks.
- `scripts/_symbol-markdown.ps1` masks unsupported blocks. It does not refuse them, so it does not meet R2.
- Gate 14 holds the cases under the label 14b. The change adds no sub-gate label and no `[DOC-GATE-READS]` tag.
- `scripts/selftest.ps1` dot-sources the script, so T1-SELFTEST-DOC-SEMANTICS can call `Get-DocBlock` in gates 14 and 15.

## RED
The stub is the base behaviour: each source line is a block, and nothing is refused.

```powershell
function Get-DocBlock([string]$Text, [string]$Name = 'text') { $Text -split '\r\n|\r|\n' }
if ($MyInvocation.InvocationName -ne '.') { Write-Host "[DOC-FORM-PASS] $($args.Count) file(s)" }
```

Commit the stub with the change to `scripts/selftest.ps1` first. Then commit the script.

## Size estimate
The prototype on 04b0f735 changes 95 lines: 62 in the script and 33 in `scripts/selftest.ps1`.
The budget of 130 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
The prototype runs 67 mutants of the script against the gate 14b text alone, four at a time. All 67 fail.
Run them the same way in the card run, on copies outside the repository. Then run `-Only 14` once on the candidate.

| Mutant group | What must fail |
|---|---|
| each of the 8 lines of the refused list removed | a refused case with that form |
| each alternative and each end anchor in those lines loosened | a refused case |
| each condition of the front matter, code, table, item, quote and paragraph branches loosened | an accepted or a refused case |
| the check for an open code block or front matter at the end removed | a refused case with `closing` |
| the split at a single carriage return, or at a carriage return with a line feed, removed | an accepted case |

## Selftest before merge
`CLAUDE.md:118` asks for a full local selftest before merge of a meta-layer change. `scripts/selftest.ps1` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, before the first R3.
If a gate fails, run it with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card.
After an R3 repair that changes either script, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `14b document forms: 81 cases OK, 5 documents OK`, `[SELFTEST-ONLY-PASS] gates=1,7,14` and `[DOD-PASS]`.

## Attempt evidence
Card run of 2026-12-24, Windows 11, PowerShell 7.6. RED commit 8775cb04. The scripts are from commit b3052aa0.

| Item | Proof | Result |
|---|---|---|
| A1, A2 | the 81 form cases of gate 14b | 81 cases OK, 5 documents OK |
| A3 | the runs of the script in gate 14b: a refused second line, a missing file, no file | exit 1 with line 2, exit 1, exit 2 |
| A4 | the run of the script on the five documents in gate 14b | 81 cases OK, 5 documents OK |
| A5 | gates 1 and 7 in the `dod_command` | both pass; PSScriptAnalyzer reports 0 errors for both scripts |
| A6 | `-Only 14` on the RED commit | exit 1. 69 of 81 cases and both checks of A3 fail. First: `14b form 'h\n  t': expected 1, got 2`. Last: the code block case with a tab after its closing fence, `expected 2, got 4` |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on commit 681e86d2 | The parallel run ended with exit 1 after 3183 s. Gates 1 to 16, 17pre and 17post passed, and a local run always skips 17ac. Only check t26 of gate 17t failed: `unsuccessful mode 'timeout' did not consume exactly one attempt (exit=1, calls=4, counter=5, expected=5)` and the three messages that follow from it. The failed shard is `-Only 17t,17ac` on a scratch clone of the candidate. `-Only 17t` on an unmodified scratch clone of base 6f240bc3 fails at the same check with the same four messages, with a CPU load during t26. The cause is on base: t26 gives a child pwsh 2 s to start (card T0-SELFTEST-ARTIFACT-DIAGNOSIS) |

- Mutants, on copies outside the repository: the 67 of the prototype each fail a form case or a check of the script, and the unchanged copy passes.
- Guard sweep: 33 more mutants. On the 81 cases, 25 of the first 32 passed. Gate 14b therefore also has 21 edge cases, a missing file and an 80-character check. Now 32 of the 33 fail.
- Equivalent: `$bad = 1` in place of `$bad++`. The script reads `$bad` only as zero or not zero.
- The front matter key pattern now holds letters, digits, `_` and `-` only. The `\w` of the prototype also took other connector characters, such as U+203F.
- Comparison with markdown-it-py: 1,999 of 20,000 random texts were accepted, and each has the same blocks in both.
- A refused line added to a copy of the task-loop skill fails gate 14b with the file and line 96 (R5).

Prototype of 2026-12-23 in a scratch worktree on master 04b0f735, Windows 11, PowerShell 7.6.
- Comparison with markdown-it-py 4.0.0 (CommonMark with tables): 20,047 of 160,000 random texts were accepted, and each has the same blocks in both. The other texts were refused. The first version of the prototype, run as a control, differs in 46 of 906 accepted texts.
- RED with the stub: 69 of the 81 cases and both checks of A3 fail.
- 67 mutants of the script: each fails a form case or the document check, and the unchanged copy passes.
- Codex read two versions of both cards and named five texts that the script split wrongly: two with digits that are not ASCII, an escaped `|` at the end of a row, a tab after a closing fence and an invisible character after `---`. All five are cases now.
- `-Only 1,7,14`: exit 0 in 432 s, `14b document forms: 81 cases OK, 5 documents OK`. The full selftest did not run on the prototype; A7 runs it.

## PR summary

### What
`scripts/check-doc-form.ps1` checks that a document uses only listed Markdown forms. Selftest gate 14b runs it on five documents.

### Why / Intent
Issue #604: the block reader of the selftest misread Markdown forms that the documents do not use. The owner asked for a limit to the forms in use and a linter script.

### How / Behaviour
The script reads each line once. It returns the blocks, or an error with the file, the line and the form to write instead.

### System impact
One new script and gate 14b of `scripts/selftest.ps1`. No document and no gate number changes.

### Security
The script reads the files that the caller names. Gate 14b writes and removes one temporary file.

### Tests and review
81 form cases, three runs of the script in gate 14b, gates 1 and 7, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. An edit of one of the five documents that adds a refused form now fails gate 14b. The message names the form to write.

### Ownership
Card T1-DOC-FORM-CHECK, issue #604. It comes before T1-SELFTEST-DOC-SEMANTICS.

### Docs
The gate 14 note in the header of `scripts/selftest.ps1` and the header of the script.
