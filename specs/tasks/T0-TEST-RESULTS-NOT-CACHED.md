---
id: T0-TEST-RESULTS-NOT-CACHED
title: A test task runs each time it is asked for, in CI once for each job - its result never comes from the build cache, and compile tasks still use the cache
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/build.gradle.kts
  - specs/tasks/T0-TEST-RESULTS-NOT-CACHED.md
requirements:
  - R1. WHEN a build outside GitHub Actions asks for a Test task of :core or :app, the build shall run its tests, also when nothing changed and when the build cache holds a result for the same inputs.
  - R2. The rule shall stand once, in android/build.gradle.kts, and shall reach each Test task of each module, a task that a later card adds included.
  - R3. Every other task shall use the build cache and the up-to-date check as on master.
  - R4. The DoD shall prove R1, R3 and R6 by the start time inside the test reports and by the task lines of Gradle. It shall fill the cache itself, so that the earlier state of the PC does not decide.
  - R5. Attempt evidence shall hold the cost in a fresh worktree, before and after the change, for the tests of one card and for all tests of both modules.
  - R6. WHILE the variable GITHUB_ACTIONS is set, the build shall load no test result from the build cache, and it may answer a second call in the same checkout with UP-TO-DATE. The checkout of a CI job is new, so the tests run once in each job.
forbid:
  - A change to gradle.properties, settings.gradle.kts, a module build file, a version, a dependency, a test, a script below scripts/, .github/ or .claude/
  - org.gradle.caching=false, a rule for a task that is not a Test task, or a rule that looks at an environment variable other than GITHUB_ACTIONS
  - Removal of a declared test input (the check APP-TEST-INPUT-UNDECLARED reads the list)
  - A device, the emulator, or the owner's physical phone
non_goals:
  - "The flags --rerun, --rerun-tasks and --no-build-cache in older cards, in docs/spike/PDF-DEVICE-FIXTURE.md and in the receipt of android/core/build.gradle.kts. They stay correct and are no longer needed on the PC"
  - "The time of the Gradle steps in CI. This card keeps it: the step E2E verify gate does not run the :core tests a second time"
acceptance:
  - "A1 [R1][R2][R3][R4][R6] The DoD prints three lines [DOD-CASE] new result, for :core:test, :core:e2eTest and :app:testDebugUnitTest, one line that ends with :core:compileE2eTestKotlin FROM-CACHE, one line [DOD-CASE] as in CI with :core:test UP-TO-DATE and :app:testDebugUnitTest without FROM-CACHE, and [DOD-PASS]. In its second run the reports of :core stay in place (the up-to-date case) and the reports of :app are deleted (the cache case)."
  - "A2 [R2][R3][R6] The change of android/build.gradle.kts is one block for all modules with two settings, and its comment gives the reason for both; no other file than this one and this card changes (reviewer-verified against the diff)."
  - "A3 [R5] Before the review, attempt evidence holds the cost table of the design notes (reviewer-verified against the evidence). The CI seconds are not a condition of the review, because the PR opens only after the review passes. The commit that closes the card adds the seconds of the CI steps Gradle online build and E2E verify gate from the last CI run of this PR before the merge. The second step takes at most 90 s: a longer time means that the :core tests ran again. IF it takes longer, THEN the card is not closed, and the owner gets the time and decides if the block is deleted."
  - "A4 [R5] All tests of both modules after the change take at most 5 min of wall time in the fresh worktree. Measured before the registration: 128 s."
  - "A5 RED first - on master the DoD exits 1 with [DOD-FAIL] 3 of 3 test tasks gave back an old result: :core:test and :core:e2eTest UP-TO-DATE, :app:testDebugUnitTest FROM-CACHE, each with a start time before the second run."
dod_command: node -e "const cp=require('child_process'),fs=require('fs'),path=require('path'),Q=String.fromCharCode(34),N=String.fromCharCode(10);const G=path.join('android',process.platform==='win32'?'gradlew.bat':'gradlew'),C='android/core/build/',A='android/app/build/';const T=[[':core:test',C+'test-results/test','nz.myinspection.core.report.content.ReportTextTest'],[':core:e2eTest',C+'test-results/e2eTest','nz.myinspection.core.e2e.GoldenEvidenceFixtureTest'],[':app:testDebugUnitTest',A+'test-results/testDebugUnitTest','nz.myinspection.app.platform.SafeLogTest']];const K=':core:compileE2eTestKotlin',rm=p=>fs.rmSync(p,{recursive:true,force:true});const fail=(m,o)=>{if(o)console.log(o.slice(-3000));console.log('[DOD-FAIL] '+m);process.exit(1)};const E={...process.env};delete E.GITHUB_ACTIONS;const run=env=>{rm(C+'classes/kotlin/e2eTest');const at=Date.now(),r=cp.spawnSync(G,['-p','android','--offline','--no-daemon','--no-watch-fs','--build-cache','--console=plain','-Pkotlin.compiler.execution.strategy=in-process'].concat(...T.map(t=>[t[0],'--tests',t[2]])),{shell:true,env,encoding:'utf8',maxBuffer:1<<28}),out=(r.stdout||'')+(r.stderr||'');if(r.status!==0)fail('gradle rc='+r.status,out);return {at,lines:out.split(N).map(l=>l.trim())}};const line=(r,k)=>r.lines.find(l=>l==='> Task '+k||l.startsWith('> Task '+k+' '))||'no line for '+k;const at=(t,k)=>fs.readFileSync(path.join(t[1],'TEST-'+t[2]+'.xml'),'utf8').split(' '+k+'='+Q)[1].split(Q)[0];const fresh=(t,r)=>Date.parse(at(t,'timestamp'))>=r.at&&Number(at(t,'tests'))>0;run(E);rm(T[2][1]);const r=run(E);let bad=0;for(const t of T){const s=at(t,'timestamp'),ok=fresh(t,r);if(!ok)bad++;console.log('[DOD-CASE] '+(ok?'new':'old')+' result, test start '+s+', second run '+new Date(r.at).toISOString()+', '+line(r,t[0]))}const c=line(r,K);console.log('[DOD-CASE] '+c);if(!c.endsWith(' FROM-CACHE'))fail('the compile task did not come from the build cache');if(bad)fail(bad+' of 3 test tasks gave back an old result');rm(T[2][1]);const g=run({...E,GITHUB_ACTIONS:'true'}),u=line(g,T[0][0]),w=line(g,T[2][0]);console.log('[DOD-CASE] as in CI: '+u+', '+w);if(!u.endsWith(' UP-TO-DATE'))fail('in CI the second call in one checkout runs the :core tests again');if(!fresh(T[2],g))fail('in CI a test result came from the build cache');console.log('[DOD-PASS]')"
dod_exit: 0
dod_assert: Three Gradle runs of the same three test tasks. Each report of the second run holds a start time after the start of that run and at least one test, and the compile task whose classes were deleted comes FROM-CACHE. In the third run GITHUB_ACTIONS is set, :core:test is UP-TO-DATE and :app:testDebugUnitTest, whose reports were deleted, runs again. Prints [DOD-PASS].
review_gate: codex {verdict:pass}
budget: 60
tdd: true
hygiene: R4 mutants, each must make the DoD exit 1 - without the line upToDateWhen (the two :core tasks stay UP-TO-DATE); without the line doNotCacheIf (:app FROM-CACHE in the third run); upToDateWhen { false } without the condition (:core:test runs in the third run); the rule only for project(":core") (:app FROM-CACHE); the rule only for the task named test (:core:e2eTest and :app); the rule for every task instead of Test (the compile task runs).
sweep: "git grep -nE 'upToDateWhen|doNotCacheIf|cacheIf|doNotTrackState' -- android on origin/master b8e7ba69f: no line. Both modules have only tasks of the type Test for tests (test, e2eTest, the unit test tasks of the Android plugin)."
doc_sync: None after merge.
---

# T0-TEST-RESULTS-NOT-CACHED

## Deliverable
One block in `android/build.gradle.kts`. After it, a green test task on the PC means that the tests ran in this run. In a CI job it means that they ran in this job.

## Why
`org.gradle.caching=true` is set for the project, and all worktrees on one PC share the cache. On 2027-01-02 the DoD of T2-CAP2-DB-LOST-WRITES passed on the merge commit with the report of another worktree: exit code 0, a new report file, an old start time inside, and no test run (`docs/LESSONS.md`, 2027-01-02). The lesson asks each person to read the start time. 35 of 38 open cards with a Gradle test in their DoD do not ask for a new run. The owner agreed on 2027-01-02 to try the rule for two cards.

## Design notes
- The change:

```kotlin
// T0-TEST-RESULTS-NOT-CACHED: a test task runs each time a build asks for it. All worktrees share the build cache, so a
// result from it can be the old report of another worktree with exit code 0. In CI the checkout is new, so the first
// Gradle step of a job runs the tests, and verify.ps1 later in that job may find them up to date.
subprojects {
    tasks.withType<Test>().configureEach {
        outputs.doNotCacheIf("a test result never comes from the build cache") { true }
        outputs.upToDateWhen { System.getenv("GITHUB_ACTIONS") != null }
    }
}
```

- The wrapper pins Gradle 9.7.0. Its API text for `TaskOutputs.upToDateWhen` says for false: "the task is out-of-date and no outputs will be loaded from the build cache". The measurement shows it: after the change the log has `> Task :core:test` without a suffix, where the build before, with the same inputs, had `FROM-CACHE`.
- `doNotCacheIf` covers the cache in CI. Alone it is not enough: on the PC the task would still be UP-TO-DATE.
- The rule reads `GITHUB_ACTIONS` and not `CI`, because some tools on a PC set `CI` too.
- Not chosen: `doNotTrackState`, which turns off all state tracking of the task and is more than this card needs. Not chosen: a line in each module, which a third module would forget.
- The build file is not in `FrozenPaths`, not in `TierSPaths` and not part of the meta layer, so no full selftest is needed before the merge.
- Why CI is different: the job runs the :core tests in `gradlew build` and asks for them again in `scripts/verify.ps1`. Today the second call is UP-TO-DATE, and the step E2E verify gate took 18 to 52 s in 16 runs. `upToDateWhen { false }` alone would run them twice. In `gradlew build` the :core tests took 3 min 19 s to 4 min 46 s next to lint, in four runs.
- A changed build file gives a cold Gradle cache twice, in the PR and in the push after the merge. PR 1001 and PR 1016 each changed a build file: their four runs took 14 min 5 s to 14 min 32 s. The limit of the job is 20 min. With a second run of the :core tests such a job would take about 17 to 19 min, and each later PR up to about 4 min more than the 7 to 13 min of today. This is an estimate from the times above.
- On the PC `:core:check` runs all tests of :core each time. This is `scripts/verify.ps1`, which check 15e of the full selftest starts too, and check 17a3. So a full selftest on the PC can take about 2 to 4 min longer. This is an estimate: the :core tests need 102 s.
- The change builds the same app. Show it in one worktree: `android/gradlew.bat -p android --offline --no-daemon --console=plain :app:assembleDebug`, then the SHA-256 of `android/app/build/outputs/apk/debug/app-debug.apk`, once before the change and once after it. IF both are the same, THEN no emulator run is needed; no verify skill lists this file. In the measurement the change made only the test tasks run: the 30 other tasks that had work to check stayed UP-TO-DATE, the compile task of the app included.
- The DoD names three quick test classes, so that most of its time is three Gradle starts.
- Cost table, measured on 2027-01-02 on b8e7ba69f in a fresh worktree, with no other Gradle build at the time. The reports were deleted before each of the four test runs. The form was `upToDateWhen { false }` alone, which does the same on the PC.

| Run | Wall time | Seconds of tests | Tests | Result |
|---|---|---|---|---|
| compile only | 89 s | 0 | 0 | none |
| tests of one card, before | 16 s | 2 | 65 | old |
| all tests, before | 24 s | 119 | 2158 | old |
| tests of one card, after | 32 s | 2 | 65 | new |
| all tests, after | 128 s | 118 | 2158 | new |

## Trial
The two cards that start next with a Gradle test in their DoD report three numbers each. The first two come from the attributes `timestamp` and `time` of the test reports. After the second card the owner gets one table with one row for each card.
1. Minutes added: the seconds of tests in each run that repeats the same `android` tree and the same selection. Master would have answered such a run from the cache.
2. Old results found: reports with a start time before their run. The expected number is 0. IF there is one, THEN the rule has a gap.
3. Seconds of the CI step E2E verify gate, against 18 to 52 s before. The expected change is 0.
Afterwards the owner decides if the rule stays. The way back is one commit that deletes the block; nothing else depends on it. That commit changes a build file, so its CI runs are cold too.

## Attempt evidence
Change commit `1ce07f950dc3`. The base of the red run is `7d7de4b42`. All times are UTC on 2027-01-02, on Windows.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on the change commit | exit 0, `[DOD-PASS]`. Second run from 05:15:03.035Z: :core:test started at 05:15:26.971Z, :core:e2eTest at 05:15:29.617Z, :app:testDebugUnitTest at 05:15:29.500Z, each with a task line without a suffix. `> Task :core:compileE2eTestKotlin FROM-CACHE`. As in CI: `> Task :core:test UP-TO-DATE`, `> Task :app:testDebugUnitTest` |
| A2 | `git diff --stat` against the base | `android/build.gradle.kts` with 10 added lines, one block with two settings, and this card. The comment gives the reason for both |
| A3 | Cost table below, and the CI steps of the PR | the table is complete. The seconds of the two CI steps exist only after the CI run of the PR, so the closing commit adds them, as A3 says |
| A4 | Run "all tests, after" of the table | 189 s of wall time, 2158 tests, limit 300 s |
| A5 | `dod_command` on the base | exit 1, `[DOD-FAIL] 3 of 3 test tasks gave back an old result`. Second run from 05:12:27.405Z: `:core:test UP-TO-DATE` with the start time 05:12:23.426Z, `:core:e2eTest UP-TO-DATE` with 05:12:25.852Z, `:app:testDebugUnitTest FROM-CACHE` with 05:12:25.066Z |

### Cost (A3, A4)
One worktree on `b8e7ba69f`, fresh at the start of the first row. The reports were deleted before each of the four test runs. "After" has the block of this card. No other Gradle build ran at the start of any run. The two runs "after" had low process priority while an emulator worked on the same PC, which can make them slower. The measurement before the registration, without that load, gave 32 s and 128 s.

| Run | Wall time | Seconds of tests | Tests | Result | Other builds |
|---|---|---|---|---|---|
| compile only | 89 s | 0 | 0 | none | 0 |
| tests of one card, before | 16 s | 2 | 65 | old | 0 |
| all tests, before | 24 s | 119 | 2158 | old | 0 |
| tests of one card, after | 29 s | 3 | 65 | new | 0 |
| all tests, after | 189 s | 174 | 2158 | new | 0 |

### The app is the same
`:app:assembleDebug` in one worktree, on the base and with the change. The APK was deleted before each build, and `:app:packageDebug` ran in both. SHA-256 of `app-debug.apk` both times: `6cf9cc8c5fc1c96fe9254fd72f7e1d8dd492641e6c8ecff495ff8f92c03b562c`. So no emulator run is needed.

### A fresh checkout with GITHUB_ACTIONS set (R6)
A new worktree of `50e57a38d`, which had no build folder, with the three test classes of the DoD and `GITHUB_ACTIONS=true`.
- Run 1 from 05:36:15.648Z, exit 0: `:core:compileKotlin` and `:app:compileDebugKotlin` came `FROM-CACHE`. `:core:test`, `:core:e2eTest` and `:app:testDebugUnitTest` had no suffix, and their reports start at 05:36:49.793Z, 05:36:51.490Z and 05:37:00.290Z.
- Run 2 from 05:37:02.600Z, exit 0: all three test tasks were `UP-TO-DATE`.

### Mutants (hygiene)
Each mutant changed only the block, and the exact `dod_command` ran on it. Each one exits 1.

| Mutant | Message of the DoD |
|---|---|
| without the line `upToDateWhen` | `[DOD-FAIL] 2 of 3 test tasks gave back an old result` |
| without the line `doNotCacheIf` | `[DOD-FAIL] in CI a test result came from the build cache` |
| `upToDateWhen { false }` without the condition | `[DOD-FAIL] in CI the second call in one checkout runs the :core tests again` |
| only for `project(":core")` | `[DOD-FAIL] 1 of 3 test tasks gave back an old result` |
| only for the task named `test` | `[DOD-FAIL] 2 of 3 test tasks gave back an old result` |
| for every task | `[DOD-FAIL] the compile task did not come from the build cache` |
