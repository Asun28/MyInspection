# Flow of .claude/skills/verify-main-screen; scripts/ui-verify-android.ps1 dot-sources it once MainActivity shows Properties.
function Seen($n) { $r = Rect $n; $w = Rect $script:ui.SelectSingleNode('//node'); $r[2] -gt $r[0] -and $r[3] -gt $r[1] -and $r[0] -ge $w[0] -and $r[1] -ge $w[1] -and $r[2] -le $w[2] -and $r[3] -le $w[3] -and -not (Covered $r) } # the check seen of the driver, for one given node
function Counted { [bool]($script:ui.SelectNodes('//node') | Where-Object { $_.text -cmatch '^(1 inspection|([2-9]|[1-9]\d+) inspections) listed$' -and (Seen $_) }) }
function WaitSchedule { foreach ($n in 1..10) { Dump; if ((Counted) -or ((Check 'seen:No inspections are scheduled yet') -and (Check 'seen:Add a property'))) { return }; Start-Sleep 1 }; throw 'Schedule shows neither its count nor its empty state' }
function OwnRow { $row = $script:ui.SelectSingleNode("//node[@text='$road']/ancestor::node[@clickable='true'][1]"); if (-not $row) { return $false }; $type = $row.SelectSingleNode("descendant::node[@text='Routine']"); [bool]$type -and (Seen $row) -and (Seen $row.SelectSingleNode("descendant::node[@text='$road']")) -and (Seen $type) } # the row of this run's address shows Routine
function Await([string]$t) { foreach ($n in 1..15) { Dump; if (Check "seen:$t") { return }; Start-Sleep 1 }; throw "the page does not show $t" }
function Press([string]$xpath, [switch]$Now) { if (-not $Now) { Dump }; $r = Rect $script:ui.SelectSingleNode($xpath); Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 2 } # -Now: the last dump still shows the page
function Card([string]$t, [string]$who = $road, [switch]$Top) { # finds $t in the card of $who, down the list, because the properties with a draft come first; $passed holds the cards on the way since the last -Top, and $x is the path to $t
  Await 'Add property'; if ($Top) { $script:passed = @(); foreach ($n in 1..15) { $was = $script:ui.OuterXml; foreach ($i in 1..4) { Dev shell input swipe 540 900 540 1900 100 }; Start-Sleep 1; Dump; if ($script:ui.OuterXml -ceq $was) { break } } }; $script:x = "//node[@content-desc=$(XPathLiteral $who)]//node[@text='$t']"
  foreach ($n in 1..25) { $script:passed += @($script:ui.SelectNodes("//node[@content-desc!='']") | ForEach-Object { $_.GetAttribute('content-desc') }); $c = $script:ui.SelectSingleNode($x); if ($c -and (Seen $c)) { $h = $script:ui.SelectSingleNode("//node[@content-desc=$(XPathLiteral $who)]//node[@text=$(XPathLiteral $who)]"); if (-not $h -or (Seen $h)) { return }; Dev shell input swipe 540 900 540 1300 400 } else { Dev shell input swipe 540 1800 540 800 400 }; Start-Sleep 1; Dump }; throw "no card of $who shows $t" }
function InRoom([string]$n) { foreach ($i in 1..15) { Dump; $h = $script:ui.SelectSingleNode("//node[@text='$n']"); if ($h -and (Seen $h) -and $script:ui.SelectSingleNode("//node[@selected='true']/descendant-or-self::node[starts-with(@text,'$n ')]")) { return }; Start-Sleep 1 }; throw "the page does not show the room $n" } # the heading holds the exact name, and the selected tab adds a count
function Sql([string]$q) { "$(Dev shell run-as nz.myinspection.app sqlite3 databases/myinspection.db ('"' + $q + '"'))" }; function Answers([string]$what = 'status, updated_at') { Sql "SELECT $what FROM inspection_item WHERE inspection_id = (SELECT inspection.id FROM inspection JOIN property ON property.id = property_id WHERE address = '$road')" }
function Focused([string]$t) { [bool]$script:ui.SelectSingleNode("//node[@focused='true']/descendant-or-self::node[@text='$t']") }
function Rated([string]$t) { $on = @($script:ui.SelectNodes("(//node[@text='Walls & ceiling condition']/following::node[@checkable='true'])[position() <= 2][@checked='true']")); if ($on.Count -ne 1 -or -not $on[0].SelectSingleNode("descendant-or-self::node[@text='$t']")) { throw "$t is not the one choice of the first item in the last dump" } }
function Resume { Dump; $script:road = $script:ui.SelectSingleNode("//node[@text='Draft inspection']/ancestor::node[@content-desc!=''][1]").'content-desc'; Tap 'Open property'; Await 'Continue inspection'; Tap 'Continue inspection'; InRoom 'Lounge' }
if ($Ready -eq 'Draft') { # Part 5, the phrases of the note that part 4 left just before
  Resume; Tap 'Edit note'; Await 'Suggested phrases'; Tap 'Suggested phrases'; Await 'Action needed'; Row 'phrases' 'seen:Action needed', 'seen:Recommend monitoring', 'above:Close|Recommend monitoring', 'seen:Wear', 'no:Damage'; Tap 'Wear'; Await 'Fair wear and tear'; Row 'wear' 'seen:Fair wear and tear', 'no:Recommend monitoring'
  $r = Rect (Control 'Fair wear and tear'); Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Tap 'Undo'; if (-not (Find 'Phrase added') -or -not (Focused 'Crack near the door. Fair wear and tear')) { throw 'the message is missing, the phrase does not stand behind the note, or the note does not have the focus' } # at once, because Undo ends after 6 s; both checks read the dump from before the tap on Undo
  Row 'undone' 'seen:Crack near the door', 'no:Crack near the door.', 'no:Undo'; Start-Sleep 3; if ((Answers 'note') -cne 'Crack near the door') { throw 'the stored note is not the text from before the phrase' }
  Mark 'end'; Tap 'Save and exit'; Await 'Continue inspection'; Row 'end' "above:Property|$road", 'seen:Continue inspection'; return }
if ($Ready -eq 'Draft inspection') { # Part 4, the rooms of the draft that part 3 left. The list puts it first.
  Resume; Row 'resume' 'above:Inspection|Save and exit', 'seen:92 ratings · 8 photos missing', 'seen:Lounge 0/10', 'seen:Not rated', 'no:Schedule'
  Tap 'Next room'; InRoom 'Kitchen-dining'; Dev shell settings put system font_scale 1.3; Start-Sleep 4; try { InRoom 'Kitchen-dining'; if ((Rect (Find 'OK'))[3] -gt (Rect (Find 'Needs attention'))[1]) { throw 'the two choices do not stack' }; Row 'room' 'seen:Kitchen-dining 0/14', 'seen:Previous room', 'seen:Next room' } finally { Dev shell settings put system font_scale 1.0; Start-Sleep 4 }
  Tap 'Previous room'; InRoom 'Lounge'; Tap 'OK'; Await 'Lounge 1/10'; Row 'ok' 'seen:91 ratings · 8 photos missing', 'seen:Lounge 1/10'; Rated 'OK'; $before = Answers
  Tap 'Needs attention'; Await 'Fair'; Row 'sheet' 'seen:Fair', 'seen:Poor', 'seen:Close', 'above:Close|Fair', 'no:Not applicable'; Dev shell input keyevent 4; Await 'Lounge 1/10'; Row 'closed' 'seen:Lounge 1/10', 'no:Poor'; Rated 'OK'; if (-not $before -or (Answers) -ne $before) { throw 'a sheet closed without a choice wrote an answer' }
  Tap 'Needs attention'; Await 'Fair'; foreach ($i in 1..5) { if (Focused 'Fair') { break }; Dev shell input keyevent 20; Dump }; if (-not (Focused 'Fair')) { throw 'the arrow key does not reach Fair' }; Dev shell input keyevent 66; Await 'Lounge 0/10'
  Row 'fair' 'seen:91 ratings · 9 photos · 1 note missing', 'seen:Lounge 0/10', 'seen:Fair · Photo needed · Note needed', 'seen:Saved on this device', 'no:Poor'; Rated 'Needs attention'; if (-not (Focused 'Needs attention')) { throw 'the used choice did not take the focus back' }
  Tap 'Note'; Enter 'Crack near the door'; Start-Sleep 1; Row 'typed' 'seen:Crack near the door', 'seen:Saved on this device'; if ((Answers 'note') -cne 'Crack near the door') { throw 'the typed note is not in the database after the pause' } # 3 s after the last character, with the 2 s of Enter
  Tap 'Save and exit'; Await 'Continue inspection'; Tap 'Continue inspection'; InRoom 'Lounge'; Row 'kept' 'seen:91 ratings · 9 photos missing', 'seen:Lounge 0/10', 'seen:Fair · Photo needed', 'no:Fair · Photo needed · Note needed', 'seen:Crack near the door', 'seen:Edit note'; Rated 'Needs attention'; Tap 'Kitchen-dining 0/14'; InRoom 'Kitchen-dining'
  Mark 'left'; Dev shell input keyevent 4; Await 'Continue inspection'; Row 'left' "above:Property|$road", 'seen:Continue inspection', 'no:Start inspection', 'seen:Schedule'; return }
if ($Ready -eq 'Open property') { # Part 3, an inspection. It needs a property of an earlier part 2, because an empty list shows no Open property.
  $lang = "$(Dev shell getprop persist.sys.locale)"; if (-not $lang) { $lang = "$(Dev shell getprop ro.product.locale)" }; if ($lang -ne 'en-US') { throw "the date check needs a device in en-US, not in $lang" }
  $number = [int]::MaxValue - [int][DateTimeOffset]::UtcNow.ToUnixTimeSeconds(); $road = "1 Rimu Road $number"; $plain = "1 Rimu Road $($number - 1)" # by address, $plain comes before $road, and both after those of a later run
  foreach ($a in $plain, $road) { Tap 'Add property'; Tap 'Address'; Enter $a; Tap 'Rental'; Tap 'Not a boarding house'; Tap 'Save property'; Await 'Open property' }
  Card 'Open property'; Press $x -Now; Await 'Start inspection'; Tap 'Start inspection'; Await 'Ready to inspect'; $day = "$(Dev shell "date '+%B %-d, %Y'")"
  Row 'setup' 'above:New inspection|Cancel', "seen:$road", 'above:Routine inspection|No tenancy is recorded', "above:No tenancy is recorded|$day", "above:$day|Routine checklist", 'above:Routine checklist|Photo for', 'above:Photo for|Every item', 'above:Every item|Issues only', 'above:Issues only|Ready to inspect', 'seen:Ready to inspect', 'seen:Start inspection', 'no:Schedule'
  Tap 'Issues only'; Tap 'Cancel'; Row 'leave' 'seen:Discard your answers?', 'seen:The inspection is not started.'; Tap 'Discard answers'; Await 'Start inspection'
  Tap 'Start inspection'; Await 'Ready to inspect'; Tap 'Issues only'; Dump; if (-not $script:ui.SelectSingleNode("//node[starts-with(@text,'$road') and contains(@text,'Routine inspection') and contains(@text,'No tenancy') and contains(@text,'$day') and contains(@text,'Routine checklist') and contains(@text,'Photo for: Issues only')]")) { throw 'the summary does not repeat the facts and the choice' }
  Tap 'Start inspection'; InRoom 'Lounge'; Row 'capture' 'above:Inspection|Save and exit', 'above:92 ratings · 8 photos missing|Lounge 0/10', 'seen:Lounge 0/10', 'seen:Walls & ceiling condition', 'seen:Not rated', 'seen:Next room', 'no:Previous room', 'no:Schedule'
  Tap 'Save and exit'; Await 'Continue inspection'; Row 'draft' "above:Property|$road", 'seen:Continue inspection', 'no:Start inspection', 'seen:Schedule'
  $sql = "SELECT photo_policy FROM inspection_photo_policy JOIN inspection ON inspection.id = inspection_id JOIN property ON property.id = property_id WHERE address = '$road'"; $policy = "$(Dev shell run-as nz.myinspection.app sqlite3 databases/myinspection.db ('"' + $sql + '"'))"; if ($policy -ne 'ADVERSE_ONLY') { throw "core stored the policy '$policy', not the choice Issues only" }
  Mark 'list'; Press "//node[@text='Properties']" -Now; Card 'Draft inspection' -Top; Row 'list' "seen:$road", 'seen:Draft inspection', 'seen:Open property', 'seen:Add property'
  Card 'Open property' $plain; if ([array]::IndexOf($passed, $road) -gt [array]::IndexOf($passed, $plain)) { throw 'the property with the draft is not before the one without' }; return }
if ($Ready -eq 'Add property') { # Part 2, the property pages. The number falls with the time, so the list puts the property of this run before those of earlier runs.
  $road = "1 Rimu Road $([int]::MaxValue - [int][DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
  Tap 'Add property'; Row 'form' 'above:Add property|Cancel', 'above:Address|Occupancy', 'above:Occupancy|Boarding house status', 'seen:Save property', 'no:Schedule', 'no:Enter the address'
  Tap 'Save property'; Row 'invalid' 'seen:Enter the address of the property.', 'seen:Choose who lives in the property.', 'seen:Choose whether the property is a boarding house.'
  Tap 'Address'; Enter 'Wrong'; Tap 'Cancel'; Row 'ask' 'seen:Discard your answers?', 'seen:This property is not saved.', 'seen:Cancel'
  Tap 'Discard answers'; Tap 'Add property'; Row 'again' 'seen:Address', 'no:Wrong', 'no:Enter the address'
  Tap 'Address'; Enter $road; Tap 'Cancel'; Dev shell settings put system font_scale 2.0; Start-Sleep 4 # a new font scale creates the activity again
  try { Row 'dialog' 'seen:Discard your answers?', 'seen:Cancel', 'seen:Discard answers'; Tap 'Cancel'; Row 'large' "seen:$road", 'seen:Cancel', 'seen:Save property' } finally { Dev shell settings put system font_scale 1.0; Start-Sleep 4 }
  Tap 'Rental'; Tap 'Not a boarding house'; Tap 'Save property'
  Card 'Open property'; Row 'saved' "once:$road", 'seen:Rental', 'seen:Add property', 'no:Save property'
  $open = "//node[@text='$road']/following::node[@text='Open property'][1]" # the button of this run's card
  Press $open; Dev shell input keyevent 4; Start-Sleep 2; Press $open # Back at the root would leave the app, and the second Press would fail
  Row 'hub' "above:Property|$road", 'seen:Rental', 'seen:Not a boarding house', 'seen:Start inspection', 'seen:Schedule', 'no:Open property'
  Press "//node[@text='Properties']" -Now; Row 'list' "seen:$road", 'seen:Open property', 'seen:Add property', 'no:Start inspection'; Tap 'Schedule'; WaitSchedule # Tap refuses Properties here: Android reports the selected item as not clickable
  foreach ($n in 1..15) { if (OwnRow) { break }; Dev shell input swipe 540 1700 540 1000 400; Start-Sleep 1; Dump } # the rows of other properties can come first
  Row 'schedule-row' "seen:$road", 'no:Not available in this version', 'no:Open property'; if (-not (OwnRow)) { throw 'no visible row holds this address and Routine' }
  Tap $road; Row 'opened' "above:Property|$road", 'seen:Property', "seen:$road", 'seen:Rental', 'seen:Schedule', 'no:Routine'; Mark 'returned'; Dev shell input keyevent 4; Start-Sleep 2
  Row 'returned' 'seen:Add property', 'seen:Open property', 'no:Routine', 'no:Not a boarding house'; return
}
Row 'root' 'has:Properties', 'has:Open the skeleton demo', 'seen:Add property', 'seen:Schedule', 'seen:Settings', 'no:Walking skeleton'; Tap 'Schedule'
WaitSchedule; Row 'schedule' 'no:Not available in this version', 'no:Couldn', 'once:Properties', 'once:Settings', 'no:Open the skeleton demo'; Tap 'Settings'
Row 'settings' 'seen:Photo quality', 'once:Photo quality', 'once:Properties', 'once:Schedule', 'no:Not available in this version', 'no:Open the skeleton demo', 'no:New photo quality'; Tap 'Photo quality'
function Chosen { "$('Low', 'Medium', 'High', 'Extra High' | Where-Object { $script:ui.SelectSingleNode("//node[@text='$_']/ancestor-or-self::node[@checkable='true' and @checked='true']") })" } # each checked option by its exact text; a chosen row is not clickable
Dump; foreach ($pick in @('Low', 'High', 'Medium' | Where-Object { $_ -cne (Chosen) })[0, 1]) {
  Tap $pick; Row "quality-$pick" 'above:Photo quality|New photo quality', "seen:$pick", 'no:Schedule', 'no:Settings'; Dev shell input keyevent 4; Start-Sleep 2
  Row "left-$pick" 'once:Photo quality', 'once:Properties', 'once:Schedule', 'no:New photo quality'; Tap 'Photo quality'; Dump
  if ((Chosen) -cne $pick -or -not $script:ui.SelectSingleNode("//node[@text='Photo quality']")) { throw "after $pick the page shows: $(Chosen)" }
}
Dev shell input keyevent 4; Start-Sleep 2; Tap 'Properties'; Tap 'Open the skeleton demo'
Row 'demo' 'has:Skeleton demo', 'has:Walking skeleton', 'no:Open the skeleton demo', 'no:Schedule', 'no:Settings'; Dev shell input keyevent 4; Start-Sleep 2
Row 'back' 'has:Properties', 'has:Open the skeleton demo', 'no:Walking skeleton'; Tap 'Open the skeleton demo'
Row 'base' 'has:Walking skeleton', 'has:Address', 'has:Start inspection', 'no:Export PDF'
Row 'visible' 'seen:Skeleton demo', 'seen:Walking skeleton', 'seen:Address'; Tap 'Address'; Enter '1 Example Street'; Tap 'Start inspection'
Row 'step-1' 'has:1 Example Street', 'has:Started ', 'has:Item', 'has:Take photo', 'off:Export PDF'
Negative 'on:Export PDF'
Tap 'Item'; Enter 'Sample wall'; Row 'step-2' 'has:Sample wall', 'off:Export PDF'
Mark 'step-3'; Tap "$([char]0x597D)"; Row 'step-3' 'has:Sample wall', 'on:Export PDF'
