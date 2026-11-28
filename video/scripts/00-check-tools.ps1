# Checks the tools the pipeline needs. Prints one PASS/FAIL line per tool.
. "$PSScriptRoot\_common.ps1"
$ok = $true
if ($Adb -and (Test-Path $Adb)) { Pass "adb $Adb" } else { Fail 'adb not found (Android SDK platform-tools)'; $ok = $false }
if ($Ffmpeg) {
    $filters = & $Ffmpeg -hide_banner -filters 2>$null
    if ($filters -match '\sdrawtext\s') { Pass "ffmpeg $Ffmpeg (drawtext)" } else { Fail 'ffmpeg has no drawtext filter'; $ok = $false }
} else { Fail 'ffmpeg not found; install with: winget install Gyan.FFmpeg'; $ok = $false }
if ($Ffprobe) { Pass "ffprobe $Ffprobe" } else { Fail 'ffprobe not found'; $ok = $false }
if ($Adb) {
    $devices = @(Invoke-Adb devices | Where-Object { $_ -match '\sdevice$' })
    if ($devices.Count -eq 1) { Pass "one device: $($devices[0].Split()[0])" } else { Fail "adb devices: $($devices.Count) device(s), need exactly 1"; $ok = $false }
    $help = Invoke-Adb shell screenrecord --help
    if ($help -match 'bit-rate') { Pass 'screenrecord' } else { Fail 'screenrecord not available'; $ok = $false }
}
if (-not $ok) { exit 1 }
