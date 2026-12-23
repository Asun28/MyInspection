---
id: T2-CAP2-UI-PROPERTY-FORM
title: PropertyForm holds the three answers of Add property, their inline errors and the save through Properties
status: todo
depends_on: [T2-CAP2-SVC-PROPERTIES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyForm.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertyFormTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-FORM.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PropertyForm shall be complete only with a visible character in the address, a kind and a boarding house status.
  - R2. WHILE no save was tried, PropertyForm shall show no error.
  - R3. WHILE a save was tried, PropertyForm shall show one error for each missing answer and none for a given one.
  - R4. WHEN saveTo runs on a complete form, it shall pass the three answers to Properties.create once and return true for Created.
  - R5. IF Properties refuses the write or throws, THEN saveTo shall return false.
  - R6. PropertyForm shall read back equal from its serialized form.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A preselected kind or boarding house status
  - An Android or Compose import in PropertyForm.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The screen (T2-CAP2-UI-PROPERTY-CREATE, named in the plan and not registered), which is the first caller"
  - "A save that runs while the activity is created again: the screen card owns it"
  - "A warning for two properties with one address"
acceptance:
  - "A1 [R2][R3] PropertyFormTest - no error before a save attempt; after it, each missing answer shows its own error alone (dod)."
  - "A2 [R1] PropertyFormTest - a form without an address, a kind or a status is not complete (dod)."
  - "A3 [R4][R5] PropertyFormTest - two forms with different answers each pass their own answers in one call and return true; Unavailable and an exception return false (dod)."
  - "A4 [R6] PropertyFormTest - the form reads back equal after serialization (dod)."
  - "A5 Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met. It shows only that the app still starts and runs its flow (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without PropertyForm the compile fails. With every form complete, no error text and saveTo returning true, A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertyFormTest"
dod_exit: 0
dod_assert: PropertyFormTest passes - the errors appear only after a save attempt, each for its own missing answer, a save passes the three answers once, and a refused or failed write returns false.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the errors show at once (A1); a missing kind counts as complete (A2); a refused write returns true (A3); the kind is fixed (A3); a failed write throws (A3); the form is not serializable (A4)
doc_sync: None after merge.
---

# T2-CAP2-UI-PROPERTY-FORM

## Deliverable
The state of the Add property form as plain Kotlin (issue #706, screen fix 1a, second part).
New: `PropertyForm` in `app/feature/property/` and `PropertyFormTest`.

## Why
`context/DESIGN.md`, page contract of `PROPERTY_CREATE`: address, then occupancy, then boarding house status, with inline validation.
No JVM test reaches a composable in this module, so the rules of the form stay outside the screen.

## Design notes
- The boarding house status sets the legal hours of an inspection. The form therefore asks for it and preselects nothing.
- The user text of the errors: `Enter the address of the property.`, `Choose who lives in the property.` and `Choose whether the property is a boarding house.`
- `rememberSaveable` stores a `Serializable` value, so the answers stay after a recreation.
- `saveTo` blocks. The screen calls it off the main thread.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.
IF T2-CAP2-UI-HOST has not merged yet, THEN the ready text is `Walking skeleton`.

## Order
- Every other file belongs to a later card, so this card can run beside T2-CAP2-UI-BAR and T2-CAP2-UI-PROPERTIES.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-PROPERTIES changes 91 lines: `PropertyForm.kt` 29 and `PropertyFormTest.kt` 62.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertyFormTest` passes.

## Attempt evidence
RED commit `618fdf20` holds only the test. The code commit is `190e53b4`. Merge `fa6b200a` brings in the base with T2-CAP2-UI-HOST (PR #751). Later commits change only this card file.
Runs 1 and 2 of RED and the GREEN run are the `dod_command`. Each run with the class present also had `--rerun`, so that no result came from the build cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `a missing answer shows its own error only after a save attempt`, with the exact error texts | passed |
| A2 | `a form is complete with an address and both choices` | passed |
| A3 | `a save passes its own three answers once and reports whether the property was stored`; also BlankAddress, and a form without a kind and a status calls nothing | passed |
| A4 | `a recreated screen gets the same answers back` | passed |
| A5 | The driver run below, on the APK of `fa6b200a` | exit 0, every row Met |
| A6 | The two RED runs below | exit 1 each |

GREEN with the files of `190e53b4`, 2026-12-23T07:49Z: exit 0, 4 tests, 0 failures. `aidlc card attempt` ran the DoD again on the merged candidate.

### RED (A6)
1. At `618fdf20`, without PropertyForm: exit 1. The compile gives 51 errors, all in `PropertyFormTest.kt`, the first `Unresolved reference 'PropertyForm'`.
2. With every form complete, no error text and `saveTo` returning true: exit 1, 4 tests, 3 failures. A4 passes.

| Item | Failed assertion of run 2 |
|---|---|
| A1 | line 35: expected `Enter the address of the property.`, found null |
| A2 | line 43: a form with a blank address is complete |
| A3 | line 53: `saveTo` of a form without a kind and a status returns true |

### Mutants and guard sweep (R4)
One Gradle run on `fa6b200a`, exit 1. Each mutant and a copy of the test had their own package, removed after the run. The unchanged code passed its 4 tests in the same run. Each mutant failed exactly one test.

| Mutant of PropertyForm.kt | Failed test |
|---|---|
| the errors show at once | A1, line 32 |
| a given answer shows an error too | A1, line 34 |
| the address error accepts a space | A1, line 35 |
| a missing address counts as complete | A2, line 43 |
| an address of only white space counts as complete | A2, line 43 |
| a missing kind counts as complete | A2, line 44 |
| a missing status counts as complete | A2, line 45 |
| `saveTo` of a form without a kind or a status returns true | A3, line 53 |
| the kind is fixed | A3, line 54 |
| the status is fixed | A3, line 54 |
| a refused write returns true | A3, line 56 |
| only Unavailable counts as refused | A3, line 57 |
| a failed write throws | A3, line 58 |
| the form is not serializable | A4, line 64 |

### Device check (A5)
The only run, 2026-12-23T08:31Z: serial `emulator-5580`, headless, API 35, ready text `Properties`, the unchanged flow `scripts/ui-verify-main-screen.ps1` of the merged base.
APK sha256, built and installed: `b966e69104aca8bc63a988c8d7f5818f04a3c417f67cce3da7f224331477f049`. No code of the app calls PropertyForm, so the run shows only that the app still starts and runs its flow.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | root.png sha256 `e45ac39d3cbed7dc2f34ececb3c18e5a2da26305fedc313b8ebeb26e26f8e9dd` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True | demo.png sha256 `a4af8bf5694a391d8369ec99f2f0df2189e72b0c12263f8bda5635997f588c7f` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `c505480d5fe536e72934751d8d5628bf3caa37cec33fce2ae314e93910b6b67d` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a77ebb065e51dc1de3471bcfc890f8f0e00bc1d0115796a1ad009e14ca335d61` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a77ebb065e51dc1de3471bcfc890f8f0e00bc1d0115796a1ad009e14ca335d61` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `5c56a76a24b6e43105fc0d7199baf9b9dd9b6b72fda011f25f784562064e2903` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `5c56a76a24b6e43105fc0d7199baf9b9dd9b6b72fda011f25f784562064e2903` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `f69352889c7e69cfd9b337d06b1563699a439bbe80b547af557d30571b767b38` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `af920ad512895233f72304cf0edadbdf2320cdeb644e9114c65ce9a0534a3934` | Met |
| video | finished file that lasts to the step-3 tap (67.3 s) | 76.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `fb5748c19f7b5809978cd8ec3650eeff82a83902ca1db1b59f46716701dbeb49` | Met |

Driver exit code: 0, last line `job: 0 left`. After the run no adb, emulator or qemu process was left, and nothing listened on 5037, 5580 or 5581.
Each picture was looked at. `root` and `back` show the Properties root. `demo`, `base` and `visible` show the empty skeleton form. `step-1` and `negative` show the started inspection, `step-2` the item text, and `step-3` the selected condition with `Export PDF` enabled.
The captures are outside every worktree, on the machine of the owner.
