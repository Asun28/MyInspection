---
id: T0-APP-TEST-INPUT-GATE
title: The :app JVM test task records the jdk.FileRead events of its test JVM and fails when a repository file read that way is not a declared input
status: merged
depends_on: [T0-APP-TEST-SOURCE-INPUTS]
parallelizable_with: []
allow_paths:
  - android/app/build.gradle.kts
  - specs/tasks/T0-APP-TEST-INPUT-GATE.md
requirements:
  - R1. WHEN an :app Test task runs, the build shall start the test JVM with a JDK Flight Recorder recording of every jdk.FileRead event (threshold 0 ms) into a file under the build directory of :app.
  - R2. WHEN the Test task has run its tests, the build shall resolve each recorded path against the task's working directory and shall fail the task with [APP-TEST-INPUT-UNDECLARED] and the sorted repository-relative paths (forward slashes) of every read file that lies under the repository root, outside the scratch paths, and is neither a file of the task's input files nor under one of its input directories.
  - R3. The scratch paths shall be exactly android/app/build, android/core/build, android/build, android/.gradle and _local.
  - R4. IF the recording file is missing after the tests ran, THEN the build shall fail the task with [APP-TEST-READS-MISSING].
  - R5. The gate shall keep the build cache key of the Test task independent of the checkout path.
forbid:
  - A change to any test, production source, other build script or Gradle property; a new file, plugin, dependency or JFR settings file
  - Disabling the build cache or incremental runs, or forcing --rerun-tasks inside the build
  - Declaring the whole source tree, the repository root or a directory wider than the file a test reads as a test input
  - An absolute path in the jvmArgs of the Test task
non_goals:
  - The same gate for :core tests (android/core keeps its own declarations from T0-GRADLE-RUNTIME-FILE-INPUTS)
  - Reads that open a file without reading a byte (File.exists, a directory walk); they record no jdk.FileRead event and need no declaration
  - Reads that emit no jdk.FileRead event in JDK 17, such as access to a memory-mapped buffer (FileChannel.map) or a read in native code; the gate does not see them
  - A test that reads through a child process; the recording covers the test JVM only
  - More than one test JVM per task (maxParallelForks and forkEvery stay at their defaults)
acceptance:
  - "A1 [R1][R2][R3] With the three current declarations, :app:testDebugUnitTest with --rerun-tasks --no-build-cache exits 0 with the gate active (dod arm 1). Attempt evidence lists every distinct repository read of that run after the scratch filter, with the declared input it matched."
  - "A2 [R2] Gap 1 of issue 520: with the line of android/app/build.gradle.kts that declares SensitiveSurfacePolicy.kt removed, the filtered run of SensitiveSurfacePolicyTest exits non-zero with [APP-TEST-INPUT-UNDECLARED] and android/app/src/main/kotlin/nz/myinspection/app/privacy/policy/SensitiveSurfacePolicy.kt in its output (dod arm 2; the DoD restores the bytes)."
  - "A3 [R2] Gap 2 of issue 520: a planted test that reads ../../data/templates/phrases-v1.json, a repository file no test declares, exits non-zero with [APP-TEST-INPUT-UNDECLARED] and data/templates/phrases-v1.json in its output (dod arm 3; the DoD deletes the planted file)."
  - "A4 [R4] With the jvmArgs statement removed in a scratch copy, the forced run exits non-zero with [APP-TEST-READS-MISSING]; the exit code and the line are in Attempt evidence."
  - "A5 [R5] The recording path in the jvmArgs is relative to the working directory. With the candidate in two checkouts at different paths and the shared local build cache, a plain filtered run of SensitiveSurfacePolicyTest in the first checkout, then the same command in the second checkout, which has no android/app/build directory, shows :app:testDebugUnitTest FROM-CACHE on the second run; the commands, both paths and both outcomes are in Attempt evidence (reviewer-verified against the diff)."
  - "A6 RED first - on base the DoD exits 1 at arm 2 with [DOD-FAIL] with its declaration removed, SensitiveSurfacePolicyTest did not fail the gate, rc=0; the exit code and the line are in Attempt evidence."
dod_command: node -e "const cp=require('child_process'),fs=require('fs'),path=require('path');const G=path.join('android',process.platform==='win32'?'gradlew.bat':'gradlew');const run=a=>{const r=cp.spawnSync(G,['-p','android','--offline','--no-daemon','-q'].concat(a),{shell:true,encoding:'utf8',maxBuffer:1<<28});return {rc:r.status,out:(r.stdout||'')+(r.stderr||'')}};const fail=(m,o)=>{if(o)console.log(o.slice(-3000));console.log('[DOD-FAIL] '+m);process.exit(1)};const S='[APP-TEST-INPUT-UNDECLARED]',N=String.fromCharCode(10),Q=String.fromCharCode(34);let r=run(['--rerun-tasks','--no-build-cache',':app:testDebugUnitTest']);if(r.rc!==0)fail('forced app test run with the gate',r.out);const B='android/app/build.gradle.kts',b=fs.readFileSync(B,'utf8'),L=b.split(N),keep=L.filter(x=>!x.includes('SensitiveSurfacePolicy.kt'));if(L.length-keep.length!==1)fail('expected exactly one line of '+B+' that names SensitiveSurfacePolicy.kt');try{fs.writeFileSync(B,keep.join(N));r=run([':app:testDebugUnitTest','--tests','nz.myinspection.app.privacy.policy.SensitiveSurfacePolicyTest'])}finally{fs.writeFileSync(B,b)}if(r.rc===0||!r.out.includes(S)||!r.out.includes('SensitiveSurfacePolicy.kt'))fail('with its declaration removed, SensitiveSurfacePolicyTest did not fail the gate, rc='+r.rc,r.out);console.log('[DOD-GAP1] rc='+r.rc);const P='android/app/src/test/kotlin/nz/myinspection/app/UndeclaredReadProbeTest.kt';if(fs.existsSync(P))fail(P+' already exists');try{fs.writeFileSync(P,['package nz.myinspection.app','','import java.io.File','import kotlin.test.Test','','class UndeclaredReadProbeTest {','    @Test','    fun reads() {','        File('+Q+'../../data/templates/phrases-v1.json'+Q+').readBytes()','    }','}',''].join(N));r=run([':app:testDebugUnitTest','--tests','nz.myinspection.app.UndeclaredReadProbeTest'])}finally{fs.rmSync(P,{force:true})}if(r.rc===0||!r.out.includes(S)||!r.out.includes('data/templates/phrases-v1.json'))fail('a planted test that reads data/templates/phrases-v1.json did not fail the gate, rc='+r.rc,r.out);console.log('[DOD-GAP2] rc='+r.rc);console.log('[DOD-PASS]')"
dod_exit: 0
dod_assert: Arm 1 passes every :app JVM test on a forced rerun with the gate active. Arm 2 removes the one build script line that declares SensitiveSurfacePolicy.kt, requires the filtered SensitiveSurfacePolicyTest run to fail with [APP-TEST-INPUT-UNDECLARED] naming that file, and restores the bytes. Arm 3 plants a test that reads data/templates/phrases-v1.json, requires its run to fail with the same sentinel naming that path, and deletes the file. Prints [DOD-PASS]. On base it exits 1 at arm 2 with rc=0.
review_gate: codex {verdict:pass}
budget: 35
tdd: true
hygiene: R4 mutants in a scratch copy, each must make the DoD exit 1 - delete the final check of the doLast block (arm 2); resolve recorded paths against the Gradle process directory instead of the task working directory (arm 1); add the repository root to the scratch paths (arm 2); compare the reads with an empty declared set (arm 1). Plus A4 by hand. Restore the file and compare its SHA-256 with the committed one before the next mutant.
sweep: "aidlc cards impact on 9e50de5e (2026-12-09) lists no test file and three open cards that declare android/app/build.gradle.kts: T1-SHARE-SCREEN-PRIVACY, T6-TEMPLATES-REST and T7-LOCAL-HEALTH-RELEASE (todo, unmet dependencies). This card only adds statements inside the existing Test configureEach block and one import, which their later edits keep. A later card whose test reads a repository file now has to declare it, which is the point of the gate."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-APP-TEST-INPUT-GATE

## Deliverable
A gate in `android/app/build.gradle.kts`. Every :app Test task records the `jdk.FileRead` events of its test JVM and
fails after the tests when a repository file read that way is not one of its declared inputs.

## Why
GitHub issue 520, a follow-up of T0-APP-TEST-SOURCE-INPUTS (PR 519, c62bcd1e). PR 519 declares three repository files
that :app JVM tests read at run time. Two gaps stay open:
1. No check keeps SensitiveSurfacePolicy.kt declared. Deleting its line from the build script fails no gate.
2. No check finds a new :app test that reads a repository file at run time. The A3 search of PR 519 was a one-time
   audit, and its first run missed SensitiveSurfacePolicyTest (R3 decision 1).
A source-text search cannot close gap 2: three R3 rounds of T1-PRIVACY-MANIFEST-MEDIA found legal Kotlin that a source
regex missed (docs/LESSONS.md, 2026-11-17). This card observes the reads instead. It closes gap 2 for every read that
emits `jdk.FileRead`: the read calls of `FileInputStream`, `RandomAccessFile` and `FileChannel`, which Kotlin
`readText`/`readBytes` and `Files.readAllBytes`/`readString` use. A memory-mapped or native read stays unseen
(non-goal); no :app test reads that way on 9e50de5e.

## Facts measured on 2026-12-09
- JDK 17.0.20 (`C:\Android\jdk-17`) accepts
  `-XX:StartFlightRecording:filename=<file>,settings=none,+jdk.FileRead#enabled=true,+jdk.FileRead#threshold=0ms`.
  A scratch program recorded `FileInputStream` reads with the path as given (`data\a.txt`, relative) and
  `Files.readAllBytes`/`Files.readString` reads with an absolute path. `File.exists` records nothing.
- A scratch Gradle 9.7.0 build (the wrapper of this repository, `--offline --no-daemon`) compiled
  `import jdk.jfr.consumer.RecordingFile` in `build.gradle.kts` and read the recording in `doLast`.
- A scratch Gradle Test task on TestNG 7.5.1 with that `jvmArgs` and a relative `filename=build/reads.jfr` wrote the
  recording when the test JVM exited, and `doLast` found the test's read in it.
- The JVM prints three `[jfr,startup]` info lines when the recording starts. They do not fail the task.
- Reads in android/app/src/test on 9e50de5e, from the T0-APP-TEST-SOURCE-INPUTS table: AndroidPdfImagePortTest
  (AndroidPdfImagePort.kt), PdfDeviceFixtureTest (data/templates/routine-v2.json), SensitiveSurfacePolicyTest
  (SensitiveSurfacePolicy.kt, relative to android/app), StoragePathBoundaryTest (scratch under _local), and compiled
  classes on the classpath (under build). Media tests use temporary directories.
- A scratch prototype of the gate (21 added lines in a clone at 9e50de5e) passed the DoD: `[DOD-GAP1] rc=1`,
  `[DOD-GAP2] rc=1`, `[DOD-PASS]`. The DoD on base exits 1 at arm 2 (`rc=0`). A plain filtered run of
  SensitiveSurfacePolicyTest in that clone recorded exactly `SensitiveSurfacePolicy.kt`. The same command in a second
  clone at another path, with no `android/app/build` directory, ran `:app:testDebugUnitTest` FROM-CACHE.

## Design notes
- In the existing `tasks.withType<Test>().configureEach` block: a recording path relative to the task's working
  directory (for example `build/test-reads/<task name>.jfr`), the `jvmArgs` above with that path, a `doFirst` that
  deletes an old recording and creates its directory, and a `doLast` that reads `jdk.FileRead` paths with
  `RecordingFile.readAllEvents`, resolves each against `workingDir`, canonicalises it, and applies R2 and R3.
- "Declared input" means the task's `inputs.files` at execution time, so a declaration made elsewhere also counts.
  A read under an input directory counts as declared (Gradle tracks the directory's files).
- A relative recording path keeps the absolute checkout path out of the `jvmArgs`, which are a cache key input
  (R5). Card worktrees live at different paths; the prototype came FROM-CACHE in a second clone.
- A task that comes FROM-CACHE or UP-TO-DATE runs no `doLast`. Its key matches a run that passed the gate.
- New comments and messages are in English.

## Size estimate
Sketch: one import; two comment lines; the scratch path list, 2 lines; recording path, `jvmArgs` and `doFirst`, 3
lines; `doLast` with the missing check, the root, the declared and scratch sets, the event filter, the path mapping,
the filter, the sorted relative list and the final check, about 15 lines. About 23 added lines and 1 changed comment
line in `android/app/build.gradle.kts`, 25 counted. Budget 35 (40% headroom). The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. It runs under cmd.exe as one `node -e` script whose payload
  holds no `"`, `%`, `$`, backtick or backslash; the planted test gets its quotes and newlines from
  `String.fromCharCode`.
- An interrupted DoD can leave the build script without its SensitiveSurfacePolicy.kt line or leave
  `UndeclaredReadProbeTest.kt` behind. `git status` shows both; restore the script from git and delete the file.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
Worktree D:\wt\MyInspection\T0-APP-TEST-INPUT-GATE, base ecf8d3c2, 2026-12-09. Gradle runs use
`android\gradlew.bat -p android --offline --no-daemon` with JDK 17 (`C:\Android\jdk-17`). The build script of commit
66d80a04 is the first candidate (ffaccb47 added only this card text). The R3 repair changes the recording options and
the read loop; rows marked "repair" ran on it, the other rows on 66d80a04.

| Item | Proof | Result |
| --- | --- | --- |
| A6 (RED) | the DoD on base ecf8d3c2 | exit 1: `[DOD-FAIL] with its declaration removed, SensitiveSurfacePolicyTest did not fail the gate, rc=0` |
| A1 | DoD arm 1 on the candidate | forced run exit 0 with the gate active |
| A1 | `jfr print --events jdk.FileRead` of the forced-run recording, filtered by root and scratch paths | three reads: `android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt` (absolute) matches its declared file; `src/main/kotlin/nz/myinspection/app/privacy/policy/SensitiveSurfacePolicy.kt` (relative to android/app) matches its declared file; `data/templates/routine-v2.json` matches its declared file. All other repository reads are under `_local` or `android/core/build`. |
| A1 | mutant M4 (declared set empty) prints the same set | `[APP-TEST-INPUT-UNDECLARED] testDebugUnitTest read repository files that are not its inputs: [android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt, android/app/src/main/kotlin/nz/myinspection/app/privacy/policy/SensitiveSurfacePolicy.kt, data/templates/routine-v2.json]` |
| A2 | DoD arm 2 | `[DOD-GAP1] rc=1`, output holds the sentinel and the SensitiveSurfacePolicy.kt path |
| A3 | DoD arm 3 | `[DOD-GAP2] rc=1`, output holds the sentinel and `data/templates/phrases-v1.json` |
| A4 | the `jvmArgs` statement disabled in the worktree, then the forced run; file restored, SHA-256 matched | exit 1: `[APP-TEST-READS-MISSING] no file-read recording at D:\wt\MyInspection\T0-APP-TEST-INPUT-GATE\android\app\build\test-reads\testDebugUnitTest.jfr` |
| A1 (repair) | DoD on the repaired candidate | arm 1 exit 0; `[DOD-GAP1] rc=1`, `[DOD-GAP2] rc=1`, `[DOD-PASS]` |
| A5 | first checkout D:\wt\MyInspection\T0-APP-TEST-INPUT-GATE, then second checkout D:\wt\a5-520 (detached at 66d80a04, no `android/app/build`), both with `android/gradlew.bat -p android --offline --no-daemon --console=plain :app:testDebugUnitTest --tests nz.myinspection.app.privacy.policy.SensitiveSurfacePolicyTest` and the shared local build cache | first: exit 0, `> Task :app:testDebugUnitTest` (executed); second: exit 0, `> Task :app:testDebugUnitTest FROM-CACHE`. The recording path in `jvmArgs` is `build/test-reads/$name.jfr`, relative to the working directory. |

R3 decision 1, finding F1 (jfr-retention-truncates-reads). Without `maxsize`, JDK 17 keeps a 250 MiB rolling recording
and drops old chunks. The repair adds `maxsize=0`. It also reads the recording event by event into a set of distinct
paths: `RecordingFile.readAllEvents` held 12,002,041 events in the 2 GB Gradle heap and did not finish in 18 minutes.
The repro is a planted test that reads `data/templates/phrases-v1.json` and then makes 15,000,000 one-byte reads of a
file under `android/app/build`. The script is outside the repository; it deletes the planted test after each run.
`aidlc review repro` was not run: at the reviewed candidate, `readAllEvents` cannot finish this run.
| Repro run | Result |
| --- | --- |
| repair, `maxsize=0` present | exit 1 `[APP-TEST-INPUT-UNDECLARED] ... [data/templates/phrases-v1.json]`; 15,002,041 events, 294,021,144 bytes, 1 min 11 s |
| repair with `maxsize=0` removed (file restored, SHA-256 matched) | exit 0, gate missed the read; 12,995,272 events kept, 255,597,312 bytes |

Input forms of the repair hunks: an event without a path is skipped (`?.`). A recording past 250 MiB keeps every chunk
(repro above). A missing recording fails with `[APP-TEST-READS-MISSING]` before the read loop (A4). A corrupt recording
makes `RecordingFile` throw, which fails the task; no run tested this.

Guard sweep. Each mutant ran in the worktree, then the file was restored and its SHA-256 compared with the committed one.
| Guard | Loosened form | Check that failed |
| --- | --- | --- |
| final `check(undeclared.isEmpty())` | M1: `if (false)` before it | DoD exit 1 at arm 2: `with its declaration removed, SensitiveSurfacePolicyTest did not fail the gate, rc=0` |
| resolve against `workingDir` | M2: `File(it).canonicalFile` (Gradle process directory) | DoD exit 1 at arm 2, same line. The card expected arm 1. The relative path most likely resolves outside the repository root, so the root filter drops it (inference, not measured). |
| scratch paths of R3 | M3: `"."` (the repository root) added to the list | DoD exit 1 at arm 2, same line. A first form with `""` failed configuration (`Cannot convert '' to File`) and was replaced. |
| declared set from `inputs.files` | M4: `emptyList<File>()` | DoD exit 1 at arm 1: the forced run failed with the sentinel (row A1 above) |
| missing-recording check | A4 above | forced run exit 1 with `[APP-TEST-READS-MISSING]` |
| `maxsize=0` (repair) | removed | the repro run above: exit 0, the early read missed |
| event-by-event read into a set (repair) | `readAllEvents`, the first candidate | equivalent in result for runs that fit the heap; the 12,000,000-read run did not finish in 18 minutes |

## PR summary
### What
Every :app JVM test task now records the files its test JVM reads. It fails when a test reads an undeclared repository file.

### Why / Intent
Issue 520 names two gaps that PR 519 left open. No check kept SensitiveSurfacePolicy.kt declared. No check found a new test that reads a repository file.

### How / Behaviour
The Test task starts its JVM with a JDK Flight Recorder recording of `jdk.FileRead` events. After the tests, `doLast` resolves each recorded path against the working directory. A repository file outside the scratch paths that is not a task input fails the task with `[APP-TEST-INPUT-UNDECLARED]`. A missing recording fails it with `[APP-TEST-READS-MISSING]`. The recording has no size limit, so no early read is dropped.

### System impact
Only the :app Test tasks in `android/app/build.gradle.kts` change. The app, its sources and its tests do not change.

### Security
No security impact. The change adds no dependency, plugin, permission or network access. The recording stays under `android/app/build`.

### Tests and review
The DoD runs every :app test with the gate on a forced rerun. It removes the SensitiveSurfacePolicy.kt declaration and plants an undeclared read; each run fails with the sentinel. Four guard mutants, a second-checkout cache check and the repro of R3 finding F1 are in Attempt evidence.

### Risk
Low. A later test that reads a repository file must declare it, which is the purpose. Memory-mapped, native and child-process reads stay unseen.

### Ownership
Card T0-APP-TEST-INPUT-GATE, run through the aidlc loop.

### Docs
No document changes. The card records the design and the evidence.
