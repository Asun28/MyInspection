# Flow 2 of .claude/skills/verify-schedule: the permission and failure banners above the rows, Retry and its recovery. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Schedule permission'; Row 'permission' 'above:Reminders are turned off|Open notification settings', 'above:Open notification settings|1 Sample Lane', 'seen:Reminders are turned off', 'seen:1 Sample Lane', 'seen:3 Test Street'
Tap 'Open notification settings'; Row 'settings' 'has:Last event: Notification settings', 'seen:1 Sample Lane'
Tap 'Back'; Tap 'Schedule no retry'; Row 'no-retry' 'has:Last event: Registration 1 failed', 'above:That reminder cannot be set|1 Sample Lane', 'no:Retry registering this reminder', 'seen:1 Sample Lane', 'seen:3 Test Street'
Tap 'Back'; Tap 'Schedule retry'; Row 'retry-1' 'has:Last event: Registration 1 failed', 'above:That reminder did not go through|Retry registering this reminder', 'above:Retry registering this reminder|1 Sample Lane', 'seen:1 Sample Lane'
Tap 'Retry registering this reminder'; Row 'retry-2' 'has:Last event: Registration 2 failed', 'once:That reminder did not go through', 'above:Retry registering this reminder|1 Sample Lane', 'seen:1 Sample Lane', 'seen:3 Test Street'
Negative 'above:1 Sample Lane|That reminder did not go through'
Tap '1 Sample Lane'; Row 'retry-row' 'has:Last event: Route sample-a ROUTINE', 'has:That reminder did not go through'
Mark 'retry-3'; Tap 'Retry registering this reminder'; Row 'retry-3' 'has:Last event: Registration 3 admitted', 'no:That reminder did not go through', 'no:Retry registering this reminder', 'seen:1 Sample Lane'
