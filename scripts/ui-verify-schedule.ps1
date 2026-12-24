# Flow 1 of .claude/skills/verify-schedule: the rows in order, two routes, Back, the empty state and system Back. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Schedule list'; Row 'list' 'has:Last event: Opened Schedule list', 'above:3 inspections listed|1 Sample Lane', 'above:1 Sample Lane|2 Example Road', 'above:2 Example Road|3 Test Street', 'seen:1 Sample Lane', 'seen:3 Test Street', 'has:27 December 2026', 'has:in 5 days'
Tap '2 Example Road'; Row 'route' 'has:Last event: Route sample-b ANNUAL'; Tap '3 Test Street'; Row 'route-2' 'has:Last event: Route sample-c INGOING'
Tap 'Back'; Row 'back' 'has:Last event: Back from Schedule list', 'has:Schedule empty', 'no:1 Sample Lane'
Tap 'Schedule empty'; Row 'empty' 'above:No inspections are scheduled yet|Add a property', 'seen:Add a property', 'no:1 Sample Lane'; Negative 'above:Add a property|No inspections are scheduled yet'
Tap 'Add a property'; Row 'next' 'has:Last event: Add a property'
Mark 'system-back'; Dev shell input keyevent 4; Start-Sleep 2; Row 'system-back' 'has:Last event: Back from Schedule empty', 'has:Schedule list', 'no:No inspections are scheduled yet'
