# Emülatörü pencere olmadan başlatır ve Android açılışı bitene kadar bekler.
# İlk açılış çok uzun sürebilir (bir denemede 14 dakika), sonrakiler çok daha hızlıdır.
param(
    [string]$Name = 'qa_api35',
    [string]$AvdHome = '',
    [int]$TimeoutMinutes = 20
)
$ErrorActionPreference = 'Stop'
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
if ($AvdHome) { $env:ANDROID_AVD_HOME = $AvdHome }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
Start-Process (Join-Path $sdk 'emulator\emulator.exe') -WindowStyle Hidden -ArgumentList @(
    '-avd', $Name, '-no-window', '-no-audio', '-no-boot-anim', '-no-snapshot-save', '-gpu', 'swiftshader_indirect')
# cihaz açılana kadar adb stderr'e 'no emulators found' yazar: beklenen durum, hata değil
$ErrorActionPreference = 'Continue'
$deadline = (Get-Date).AddMinutes($TimeoutMinutes)
while ((Get-Date) -lt $deadline) {
    $booted = & $adb -e shell getprop sys.boot_completed 2>$null
    if ("$booted".Trim() -eq '1') { "Booted: $(& $adb -e shell getprop ro.product.model)"; exit 0 }
    Start-Sleep -Seconds 5
}
throw "The emulator did not boot within $TimeoutMinutes minutes"
