---
id: T2-CAP2-PHOTO-POLICY
title: computeMissingPhotos takes an item photo policy, and EVERY_RATED_ITEM reports each rated item that has no photo
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-RULINGS, T2-CAP2-STAGE-FORCE, T2-CAP2-REPORT-LIST]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/Completeness.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/ItemPhotoPolicyTest.kt
  - specs/tasks/T2-CAP2-PHOTO-POLICY.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHERE the policy is EVERY_RATED_ITEM, computeMissingPhotos shall report an item gap for each recorded item that has no item photo, a status other than NOT_APPLICABLE and a photo rule other than ROOM_PANORAMA.
  - R2. WHERE the policy is EVERY_RATED_ITEM, computeMissingPhotos shall report no item gap for an item that is not recorded, is NOT_APPLICABLE, has an item photo or has the photo rule ROOM_PANORAMA.
  - R3. WHERE the policy is ADVERSE_ONLY or the caller gives no policy, computeMissingPhotos shall report an item gap only for a recorded item with the photo rule ADVERSE_ONLY, an adverse status and no item photo.
  - R4. computeMissingPhotos shall report the same room panorama gaps under both policies.
forbid:
  - A change to the result of computeRoomProgress or computeMissingNotes
non_goals:
  - "Where an inspection stores its policy and how finalize reads it (wave 3 of plans/capture-2.md); until then every caller keeps ADVERSE_ONLY"
  - "A photo rule value in the template or the schema; the policy is an argument"
acceptance:
  - "A1 [R1] ItemPhotoPolicyTest - under EVERY_RATED_ITEM a GOOD item with the rule ADVERSE_ONLY, a GOOD item with no rule and a POOR item with the rule ADVERSE_ONLY, each without a photo, are reported in the order of the rooms and then of the item definitions (dod)."
  - "A2 [R2] Under EVERY_RATED_ITEM an item that is not recorded, a NOT_APPLICABLE item, a GOOD item with one photo and a GOOD item with the rule ROOM_PANORAMA are not reported (dod)."
  - "A3 [R1][R2] For the type ANNUAL under EVERY_RATED_ITEM a NO_ISSUE item without a photo is reported and a NOT_APPLICABLE item is not (dod)."
  - "A4 [R3] Under ADVERSE_ONLY, and with no policy argument, the rooms of A1 and A2 give one gap, the POOR item with the rule ADVERSE_ONLY; a POOR item with no rule and no photo is not reported (dod)."
  - "A5 [R4] A room with a ROOM_PANORAMA item and no room photo has a room gap under both policies, and has none under both with one room photo (dod)."
  - "A6 RED first - on base the DoD exits 1 because no test matches ItemPhotoPolicyTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.ItemPhotoPolicyTest"
dod_exit: 0
dod_assert: ItemPhotoPolicyTest passes - EVERY_RATED_ITEM reports each recorded item without a photo except NOT_APPLICABLE and ROOM_PANORAMA items, ADVERSE_ONLY and the default argument report only adverse ADVERSE_ONLY items, and the room panorama gaps are equal under both policies. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 140
hygiene: R4 mutants, each must fail a named test - drop the NOT_APPLICABLE exclusion (A2, A3); drop the ROOM_PANORAMA exclusion (A2); report an item that is not recorded (A2); make EVERY_RATED_ITEM the default argument (A4); skip the room rule under EVERY_RATED_ITEM (A5)
doc_sync: TASK-BOARD row
---

# T2-CAP2-PHOTO-POLICY

## Deliverable
`computeMissingPhotos` in `core/capture/Completeness.kt` takes an `ItemPhotoPolicy`, and `EVERY_RATED_ITEM` reports each rated item that has no photo.
New: `enum class ItemPhotoPolicy { ADVERSE_ONLY, EVERY_RATED_ITEM }` and `ItemPhotoPolicyTest`.

## Why
Point U1 of `plans/capture-2.md` section 1, from the owner's words of 2026-12-12: by default every recorded item with a status other than `NOT_APPLICABLE` needs a photo, and a setting restores the adverse-only rule.
Today `computeMissingPhotos` knows the adverse-only rule alone (`Completeness.kt:112-125` on 45134bdf).

## Design notes
- Signature: `computeMissingPhotos(type: String, rooms: List<RoomSnapshot>, policy: ItemPhotoPolicy = ItemPhotoPolicy.ADVERSE_ONLY)`. The two callers, `InspectionRepository.missingPhotos` and `finalize/CompletenessPort.kt:206`, pass no policy and keep today's result.
- The rule table is in `plans/capture-2.md` section 6.
- `EVERY_RATED_ITEM` does not read the inspection type. `NOT_APPLICABLE` is the not-applicable status of both status domains of `TemplateDomains`.
- The photo of a `ROOM_PANORAMA` item is the room photo, so the item rule skips it and the room rule covers it.
- The test builds `RoomSnapshot` values by hand, as `CompletenessTest` does. It needs no database.

## Size estimate
A sketch on 45134bdf changes 112 lines: 27 in `Completeness.kt` (24 added, 3 deleted) and 85 in the new test.
The budget of 140 is 1.25 times that count. The card file does not count.
On the sketch the DoD exits 0 with 4 tests. On base it exits 1 with `No tests found for given includes: [nz.myinspection.core.capture.ItemPhotoPolicyTest](--tests filter)`.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0 and every test of `ItemPhotoPolicyTest` passes.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1 [R1] | `ItemPhotoPolicyTest`: every rated item reports each recorded applicable item without a photo, in room then definition order | pass |
| A2 [R2] | `ItemPhotoPolicyTest`: every rated item skips an unrecorded, a NOT_APPLICABLE, a photographed and a room panorama item | pass |
| A3 [R1][R2] | `ItemPhotoPolicyTest`: every rated item under ANNUAL reports a NO_ISSUE item and skips a NOT_APPLICABLE item | pass |
| A4 [R3] | `ItemPhotoPolicyTest`: adverse only and the default argument report only the adverse item with the adverse-only rule | pass |
| A5 [R4] | `ItemPhotoPolicyTest`: the room panorama gap is the same under both policies | pass |
| A6 | DoD on base b1bf734d: exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.capture.ItemPhotoPolicyTest](--tests filter)` | RED as expected |

Behavioural RED, reconstructed after R3 decision 1 (F1). The historical RED-first record is the A6 row only: on base the test did not exist.
The reconstruction ran `ItemPhotoPolicyTest` of the candidate against the base logic with the policy API added as scaffolding.
The scaffold is base `Completeness.kt` plus `enum class ItemPhotoPolicy { ADVERSE_ONLY, EVERY_RATED_ITEM }` and an unused `policy` parameter that defaults to `ADVERSE_ONLY`; it was not committed.

| Test | Result on the scaffold | Assertion message |
|---|---|---|
| A1 | fail | `expected [[room-1/GOOD-ADV, room-1/GOOD-NORULE, room-2/POOR-ADV]] but found [[room-2/POOR-ADV]]` |
| A2 | pass | the base logic already skips these items |
| A3 | fail | `expected [[room-a/NO-ISSUE]] but found [[]]` |
| A4 | pass | the base logic is the ADVERSE_ONLY rule |
| A5 | pass | the base room rule does not read a policy |

The DoD command on the scaffold exited 1 with `5 tests completed, 2 failed`. A2, A4 and A5 guard against regressions; the mutant table below shows that each fails a named test.
The candidate then passed the DoD, as the next line records.

DoD on the candidate: exit 0; `TEST-nz.myinspection.core.capture.ItemPhotoPolicyTest.xml` has tests="5" skipped="0" failures="0" errors="0".

Guard sweep (hygiene mutants, each run with the DoD command on a mutated `Completeness.kt`, then restored):

| Mutant | Exit | Tests that failed |
|---|---|---|
| M1 drop the NOT_APPLICABLE exclusion | 1 | A1, A2, A3 |
| M2 drop the ROOM_PANORAMA exclusion | 1 | A1, A2 |
| M3 report an item that is not recorded | 1 | A1, A2 |
| M4 EVERY_RATED_ITEM as the default argument | 1 | A4 |
| M5 skip the room rule under EVERY_RATED_ITEM | 1 | A5 |

## PR summary

### What
`computeMissingPhotos` takes a new `ItemPhotoPolicy` argument. `EVERY_RATED_ITEM` reports each rated item that has no photo.

### Why / Intent
Point U1 of `plans/capture-2.md`: by default every recorded, applicable item needs a photo. A setting keeps the adverse-only rule.

### How / Behaviour
Under `EVERY_RATED_ITEM` a recorded item needs a photo unless its status is `NOT_APPLICABLE` or its rule is `ROOM_PANORAMA`. `ADVERSE_ONLY` keeps the earlier rule. The room panorama rule is the same under both policies.

### System impact
The argument defaults to `ADVERSE_ONLY`. The two callers pass no policy, so their results do not change. Wave 3 wires the app to the new default.

### Security
Not applicable: the change is a pure function with no input from outside the app.

### Tests and review
The new `ItemPhotoPolicyTest` has 5 tests, one or more for each acceptance item. Against the old logic, A1 and A3 fail on their assertions. Five hygiene mutants each fail a named test.

### Risk
Low. `computeRoomProgress` and `computeMissingNotes` do not change.

### Ownership
Card T2-CAP2-PHOTO-POLICY, plan `plans/capture-2.md`.

### Docs
The rule table is in `plans/capture-2.md` section 6. No other document changes.
