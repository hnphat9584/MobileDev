# Prepares the emulator for recording. Saves old values first; 99-restore-device.ps1 puts them back.
. "$PSScriptRoot\_common.ps1"
$build = Join-Path $VideoRoot 'build'
New-Item -Force -ItemType Directory $build | Out-Null
$backupPath = Join-Path $build 'device-settings-backup.json'

$wanted = [ordered]@{
    'system show_touches' = '1'
    'system pointer_location' = '0'
    'global window_animation_scale' = '1.0'
    'global transition_animation_scale' = '1.0'
    'global animator_duration_scale' = '1.0'
    'system accelerometer_rotation' = '0'
    'system user_rotation' = '0'
    'global sysui_demo_allowed' = '1'
}

if (-not (Test-Path $backupPath)) {
    $backup = [ordered]@{}
    foreach ($key in $wanted.Keys) { $p = $key.Split(' '); $backup[$key] = "$(Invoke-Adb shell settings get $p[0] $p[1])".Trim() }
    $backup['uimode night'] = "$(Invoke-Adb shell cmd uimode night)".Trim()
    Write-Utf8 $backupPath ($backup | ConvertTo-Json)
}

foreach ($key in $wanted.Keys) { $p = $key.Split(' '); Invoke-Adb shell settings put $p[0] $p[1] $wanted[$key] | Out-Null }
Invoke-Adb shell cmd uimode night no | Out-Null
$dnd = Invoke-Adb shell cmd notification set_dnd priority 2>&1
if ($LASTEXITCODE -ne 0) { Write-Output "WARN dnd: $dnd" }

$demo = @(
    'enter',
    'clock -e hhmm 1930',
    'battery -e level 100 -e plugged false',
    'network -e wifi show -e level 4 -e mobile hide',
    'notifications -e visible false'
)
foreach ($cmd in $demo) {
    $parts = $cmd.Split(' ')
    $out = Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command @parts 2>&1
    if ($LASTEXITCODE -ne 0) { Write-Output "WARN demo $cmd" }
}

$ok = $true
foreach ($key in $wanted.Keys) {
    $p = $key.Split(' ')
    $now = "$(Invoke-Adb shell settings get $p[0] $p[1])".Trim()
    if ([double]::Parse($now, [Globalization.CultureInfo]::InvariantCulture) -ne [double]::Parse($wanted[$key], [Globalization.CultureInfo]::InvariantCulture)) { Fail "$key=$now"; $ok = $false }
}
if ($ok) { Pass 'device prepared' } else { exit 1 }
