param(
    [string]$LogPath = (Join-Path $PSScriptRoot "..\run\client\logs\fml-client-latest.log"),
    [switch]$FailOnThemeWarning
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path -LiteralPath $LogPath)) {
    Write-Error "Startup log not found: $LogPath"
    exit 2
}

$lines = Get-Content -LiteralPath $LogPath -Encoding UTF8
$failures = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]

$projectLog = @($lines | Where-Object {
    $_ -match "\b(WARN|ERROR|FATAL)\].*\[(gtmachinetips|GT-MachineTips)/" -or
    $_ -match "^\s+at com\.kkkxia\.gtmachinetips\." -or
    $_ -match "GT-MachineTips is missing a pack\.mcmeta"
})
if ($projectLog.Count -gt 0) {
    $failures.Add("GT-MachineTips project-level warnings/errors: $($projectLog.Count)")
    $projectLog | Select-Object -First 10 | ForEach-Object { $failures.Add("  $_") }
}

$themeLog = @($lines | Where-Object { $_ -match "Tried to parse UITexture" })
if ($themeLog.Count -gt 0) {
    $message = "MUI2 theme texture warnings: $($themeLog.Count) (known upstream candidate)"
    if ($FailOnThemeWarning) {
        $failures.Add($message)
        $themeLog | Select-Object -First 5 | ForEach-Object { $failures.Add("  $_") }
    } else {
        $warnings.Add($message)
        $themeLog | Select-Object -First 3 | ForEach-Object { $warnings.Add("  $_") }
    }
}

$lifecyclePatterns = @(
    "Sending event FMLPreInitializationEvent to mod gtmachinetips",
    "Sending event FMLInitializationEvent to mod gtmachinetips",
    "Sending event FMLPostInitializationEvent to mod gtmachinetips"
)
foreach ($pattern in $lifecyclePatterns) {
    if (-not ($lines | Where-Object { $_ -like "*$pattern*" } | Select-Object -First 1)) {
        $failures.Add("Missing lifecycle log line: $pattern")
    }
}

if ($warnings.Count -gt 0) {
    Write-Host "Warnings:"
    $warnings | ForEach-Object { Write-Host "  $_" }
}

if ($failures.Count -gt 0) {
    Write-Host "FAILED startup log check:"
    $failures | ForEach-Object { Write-Host "  $_" }
    exit 1
}

Write-Host "PASSED startup log check: $LogPath"
exit 0