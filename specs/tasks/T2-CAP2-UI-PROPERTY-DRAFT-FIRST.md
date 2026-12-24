---
id: T2-CAP2-UI-PROPERTY-DRAFT-FIRST
title: The property list puts each property with an active draft first and marks its card with Draft inspection
status: todo
depends_on: [T2-CAP2-UI-PROPERTY-HUB]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-DRAFT-FIRST.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'activeDraft' 718a58fb -- android (2026-12-23): Drafts.kt and its tests; no screen calls it yet. git grep -n 'readProperties(' on the prototype of T2-CAP2-UI-PROPERTY-HUB: AppHost.kt, PropertiesState.kt and PropertiesStateTest.kt."
requirements:
  - R1. The list shall show the properties with an active draft before the others, and keep the order of core inside each group.
  - R2. The card of a property with an active draft shall show Draft inspection below the occupancy.
  - R3. IF the read of a draft fails, THEN the list shall show the failure with Try again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A read of the drafts on the main thread
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The order by due date, and the next inspection and last finalized date of a card: they need a service"
  - "Continue inspection (screen fix 2)"
acceptance:
  - "A1 [R1] PropertiesStateTest - of three properties the second and the third have a draft; they come first, in the order of core, and the state names exactly their ids (dod)."
  - "A2 [R3] PropertiesStateTest - a draft read that throws gives Failed (dod)."
  - "A3 [R1][R2][R3] AppHost passes activeDraft of AppServices.drafts to the read, inside Dispatchers.IO. A card shows Draft inspection directly below the occupancy, and only when the state names its id. A failed draft read gives the state Failed, which PropertyRead shows with Try again, and Try again runs the whole read again (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds part 1 and part 2 of section Device check on the candidate APK: exit 0, every row Met. No screen starts a draft yet, so the runs show only that the list without a draft did not change (reviewer-verified against the diff)."
  - "A5 RED first - on the base of this card with the changed test, two DoD runs exit 1, and Attempt evidence holds both. Without the parameter for the drafts the compile fails. With the parameter ignored, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertiesStateTest"
dod_exit: 0
dod_assert: PropertiesStateTest passes - the properties with a draft come first in the order of core and are named, a failed draft read is a failure, and the tests of the list and of one property pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the drafts come last (A1); the drafts are in the reverse order (A1); the state names no draft (A1); a failed draft read counts as no draft (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PROPERTY-DRAFT-FIRST

## Deliverable
The property list starts with the inspections in progress (issue #706, last part of screen fix 1a).
Changed: `readProperties` takes the draft read, and the card of the list gets one line of text.

## Why
`context/DESIGN.md`, page contract of `PROPERTIES_ROOT`: an active draft comes first, before the due date and the address.

## Design notes
- `Drafts.activeDraft` answers for one property. A list of one owner is short, so one read for each property is enough.
- The order needs a visible reason. DESIGN.md allows a status fact on the card and gives no words; `Draft inspection` is the proposal.
- The prototype uses the merged code of T2-CAP2-SVC-PROPERTIES and T2-CAP2-UI-HOST and the prototypes of the registered cards after it. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The first device proof of the order is screen fix 2, which starts a draft.

## Order
- This card completes screen fix 1a. The cards of screen fix 2 depend on fix 1a, so this card merges before them.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-PROPERTY-HUB changes 43 lines: `PropertiesScreen.kt` 11, `PropertiesState.kt` 13, `PropertyHubScreen.kt` 2, `AppHost.kt` 2, `PropertiesStateTest.kt` 15.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertiesStateTest` passes.

## Attempt evidence
The RED commit is `4acc742e`. The app code is in `c2cbeb18`. Later commits change only this card file.
The size is 46 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `the properties with an active draft come first, and each group keeps the order of core` | passed |
| A2 | `a failed read of a draft is not a property without a draft` | passed |
| A3 | The diff of `AppHost.kt`, `PropertiesState.kt` and `PropertiesScreen.kt` | for the reviewer |
| A4 | Device check, part 1 and part 2 below | exit 0 and exit 0, every row Met |
| A5 | The two RED runs below | exit 1 and exit 1 |

GREEN with the files of `c2cbeb18`, 2026-12-24T03:46Z, the test class of the DoD and the APK in one Gradle run: exit 0, 6 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.

### RED (A5)
Both runs used the DoD command with the test file of `4acc742e`.
- Without the parameter, 03:39Z: exit 1. `compileDebugUnitTestKotlin` failed: `Too many arguments for 'fun readProperties(properties: Properties): PropertiesState'`, and `No parameter with name 'drafts' found`.
- With the parameter ignored, 03:42Z: exit 1, 6 tests, 2 failures, both `java.lang.AssertionError`. A stub gave `readProperties` the parameter and `Loaded` the empty `drafts`, and nothing read them.
  A1: `expected [Loaded(properties=[PropertySummary(id=c, ...), PropertySummary(id=b, ...), PropertySummary(id=a, ...)`. The kept output is cut before the found value.
  A2: `expected [Failed] but found [Loaded(properties=[PropertySummary(id=a, ...)], drafts=[])]`.

### Mutants and guard sweep (R4)
One Gradle run on `c2cbeb18`. The unchanged copy passed its 6 tests, and each mutant of `readProperties` failed:

| Mutant | Failed test |
|---|---|
| the drafts come last | the test of A1 |
| the drafts are in the reverse order | the test of A1 |
| the state names no draft | the test of A1 |
| a failed draft read counts as no draft | the test of A2: `expected [Failed] but found [Loaded(...)]` |
| the null check loosened, so each property counts as one with a draft | the test of A1, and `the list keeps the order of core, and no property is a loaded empty list` |

The change adds two guards. The null check is the last mutant. No JVM test runs Compose, so `if (hasDraft)` in the card of the list has only the review of the diff (A3).

### Device check (A4)
Serial `emulator-5580`, headless, API 35. The candidate APK has the sha256 `35a4447a3ad9931c22358db9022c965c8057e648de5dd5f192178f5300808cab`. It was built from the files of `c2cbeb18`.

Part 1, 2026-12-24T03:47Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `21580a9acad8e6f10b35370f407166f55a61dd15b0d485b495aa40db646c689e` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `ff44ee28b145df30d0b3a5673a3044f7bad68135cab6721947344cb0efd84e3f` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `8976c441149843bf27a32dc18541dd89b4a6768e2d114ae4401cf8ff7a207ef1` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `d989571e3985af77f5ddd7becc7c78a55259b55cd4eba790041c0c06cdfc9c87` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `c8270a51a207cc4d44fbc99789e4d8428998d5ab21e6f0cb0a4e33e720ae3ef8` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `9eb781cb5bc34e6d1a8b89ec1365b18a3ff2642ce10d83fc7c0afa19f364c4f1` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `c8270a51a207cc4d44fbc99789e4d8428998d5ab21e6f0cb0a4e33e720ae3ef8` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `2e81de8dcc4cb039659ca9293b44180dc2a5995820f2d56874bafd1de5ec239e` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `cd92e1c141ce1040d1a369dca64836b0526a561a303a7c500ad01076011164a5` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `890227d7029e3d8bd8cfaa2b5de3056abbbb50804e95697efb1e4b8cdd129450` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `890227d7029e3d8bd8cfaa2b5de3056abbbb50804e95697efb1e4b8cdd129450` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `1b02050ee2084edcb5c5f2149062441debe34c64e0bc24fbe131d3ad836f5bbe` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `1b02050ee2084edcb5c5f2149062441debe34c64e0bc24fbe131d3ad836f5bbe` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `d5948b157a837d27c9033827685af1dc232f881ec414b8b3178165ea66b1b3ad` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `c002466b61c8d8fffaf8ecbb331aa0ba52b14a62a2b9aef91d9e980efb621baa` | Met |
| video | finished file that lasts to the step-3 tap (143.5 s) | 152.5 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `1482fede4d530a52e9968ce102a36dbe757a3813bb90d63667fc45f794efcd65` | Met |

Part 2, 2026-12-24T03:52Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `1ab382985c87044415c73fe93c1c8517dba92bef3acd8eb233b591de55f210d5` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `e5ca69ef5a2b6e035c25b3568231ea76a6b22a0dd2b9d93a70f5b8a46d713d9e` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `b54e01128fdebd90f3976508bed6a2407e418671cd402c37d2ad0892ea572d4a` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `e034e5bf2447d9445d1a28f970ecce3d1c724b1fcb558f772c6a3ae66c76de5d` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `893e0c11f1c0f4244da6d437209f5e0ab8ecd90aebf944c58ba5e997626263ce` | Met |
| large | seen:1 Rimu Road 349399224, seen:Cancel, seen:Save property | seen:1 Rimu Road 349399224=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `1bccc8e37258d79234b6c0c219df1bc4351a57a3858b67c3b7282bba15e2e953` | Met |
| saved | once:1 Rimu Road 349399224, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349399224=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `621f10de320e7c737d684d4ee46626de66ac0f4c278c12ff5fd0ed175508af0d` | Met |
| hub | above:Property|1 Rimu Road 349399224, seen:Rental, seen:Not a boarding house, seen:Inspections are not available in this version., seen:Schedule, no:Open property | above:Property|1 Rimu Road 349399224=True, seen:Rental=True, seen:Not a boarding house=True, seen:Inspections are not available in this version.=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `c21add76f356eaa5db1d0bac81910779d7b1befffeb24d167783c5950a7d00a2` | Met |
| list | seen:1 Rimu Road 349399224, seen:Open property, seen:Add property, no:Inspections are not | seen:1 Rimu Road 349399224=True, seen:Open property=True, seen:Add property=True, no:Inspections are not=True | list.png sha256 `621f10de320e7c737d684d4ee46626de66ac0f4c278c12ff5fd0ed175508af0d` | Met |
| schedule-row | seen:1 Rimu Road 349399224, no:Not available in this version, no:Open property | seen:1 Rimu Road 349399224=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `a66918ab09cb6517632d7baf3fd0ff347c8b79694f6eb850a2cc64ebbca26910` | Met |
| opened | above:Property|1 Rimu Road 349399224, seen:Property, seen:1 Rimu Road 349399224, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349399224=True, seen:Property=True, seen:1 Rimu Road 349399224=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `dd8348f3a6c43f7e5c3f070dbbdb24b3ef7f270c92d8ed5443efe928c59fe9e6` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `35d85d38ef984f494499b9f456cf9129791fbbd9ddcc63d3a0b3252186aeb2a1` | Met |
| video | finished file that lasts to the returned tap (146.2 s) | 150.9 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `0294da5f17d5f7824d01023a418f1e0c8c59db902628f0030d0e3c919ef7d381` | Met |

Both recordings end before the 180 s limit, so every row stays in its part.
Each picture was looked at. Each shows the page that its row names. The list kept the order of the addresses, and each card shows its address, `Rental` and `Open property`, with no line between the last two.
No screen starts a draft yet, so no run shows `Draft inspection` or the new order on a device. No JVM test runs the card of the list. The runs show only that the list without a draft did not change.
