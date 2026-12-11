---
id: T2-MEDIA-SYMLINK-PROOF
title: A file symbolic link at a photo leaf is refused by publish, compensation and reuse, and the DoD fails when any media test is skipped
status: todo
depends_on: [T2-MEDIA-PATH-SEGMENTS, T2-MEDIA-DISCARD-OWNER, T2-MEDIA-OWNED-DISCARD, T2-MEDIA-REUSE-PROBE, T2-MEDIA-HASH-IDENTITY, T2-MEDIA-STORE-SURFACE, T2-MEDIA-PUBLISH-PROOF]
parallelizable_with: []
allow_paths:
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaSymlinkProofTest.kt
  - specs/tasks/T2-MEDIA-SYMLINK-PROOF.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. IF the photo path that the media store publishes to is a file symbolic link, THEN copyInto and publishStaged shall throw, and the link and its referent shall stay unchanged, also when the referent is inside the media root and holds the same bytes.
  - R2. IF a photo leaf is a file symbolic link, THEN the compensation shall delete nothing and return false, and planPhotoAsset shall not reuse it.
  - R3. WHEN the DoD runs, every test of the core and app media packages shall execute; a skipped test, for example one that could not create a symbolic link, shall make the DoD exit non-zero.
  - R4. The existing symbolic link negatives of NoFollowLeafDeletionTest, OrphanedAssetCleanupTest, PendingPhotoAssetCleanupTest and PendingPhotoLeaseTest shall run and pass in the same DoD run.
forbid:
  - Any change to a production source; a failing negative becomes a follow-up issue or an owner amendment
  - A change to an existing test or to a skip helper of an existing test
  - Passing the DoD on a host that cannot create file symbolic links, by any means
non_goals:
  - Directory aliases (T2-MEDIA-OWNED-DISCARD, T2-MEDIA-REUSE-PROBE and T2-MEDIA-STORE-SURFACE prove them with junctions)
  - A CI job that fails on skipped tests (a follow-up issue if the owner wants one)
acceptance:
  - "A1 [R1] MediaSymlinkProofTest in a real temporary directory - photos/own/i/p.jpg is a file symbolic link to photos/own/k/kept.jpg, which holds the same bytes; copyInto of those bytes and publishStaged of a staged file with those bytes each throw; the path is still a symbolic link and the referent bytes are unchanged (dod). Old A2, clause - symbolic link protection, publish."
  - "A2 [R2] For the same link, discardIn(root) returns false and planPhotoAsset with the link as the only candidate returns WriteNewAsset; the link and its referent are unchanged (dod). Old A2, clause - symbolic link protection, delete and read."
  - "A3 [R3] The second DoD arm reads the JUnit XML that the first arm wrote and exits 1 when any media test result shows skipped above 0, or when MediaSymlinkProofTest did not run; on a host without the right to create file symbolic links the DoD exits 1 (dod). Old A2, clause - a skip or an unsupported target does not satisfy the DoD."
  - "A4 [R4] NoFollowLeafDeletionTest, OrphanedAssetCleanupTest, PendingPhotoAssetCleanupTest and PendingPhotoLeaseTest each ran at least one test with no skip in the same run (dod). Old dod_assert, clause - no-follow and lease kept; the no-follow deletion negative of a parent alias is owned by T2-MEDIA-OWNED-DISCARD A3."
  - "A5 RED first - on base the DoD exits 1 (no app media test matches the filter); after the predecessor cards the second arm exits 1 because MediaSymlinkProofTest did not run, and on a host without the right because tests were skipped. The outputs and the host's symbolic link right are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q --no-build-cache "-Pkotlin.compiler.execution.strategy=in-process" :core:cleanTest :app:cleanTestDebugUnitTest :core:test --tests "nz.myinspection.core.media.*" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" && node -e "const fs=require('fs'),path=require('path');const dirs=['android/core/build/test-results/test','android/app/build/test-results/testDebugUnitTest'];const need=['nz.myinspection.app.media.MediaSymlinkProofTest','nz.myinspection.core.media.NoFollowLeafDeletionTest','nz.myinspection.core.media.OrphanedAssetCleanupTest','nz.myinspection.core.media.PendingPhotoAssetCleanupTest','nz.myinspection.core.media.PendingPhotoLeaseTest'];let skipped=0;const ran=new Map();for(const d of dirs){for(const f of fs.readdirSync(d)){if(!f.endsWith('.xml'))continue;const x=fs.readFileSync(path.join(d,f),'utf8');const name=(x.match(/testsuite name=.([^\x22]+)/)||[])[1];const t=Number((x.match(/ tests=.(\d+)/)||[])[1]||0);const s=Number((x.match(/ skipped=.(\d+)/)||[])[1]||0);skipped+=s;ran.set(name,t-s);}}const missing=need.filter(n=>!(ran.get(n)>0));console.log('media test results: skipped='+skipped+' missing='+missing.join(','));process.exit(skipped===0&&missing.length===0?0:1)"
dod_exit: 0
dod_assert: All core and app media tests run with zero skipped, MediaSymlinkProofTest and the four existing symbolic link test classes each ran, and a file symbolic link leaf with an in-root referent of equal bytes is refused by copy, staged publish, compensation and reuse with link and referent unchanged. On a host that cannot create file symbolic links, or on base, it exits 1.
review_gate: codex {verdict:pass}
budget: 95
hygiene: R4 mutants in a scratch copy, each must fail a named test - remove the isSafe check from resolve (A1); make discardIn call deleteIfPresent(resolve(root, relPath)) (A2); keep the shape check of photoAssetExists and replace its whole file-system predicate with File(root, relPath).isFile (A2); make the MediaSymlinkProofTest helper skip after it created the link, to show the second arm fails on a skip (A3)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-SYMLINK-PROOF

## Deliverable
A test-only card: `MediaSymlinkProofTest`, and a DoD whose second arm turns any skipped media test into exit 1. It is
the last card of the split; it depends on the other seven, so the downstream cards that move to it wait for all.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
Old A2 requires the symbolic link negatives to run on a supporting target, and says that a skip does not satisfy the
DoD. On base, the symbolic link tests of the media package call `SkipException` when the link cannot be created, and
Gradle exits 0 with skipped tests. The production checks come from earlier cards: `resolve` refuses a link leaf before
it canonicalizes (T2-MEDIA-STORE-SURFACE), the compensation deletes through `NoFollowLeafDeletion`
(T2-MEDIA-OWNED-DISCARD), and the reuse probe reads the leaf without following it (T2-MEDIA-REUSE-PROBE).

## Host requirement (owner decision)
On 2026-12-09 the loop host could not create a file symbolic link: JDK 17.0.20 `Files.createSymbolicLink` failed with
"A required privilege is not held by the client". Developer Mode is off, the user is not elevated, and it does not hold
SeCreateSymbolicLinkPrivilege. This card can pass only where the JVM that runs Gradle can create a file link. Two ways
give that: Developer Mode on (this JDK retries with SYMBOLIC_LINK_FLAG_ALLOW_UNPRIVILEGED_CREATE after
ERROR_PRIVILEGE_NOT_HELD, see `sun/nio/fs/WindowsNativeDispatcher.java` CreateSymbolicLink in
`C:\Android\jdk-17\lib\src.zip`), or an account that holds "Create symbolic links". Check it with the same JVM before
the run. The RED run
of 2026-12-09 left 4 skipped tests in the core media results of this host (OrphanedAssetCleanupTest 1,
PendingPhotoAssetCleanupTest 2, PendingPhotoLeaseTest 1). GitHub `windows-latest` runners run elevated; the scaffold
selftest arm t27 on windows-latest printed no "file-link arm unsupported" line on 2026-12-08, which suggests file links
work there, but CI does not fail on a skipped test and uploads no test results.

## Design notes
- The referent is inside the media root, so a check that only tests containment after canonicalization cannot pass.
- The link helper calls `SkipException` with the cause when it cannot create the link, like the existing helpers; the
  second DoD arm is the gate, so the existing helpers stay unchanged.
- `--no-build-cache` and the two clean tasks make the test tasks run on the host, so a cached result from another host
  state cannot pass the gate.
- The second arm reads only the two result directories that the first arm wrote. Its payload has no dollar sign,
  backtick, percent sign, number sign or double quote, so cmd.exe runs it and check-cards parses it. The card author ran
  it through the platform shell on synthetic results: exit 0 with zero skips, exit 1 with a skip, exit 1 with
  MediaSymlinkProofTest missing.
- New comments and messages are in English.

## Size estimate
Measured sketch: `MediaSymlinkProofTest.kt` 62 lines (two tests, a link helper, an assertion helper). Attempt evidence
(RED, host right, four mutants) about 12. Total about 74; budget 95. The card text is registered on base before the
run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q --no-build-cache "-Pkotlin.compiler.execution.strategy=in-process" :core:cleanTest :app:cleanTestDebugUnitTest :core:test --tests "nz.myinspection.core.media.*" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" && node -e "<the zero-skip check in dod_command>"
```
- Expected exit code: 0
- Assertion: see dod_assert.
