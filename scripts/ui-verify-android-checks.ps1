#requires -Version 7
# Device-free checks of the once and above check kinds of scripts/ui-verify-android.ps1 (T0-UI-VERIFY-ORDER-COUNT).
# It writes one crafted dump, runs the driver with -Assert per case, and prints one CASE line per case.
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
  # Texts with quotes: FindAll must build a valid XPath literal for a single quote, a double quote and both.
  [IO.File]::WriteAllText((Join-Path $dir 'ui.xml'), '<hierarchy><node text="" bounds="[0,0][1080,2400]"><node text="Owner''s room" bounds="[0,100][500,200]"/><node text="It''s &quot;ok&quot;" bounds="[0,300][500,400]"/><node text="Say &quot;hi&quot;" bounds="[0,500][500,600]"/></node></hierarchy>')
  foreach ($c in @(('single quote', "once:Owner's", 0), ('both quotes', 'above:It''s "ok"|Say "hi"', 0), ('double quote', 'above:Say "hi"|Owner''s', 1))) { & $run 'QUOTE' $c }
} finally { Remove-Item -LiteralPath $dir -Recurse -Force -ErrorAction Ignore }
if ($bad) { "[UI-CHECKS-FAIL] $bad failed checks"; exit 1 }; "[UI-CHECKS-PASS] $($cases.Count) cases"
