param(
    [string]$Adb = 'C:/Users/madox/AppData/Local/Android/Sdk/platform-tools/adb.exe',
    [string]$Serial = 'emulator-5556'
)
$ErrorActionPreference = 'Stop'
if ($Serial -notmatch '^emulator-\d+$') { throw 'Usar únicamente el emulador dedicado.' }
$avdName = @(& $Adb -s $Serial shell getprop ro.boot.qemu.avd_name)
if ($LASTEXITCODE -ne 0 -or $avdName[0].Trim() -ne 'Compras_API36') {
    throw 'El AVD no es Compras_API36. No se modificará otro dispositivo.'
}
$root = Split-Path $PSScriptRoot
foreach ($apk in @('app/build/outputs/apk/debug/app-debug.apk', 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk')) {
    & $Adb -s $Serial install -r (Join-Path $root $apk)
    if ($LASTEXITCODE -ne 0) { throw "No se pudo instalar $apk" }
}
& $Adb -s $Serial shell settings put secure show_ime_with_hard_keyboard 1
if ($LASTEXITCODE -ne 0) { throw 'No se pudo habilitar el teclado del emulador.' }
$directory = Join-Path $root 'docs/validation-device'
New-Item -ItemType Directory -Force $directory | Out-Null
$result = (& $Adb -s $Serial shell am instrument -w -r 'com.app.compras.test/com.app.compras.TestRunner') -join "`n"
$instrumentExit = $LASTEXITCODE
$result | Set-Content -Encoding utf8 (Join-Path $directory 'instrumentation.txt')
Write-Output $result
if ($instrumentExit -ne 0 -or $result -notmatch 'OK \(7 tests\)') {
    throw 'La instrumentación no aprobó las siete pruebas; revisar instrumentation.txt.'
}




