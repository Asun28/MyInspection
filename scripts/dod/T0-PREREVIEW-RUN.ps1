# DoD of specs/tasks/T0-PREREVIEW-RUN.md (issue 679). Line 2 is the scaffold DoD prefix, then the card's former dod_command, unchanged.
$ErrorActionPreference='Stop'; $PSNativeCommandUseErrorActionPreference=$true; $t = (& pwsh -NoProfile -File scripts/prereview.ps1 -SelfCheck *>&1 | Out-String); if ($LASTEXITCODE -ne 0 -or -not $t.Contains('[PREREVIEW-SELFCHECK-PASS]')) { exit 1 }
