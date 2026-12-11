---
id: T1-APP-TEMPLATE-ASSETS
title: The debug APK packages the whitelisted data/templates files as assets, and verifyPackagedTemplateAssets checks their bytes
status: merged
depends_on: [T0-APP-TEST-SOURCE-INPUTS]
parallelizable_with: []
allow_paths:
  - android/app/build.gradle.kts
  - data/templates/README.md
  - specs/tasks/T1-APP-TEMPLATE-ASSETS.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. WHEN `:app:assembleDebug` builds the debug APK, the build shall package each whitelisted file of data/templates under assets/templates/ with bytes equal to its source file.
  - R2. IF the debug APK lacks a whitelisted template asset, holds an unlisted file under assets/templates/, or holds an asset whose SHA-256 differs from its data/templates source, THEN `:app:verifyPackagedTemplateAssets` shall fail and name that asset.
forbid:
  - A second maintained copy of any template or phrase JSON anywhere in the repository, including android/app/src
  - Any change to data/templates/*.json, to the backup manifest check, or to the test-input declarations of T0-APP-TEST-SOURCE-INPUTS
  - A new Gradle plugin, a new dependency, Robolectric or an instrumented test
non_goals:
  - Loading the assets at run time (T1-APP-PACKAGED-ASSET-READ, T1-APP-TEMPLATE-BOOTSTRAP, T1-APP-COMPOSITION-ANDROID) and the device check of AssetManager (T1-APP-ASSET-DEVICE-PROBE)
  - Ingoing, Exit and Annual templates (T6-TEMPLATES-REST adds them to the same whitelist)
  - Verifying the release APK
acceptance:
  - "A1 [R1] `:app:verifyPackagedTemplateAssets` opens the APK that `:app:assembleDebug` built, requires the entries under assets/templates/ to be exactly routine-v1.json, routine-v2.json and phrases-v1.json, and requires the SHA-256 of each entry to equal the SHA-256 of the same file in data/templates (dod arm 1). Old A3, APK clause."
  - "A2 [R2] Three mutants each make `:app:verifyPackagedTemplateAssets` exit non-zero with a message that names the asset - one whitelisted name left out of the sync input only, one extra file synced into assets/templates/, and one byte changed in the synced copy of routine-v2.json. Each runs in a scratch copy, never committed; the command, exit code and message of each are in Attempt evidence."
  - "A3 [R1] One literal whitelist in android/app/build.gradle.kts feeds both the sync task and the verify task; the sync task declares exactly the whitelisted files as inputs, and `git ls-files android/app/src` lists no JSON file under a templates/ directory (reviewer-verified against the diff)."
  - "A4 data/templates/README.md names T1-APP-TEMPLATE-ASSETS and T1-APP-TEMPLATE-BOOTSTRAP in place of T1-APP-BOUNDARY-ASSEMBLY as owners of APK packaging and install (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 because the task verifyPackagedTemplateAssets does not exist; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug :app:verifyPackagedTemplateAssets
dod_exit: 0
dod_assert: the debug APK builds and verifyPackagedTemplateAssets finds exactly the three whitelisted assets under assets/templates/ with the SHA-256 of their data/templates sources. On base it exits 1 because the task does not exist. The command is one cmd /c call, so it behaves the same under the scaffold pwsh runner and under the platform shell that shipPath github uses.
review_gate: codex {verdict:pass}
budget: 110
hygiene: the three A2 mutants, each run in a scratch copy and each recorded with command, exit code and message; plus one deletion mutant that removes the addGeneratedSourceDirectory registration, which must make verify fail on the missing entries
doc_sync: TASK-BOARD row of the old card and the eleven new cards; the specs/android-module-boundaries.md table row names the old card and is updated in the R5 docs PR
---

# T1-APP-TEMPLATE-ASSETS

## Deliverable
`:app:assembleDebug` copies a fixed whitelist of `data/templates` files into a generated assets directory under
`templates/`. `:app:verifyPackagedTemplateAssets` unpacks the built debug APK and checks the entry set and the
SHA-256 of each entry against the source file. The task name is fixed: `T6-TEMPLATES-REST` runs it in its DoD.

## Why
First of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` (estimated 700-1000 changed lines) on 2026-12-09, each at
most 150 changed lines. `:core` registers `data/templates` only as test resources, so no current build puts a
template into the APK.

## Design notes
- Register the sync task output with `variant.sources.assets?.addGeneratedSourceDirectory(...)`. Inputs are the
  whitelisted files only, so an edit to `data/templates/README.md` does not rerun it.
- The verify task reads the APK through `variant.artifacts.get(SingleArtifact.APK)` and the built-artifacts loader.
  It is registered for the debug variant only.
- The core list of packaged names (T1-APP-PACKAGED-ASSET-READ) must name the same files. T1-APP-ASSET-DEVICE-PROBE
  proves both lists agree on the phone.
- Order: after `T0-APP-TEST-SOURCE-INPUTS`, which edits the same file.
- New comments and messages are in English.

## Split bookkeeping
The registration commit of the eleven cards marked `T1-APP-BOUNDARY-ASSEMBLY` as superseded by
`T1-APP-ASSET-DEVICE-PROBE` and moved the four downstream depends_on entries. This card changes only the README line.

## Size estimate
Sketch of the Gradle change: 51 lines (whitelist, sync task class, generated-source registration, verify task).
With comments about 60. README about 6 lines. Attempt evidence about 15 (RED and four mutants). Total about 81; budget 110. The card text is registered on base
before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug :app:verifyPackagedTemplateAssets
```
- Expected exit code: 0
- Assertion: see dod_assert.

## Attempt evidence
Worktree D:\wt\MyInspection\T1-APP-TEMPLATE-ASSETS, base e2ec125f, code commit fb9903de, 2026-12-09.
Every run is the DoD command with JAVA_HOME C:\Android\jdk-17. Each mutant ran in a scratch copy made by `git archive`.
The scratch copy is outside the repository, and no mutant was committed. Messages are cut after `do not match the whitelist:`.

| Item | Proof | Result |
| --- | --- | --- |
| A5 | the DoD on base e2ec125f | exit 1: `Cannot locate tasks that match ':app:verifyPackagedTemplateAssets' as task 'verifyPackagedTemplateAssets' not found in project ':app'.` |
| A1 | the DoD on fb9903de | exit 0; `unzip -l app-debug.apk` lists exactly phrases-v1.json, routine-v1.json and routine-v2.json under assets/templates/ |
| A2 | mutant 1: the sync input leaves out phrases-v1.json | exit 1: `[missing assets/templates/phrases-v1.json]` |
| A2 | mutant 2: the sync task also writes extra-v1.json | exit 1: `[unlisted assets/templates/extra-v1.json]` |
| A2 | mutant 3: the sync task changes byte 10 of its routine-v2.json copy | exit 1: `[SHA-256 differs from data/templates: assets/templates/routine-v2.json]` |
| A3 | `packagedTemplateNames` feeds `templateSourceFiles`, which both tasks take; `git ls-files android/app/src` piped to a templates/*.json filter | one list; 0 lines |
| A4 | the data/templates/README.md diff | names T1-APP-TEMPLATE-ASSETS and T1-APP-TEMPLATE-BOOTSTRAP; T1-APP-BOUNDARY-ASSEMBLY removed |

Guard sweep. The change adds these guards.
| Guard, loosened form | Check that failed |
| --- | --- |
| `addGeneratedSourceDirectory` line deleted (hygiene mutant) | DoD exit 1: `[missing assets/templates/routine-v1.json, missing assets/templates/routine-v2.json, missing assets/templates/phrases-v1.json]` |
| missing-entry check | mutant 1 above |
| unlisted-entry check | mutant 2 above |
| SHA-256 check | mutant 3 above |
| `variant.name == "debug"` changed to `true` | DoD exit 1: `Cannot add task 'verifyPackagedTemplateAssets' as a task with that name already exists.` |
| `!it.isDirectory` removed | equivalent: the built APK holds no directory entries (`unzip -l` lists 0), so no input tells the two forms apart |
| `actual[name] != null` removed from the hash filter | equivalent for the exit code: a missing entry already fails; only a second message line differs |

## PR summary
### What
The app build now copies three template files from data/templates into the APK under assets/templates/. A new Gradle task checks the debug APK.

### Why / Intent
No build put a template into the APK, so the app could not load one at run time. This is the first of eleven cards split from T1-APP-BOUNDARY-ASSEMBLY.

### How / Behaviour
One literal whitelist in `android/app/build.gradle.kts` names routine-v1.json, routine-v2.json and phrases-v1.json. A sync task for each variant copies these files into a generated assets directory. `:app:verifyPackagedTemplateAssets` opens the debug APK and fails, naming the asset, on a missing, unlisted or changed entry.

### System impact
Every variant packages the three files, about 57 KB of JSON. Only the debug APK is checked. No code reads the assets yet. The repository keeps one copy of each template.

### Security
No security impact. The change adds no dependency, plugin, permission or network access.

### Tests and review
The DoD builds the debug APK and runs the verify task. Three recorded mutants and one deletion mutant each make it fail with the asset name. R3 reviews the candidate.

### Risk
Low. A new template file reaches the APK only after it is added to the whitelist. T1-APP-PACKAGED-ASSET-READ must name the same files.

### Ownership
Card T1-APP-TEMPLATE-ASSETS, run through the aidlc loop.

### Docs
data/templates/README.md names the new owners of APK packaging and install in place of T1-APP-BOUNDARY-ASSEMBLY.
