#requires -Version 7
# Device-free checks of scripts/ui-verify-android.ps1: the once and above check kinds, texts with quotes and Tap (T0-UI-VERIFY-ORDER-COUNT, T0-UI-VERIFY-XPATH-LITERAL).
# It writes crafted dumps, runs the driver with -Assert per case, runs Tap with its device calls mocked, and prints one line per case.
$ErrorActionPreference = 'Stop'; $driver = Join-Path $PSScriptRoot 'ui-verify-android.ps1'; $dir = Join-Path ([IO.Path]::GetTempPath()) "ui-checks-$([guid]::NewGuid())"
$nodes = @(('Top', '[0,100][500,200]'), ('Bottom', '[0,300][500,400]'), ('Touch', '[0,400][500,500]'), ('Overlap', '[0,350][500,450]'), ('Twin', '[0,600][500,700]'), ('Twin', '[0,800][500,900]'), ('Flat', '[0,1000][500,1000]'), ('Row 1', '[0,1100][500,1200]'), ('Row 10', '[0,1300][500,1400]'), ('Thin', '[100,1500][100,1600]'), ('End', '[0,1700][500,1800]'))
$xml = '<hierarchy><node text="" bounds="[0,0][1080,2400]">' + (($nodes | ForEach-Object { "<node text=`"$($_[0])`" bounds=`"$($_[1])`"/>" }) -join '') + '</node></hierarchy>'
$cases = @(('above ordered', 'above:Top|Bottom', 0), ('above touching', 'above:Bottom|Touch', 0), ('above reversed', 'above:Bottom|Top', 1), ('above overlapping', 'above:Bottom|Overlap', 1),
  ('above first missing', 'above:Gone|Bottom', 1), ('above second missing', 'above:Top|Gone', 1), ('above first ambiguous', 'above:Twin|Row 10', 1), ('above second ambiguous', 'above:Top|Twin', 1),
  ('above first flat', 'above:Flat|Row 10', 1), ('above first thin', 'above:Thin|End', 1), ('above second flat', 'above:Top|Flat', 1), ('above second thin', 'above:Top|Thin', 1),
  ('once one', 'once:Top', 0), ('once zero', 'once:Gone', 1), ('once two', 'once:Twin', 1), ('once prefix', 'once:Row 1', 1), ('once longer prefix', 'once:Row 10', 0), ('seen refused', 'seen:Top', 3))
$bad = 0; New-Item -ItemType Directory $dir | Out-Null # a new directory: it fails if the path exists, so the cleanup below deletes only its own
$run = { param($tag, $c) # one -Assert run of the driver on the dump in $dir
  $o = "$(& pwsh -NoProfile -NonInteractive -File $driver -Out $dir -Assert $c[1] 2>&1)".Trim(); $rc = $LASTEXITCODE
  $want = switch ($c[2]) { 0 { '' } 1 { "ASSERT FALSE $($c[1])" } 3 { "ASSERT REFUSED $($c[1]) " } }
  $ok = $rc -eq $c[2] -and $(if ($c[2] -eq 3) { $o.StartsWith($want) } else { $o -eq $want }); if (-not $ok) { $script:bad++ }
  "$tag $($c[0]) | $($c[1]) | exit $rc | $(if ($ok) { 'PASS' } else { "FAIL, expected exit $($c[2]): $o" })"
}
try {
  [IO.File]::WriteAllText((Join-Path $dir 'ui.xml'), $xml); foreach ($c in $cases) { & $run 'CASE' $c }
  # Texts with quotes: Find and FindAll must write a valid XPath literal for a single quote, a double quote and both.
  [IO.File]::WriteAllText((Join-Path $dir 'ui.xml'), '<hierarchy><node text="" bounds="[0,0][1080,2400]"><node text="Owner''s room" bounds="[0,100][500,200]"/><node text="It''s &quot;ok&quot;" bounds="[0,300][500,400]"/><node text="Say &quot;hi&quot;" bounds="[0,500][500,600]"/></node></hierarchy>')
  $quotes = @(('single quote', "once:Owner's", 0), ('both quotes', 'above:It''s "ok"|Say "hi"', 0), ('double quote', 'above:Say "hi"|Owner''s', 1), ('has single quote', "has:Owner's", 0), ('has double quote', 'has:Say "hi"', 0),
    ('has both quotes', 'has:It''s "ok"', 0), ('has missing quoted prefix', "has:Owner's hall", 1), ('no present', "no:Owner's", 1), ('no missing', 'no:It''s "bad"', 0))
  foreach ($c in $quotes) { & $run 'QUOTE' $c }
  # Tap: the driver functions without its start-up lines, then mocks of Dump, Dev and Start-Sleep. It must tap the middle of the first clickable ancestor.
  foreach ($s in [Management.Automation.Language.Parser]::ParseFile($driver, [ref]$null, [ref]$null).EndBlock.Statements) { if ($s -is [Management.Automation.Language.FunctionDefinitionAst]) { . ([scriptblock]::Create($s.Extent.Text)) } }
  function Dump { $script:ui = [xml]'<hierarchy><node text="" bounds="[0,0][1080,2400]"><node clickable="true" bounds="[0,1000][1080,1200]"><node text="Owner''s room" bounds="[40,1050][500,1150]"/></node><node clickable="true" bounds="[0,1300][1080,1500]"><node text="Owner''s room 2" bounds="[40,1350][500,1450]"/></node></node></hierarchy>' }; function Dev { $script:taps += , "$args" }; function NoSleep { }; Set-Alias Start-Sleep NoSleep
  $taps = @(); try { Tap "Owner's room" } catch { $taps += "error: $_" }; $ok = "$taps" -eq 'shell input tap 540 1100'; if (-not $ok) { $bad++ }
  "TAP first match, clickable ancestor | Tap Owner's room | $($taps -join '; ') | $(if ($ok) { 'PASS' } else { 'FAIL, expected shell input tap 540 1100' })"
} finally { Remove-Item -LiteralPath $dir -Recurse -Force -ErrorAction Ignore }
if ($bad) { "[UI-CHECKS-FAIL] $bad failed checks"; exit 1 }; "[UI-CHECKS-PASS] $($cases.Count + $quotes.Count + 1) cases"
