---
id: T2-CAP2-STAGE-FORCE
title: StreamFileStager forces a staged file to the storage device before it verifies and returns it
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-RULINGS, T2-CAP2-PHOTO-POLICY, T2-CAP2-REPORT-LIST]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/StreamFileStager.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/StreamFileStagerForceTest.kt
  - specs/tasks/T2-CAP2-STAGE-FORCE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN the producer pass has closed the temporary file, StreamFileStager shall force the file content to the storage device before it opens the file for verification.
  - R2. IF the force fails, THEN StreamFileStager shall delete the temporary file and throw the force failure.
  - R3. StreamFileStager.stage shall return the digest and the size that it returns on base for the same bytes.
forbid:
  - A change to the interface VerifiedAssetStager or to the signature of StreamFileStager.stage
non_goals:
  - "Durable publication, including a force of the destination directory and its ancestors up to a named durable root (wave 4 of plans/capture-2.md); until then a power cut can still lose the published path"
  - "A change to StreamDigests or to a caller of the stager"
acceptance:
  - "A1 [R1] StreamFileStagerForceTest - with recording seams, stageWith runs the force once, after the output is closed and before the verification input opens, and the force seam asserts exact equality between the temporary file bytes and all produced bytes (dod)."
  - "A2 [R2] A force seam that throws an IOException makes stageWith throw that exception, and the directory then holds no temporary file and no target file (dod)."
  - "A3 [R3] StreamFileStager.stage of the bytes abc, through the default force, returns the size 3 and the SHA-256 ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad (dod)."
  - "A4 [R1] The default force opens the temporary file for writing and calls FileChannel.force(true) on it (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 because no test matches StreamFileStagerForceTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.StreamFileStagerForceTest"
dod_exit: 0
dod_assert: StreamFileStagerForceTest passes - the force runs once between the close of the output and the verification read with every byte in the file, a force failure removes the temporary file and is thrown, and the default path returns the known digest of abc. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - skip the force call (A1); run the force after the verification read (A1); catch and drop the force failure (A2). A mutant that empties the default force fails no test; A4 covers it by review.
doc_sync: TASK-BOARD row
---

# T2-CAP2-STAGE-FORCE

## Deliverable
`StreamFileStager` forces each staged file to the storage device after the producer pass and before the verification read.
New: the seam `force: (File) -> Unit` of `stageWith`, and `StreamFileStagerForceTest`.

## Why
Finding 5 of the deep review of 2026-12-12 (`plans/capture-2.md` section 4.5): `stageWith` writes, closes and reads back, and nothing forces the bytes (`StreamFileStager.kt:35-38` on 45134bdf).
The photo row commits after the file is published. A power cut after the commit can leave a row whose file content is cut.
The owner's goal is zero lost work; the plan targets 0 items lost in 200 forced kills.

## Design notes
- Order in `stageWith`: `writeAndClose`, then `force(temp)`, then `openInput(temp)` and `verify`. A failure in the force takes the existing catch path, which deletes the temporary file and adds a cleanup failure as suppressed.
- Default seam: `FileChannel.open(temp.toPath(), StandardOpenOption.WRITE).use { it.force(true) }`. A force through a second descriptor writes the file content, whichever descriptor wrote it.
- Callers get the force with no change: `VerifiedAssetWorkflow` (camera and photo import) and `ImportMediaStaging` (report import) both call `StreamFileStager.stage`.
- The effect of a real force is not observable in a unit test. A1 and A2 prove the order and the failure path through the seam; A4 is by review.
- The test uses a real temporary directory and the seams `openOutput`, `openInput` and `force`, as `StreamFileStagerTest` does. `kotlin.test` on TestNG runs every method on one instance: build the recording list inside each test.

## Size estimate
A sketch on 45134bdf changes 95 lines: 12 in `StreamFileStager.kt` (11 added, 1 deleted) and 83 in the new test.
The budget of 120 is at least 1.25 times that count. The card file does not count.
On the sketch the DoD exits 0 with 3 tests. On base it exits 1 with `No tests found for given includes`.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0 and every test of `StreamFileStagerForceTest` passes.

## PR summary
### What
`StreamFileStager` forces each staged file to the storage device. The force runs after the producer output closes and before the verification read.

### Why / Intent
Finding 5 of the deep review of 2026-12-12 (`plans/capture-2.md` section 4.5). Without a force, a power cut after the photo row commits can leave a cut file.

### How / Behaviour
`stageWith` has a new seam `force: (File) -> Unit`. The default opens the file for writing and calls `FileChannel.force(true)`. A force failure takes the existing catch path, which deletes the temporary file and throws the failure.

### System impact
`:core` media staging only. Callers `VerifiedAssetWorkflow` and `ImportMediaStaging` get the force with no change. Naming, digest, size and order of the staged file do not change.

### Security
No secrets, no new input and no new permissions.

### Tests and review
New `StreamFileStagerForceTest` with 3 tests. On base logic with a force stub, 2 tests fail. Three mutants each fail a named test.

### Risk
Each staged file now costs one device flush. A force of the destination directory is not in this card (wave 4), so a power cut can still lose the published path.

### Ownership
The aidlc loop owns this card.

### Docs
None. The KDoc of `StreamFileStager` states the force.

## Attempt evidence

Attempts 1 and 2, base e455bd81. RED commit 3214ff6a (test only), GREEN commit ba068dde. Attempt 2 repairs this evidence only.

| Item | Proof | Result |
|---|---|---|
| A1 | `StreamFileStagerForceTest`: `the force runs once after the output closes and before the verification read with every byte in the file` | pass |
| A2 | `StreamFileStagerForceTest`: `a force failure removes the temporary file and is thrown` | pass |
| A3 | `StreamFileStagerForceTest`: `the default force keeps the size and the digest of the staged bytes` | pass |
| A4 | `StreamFileStager.kt` diff: `forceContent` opens the file with `StandardOpenOption.WRITE` and calls `force(true)` | reviewer check |
| A5 | DoD on base e455bd81 with no test file | exit 1, `No tests found for given includes: [nz.myinspection.core.media.StreamFileStagerForceTest](--tests filter)` |

DoD on ba068dde: exit 0, 3 tests, 0 failures, 0 skipped.

Compile RED on 3214ff6a (test only): the DoD exits 1 at test compilation, `No parameter with name 'force' found.`

Behavioural RED (repair of R3 decision 1, F1): the tests of 3214ff6a ran against the base `StreamFileStager.kt` of e455bd81 with one added line.
That line is the parameter `@Suppress("UNUSED_PARAMETER") force: (File) -> Unit = {}`, which `stageWith` never calls.
The DoD exits 1 with 3 tests, 2 failures, 0 skipped, both assertion failures:

| Test | Assertion failure |
|---|---|
| A1 test | `expected [[close, force, verify-open]] but found [[close, verify-open]]` |
| A2 test | `Expected an exception of class java.io.IOException to be thrown, but was completed successfully` |

The A3 test passes on the stub, as requirement R3 expects: base returns the same size and digest.
The stub was not committed. The file was restored to ba068dde before the final DoD.
The repair changes only this card text. It adds no input form and no failure path to the code.

Mutants (hygiene), each run through the DoD on ba068dde and reverted:

| Mutant | DoD exit | Failed tests |
|---|---|---|
| skip the force call | 1 | A1 test; A2 test |
| run the force after the verification read | 1 | A1 test |
| catch and drop the force failure | 1 | A2 test |

The card names a fourth mutant, an empty default force. It fails no test; A4 covers it by review.

Guard sweep: the change adds no condition or guard. It adds one call in the existing try block and one default seam.
