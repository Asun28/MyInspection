# Flow of .claude/skills/verify-main-screen; scripts/ui-verify-android.ps1 dot-sources it once MainActivity shows Properties.
Row 'root' 'has:Properties', 'has:Open the skeleton demo', 'no:Walking skeleton'; Tap 'Open the skeleton demo'
Row 'demo' 'has:Skeleton demo', 'has:Walking skeleton', 'no:Open the skeleton demo'; Dev shell input keyevent 4; Start-Sleep 2
Row 'back' 'has:Properties', 'has:Open the skeleton demo', 'no:Walking skeleton'; Tap 'Open the skeleton demo'
Row 'base' 'has:Walking skeleton', 'has:Address', 'has:Start inspection', 'no:Export PDF'
Row 'visible' 'seen:Skeleton demo', 'seen:Walking skeleton', 'seen:Address'; Tap 'Address'; Enter '1 Example Street'; Tap 'Start inspection'
Row 'step-1' 'has:1 Example Street', 'has:Started ', 'has:Item', 'has:Take photo', 'off:Export PDF'
Negative 'on:Export PDF'
Tap 'Item'; Enter 'Sample wall'; Row 'step-2' 'has:Sample wall', 'off:Export PDF'
Mark 'step-3'; Tap "$([char]0x597D)"; Row 'step-3' 'has:Sample wall', 'on:Export PDF'
