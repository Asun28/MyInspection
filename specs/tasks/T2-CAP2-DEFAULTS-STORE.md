---
id: T2-CAP2-DEFAULTS-STORE
title: CaptureDefaults types the seven settings of the Defaults registry with their first values and a strict stored form
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-SCHEMA-V7, T2-CAP2-COMPARE-EARLIER, T2-CAP2-POLICY-STORE, T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/defaults/CaptureDefaults.kt
  - android/core/src/test/kotlin/nz/myinspection/core/defaults/CaptureDefaultsTest.kt
  - specs/tasks/T2-CAP2-DEFAULTS-STORE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. CaptureDefaults shall hold the seven settings of the Defaults registry with the first values ROUTINE, EVERY_RATED_ITEM, on, off, SIDE_BY_SIDE, ASK_EACH_TIME and PDF.
  - R2. CaptureDefaultsCodec shall encode each setting as one string under a fixed key, and decode it back to the same value.
  - R3. WHEN a key was never stored, decode shall use the first value of that setting.
  - R4. IF the store read throws, a key is unknown, or a value is not one of its choices, THEN readCaptureDefaults shall return Failed and no first values.
forbid:
  - A change to a frozen path, or a dependency of :core on Android
non_goals:
  - "The SharedPreferences adapter, single-flight writes and the page (wave 2b, :app)"
  - "A migration of stored values; no value is stored before wave 2b"
acceptance:
  - "A1 [R1][R3] CaptureDefaultsTest - an empty store reads the seven first values (dod)."
  - "A2 [R2][R3] CaptureDefaultsTest - seven changed values round-trip, and one stored key with the rest absent reads that value and six first values (dod)."
  - "A3 [R4] CaptureDefaultsTest - a throwing store, the type MOVE_OUT, the boolean yes, the format DOCX and the key photo_for each read Failed (dod)."
  - "A4 RED first - with the new test on base, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.defaults.CaptureDefaultsTest"
dod_exit: 0
dod_assert: CaptureDefaultsTest passes - an empty store reads the seven first values, every setting round-trips through its stored string, and a store failure, an unknown key or an unknown value reads Failed.
review_gate: codex {verdict:pass}
budget: 133
hygiene: R4 mutants, each must fail a named test - the photo policy starts on ADVERSE_ONLY (A1); a lenient boolean (A3); an unknown key is ignored (A3); an unknown type is accepted (A3); the layout is not stored (A2)
doc_sync: None after merge.
---

# T2-CAP2-DEFAULTS-STORE

## Deliverable
`CaptureDefaults` types the seven settings of the Defaults registry with their first values and a strict stored form.
New: `CompareLayout`, `DefaultDeliveryMethod`, `DefaultReportFormat`, `CaptureDefaults`, `DefaultsRead`, `CaptureDefaultsCodec` and `readCaptureDefaults` in the new package `core/defaults/`, and `CaptureDefaultsTest`.

## Why
`context/DESIGN.md` (Defaults registry): seven settings in five groups, each with its choices and first value. A setting never stored uses its first value. A read failure shows `Try again` and neither shows nor writes first values.
The page contract names "a typed defaults store with the seven settings and their first values".

## Design notes
- `:core` holds the types and the codec. `:app` keeps the strings in its preferences in wave 2b, as `PhotoQualityPreferenceStore` does for the photo quality.
- `Ask each time` is `ASK_EACH_TIME` and suggests no method. `NoticeDeliveryMethod` stays unchanged.
- No report format enum exists in `:core`, so `DefaultReportFormat` holds `PDF` and `HTML`.
- Decoding is strict: `toBooleanStrict`, `valueOf`, a closed key set and a closed type list. Any error is `Failed`.

## Size estimate
A prototype on the stack of the 12 earlier wave 3 cards changes 107 lines: 69 in `CaptureDefaults.kt`, 38 in `CaptureDefaultsTest.kt`.
The budget of 133 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `CaptureDefaultsTest` passes.
