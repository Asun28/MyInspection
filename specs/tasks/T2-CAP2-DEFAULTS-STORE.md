---
id: T2-CAP2-DEFAULTS-STORE
title: CaptureDefaults types the seven settings of the Defaults registry with their first values and a strict stored form
status: todo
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

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied; the card uses none of them:
- RED, test only: exit 1 in 22 s, `Unresolved reference 'DefaultsRead'`.
- GREEN: exit 0 in 27 s on the stack of the earlier cards.
- Control: the same DoD on the stack of all thirteen prototypes, exit 0 in 22 s. CaptureDefaultsTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| F1 | the photo policy starts on Issues only | CaptureDefaultsTest, `nothing stored reads the seven first values` |
| F2 | a lenient boolean | CaptureDefaultsTest, `a store failure, an unknown value and an unknown key read Failed` |
| F3 | an unknown key is ignored | CaptureDefaultsTest, `a store failure, an unknown value and an unknown key read Failed` |
| F4 | an unknown type is accepted | CaptureDefaultsTest, `a store failure, an unknown value and an unknown key read Failed` |
| F5 | the layout is not stored | CaptureDefaultsTest, `every setting round-trips through the stored strings` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Run of 2026-12-15 by the orch lane (session 462b5ede, goal g-20261215055245-6f84b8), on base e2486e43:
- Target check on e2486e43: both target files are still new, and `context/DESIGN.md` (Defaults registry) still names the seven settings and first values.
- The type check reuses `SUPPORTED_INSPECTION_TYPES` of `ComplianceConfig.kt` (`ROUTINE`, `INGOING`, `EXIT`, `ANNUAL`) in place of a new list.
- Every Gradle run used `:core:test --rerun`, and each report timestamp was checked to be from that run.

| Step | Result |
| --- | --- |
| RED (A4), the DoD in the card worktree on base e2486e43 with only the new test | exit 1 in 39 s: `CaptureDefaultsTest.kt:11:21 Unresolved reference 'CaptureDefaults'` |
| Behavioural RED, a throwaway clone at e2486e43 (`D:/k/mi-ds-red`) with the new test and a stub: the API exists, `encode` returns no strings and the read ignores the store | exit 1 in 87 s: 3 tests, 2 failed on assertions. Round-trip: `expected [Loaded(...inspectionType=ANNUAL...)] but found [Loaded(...ROUTINE...)]`. Failed: `expected [Failed] but found [Loaded(...)]` |
| GREEN DoD on the candidate | exit 0 in 56 s: CaptureDefaultsTest 3/3 |

Acceptance proof on the candidate:

| Item | Proof | Result |
| --- | --- | --- |
| A1 | CaptureDefaultsTest `nothing stored reads the seven first values` | pass |
| A2 | CaptureDefaultsTest `every setting round-trips through the stored strings and a key never stored reads its first value`: the seven fixed keys and strings, the round-trip of seven changed values and of each type and delivery method, and `start_with_compare` alone | pass |
| A3 | CaptureDefaultsTest `a store failure, an unknown value and an unknown key read Failed`: the throwing store, `MOVE_OUT`, `yes`, `DOCX`, `photo_for`, and `yes` under each of the seven keys | pass |
| A4 | the RED rows above | exit 1 |

Mutants and guard sweep on the candidate worktree, on the final test file. Each mutant changed one place alone and ran the DoD with `--rerun`. The file was restored and compared by SHA-256 after each.
"First" is `nothing stored reads the seven first values`; "round-trip" is `every setting round-trips ...`; "Failed" is `a store failure, an unknown value and an unknown key read Failed`.

| Mutant | Change | Failing test |
| --- | --- | --- |
| F1 | the photo policy starts on ADVERSE_ONLY | First |
| F2 | `rate_ok_on_photo` uses the lenient `toBoolean` | Failed: `yes` reads Loaded |
| F2b | `start_with_compare` uses the lenient `toBoolean` | Failed: `start_with_compare` `yes` reads Loaded |
| F3 | an unknown key is ignored | Failed: `photo_for` reads Loaded |
| F4 | an unknown type is accepted | Failed: `MOVE_OUT` reads Loaded |
| F4b | the type list holds only `ROUTINE` and `ANNUAL` | round-trip: `unknown inspection type: INGOING` |
| F5 | the layout is not stored | round-trip (the stored strings) and First |
| F6 | stored values do not override first values | round-trip and Failed |
| F7 | an unknown photo policy reads its first value | Failed: `photo_policy` `yes` reads Loaded |
| F8 | an unknown layout reads its first value | Failed: `compare_layout` `yes` reads Loaded |
| F9 | an unknown delivery method reads its first value | Failed: `delivery_method` `yes` reads Loaded |
| F10 | an unknown report format reads its first value | Failed: `DOCX` reads Loaded |
| F11 | the read catches only `IllegalArgumentException` | Failed: `java.io.IOException: disk` escapes |

## PR summary

### What
A typed model and a strict stored form for the seven defaults.

### Why / Intent
U7 of `plans/capture-2.md`: one Defaults page with seven settings and their read moments.

### How / Behaviour
Each setting is one string under a fixed key. A missing key reads its first value. A store error, an unknown key or an unknown value fails the whole read.

### System impact
No caller yet; wave 2b adds the preferences adapter and the page.

### Security
Not applicable: the stored strings come from the app's own preferences.

### Tests and review
`CaptureDefaultsTest` has 3 tests, with no database. Thirteen mutants each fail a named test, the five hygiene mutants among them.

### Risk
Low.

### Ownership
Card T2-CAP2-DEFAULTS-STORE, plan `plans/capture-2.md`.

### Docs
None.
