#requires -Version 7
# Runs the function Card of ui-verify-main-screen.ps1 on a simulated property list and reads the limit of the recorder in the driver, without a device. One CASE line per case; exit 1 when a case fails.
$ErrorActionPreference = 'Stop'; $flow = [Management.Automation.Language.Parser]::ParseFile("$PSScriptRoot\ui-verify-main-screen.ps1", [ref]$null, [ref]$null)
. ([scriptblock]::Create($flow.Find({ param($n) $n -is [Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -eq 'Card' }, $true).Extent.Text))
Set-Alias Start-Sleep Out-Null; function Await { Dump }; function Seen($n) { -not $n.SelectSingleNode('ancestor::node[@cut]') }; function XPathLiteral([string]$t) { "'$t'" }
function Dump { $script:ui = [xml]"<list>$(($at..[Math]::Min($at + 3, $count) | ForEach-Object { "<node content-desc='P$_'$(if ($_ -eq $at + 3 -and $_ -lt $count) { " cut='1'" })><node text='$(if ($_ -le $drafts) { 'Draft inspection' } else { 'No inspection' })'/><node text='Open property'/></node>" }) -join '')</list>" } # three cards fit on the page, and the fourth is cut off unless it is the last one
function Dev { $script:swipes++; $by = if ([int]$args[4] -lt [int]$args[6]) { -3 } else { 2 }; $script:at = [Math]::Max(1, [Math]::Min($count - 3, $at + $by)) } # a quick swipe towards the top moves three cards, a slow one down two
$bad = 0; function Case([string]$name, [int]$cards, [int]$withDraft, [int]$from, [scriptblock]$run, [string]$want) { $script:count = $cards; $script:drafts = $withDraft; $script:at = $from; $script:swipes = 0; $script:passed = @(); $got = try { & $run } catch { "$_" }; $ok = "$got" -ceq $want; if (-not $ok) { $script:bad++ }; "CASE $name | $got | $(if ($ok) { 'PASS' } else { "FAIL, want $want" })" }
Case 'the first card, from the end of a long list' 60 25 57 { Card 'Draft inspection' 'P1' -Top; "$($passed[0]) at $at" } 'P1 at 1'
Case 'the first card, from the top' 60 25 1 { Card 'Draft inspection' 'P1' -Top; "$($passed[0]) at $at, few swipes: $($swipes -le 8)" } 'P1 at 1, few swipes: True'
Case 'the first card of a short list' 4 1 1 { Card 'Draft inspection' 'P1' -Top; "$($passed[0]) at $at" } 'P1 at 1'
Case 'two searches in a row, a card with a draft and then one without' 60 25 57 { Card 'Draft inspection' 'P1' -Top; Card 'Open property' 'P26'; "$([array]::IndexOf($passed, 'P1')) before P26: $([array]::IndexOf($passed, 'P26') -gt 0)" } '0 before P26: True'
Case 'a card that is cut off at the edge of the page' 60 25 1 { Card 'Draft inspection' 'P4'; "P4 at $at" } 'P4 at 3'
Case 'a card that is not in the list' 10 2 7 { Card 'Draft inspection' 'P99' -Top } 'no card of P99 shows Draft inspection'
Case 'the recorder of the driver has no time limit' 1 0 1 { [regex]::Match([IO.File]::ReadAllText("$PSScriptRoot\ui-verify-android.ps1"), 'screenrecord --time-limit \d+ ').Value } 'screenrecord --time-limit 0 '
if ($bad) { "[UI-FLOW-CHECKS-FAIL] $bad of 7 cases"; exit 1 }; '[UI-FLOW-CHECKS-PASS] 7 cases'
