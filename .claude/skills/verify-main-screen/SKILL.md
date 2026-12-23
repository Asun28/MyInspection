---
name: verify-main-screen
description: >-
  Project verify skill for the Android main screen (MainActivity, AppHost and SkeletonScreen), driven on an
  emulator with adb. Use when a card changes a covered file or asks for ui-verify on that screen.
---
# verify-main-screen

## Coverage
Under `android/app/src/main/kotlin/nz/myinspection/app/`: `MainActivity.kt`, `AppRoot.kt`, `navigation/AppHost.kt`, `navigation/AppNavigation.kt`, `navigation/FieldLedgerNavigationBar.kt`, `feature/property/PropertiesScreen.kt`, `feature/property/PropertiesState.kt`, `skeleton/SkeletonScreen.kt` and `skeleton/SkeletonState.kt`. Under `android/app/src/main/`: `AndroidManifest.xml` and `res/values/themes.xml`, whose NoActionBar theme and the root inset padding in `MainActivity.kt` keep the screen clear of the bars on API 35; a new root screen keeps both.
Under `scripts/`: `ui-verify-android.ps1`, the driver, and `ui-verify-main-screen.ps1`, the flow.

Sync commit: `9680aa5135f1b41d2ccb360ba64c2eaf664b0baa`

## Launch
PowerShell 7 on Windows, from the checkout root. Pick `$out`, a new capture directory outside every worktree. Build: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`, exit 0. It leaves no daemon, and does not list the host's drives, which can hang. The driver boots the emulator itself.

## Drive
Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1` with a limit of at least 10 min (it takes about 2). Exit 0: every row is Met; 2: a row is Not Met or Unverified, or cleanup is not proven; 1: the driver failed.
The driver starts `nz.myinspection.app/<Activity>`, waits for the `-Ready` text, then dot-sources the `-Flow` script. A flow calls `Row <id> <checks>`, `Tap <text>`, `Enter <text>` and `Negative <check>`; the row `negative` is Met only when the check is false. It calls `Mark <row>` just before the tap of its last row; with no `Mark`, the video row is Unverified. A flow may also call `Dev`, `Dump` and `Check`, but only a `Row`, a `Negative` or a thrown error changes the exit code.
`once:<text>` holds when exactly one node's text starts with `<text>`. `above:<first>|<second>` holds when each text starts exactly one node with positive bounds, and the bottom of the first node is at or above the top of the second. Both read one dump. Every text lookup writes its text as an XPath literal, so a text may hold `'` and `"`. `scripts\ui-verify-android-checks.ps1` runs their cases and texts with quotes through `-Assert` on crafted dumps, and runs `Tap` with its device calls mocked, with no device.

The driver puts itself in a Windows job object, so that every process that it or a child starts, an adb server included, belongs to the run, also after its parent ended. It refuses a taken emulator port and an adb server that already runs (that one is not its own: ask its owner). It boots cold (a quick boot can hang, L352) without a window (a window shares the host clipboard, which the on-screen keyboard shows). Before it installs, drives or captures, it checks that a headless qemu of its job listens on the port of the serial, and before each device call that this qemu still runs. It compares the installed bytes with the APK and waits until three dumps in a row show the screen; after a cold boot on a busy host it taps Wait on a "System UI" or "Pixel Launcher isn't responding" dialog, never on one of the app. A node counts as seen only if its bounds have positive width and height, lie inside the bounds of the first node of the same dump (the window root), and overlap no visible status bar or navigation bar, read from `dumpsys window` once the screen settles (the driver stops unless it finds a visible status bar and a visible navigation bar, each with a frame of positive size, and on any visible frame it cannot read), and no action bar in the dump; `-Assert`, which reads only the last dump, takes `has`, `no`, `on`, `off`, `once` and `above` and refuses `seen` (exit 3); a tap aims at the part of a control that no bar covers. It types one character per call, because a whole-string `input text` drops characters under load. Every adb call to a device names the serial: a phone may be attached.

## Flows
One flow, in `scripts/ui-verify-main-screen.ps1`: open Schedule and Settings from the navigation bar, return to Properties, open the skeleton demo, go Back, open it again, type an address, start the inspection, type an item, choose the first condition. End state: `Export PDF` is enabled. The rows `root`, `schedule`, `settings`, `demo` and `back` assert the page on top at the start, after each tap and after system Back; `demo` also asserts that the navigation bar is gone. The rows `base` and `step-1` to `step-3` assert each state from the uiautomator dump; `negative` asserts the end state too early and must fail. Look at each picture as well: the dump lists nodes that another view covers. The row `visible` asserts that no system bar or action bar covers the page title, the skeleton title and the Address label.

## Not covered
A list with properties, a failed read of the list, a restart of the process or the activity, the photo flow (system camera), the PDF export flow (system file picker), API levels other than 35, and a physical phone. A manual adb run on a phone with API 33 is in the Attempt evidence of `specs/tasks/T0-MAIN-SCREEN-SEEN-API33.md`.

## Cleanup
The driver cleans up itself, also after a failure: it stops the app and its recorder on the device, then ends each process of its job by pid, after a check that the pid is in the job, and prints its name. The last line, `job: 0 left`, is the probe: the job lists no process but the driver. If the driver is killed, Windows ends the job. The app stays installed, because an uninstall would also delete data that was there before. Keep `$out`.
