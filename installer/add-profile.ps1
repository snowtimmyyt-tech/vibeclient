param([string]$McDir, [string]$GameDir, [string]$VersionId)
$ErrorActionPreference = 'Stop'
$path = Join-Path $McDir 'launcher_profiles.json'
Copy-Item $path "$path.before-vibeclient" -Force
$json = [IO.File]::ReadAllText($path) | ConvertFrom-Json
if (-not $json.profiles) { $json | Add-Member -NotePropertyName profiles -NotePropertyValue ([pscustomobject]@{}) -Force }
$now = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
$p = [pscustomobject]@{
    name = 'VIBECLIENT'; type = 'custom'; icon = 'Grass'
    created = $now; lastUsed = $now
    lastVersionId = $VersionId; gameDir = $GameDir
}
$json.profiles | Add-Member -NotePropertyName vibeclient -NotePropertyValue $p -Force
[IO.File]::WriteAllText($path, ($json | ConvertTo-Json -Depth 32), (New-Object Text.UTF8Encoding $false))
