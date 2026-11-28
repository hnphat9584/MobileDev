# Restores emulator settings saved by 01-prepare-device.ps1 and leaves System UI demo mode.
. "$PSScriptRoot\_common.ps1"
$backupPath = Join-Path $VideoRoot 'build\device-settings-backup.json'
Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command exit | Out-Null
Invoke-Adb shell cmd notification set_dnd off | Out-Null
if (Test-Path $backupPath) {
    $data = Read-Json $backupPath
    foreach ($p in $data.PSObject.Properties) {
        $parts = $p.Name.Split(' ')
        if ($p.Name -eq 'uimode night') {
            $mode = if ($p.Value -match 'yes') { 'yes' } elseif ($p.Value -match 'auto') { 'auto' } else { 'no' }
            Invoke-Adb shell cmd uimode night $mode | Out-Null
        } elseif ($p.Value -eq 'null' -or -not $p.Value) {
            Invoke-Adb shell settings delete $parts[0] $parts[1] | Out-Null
        } else {
            Invoke-Adb shell settings put $parts[0] $parts[1] $p.Value | Out-Null
        }
    }
    Remove-Item $backupPath
    Pass 'device restored'
} else {
    Write-Output 'WARN no backup found; left demo mode and DND only'
}
