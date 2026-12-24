# DoD of specs/tasks/T0-SELFTEST-ARTIFACT-DIAGNOSIS.md (issue #663). It runs four regions of scripts/selftest.ps1,
# extracted verbatim, each with one injected fault: a child start delay for t26 and close-std, a read-only verdict
# for 17ib and a missing link for t27, whose one failure message must name the path state. A fifth region runs
# Test-ScaffoldPathUnsafe of scripts/review.ps1 against a shadowed Get-Item, and Get-SelftestPathState against a
# directory, a junction, a failed lookup and a throwing Get-Item. -Only runs a subset, for mutant runs.
param([string[]]$Only = @())
$Only = @($Only -split ','); if ($Only | Where-Object { $_ -notin 'close-std', '17ib', 't27', 't26', 'probe' }) { Write-Host '[DOD-FAIL] unknown region'; exit 1 }
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$RepoRoot = (Get-Location).Path
$src = Get-Content -LiteralPath (Join-Path $RepoRoot 'scripts/selftest.ps1')
$script:msgs = [System.Collections.Generic.List[string]]::new()
function Fail([string]$Message) { $script:msgs.Add($Message) }
function Get-Region([scriptblock]$From, [scriptblock]$To) {
  $a = [Array]::FindIndex($src, [Predicate[string]]$From)
  $b = if ($a -ge 0) { [Array]::FindIndex($src, $a + 1, [Predicate[string]]$To) } else { -1 }
  if ($b -lt 0) { Write-Host '[DOD-FAIL] a region anchor of scripts/selftest.ps1 moved'; exit 1 }
  $src[$a..($b - 1)] -join "`n"
}
function Set-Fault([string]$Text, [string]$Old, [string]$New) {
  if ([regex]::Matches($Text, [regex]::Escape($Old)).Count -ne 1) { Write-Host "[DOD-FAIL] fault anchor not unique: $Old"; exit 1 }
  $Text.Replace($Old, $New)
}
function Invoke-Region([string]$Name, [string]$Text, [string[]]$MustMatch) {
  if ($Only -and $Name.Split(' ')[0] -notin $Only) { return }
  $script:msgs.Clear(); $sw = [Diagnostics.Stopwatch]::StartNew()
  $threw = ''; try { . ([scriptblock]::Create($Text)) } catch { $threw = " [REGION-THREW] $($_.Exception.Message)" }
  $all = $script:msgs -join ' || '
  $ok = (-not $threw) -and $(if ($MustMatch) { $script:msgs.Count -eq 1 -and -not @($MustMatch | Where-Object { $all -notmatch $_ }) } else { $script:msgs.Count -eq 0 })
  Write-Host "  $Name $(if ($ok) { 'OK' } else { 'FAIL' }) ($([Math]::Round($sw.Elapsed.TotalSeconds, 1))s):$threw $all"
  if (-not $ok) { $script:bad += $Name }
}
$script:bad = @()
. ([scriptblock]::Create((Get-Region { param($l) $l.StartsWith('function New-ReviewFixtureRepo(') } { param($l) $l.StartsWith('# T45-W7SHIPCARD') })))
. ([scriptblock]::Create((Get-Region { param($l) $l.StartsWith('$RootIgnore = @(') } { $true })))
$sd = Join-Path ([System.IO.Path]::GetTempPath()) "dod-663-$PID"; New-Item -ItemType Directory -Force $sd | Out-Null
Set-Variable seedSkip ($RootIgnore + @('_local', 'CLAUDE.md')); Set-Variable tAllOk $true; Set-Variable fail $false; Set-Variable dlProblem $null   # read by the regions
$ast = [System.Management.Automation.Language.Parser]::ParseFile((Join-Path $RepoRoot 'scripts/task.ps1'), [ref]$null, [ref]$null)
. ([scriptblock]::Create((@($ast.FindAll({ param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -in @('Initialize-CiContainment', 'Invoke-ExternalBeforeDeadline') }, $true)) | ForEach-Object { $_.Extent.Text }) -join "`n"))
$savedFault = $env:SCAFFOLD_CI_CONTAINMENT_FAULT
try {
  $dlRoot = Join-Path $sd 'close-std'; New-Item -ItemType Directory -Force $dlRoot | Out-Null
  . ([scriptblock]::Create((Get-Region { param($l) $l.Contains('$waitGone = {') } { $true })))
  $env:SCAFFOLD_CI_CONTAINMENT_FAULT = $null; [void](Invoke-ExternalBeforeDeadline -Command 'cmd.exe' -Arguments @('/d', '/c', 'exit', '0') -Deadline ([DateTimeOffset]::UtcNow.AddSeconds(60)) -WorkingDirectory $dlRoot)
  $cs = Get-Region { param($l) $l.Contains('TerminateJobObject') } { param($l) $l.Contains('# stdout/stderr') }
  Invoke-Region 'close-std (7 s start delay)' ((Set-Fault $cs 'param($M);Add-Type' 'param($M);Start-Sleep -Seconds 7;Add-Type') + "`nif (`$dlProblem) { Fail `"T37-CIGATE/DEADLINE: `$dlProblem`" }") @()
  $ib = Get-Region { param($l) $l.Contains('$ibRoot = Join-Path') } { param($l) $l -ceq '}' }
  $ib = Set-Fault $ib '    $ibAllOk = $true' "    `$ibCases = @(`$ibCases | Where-Object { `$_.id -eq 'T900-IB-NODIFF' }); `$ibAllOk = `$true"
  $ib = Set-Fault $ib 'Set-Content -Path `$o -Encoding utf8 }' 'Set-Content -Path `$o -Encoding utf8; Set-ItemProperty -LiteralPath `$o -Name IsReadOnly -Value `$true }'
  Invoke-Region '17ib NODIFF (read-only verdict)' $ib @('^Gate 17ib\(T900-IB-NODIFF\): review\.ps1 exited 1 - ', "Status lines: .*\[R3-VERDICT-WRITE-FAILED\] Could not write the normalized verdict to '[^']+': UnauthorizedAccessException 0x80070005 \(console only, locale-dependent: [^|)]*\S[^|)]*\)", 'Verdict file: state=file attrs=[^|]*ReadOnly[^|]* len=\d+ open=0x80070005 \S')
  $t27 = Get-Region { param($l) $l.StartsWith('    # t27: ') } { param($l) $l.StartsWith('    # t29: ') }
  $t27 = Set-Fault $t27 '      foreach ($case27 in $cases27) {' "      foreach (`$case27 in @(`$cases27 | Where-Object { `$_.Tag -eq 'counter-read' })) {"
  $t27 = Set-Fault $t27 '        $before27 = Get-T27Fingerprint $targetDir27' '        Remove-T27Link $leaf27; $before27 = Get-T27Fingerprint $targetDir27'
  Invoke-Region 't27 counter-read (link removed)' $t27 @('^\u95F817t\(t27:counter-read\)\uFF1Areparse boundary did not take the declared path \(exit=0/1, reviewer calls=1/0, ', 'Leaf before: state=missing\. Leaf after: state=missing\. ', 'Status lines: \[R3-[^|]*( \| \[R3-[^|]*)*\. Output tail:\s*\S')
  $t26 = Get-Region { param($l) $l.StartsWith('    # t26: ') } { param($l) $l.StartsWith('    # t27: ') }
  Invoke-Region 't26 (5 s start delay in timeout mode)' (Set-Fault $t26 '$calls = Join-Path $env:REVIEW_WT' "if ((Get-Content -LiteralPath (Join-Path `$env:REVIEW_WT 'review-mode.txt') -Raw).Trim() -eq 'timeout') { Start-Sleep -Seconds 5 }; `$calls = Join-Path `$env:REVIEW_WT") @()
  $rv = [System.Management.Automation.Language.Parser]::ParseFile((Join-Path $RepoRoot 'scripts/review.ps1'), [ref]$null, [ref]$null)
  $probe = @($rv.FindAll({ param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -eq 'Test-ScaffoldPathUnsafe' }, $true))[0].Extent.Text
  $probe += "`n`$miss = @(Test-ScaffoldPathUnsafe -Path (Join-Path `$sd 'missing') -StopAt `$sd 6>&1)`nfunction Get-Item { [CmdletBinding()] param([string]`$LiteralPath, [switch]`$Force) Write-Error -Exception ([System.IO.IOException]::new('injected sharing violation', -2147024864)) }"
  $probe += "`n`$busy = @(Test-ScaffoldPathUnsafe -Path (Join-Path `$sd 'busy') -StopAt `$sd 6>&1)`nFail `"missing=`$(`$miss -join ' / ') busy=`$(`$busy -join ' / ')`""
  $link = Join-Path $sd 'link'; New-Item -ItemType Junction -Path $link -Target $dlRoot | Out-Null
  $probe += "`n`$states = @(Get-SelftestPathState 'busy'); function Get-Item { throw 'injected' }; `$states += Get-SelftestPathState 'throws'; Remove-Item function:Get-Item"
  $probe += "`n`$states += (Get-SelftestPathState `$dlRoot), (Get-SelftestPathState `$link)`nif ((`$states -join ' ; ') -notmatch '^state=lookup-error IOException 0x80070020 ; state=unknown RuntimeException ; state=directory [^;]*; state=reparse [^;]*`$') { Fail `"states: `$(`$states -join ' ; ')`" }"
  Invoke-Region 'probe (Get-Item sharing violation)' $probe @("^missing=False busy=\s*\[R3-PATH-PROBE-ERROR\] Get-Item '[^']+busy' failed: IOException 0x80070020 \(console only, locale-dependent: injected sharing violation\)\. .* / False$")
} finally {
  $env:SCAFFOLD_CI_CONTAINMENT_FAULT = $savedFault
  Remove-Item -LiteralPath $sd -Recurse -Force -ErrorAction SilentlyContinue
}
if ($script:bad) { Write-Host "[DOD-FAIL] $($script:bad -join '; ')"; exit 1 }
Write-Host "[DOD-REGIONS-PASS] $(if ($Only) { $Only -join ',' } else { 'close-std,17ib,t27,t26,probe' })"
exit 0
