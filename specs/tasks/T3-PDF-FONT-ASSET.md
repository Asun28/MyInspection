---
id: T3-PDF-FONT-ASSET
title: The CJK fallback font and its NOTICE move once from the debug asset set to the main asset set, so every APK packages them, and LICENSE-POLICY registers the font
status: merged
depends_on: [T1-SPIKE-PLATFORM]
parallelizable_with: [T3-PDF-TEXT-LINE-BOX, T3-PDF-TEXT-LINE-BREAK, T3-PDF-METRICS-MEASURER]
allow_paths:
  - android/app/src/debug/assets/fonts/DroidSansFallback.ttf
  - android/app/src/debug/assets/fonts/NOTICE
  - android/app/src/main/assets/fonts/DroidSansFallback.ttf
  - android/app/src/main/assets/fonts/NOTICE
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfFontAssetTest.kt
  - android/app/build.gradle.kts
  - docs/LICENSE-POLICY.md
  - docs/spike/PLATFORM-SPIKE.md
  - specs/tasks/T3-PDF-FONT-ASSET.md
sweep: "git grep -n -e DroidSansFallback -e assets/fonts -- android docs scripts .github on master 865af669 (2026-12-13). PdfStressProbe.kt:54 loads the asset path fonts/DroidSansFallback.ttf, which the move keeps. SkeletonPdf.kt:18 and ADR-0003 name the font only. PLATFORM-SPIKE.md:111 names the debug path and is updated. LICENSE-POLICY has no font row and gains one. Rerun on master 47731434 (2026-12-14): the same hits."
plan_ref: plans/pdf-android-text-measurer.md
requirements:
  - R1. The app shall hold DroidSansFallback.ttf and its NOTICE only in src/main/assets/fonts/, with the SHA-256 values that LICENSE-POLICY registers, and no other source set of the app shall hold a fonts asset.
  - R2. WHEN the debug APK or the release APK is built, the APK shall contain assets/fonts/DroidSansFallback.ttf and assets/fonts/NOTICE with the registered SHA-256 values.
  - R3. The section 4 table of docs/LICENSE-POLICY.md shall register the packaged font with its licence, source, Git blob and both SHA-256 values, and shall state that it adds no Gradle or runtime dependency.
forbid:
  - A change to the bytes of the font or the NOTICE, or a second copy of either
  - A new Gradle, runtime or test dependency
non_goals:
  - Loading the font, Paint, Typeface or any text measurement (T3-PDF-ANDROID-FONT-METRICS)
  - Glyph, CJK coverage or clipping evidence from a device (T3-PDF-DEVICE-ACCEPTANCE)
  - An in-app licence screen, or a change to docs/THIRD-PARTY-NOTICES.md (owner answer to Q4 of the plan, 2026-12-14, session 462b5ede-134c-4cb5-9979-2899f1eac675 - the bundled NOTICE plus the LICENSE-POLICY row are enough; an in-app licence page is a separate product decision)
acceptance:
  - "A1 [R1] PdfFontAssetTest - the main asset set holds the font with SHA-256 21b96a0377f067833a93af3082eb28d4ffab7a8cd46bfd513286f1d64b7b0949 and the NOTICE with SHA-256 92d336191c9ec51cc39f0b2fc44e5153f685c661c3d1e44e088fad4e68358ab2, and no other source set holds a fonts asset (dod)."
  - "A2 [R1] Each file moves in one rename with no content change: git diff --numstat with rename detection shows the font as a binary rename and the NOTICE as 0 added, 0 deleted (reviewer-verified against the diff)."
  - "A3 [R2] After assembleDebug and assembleRelease, each APK named by its output-metadata.json holds assets/fonts/DroidSansFallback.ttf and assets/fonts/NOTICE with the A1 SHA-256 values; the command of Design notes and its output are in Attempt evidence."
  - "A4 [R3] The new LICENSE-POLICY row states (a) Apache-2.0, (b) the source AOSP android-15.0.0_r3 data/fonts/, (c) Git blob 1099b177c881c96bf298989dcdca5fda7841133d, (d) the font SHA-256 of A1, (e) the NOTICE SHA-256 of A1, and (f) no Gradle or runtime dependency (reviewer-verified against the diff)."
  - "A5 RED first - with PdfFontAssetTest and its Gradle input added on base, where both files are still in src/debug/assets/fonts/, the DoD exits 1 because both tests fail on assertions; the exit code and the failing assertions are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfFontAssetTest"
dod_exit: 0
dod_assert: PdfFontAssetTest passes - the main asset set holds the font and the NOTICE with the registered SHA-256 values, and no other source set of the app holds a fonts asset. On base, with the files still in the debug asset set, both tests fail on assertions.
review_gate: codex {verdict:pass}
budget: 55
hygiene: R4 mutants, each applied separately after a successful unmodified dod_command run. M1 copies the font back to src/debug/assets/fonts/ and must fail the other-source-set test. M2 changes one byte of the main NOTICE and must fail the SHA-256 test. M3 deletes the main NOTICE and must fail the SHA-256 test. Run the exact dod_command for each mutant, without forced reruns, cleaning, disabling caches or deleting cache entries. Each run must exit 1 with the named assertion failure; record the command, exit code and assertion in Attempt evidence. Restore the original files and verify their hashes after each mutant; the unmodified dod_command must pass again.
doc_sync: TASK-BOARD row
---

# T3-PDF-FONT-ASSET

## Deliverable
Every APK packages the CJK fallback font: one `git mv` of `DroidSansFallback.ttf` and `NOTICE` from `android/app/src/debug/assets/fonts/` to `android/app/src/main/assets/fonts/`, a new `PdfFontAssetTest`, one LICENSE-POLICY row and one corrected path in `PLATFORM-SPIKE.md`.

## Why
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`).
T1-SPIKE-PLATFORM put the font in the debug asset set, so a release APK has no CJK font.
The PDF text measurer and the executor load it in every build type.

## Design notes
- A debug build packages main assets too, so `PdfStressProbe` still loads `fonts/DroidSansFallback.ttf` unchanged.
- No copy stays in debug. A debug copy would be a second source that overrides main in debug builds only.
- The test hashes the two main font assets and checks every other source set for duplicates. Declare `fileTree("src") { include("*/assets/fonts/**") }` in the existing `inputs.files(...)` list, retaining `PathSensitivity.RELATIVE`. This pattern tracks font files across existing and newly added source sets without declaring unrelated sources. Keep the list open for T3-PDF-ANDROID-FONT-METRICS to add its separate source-file input. (Amended 2026-12-14 under the owner delegation "any decission disscuss with codex and go", session 462b5ede, Codex decision AMEND: hygiene mutant M1 survived the plain DoD because Gradle served the test FROM-CACHE.)
- The test checks the source sets, not the APK. A3 checks both APKs once, with this command from the worktree root:

```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug :app:assembleRelease
pwsh -NoProfile -Command '$h=@{"assets/fonts/DroidSansFallback.ttf"="21B96A0377F067833A93AF3082EB28D4FFAB7A8CD46BFD513286F1D64B7B0949";"assets/fonts/NOTICE"="92D336191C9EC51CC39F0B2FC44E5153F685C661C3D1E44E088FAD4E68358AB2"}; Add-Type -AssemblyName System.IO.Compression.FileSystem; foreach($m in @("android/app/build/outputs/apk/debug/output-metadata.json","android/app/build/outputs/apk/release/output-metadata.json")){ $j=Get-Content -Raw $m|ConvertFrom-Json; $f=@($j.elements|ForEach-Object {$_.outputFile}|Where-Object {$_}); if($f.Count -ne 1){throw "expected one APK in $m"}; $a=Join-Path (Split-Path $m) $f[0]; $z=[IO.Compression.ZipFile]::OpenRead($a); try { foreach($n in $h.Keys){ $e=$z.GetEntry($n); if($null -eq $e){throw "missing $n in $a"}; $q=$e.Open(); try { $x=(-join ([Security.Cryptography.SHA256]::Create().ComputeHash($q)|ForEach-Object ToString x2)).ToUpperInvariant(); if($x -ne $h[$n]){throw "hash mismatch $n in $a"}; "$a $n $x" } finally {$q.Dispose()} } } finally {$z.Dispose()} }'
```

- The NOTICE has 189 lines. Git detects the exact rename, so the move counts 0 lines. Do not edit either file in this card.

## Size estimate
Measured sketch on master 865af669 (`git diff --numstat`, rename detection on): `PdfFontAssetTest.kt` 39 added, `build.gradle.kts` 1, `LICENSE-POLICY.md` 1, `PLATFORM-SPIKE.md` 1 added and 1 deleted, both renames 0.
Total 43; budget 55, at least 125% of the sketch.
Without rename detection the NOTICE alone counts 378 lines; the reviewer reads the rename, not 378 lines.
On the sketch the DoD exits 0 with 2 tests. On base with the test added, both tests fail on assertions.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfFontAssetTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## Attempt evidence
Candidate: the commit that holds this section. Its parent is 547c1636, a merge of master 9859d902 plus the amended fonts input. Commands ran from the worktree root. Logs are under `_local/lanes/T3-PDF-FONT-ASSET/` (v2-*).

| Check | Command | Exit | Assertion or output |
|---|---|---|---|
| A5 RED, first run (e102c2bd, old input `dir("src/main/assets/fonts")`) | dod_command | 1 | both tests failed on assertions (red.txt, red-results.xml) |
| A5 RED, amended input `fileTree("src") { include("*/assets/fonts/**") }`, both files moved back to `src/debug/assets/fonts/` | dod_command | 1 | `expected [[]] but found [[src/debug/assets/fonts/DroidSansFallback.ttf, src/debug/assets/fonts/NOTICE]]`; `missing ...\src\main\assets\fonts\DroidSansFallback.ttf` |
| DoD before mutants | dod_command | 0 | 2 tests pass |
| M1 font copied to `src/debug/assets/fonts/` | dod_command, no rerun, clean or cache change | 1 | other-source-set test: `expected [[]] but found [[src/debug/assets/fonts/DroidSansFallback.ttf]]` |
| M2 first byte of main NOTICE xor 1 | dod_command, plain | 1 | SHA-256 test: `expected [92d33619...58ab2] but found [4b00b2e4...68794]` |
| M3 main NOTICE deleted | dod_command, plain | 1 | SHA-256 test: `missing ...\src\main\assets\fonts\NOTICE` |
| Restore after each mutant and after RED | Get-FileHash, git status | - | ttf 21B96A03...0949, NOTICE 92D33619...8AB2, no debug fonts dir, clean status |
| DoD after mutants | dod_command | 0 | 2 tests pass |
| A3 | Design notes command (cwd set to the worktree for .NET) | 0 | app-debug.apk and app-release-unsigned.apk each hold assets/fonts/DroidSansFallback.ttf 21B96A0377F067833A93AF3082EB28D4FFAB7A8CD46BFD513286F1D64B7B0949 and assets/fonts/NOTICE 92D336191C9EC51CC39F0B2FC44E5153F685C661C3D1E44E088FAD4E68358AB2 |

Guard sweep: the test adds two guards. The hash equality loosened to "file exists" fails M2. The empty other-source-set list loosened to "main exists" fails M1. M3 fails the existence step of the hash test.
