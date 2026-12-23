---
id: T2-CAP2-UI-HOST
title: AppHost shows the page on top of the stack, keeps the stacks over a process restart, and opens the skeleton from the Properties root
status: merged
depends_on: [T2-CAP2-UI-ROOT, T2-CAP2-UI-NAV]
parallelizable_with: [T2-CAP2-SVC-PROPERTIES]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/AppNavigationTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-HOST.md
plan_ref: plans/capture-2.md
sweep: "git grep -nE 'ui-verify-main-screen|Walking skeleton' 82097f39 -- scripts .claude android (2026-12-23): the flow script and SKILL.md of verify-main-screen name the ready text, and SkeletonScreen.kt draws it. The driver takes the ready text as an argument. git grep -n 'SkeletonScreen(' 82097f39 -- android/app/src: MainActivity.kt is the one caller, and it moves to AppHost.kt."
requirements:
  - R1. AppHost shall show the title of the page on top as a heading, with the content of that page below it.
  - R2. WHEN the user goes Back on a page above a root, AppHost shall show the page below.
  - R3. WHEN the activity is created again from its saved state, AppHost shall show the same destination and the same stacks.
  - R4. WHILE a page is covered, by a page above it or by another destination, AppHost shall keep its saveable state until that page is closed.
  - R5. IF the saved form names a page that no longer exists, THEN restore shall drop that page and every page above it in its stack only.
  - R6. The Properties root shall open the walking skeleton with one tap.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A second navigation host, or a change to UiVerificationActivity.kt
  - A change to the skeleton package
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The navigation bar, and so a way to Schedule and Settings (T2-CAP2-UI-BAR)"
  - "The property list (T2-CAP2-UI-PROPERTIES)"
  - "The top app bar with a Back button, page transitions, and the focus on the heading after a push: one later card for all pages"
  - "The scroll to the top when the active destination is selected at its root: no page of this card scrolls"
acceptance:
  - "A1 [R3] AppNavigationTest - save and restore keep the selected destination, both open stacks and the id of a route (dod)."
  - "A2 [R5] AppNavigationTest - a stack with an unknown page keeps the page below it only, and the other stack stays whole (dod)."
  - "A3 [R1][R2][R3] AppHost holds the navigation in rememberSaveable through save and restore, enables BackHandler only while canPop, and draws the title with heading semantics (reviewer-verified against the diff)."
  - "A4 [R4] Each page is drawn in a SaveableStateProvider under its key of pageKeys. Each navigation change goes through go, which removes the state of each key that is gone and of no other (reviewer-verified against the diff)."
  - "A5 [R1][R2][R6] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, with the rows root, demo and back Met (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without save and restore the compile fails. With restore stubbed to a new AppNavigation, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.AppNavigationTest" --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: AppNavigationTest passes - the saved form restores each stack, and an unknown page drops with the pages above it. AppRootTest passes unchanged, and :app compiles with AppHost in MainActivity.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the saved form drops the id of a route (A1); restore skips an unknown page and keeps the pages above it (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-HOST

## Deliverable
The one navigation host of the app (issue #706, screen fix 1, third part).
New: `AppHost.kt`. Changed: `MainActivity` passes it to `AppRoot`; `AppNavigation` gains `save` and `restore`; the flow of verify-main-screen starts at the Properties root.

## Why
Section 7 of the plan, screen fix 1: `MainActivity` shows `Maintenance` or a navigation host.
`context/DESIGN.md`, Bottom navigation and independent stacks: a recreation restores the stacks and drops the invalid entries.

## Design notes
- The saved form is a list of strings: the destination, then `destination page id` for each open page. An id is a UUID, so it holds no space.
- `Open the skeleton demo` is a temporary text button. Screen fix 3 deletes it with the skeleton.
- `AppHost` draws nothing for Schedule and Settings, because no control opens them yet.
- The driver now waits for `Properties`. The row `demo` proves that the skeleton page is open before Back. The flow then opens it again and runs its old rows.
- DESIGN.md keeps the state of each tab and of a covered page, so `AppHost` uses `rememberSaveableStateHolder`. A form that the user closed opens empty the next time.
- The skeleton keeps its state in `remember`, so it opens empty after Back. This card does not change it.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Order
- This card, T2-CAP2-UI-BAR, T2-CAP2-UI-PROPERTIES and the later T2-CAP2-UI-PROPERTY-CREATE change `AppHost.kt` and the skill. depends_on puts them in that order.

## Size estimate
A prototype on the prototypes of T2-CAP2-UI-ROOT and T2-CAP2-UI-NAV changes 104 lines: `AppHost.kt` 50, `AppNavigation.kt` 18, `MainActivity.kt` 5, `AppNavigationTest.kt` 18, the flow 5 and `SKILL.md` 8.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `AppNavigationTest` and `AppRootTest` passes.
