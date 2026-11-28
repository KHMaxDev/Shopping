param(
    [string]$Adb = 'C:/Users/madox/AppData/Local/Android/Sdk/platform-tools/adb.exe',
    [string]$Serial = 'emulator-5556',
    [ValidateRange(3, 50)][int]$Runs = 30
)
$ErrorActionPreference = 'Stop'
if ($Serial -notmatch '^emulator-\d+$') { throw 'Usar únicamente el emulador dedicado.' }
$avdName = & $Adb -s $Serial emu avd name
if ($avdName[0].Trim() -ne 'Compras_API36') { throw 'El AVD no es Compras_API36. No se modificará otro dispositivo.' }
$component = 'com.app.compras.benchmark/com.app.compras.MainActivity'
$measurements = @()
for ($index = 1; $index -le $Runs; $index++) {
    $result = (& $Adb -s $Serial shell am start -W -S -n $component) -join "`n"
    if ($LASTEXITCODE -ne 0 -or $result -notmatch 'Status: ok') { throw "No se pudo iniciar la app: $result" }
    if ($result -notmatch 'TotalTime:\s*(\d+)') { throw "Falta TotalTime: $result" }
    $measurements += [pscustomobject]@{ run = $index; totalTimeMs = [int]$Matches[1] }
    Start-Sleep -Milliseconds 1000
}
$values = @($measurements.totalTimeMs | Sort-Object)
$summary = [ordered]@{
    collectedAt = [DateTimeOffset]::Now.ToString('o')
    serial = $Serial
    avd = 'Compras_API36'
    variant = 'benchmark (release configuration, development signature)'
    metric = 'am start -W TotalTime; first display, not full data readiness'
    conditions = 'Process stopped before each start; warm OS caches; emulator, not physical reference hardware'
    n = $Runs
    medianMs = if ($Runs % 2) { $values[[int][Math]::Floor($Runs / 2)] } else { ($values[$Runs / 2 - 1] + $values[$Runs / 2]) / 2 }
    p95Ms = $values[[int][Math]::Ceiling($Runs * 0.95) - 1]
    minMs = $values[0]
    maxMs = $values[-1]
    samples = $measurements
}
$directory = Join-Path $PSScriptRoot '../docs/validation-device'
New-Item -ItemType Directory -Force $directory | Out-Null
$summary | ConvertTo-Json -Depth 5 | Set-Content -Encoding utf8 (Join-Path $directory 'startup.json')
$summary | Select-Object n, medianMs, p95Ms, minMs, maxMs | Format-List
