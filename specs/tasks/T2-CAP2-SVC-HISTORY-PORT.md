---
id: T2-CAP2-SVC-HISTORY-PORT
title: AppServices holds History, whose photo port PhotoRuntimeStorage builds in the media package, so no class outside it references MediaFileStore
status: merged
depends_on: [T2-CAP2-SVC-HISTORY]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoRuntimeStorageTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - specs/tasks/T2-CAP2-SVC-HISTORY-PORT.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'AppComposition.compose(' 5ec6c51d -- android (2026-12-22): the internal compose has two callers outside its file, AppCompositionTest.kt:19 and the debug probe TemplateAssetProbeActivity.kt:44 and :61. Both gain the readable argument. No androidTest calls compose. git grep -n 'MediaFileStore' 5ec6c51d -- android/app/src/main shows only files of the media package, which MediaSurfaceTest checks on the compiled classes."
requirements:
  - R1. PhotoRuntimeStorage.photoReadable shall report a rel path readable when MediaFileStore.photoAssetExists finds its asset file under the media root of that storage, and unreadable otherwise.
  - R2. AppComposition.compose(context) shall build History with the photoReadable of PhotoRuntimeStorage.from(context), and AppServices shall hold that History.
  - R3. No compiled main class outside the media package shall reference MediaFileStore, as T2-MEDIA-STORE-SURFACE requires.
  - R4. AppServices and CompositionResult shall name no database, driver, context, asset manager, file or path type.
forbid:
  - A change to a frozen path, or a change of MediaFileStore
non_goals:
  - "The history reads of :core (T2-CAP2-SVC-HISTORY)"
  - "The compare screen and the Past inspections list (issue #706, screen fixes 5 and 6)"
acceptance:
  - "A1 [R1] PhotoRuntimeStorageTest - under a real temporary media root, a written asset reads true, a missing asset reads false, and the written rel path under another root reads false (dod)."
  - "A2 [R2][R4] AppCompositionTest - compose reaches History; the surface walk reaches History with no banned type; the Maintenance test asks the port nothing (dod)."
  - "A3 [R2] AppComposition.compose(context) passes PhotoRuntimeStorage.from(app).photoReadable(), and the debug probe passes readable = { false } because it reads no history (reviewer-verified against the diff)."
  - "A4 [R3] MediaSurfaceTest passes unchanged in the same Gradle run (dod)."
  - "A5 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without photoReadable and AppServices.history the compile fails. With the composition building the port on MediaFileStore itself, as the first prototype did, and photoReadable answering false, A1 and A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --tests "nz.myinspection.app.media.MediaSurfaceTest" --tests "nz.myinspection.app.media.PhotoRuntimeStorageTest"
dod_exit: 0
dod_assert: PhotoRuntimeStorageTest passes on a real temporary directory - the port reads the asset files of its own root only. AppCompositionTest reaches History through compose with no banned type, and MediaSurfaceTest passes unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - photoReadable reads under the parent of the media root (A1); the composition builds the port on MediaFileStore itself (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-HISTORY-PORT

## Deliverable
`AppServices.history` gives the screens the reads of T2-CAP2-SVC-HISTORY, with a photo port of the media package (issue #703, fix 2, second part).
New: `PhotoRuntimeStorage.photoReadable()` and `PhotoRuntimeStorageTest`; `AppServices.history`; the `readable` argument of the internal `compose`.

## Why
Issue #703: `AppServices` holds no history group.
T2-MEDIA-STORE-SURFACE R3: only the media package references `MediaFileStore`. The first prototype built the port in `AppComposition`, and `MediaSurfaceTest` rejects that class.

## Design notes
- `PhotoRuntimeStorage` is the one runtime point of the media root, so it builds the port. `AppComposition` sees only `PhotoReadable`.
- The internal `compose(recovery, openDatabase, assets, readable)` takes the port, so the tests pass their own.
- The debug probe `TemplateAssetProbeActivity` calls the internal `compose` twice. It passes `readable = { false }`.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-HISTORY changes 42 lines: `PhotoRuntimeStorage.kt` 4, `PhotoRuntimeStorageTest.kt` 19, `AppComposition.kt` 8, `AppCompositionTest.kt` 7, `TemplateAssetProbeActivity.kt` 4.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.
