---
id: T0-APP-TEST-SOURCE-INPUTS
title: Declare the repository files that :app JVM tests read at run time as Gradle test inputs
status: merged
depends_on: [T3-PDF-IMAGE-BRIDGE]
parallelizable_with: []
allow_paths:
  - android/app/build.gradle.kts
  - specs/tasks/T0-APP-TEST-SOURCE-INPUTS.md
forbid:
  - Disabling or bypassing incremental builds or the build cache (--rerun-tasks is the workaround, not the fix)
  - Declaring the whole source tree or unrelated directories as test inputs
  - Changing any test, production source or the tests' file lookup (the DoD edits two files for one run each and restores their bytes)
non_goals:
  - Moving the pinned sources to classpath resources
  - The same audit for android/core, already done by T0-GRADLE-RUNTIME-FILE-INPUTS (PR 188)
acceptance:
  - "A1 RED first: before the declaration, one space inserted at the start of android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt followed by :app:testDebugUnitTest --tests nz.myinspection.app.export.pdf.AndroidPdfImagePortTest without --rerun-tasks exits 0 with the task UP-TO-DATE or FROM-CACHE; the same edit with --rerun-tasks --no-build-cache exits 1. Both exit codes and the task outcome are recorded in the card (DoD arm 3 on master exits 1 with [DOD-FAIL])"
  - "A2 After the declaration the same edit without either flag exits 1, and restoring the file returns exit 0; the same holds for data/templates/routine-v2.json and PdfDeviceFixtureTest (DoD arm 3; the restore exit codes are recorded in the card)"
  - "A3 The declared set comes from a full search of android/app/src/test for tests that read repository files at run time (user.dir walks and src/main/kotlin paths); every hit and its target file is listed in the card, and each target is declared"
  - "A4 Targets are declared as specific files with relative path sensitivity, so an edit to an undeclared source file does not invalidate the test task (shown with an up-to-date check after one leading space in PdfImageBridge.kt, recorded in the card)"
  - "A5 A single-statement deletion mutant that removes the declaration makes A2 pass again (exit 0), proving the declaration is what turns the edit red; the mutant run of the DoD exits 1 with [DOD-FAIL] and is recorded in the card"
dod_command: node -e "const cp=require('child_process'),fs=require('fs'),path=require('path');const G=path.join('android',process.platform==='win32'?'gradlew.bat':'gradlew');const run=a=>{const r=cp.spawnSync(G,['-p','android','--offline','--no-daemon','-q'].concat(a),{shell:true,encoding:'utf8',maxBuffer:1<<28});return {rc:r.status,out:(r.stdout||'')+(r.stderr||'')}};const fail=(m,o)=>{if(o)console.log(o.slice(-3000));console.log('[DOD-FAIL] '+m);process.exit(1)};let r=run([':app:assembleDebug']);if(r.rc!==0)fail('assembleDebug',r.out);r=run(['--rerun-tasks','--no-build-cache',':app:testDebugUnitTest']);if(r.rc!==0)fail('forced app test run',r.out);for(const [p,c] of [['android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt','AndroidPdfImagePortTest'],['data/templates/routine-v2.json','PdfDeviceFixtureTest']]){const t=[':app:testDebugUnitTest','--tests','nz.myinspection.app.export.pdf.'+c];r=run(t);if(r.rc!==0)fail('baseline run of '+c,r.out);const b=fs.readFileSync(p);try{fs.writeFileSync(p,Buffer.concat([Buffer.from(' '),b]));r=run(t)}finally{fs.writeFileSync(p,b)}if(r.rc===0||!r.out.includes('There were failing tests'))fail('a leading space in '+p+' left '+c+' unrun, rc='+r.rc);console.log('[DOD-RERUN] '+c+' rc='+r.rc)}console.log('[DOD-PASS]')"
dod_exit: 0
dod_assert: Arm 1 builds :app debug. Arm 2 passes every :app JVM test on a forced rerun. Arm 3, per target, passes the filtered test, then inserts one leading space, requires the plain filtered run to fail its tests, and restores the bytes. On 43e2dfdb the DoD exits 1 with [DOD-FAIL] a leading space in android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt left AndroidPdfImagePortTest unrun, rc=0.
review_gate: codex {verdict:pass}
budget: 40
tdd: true
hygiene: one single-statement deletion mutant for the declaration (A5); no new plugin or test framework
sweep: "aidlc cards impact on 8c24cd31 (2026-12-09) lists no test file and four other cards that declare android/app/build.gradle.kts. T1-APP-TEMPLATE-ASSETS depends on this card. T1-SHARE-SCREEN-PRIVACY, T6-TEMPLATES-REST and T7-LOCAL-HEALTH-RELEASE are todo with unmet dependencies; this card only adds one inputs.files statement inside the existing Test configureEach block, which their later edits keep."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-APP-TEST-SOURCE-INPUTS

## Why
Follow-up from the R3 of `T3-PDF-IMAGE-BRIDGE` (2026-09-23), opened by user decision on 2026-09-24.
`AndroidPdfImagePortTest` pins the exact text of the device-only adapter, because no JVM test can run BitmapFactory or
Canvas (L280). The test finds the file by walking up from `user.dir`, so Gradle does not know the file is an input.
An edit that leaves the compiled bytecode identical can leave `:app:testDebugUnitTest` UP-TO-DATE or FROM-CACHE.
The pin then reports green on text that nobody reviewed. `android/core` closed the same gap for its source-reading
tests in PR #188 (`T0-GRADLE-RUNTIME-FILE-INPUTS`). This card closes it for `:app`.

## Why this card was rewritten (2026-12-09)
- The aidlc loop runs `dod_command` through the platform shell on the github ship path (`dodCall`, AIDLC
  `src/review/mutants.ts`). On Windows that shell is cmd.exe.
- The old DoD was PowerShell syntax (`; if ($LASTEXITCODE ...)`). cmd.exe does not split commands at `;`, so the old
  DoD passed `if`, `($LASTEXITCODE` and the rest to Gradle as arguments.
- The old DoD checked the declaration with a text search for `AndroidPdfImagePort.kt`. A comment satisfies that search.
  The new arm 3 checks the behaviour instead.
- scripts/check-cards.ps1 (a CI step) rejects a nested `pwsh -Command` payload that holds `$` variables. The new DoD is
  `node -e`, which check-cards accepts and cmd.exe passes through unchanged.
- A trailing newline appended to AndroidPdfImagePort.kt already reran the test on 43e2dfdb (observed, rc=1). A leading
  space left it UP-TO-DATE (observed, 1 executed task: compileDebugKotlin). The DoD therefore uses a leading space.

## Search of android/app/src/test (A3), at 43e2dfdb, corrected after R3 decision 1
Search terms: `user.dir`, `src/main`, `generateSequence`, `absoluteFile`, `System.getProperty`, `getResource`,
`projectDir`, `rootDir`, `../`, `File(`, `Path.of`, `readText`, `resolve(`. The directory holds 21 files, all Kotlin.
The first search printed only its first 60 lines and so missed SensitiveSurfacePolicyTest. R3 decision 1 found it.
The repeat search on 1350f1a1 printed every line and added `File("<literal>")`, `Paths.get`, `readLines`,
`readBytes`, `readAllBytes` and `toAbsolutePath`.
| Hit | Reads | Target to declare |
| --- | --- | --- |
| AndroidPdfImagePortTest.kt:18-23, walk up from user.dir | adapter source text | android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt |
| PdfDeviceFixtureTest.kt:258-262, walk up from File("") (user.dir) | template bytes for a SHA-256 pin | data/templates/routine-v2.json |
| SensitiveSurfacePolicyTest.kt:72-75, File("src/main/...") relative to the :app project directory | source lines, checked for an android import | android/app/src/main/kotlin/nz/myinspection/app/privacy/policy/SensitiveSurfacePolicy.kt |
| StoragePathBoundaryTest.kt:308, walk up to the directory that holds android/ | nothing; creates scratch directories under _local/storage-path-boundary/fixtures | none (not an input) |
ClipboardPolicyTest, SelectedMediaPolicyTest and SensitiveSurfacePolicyTest also read compiled `.class` files from the
test runtime classpath. Gradle already tracks the classpath, so those reads need no declaration. All other `File(`,
`resolve(`, `../` and read hits use paths inside temporary directories or a child process.
The DoD arm 3 covers the first two targets. The third target has the recorded check in Attempt evidence; the
dod_command is a contract field, and a third arm needs an owner amendment.

## DoD
The `dod_command` runs under cmd.exe as one `node -e` script in double quotes. The script holds no `"`, `%` or `\`.
It runs `android/gradlew.bat -p android --offline --no-daemon -q` through `child_process.spawnSync` with a shell.
- Arm 1: `:app:assembleDebug`.
- Arm 2: `:app:testDebugUnitTest` with `--rerun-tasks --no-build-cache`.
- Arm 3: for each target, a filtered baseline run must exit 0. One space goes in at byte 0 of the target. The plain
  filtered run must exit non-zero with `There were failing tests`. A `finally` block restores the original bytes.
- An interrupted DoD can leave the leading space in a target. `git status` shows it; `git checkout -- <file>` removes it.

## Attempt evidence
Worktree D:\wt\MyInspection\T0-APP-TEST-SOURCE-INPUTS, base 1350f1a1, 2026-12-09. Gradle runs use
`android\gradlew.bat -p android --offline --no-daemon`; the evidence rows add `--console=plain` to read the task outcome.
Each filtered run is `:app:testDebugUnitTest --tests <package>.<Test>`. Each edit is restored byte for byte after
the run. For the two DoD targets the edit is one space at byte 0. For SensitiveSurfacePolicy.kt the edit puts
`import android.util.Log` on the blank line 2: no line moves, and an unused import leaves the bytecode unchanged.
Candidate 6dfd3884 declared the first two targets. The repair adds SensitiveSurfacePolicy.kt. Rows say which ran.

| Item | Proof | Result |
| --- | --- | --- |
| RED | the DoD on 1350f1a1, before the declaration | exit 1: `[DOD-FAIL] a leading space in android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt left AndroidPdfImagePortTest unrun, rc=0` |
| A1 | before the declaration: AndroidPdfImagePortTest, plain, after the edit | exit 0, `:app:testDebugUnitTest UP-TO-DATE` |
| A1 | before the declaration: the same edit with `--rerun-tasks --no-build-cache` | exit 1, task executed, the pin failed |
| A2 | after the declaration: DoD arm 3, plain run after the edit, both targets | `[DOD-RERUN] AndroidPdfImagePortTest rc=1`, `[DOD-RERUN] PdfDeviceFixtureTest rc=1`, DoD exit 0 |
| A2 | after the declaration: plain filtered run after the restore, each target | AndroidPdfImagePortTest exit 0 FROM-CACHE; PdfDeviceFixtureTest exit 0 FROM-CACHE |
| A3 | the corrected search table above, all lines printed, on 1350f1a1 | three targets, all in the `inputs.files` statement |
| A3 | 6dfd3884 (without SensitiveSurfacePolicy.kt): SensitiveSurfacePolicyTest, plain, after the import edit | exit 0, `:app:testDebugUnitTest UP-TO-DATE` |
| A3 | 6dfd3884: the same edit with `--rerun-tasks --no-build-cache` | exit 1, task executed, the import check failed |
| A3 | repair (with SensitiveSurfacePolicy.kt): SensitiveSurfacePolicyTest, plain, after the import edit | exit 1, `:app:testDebugUnitTest FAILED` |
| A3 | repair: SensitiveSurfacePolicyTest, plain, after the restore | exit 0, `:app:testDebugUnitTest FROM-CACHE` |
| A4 | 6dfd3884: edit PdfImageBridge.kt (compiled, not read as text), plain AndroidPdfImagePortTest | exit 0, `:app:testDebugUnitTest UP-TO-DATE` |
| A5 | 6dfd3884 with the `inputs.files` statement deleted: the DoD | exit 1: `[DOD-FAIL] a leading space in android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt left AndroidPdfImagePortTest unrun, rc=0` (arm 3 plain run exit 0) |

Guard sweep. The change adds one guard: the `inputs.files` statement.
| Loosened form | Check that failed |
| --- | --- |
| statement deleted (A5) | DoD arm 3, AndroidPdfImagePortTest, exit 1 |
| the routine-v2.json line deleted | DoD arm 3, PdfDeviceFixtureTest, exit 1: `[DOD-FAIL] a leading space in data/templates/routine-v2.json left PdfDeviceFixtureTest unrun, rc=0` |
| the SensitiveSurfacePolicy.kt line deleted (that is, 6dfd3884) | not the DoD; the A3 rows above: plain run exit 0 UP-TO-DATE after the import edit |
| `PathSensitivity.RELATIVE` changed to `NONE` or `ABSOLUTE` | equivalent: the DoD runs in one checkout, so content changes rerun the task under each setting. RELATIVE only keeps cache entries valid across checkout paths. |

## PR summary
### What
The :app JVM test task now declares three repository files as inputs: the PDF image adapter source, the sensitive-surface policy source and the routine-v2 template.

### Why / Intent
Three :app tests read these files at run time. Gradle did not know this, so an edit could leave the tests UP-TO-DATE and green.

### How / Behaviour
One `inputs.files` statement in `android/app/build.gradle.kts` names the three files with relative path sensitivity. An edit to any of them now reruns the tests.

### System impact
Only the Gradle test task of :app changes. The app, its sources and its tests do not change.

### Security
No security impact. The change adds no dependency, permission or network access.

### Tests and review
The DoD builds :app, runs every :app JVM test, and checks that an edit to the adapter or the template reruns its test. A recorded run shows the same for the policy source. Codex agreed the card before the run; R3 decision 1 found the third file.

### Risk
Low. A later move of any of these files needs the same path change in the declaration. A new test that reads a repository file needs its own line.

### Ownership
Card T0-APP-TEST-SOURCE-INPUTS, run through the aidlc loop.

### Docs
No document changes. The card records the search and the evidence.
