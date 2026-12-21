<#
.SYNOPSIS
  Warns about a new T0 or T1 card registered with run records (issue #667). Always exits 0.
  Reads the specs/tasks/T0-*.md and T1-*.md files that the change adds (diff-filter A, renames detected).
  Prints [CARD-REG-PREMATURE] for each "## PR summary" or "## Attempt evidence" heading outside a fence.
  -Base/-Head: merge base to -Head. -Commit: first parent to the commit. -Staged: HEAD to the index.
#>
[CmdletBinding()]
param([string]$Base = '', [string]$Head = '', [string]$Commit = '', [switch]$Staged)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
function Invoke-Git { $out = & git @args 2>$null; if ($LASTEXITCODE -ne 0) { throw "git $args failed (exit $LASTEXITCODE)" }; $out }
try {
    if ($Staged) { $null = Invoke-Git rev-parse --verify HEAD; $range = @('--cached', 'HEAD'); $rev = '' }
    elseif ($Commit) { $rev = Invoke-Git rev-parse --verify "$Commit^{commit}"; $range = @((Invoke-Git rev-parse --verify "$rev^1"), $rev) }
    elseif ($Base -and $Head) { $rev = Invoke-Git rev-parse --verify "$Head^{commit}"; $range = @((Invoke-Git merge-base $Base $rev), $rev) }
    else { throw 'no comparison: pass -Base and -Head, -Commit, or -Staged' }
    $added = @(Invoke-Git diff --name-only --diff-filter=A -M @range | Where-Object { $_ -match '^specs/tasks/T[01]-[^/]+\.md$' })
    $found = @(foreach ($path in $added) {
            $fence = ''; $n = 0
            foreach ($line in @(Invoke-Git show "${rev}:$path")) {
                $n++
                if ($line -match '^ {0,3}(`{3,}|~{3,})') {
                    if (-not $fence) { $fence = $Matches[1] }
                    elseif ($Matches[1][0] -eq $fence[0] -and $Matches[1].Length -ge $fence.Length) { $fence = '' }
                }
                elseif (-not $fence -and $line -match '^ {0,3}##[ \t]+(PR summary|Attempt evidence)\s*$') {
                    "::warning::[CARD-REG-PREMATURE] ${path}:${n}: ## $($Matches[1])"
                }
            }
        })
}
catch { Write-Host "::warning::[CARD-REG-UNAVAILABLE] $($_.Exception.Message)"; exit 0 }
$found | ForEach-Object { Write-Host $_ }
Write-Host "[CARD-REG-REPORT] added=$($added.Count) findings=$($found.Count)"
exit 0
