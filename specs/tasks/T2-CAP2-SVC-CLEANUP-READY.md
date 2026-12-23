---
id: T2-CAP2-SVC-CLEANUP-READY
title: CompositionResult.Ready holds the photo cleanup of its assembly for the cleanup worker, and AppServices does not hold it
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-CLEANUP]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - specs/tasks/T2-CAP2-SVC-CLEANUP-READY.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN AppComposition.compose returns Ready, Ready shall hold photoCleanup() of the assembly that it composed.
  - R2. AppServices shall hold no PhotoCleanup, because a run takes the media root.
  - R3. Building the photo cleanup in AppComposition.compose shall call no database; the template bootstrap of compose keeps its reads and writes.
forbid:
  - A change to a frozen path, or a change of the worker, of PhotoCleanup or of the service groups of AppServices
non_goals:
  - "The worker that runs the cleanup (T2-CAP2-SVC-CLEANUP-DB)"
  - "The draft step of the cleanup (T2-CAP2-SVC-DRAFT-CLEANUP)"
acceptance:
  - "A1 [R1][R3] AppCompositionTest - with no template asset and a driver that throws DatabaseCalled, a type of the test, on any call, compose returns Ready, and a run of ready.photoCleanup throws DatabaseCalled (dod)."
  - "A2 [R2] AppCompositionTest - no method of AppServices returns a PhotoCleanup, and the surface walk sees no database, driver, context, asset manager, file or path on Ready or AppServices (dod)."
  - "A3 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without Ready.photoCleanup the compile fails. With a cleanup on AppServices that runs nothing, and Ready reading it there, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppCompositionTest"
dod_exit: 0
dod_assert: AppCompositionTest passes - Ready holds a photo cleanup that runs on the database of the composition, AppServices returns none, building the cleanup calls no database, and the surface walk has no finding.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - Ready holds a photo cleanup that does not reach the database and throws IllegalStateException (A1); the same with a plain AssertionError (A1); AppServices also holds the photo cleanup (A2)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CLEANUP-READY

## Deliverable
`CompositionResult.Ready` holds `photoCleanup()` of its assembly for the cleanup worker (issue #703, fix 5, second part).
New: `Ready.photoCleanup` in `AppComposition.kt`; two checks in `AppCompositionTest`.

## Why
Issue #703, fix 5: the worker runs the draft step on the one `DraftDiscard` of the process, which the composition holds.
T2-CAP2-SVC-PHOTO-CLEANUP builds the use case on the assembly. This card puts it where the worker can reach it.
A run takes the media root. `specs/android-module-boundaries.md` gives screens no file or path, so `AppServices` does not hold it.

## Design notes
- `photoCleanup` is an internal member of `Ready`, so only `:app` code reaches it. T2-CAP2-SVC-CLEANUP-DB makes the worker read it there.
- The test composes on a database whose driver throws `DatabaseCalled` on any call. Only that driver throws this private type of the test. So the run of the cleanup must reach the database of the composition; a cleanup that fails in another way, also with a plain `AssertionError`, fails A1.
- The test gives `compose` no template asset, so the template bootstrap calls no database there. In the app the bootstrap reads and can write template rows. This card does not change that.
- A second check lists the methods of `AppServices` whose return type is `PhotoCleanup` and expects none. The surface walk already bans database, driver, context, asset manager, file and path types.
- Split from T2-CAP2-SVC-CLEANUP-DB after Codex round 3: with these checks that card measured 125 lines.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-PHOTO-CLEANUP changes 16 lines: `AppComposition.kt` 3 added and 2 deleted, `AppCompositionTest.kt` 9 and 2.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `AppCompositionTest` passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223044934-695495), on base 04b0f735. Each step is one run of the `dod_command`. Every step except RED 1 adds `--rerun`, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A3) at 2eddc889: the new tests without `Ready.photoCleanup` | DoD exit 1 in 57 s, the test compile fails at `composeReady().photoCleanup`: `Unresolved reference` |
| RED 2 (A3) at eeb5a501: `AppServices` holds a photo cleanup that runs nothing, and `Ready` reads it there | DoD exit 1 in 78 s, 5 tests, 2 failed on their assertions: A1 got the `IllegalStateException` of the stub instead of `DatabaseCalled`, and A2 found the getter of `AppServices` |
| GREEN at 2cc3f103 | DoD exit 0 in 51 s, 5 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | AppCompositionTest `compose calls no database for the photo cleanup, and a run of it reaches the database of the composition` | pass |
| A2 | AppCompositionTest `no method of AppServices returns a PhotoCleanup`, and the surface walk `AppServices and the composition result expose no database, driver, context, asset manager, file or path` | pass |
| A3 | The rows RED 1 and RED 2 | exit 1 each time |
| Size | 17 added and 4 deleted lines outside this card file, of 120 | pass |

`compose` receives a driver that throws `DatabaseCalled` on any call, so a database call in `compose` fails A1 before the run of the cleanup.
The media root of the A1 run does not exist, so the run finds no file and its first database call is the query of the soft-deleted photos.

Mutants on 2cc3f103, each alone with `--rerun`, then the file restored and compared with the commit. The unchanged file passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 `Ready` holds a cleanup that throws `IllegalStateException` and calls no database | A1 |
| M2 `Ready` holds a cleanup that throws a plain `AssertionError` and calls no database | A1 |
| M3 `AppServices` also holds the photo cleanup | A2 |
| M4 `compose` reads the photo table while it builds the cleanup | A1, and the test `compose builds Drafts, History and PhotoRun without SQL, and the process keeps one Ready composition` |

M4 is an addition of this run. The change adds no guard, so there is no guard to sweep.
