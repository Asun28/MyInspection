# The camera message of .claude/skills/verify-schedule, section Drive: on two screens, upright and sideways, with three text sizes. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
function Node([string]$xpath, [string]$what) { foreach ($n in 1..20) { Dump; $x = $script:ui.SelectSingleNode($xpath); if ($x) { return $x }; Start-Sleep 1 }; throw "$case shows no $what" }
function Touch($node) { $r = Rect $node; Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 2 }
function Message { # Close, Try again and the shutter are whole, clear of the message, of each other and of the bars, and the text nodes of the message and of the name in the bar hold all words
  $null = Node "//node[@text='Try again']" 'Try again'; $shutter = $script:ui.SelectSingleNode("//node[@content-desc='Take photo']"); $w = Rect $script:ui.SelectSingleNode('//node')
  if ((Find 'Couldn').text -cnotmatch "^Couldn.t save the photo for $([regex]::Escape($name)) in Kitchen-dining\. The photo needs more memory than is free now\.$") { throw "$case cuts the words of the message" }; if (-not (Find $name)) { throw "$case cuts the name in the bar" }
  $close, $again, $text, $round = (Rect (Control 'Close')), (Rect (Control 'Try again')), (Rect (Find 'Couldn')), (Rect $shutter)
  foreach ($c in @('Close', $close, 48), @('Try again', $again, 56), @('the shutter', $round, 72)) { $n, $r, $h = $c; if (-not $r -or $r[3] - $r[1] -lt $h * $dp - 2 -or $r[2] - $r[0] -lt 48 * $dp - 2 -or $r[0] -lt $w[0] -or $r[1] -lt $w[1] -or $r[2] -gt $w[2] -or $r[3] -gt $w[3] -or (Covered $r)) { throw "$case does not show the whole of $n ($r)" } }
  if ($again[1] - $text[1] -lt 16 * $font * $dp) { throw "$case shows no readable text above Try again: text $text, Try again $again" } # a lower-case letter and the space for a tail take 14 sp
  if ([Math]::Min($text[1], $again[1]) -lt $close[3] -or [Math]::Max($text[3], $again[3]) -gt $round[1]) { throw "$case has the message over Close or the shutter: Close $close, text $text, Try again $again, shutter $round" } }
function Screen { # the commands that set the screen back to what it is now
  foreach ($k in 'size', 'density') { "wm $k $(if ("$(Dev shell wm $k)" -match 'Override \w+: (\S+)') { $Matches[1] } else { 'reset' })" }
  foreach ($k in 'font_scale', 'user_rotation', 'accelerometer_rotation') { $v = "$(Dev shell settings get system $k)".Trim(); if ($v -eq 'null') { "settings delete system $k" } else { "settings put system $k $v" } } }
$case = 'the index'; $name = ('Smoke alarm type and battery life for each alarm in the home, with the date of its last test. ' * 2).Trim(); $before = @(Screen)
try { Dev shell pm grant nz.myinspection.app android.permission.CAMERA; Tap 'Camera message'; Dev shell settings put system accelerometer_rotation 0
  foreach ($screen in @('1080x2400', 420), @('1080x1920', 480)) { Dev shell wm size $screen[0]; Dev shell wm density $screen[1]; $dp = $screen[1] / 160 # the second is 360 x 640 dp
    foreach ($turn in 0, 1) { foreach ($font in '1.0', '1.3', '2.0') { $case = "$($screen[0])-$(@('upright', 'sideways')[$turn])-$font"; Dev shell settings put system user_rotation $turn; Dev shell settings put system font_scale $font; Start-Sleep 5; $null = SysBars
      Touch (Node "//node[@text='Open the camera']" 'closed page'); Touch (Node "//node[@content-desc='Take photo' and @enabled='true']" 'live camera'); Message; Row $case 'seen:Close', 'seen:Try again', 'has:Couldn'
      Touch (Control 'Try again'); Message; Mark "$case-closed"; Touch (Control 'Close'); Row "$case-closed" 'has:Closed after 2 saves' } } }
} finally { foreach ($c in $before) { try { Dev shell $c | Out-Null } catch { "$_" } }; $after = @(Screen); if ("$after" -ne "$before") { throw "the screen is not as before the flow: $($after -join ', ')" } }
