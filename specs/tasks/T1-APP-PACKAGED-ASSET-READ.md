---
id: T1-APP-PACKAGED-ASSET-READ
title: The core reads the whitelisted template and phrase assets through a narrow source port and names any missing, invalid or wrong-version asset
status: merged
depends_on: []
parallelizable_with: [T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PackagedAssets.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PackagedAssetReaderTest.kt
  - specs/tasks/T1-APP-PACKAGED-ASSET-READ.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. The reader shall open assets only through a TemplateAssetSource by plain file name, and only the names routine-v1.json, routine-v2.json and phrases-v1.json.
  - R2. WHEN every asset opens and parses, the reader shall return the two LoadedTemplate values from TemplateLoader and the LoadedPhraseLibrary from PhraseLoader.
  - R3. IF an asset is absent, fails its loader, or declares a type or version other than its file name states, THEN the reader shall return a failure that names the asset and the problem (MISSING, INVALID or WRONG_VERSION).
forbid:
  - Any change under core/template, core/phrase or core/db; a second parser or validator for templates or phrases
  - Reading data/templates through a file path or user.dir; the tests read the classpath resources that android/core/build.gradle.kts already registers
  - A database read or write in the reader
non_goals:
  - Installing templates into the database (T1-APP-TEMPLATE-BOOTSTRAP)
  - The AssetManager adapter (T1-APP-COMPOSITION-ANDROID) and the APK packaging (T1-APP-TEMPLATE-ASSETS)
  - Ingoing, Exit and Annual templates (T6-TEMPLATES-REST extends the same list)
acceptance:
  - "A1 [R2] PackagedAssetReaderTest feeds the real bytes of the three classpath resources through a fake source and gets success - routine v1 with 83 items, routine v2 with 92 items, and 66 phrases (dod)."
  - "A2 [R3] A source without routine-v2.json returns MISSING for routine-v2.json; a source that serves routine-v1.json bytes as routine-v2.json returns WRONG_VERSION for routine-v2.json; truncated JSON returns INVALID; phrase bytes with version 2 return WRONG_VERSION for phrases-v1.json (dod)."
  - "A3 [R1] The fake source records each requested name; a successful read requests exactly the three whitelisted names, and the whitelist is one internal list that T6-TEMPLATES-REST can extend (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches PackagedAssetReaderTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PackagedAssetReaderTest"
dod_exit: 0
dod_assert: PackagedAssetReaderTest passes - the real resource bytes read as 83, 92 and 66 entries, and a missing, wrong-version or invalid asset is named with its problem. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - drop the version check; map a loader exception to MISSING; request a name outside the whitelist
doc_sync: TASK-BOARD row
---

# T1-APP-PACKAGED-ASSET-READ

## Deliverable
In `nz.myinspection.core.application`: `fun interface TemplateAssetSource { fun open(name: String): InputStream? }`,
the internal whitelist with the expected type and version of each name, an `AssetProblem` enum, and an internal
reader that returns either the loaded assets or a failure (asset name, problem).

## Why
Seventh of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old R3 and
A3 say a missing or wrong-version asset blocks the use cases that need it. This card detects those cases;
T1-APP-TEMPLATE-BOOTSTRAP turns them into a blocked catalog.

## Design notes
- The core tests already read `routine-v1.json`, `routine-v2.json` and `phrases-v1.json` from the test classpath
  (`android/core/build.gradle.kts` registers `data/templates` as test resources), so Gradle tracks them as inputs.
- Close each stream after use; `TemplateLoader.load` and `PhraseLoader.load` do not close their input.
- New comments and messages are in English.

## Size estimate
Main: port 4 lines, whitelist 8, problem enum and result types about 15, reader about 30, so about 57. Tests: 3
tests at about 15 lines plus about 20 lines for the fake source and resource loading, about 65. Attempt evidence
(RED and three mutants) about 10. Total about 132; budget 150. The card text is registered on base before the run,
so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PackagedAssetReaderTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New asset read in `:core` `nz.myinspection.core.application`: the `TemplateAssetSource` port, the `AssetProblem` enum and an internal reader. The reader opens only the whitelisted names `routine-v1.json`, `routine-v2.json` and `phrases-v1.json`.
### Why / Intent
A missing or wrong-version asset must block the use cases that need it. This is card 7 of 11 from `T1-APP-BOUNDARY-ASSEMBLY`. This card detects the problem; T1-APP-TEMPLATE-BOOTSTRAP acts on it.
### How / Behaviour
The reader opens each whitelisted name through the source and closes each stream. It loads templates with `TemplateLoader` and phrases with `PhraseLoader`. It returns the first failure as the asset name and `MISSING`, `INVALID` or `WRONG_VERSION`. A type or version other than the file name states is `WRONG_VERSION`.
### System impact
No caller uses the reader yet. No file under `core/template`, `core/phrase` or `core/db` changes. The reader does not touch the database.
### Security
The reader opens no file path. It reads only the fixed names in one internal list.
### Tests and review
`PackagedAssetReaderTest` reads the real classpath bytes of the three assets through a fake source, in three tests. Seven hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The files are new and nothing calls them yet.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-PACKAGED-ASSET-READ.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `the real packaged bytes load as routine v1, routine v2 and the phrase library`: ROUTINE v1 83 items, ROUTINE v2 92 items, 66 phrases | pass |
| A2 | `a missing, invalid or wrong-version asset is named with its problem`: no routine-v2.json gives MISSING; routine-v1 bytes as routine-v2.json give WRONG_VERSION; half of routine-v1 and a 0xFF byte give INVALID; phrases with version 2 give WRONG_VERSION; routine-v2 with type INGOING gives WRONG_VERSION | pass |
| A3 | `a successful read requests exactly the three whitelisted names`: the requested names equal the literal list and `PACKAGED_ASSETS`, and each stream is closed | pass |
| A4 | RED on base 996cba74: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.PackagedAssetReaderTest](--tests filter)`. Test commit 58c1fb1f with a stub reader that returns `Failed("", MISSING)`: DoD exit 1, `3 tests completed, 3 failed` | pass |
| Guards | Each mutant ran alone under the DoD and failed one named test. Version check dropped, and type check dropped: A2 test, `expected Failed(routine-v2.json, WRONG_VERSION)` but found `Loaded`. Loader exception mapped to MISSING: A2 test, `found Failed(routine-v1.json, MISSING)`. A name outside the whitelist requested: A3 test, `found [extra.json, ...]`. Absent asset read as an empty stream: A2 test, `found Failed(routine-v2.json, INVALID)`. IOException catch dropped: A2 test, `MalformedInputException`. Stream not closed: A3 test, `found []`. Equivalent: `checkNotNull(phrases)`; the whitelist always holds the phrase library, so no input reaches it | pass |
