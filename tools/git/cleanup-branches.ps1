# Deletes GitHub branches that are no longer needed (owner approval 2026-12-11). Run it in the owner's clone:
#   Set-Location D:\MavenMC
#   powershell -ExecutionPolicy Bypass -File tools\git\cleanup-branches.ps1
# A branch is deleted only if its last commit is older than 2 hours (so running work of other chats is never touched)
# and one of these holds:
#   1. it is fully contained in main (merged), or
#   2. every commit on it is already in main with the same change (rebased or cherry-picked), or
#   3. it is a diagnostic branch (bench/, tools/, debug/, release-check/) older than one day.
# Branches with work that is not in main stay. The script lists everything first and asks before deleting.
# (Claude cannot delete branches itself: the Claude workspace may not delete anything on GitHub.)
$ErrorActionPreference = 'Continue'
git fetch --prune --quiet origin
$now = Get-Date
$delete = @()
$keep = 0
foreach ($line in (git for-each-ref --format='%(refname:short)|%(committerdate:iso-strict)' refs/remotes/origin)) {
    $parts = $line -split '\|', 2
    $ref = $parts[0]
    if (-not $ref.StartsWith('origin/')) { continue }
    $name = $ref.Substring(7)
    if ($name -eq 'main' -or $name -eq 'HEAD') { continue }
    $age = $now - [DateTime]::Parse($parts[1])
    if ($age.TotalHours -lt 2) { $keep++; continue }
    git merge-base --is-ancestor $ref origin/main
    $merged = ($LASTEXITCODE -eq 0)
    $sameChanges = $false
    if (-not $merged) { $sameChanges = -not ((git cherry origin/main $ref) -match '^\+') }
    $diagnostic = ($name -match '^(bench|tools|debug|release-check)/') -and $age.TotalDays -ge 1
    if ($merged -or $sameChanges -or $diagnostic) { $delete += $name } else { $keep++ }
}
Write-Host "Branches to delete: $($delete.Count)   kept (own work or recent): $keep"
$delete | ForEach-Object { Write-Host "  $_" }
if ($delete.Count -eq 0) { exit 0 }
if ((Read-Host "Delete these $($delete.Count) branches on GitHub? (j/n)") -ne 'j') { Write-Host 'Nothing deleted.'; exit 0 }
for ($i = 0; $i -lt $delete.Count; $i += 50) {
    $chunk = $delete[$i..([Math]::Min($i + 49, $delete.Count - 1))]
    git push --quiet origin --delete @chunk
}
git fetch --prune --quiet origin
Write-Host "Done: $($delete.Count) branches deleted."
