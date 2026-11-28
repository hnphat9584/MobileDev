# Records one scene (or all non-optional scenes) with the scripted instrumented test.
param([string]$Scene, [switch]$All, [switch]$Install)
. "$PSScriptRoot\_common.ps1"


$installed = (Invoke-Adb shell pm list packages "$AppId") -match "package:$AppId.test"
if ($Install -or -not $installed) {
    Push-Location $RepoRoot
    try { & .\gradlew.bat -q installDebug installDebugAndroidTest; if ($LASTEXITCODE -ne 0) { throw 'gradle install failed' } } finally { Pop-Location }
}

$optional = @('s11')
$ids = if ($All) {
    Get-ChildItem (Join-Path $VideoRoot 'scenes\s*.json') | Sort-Object Name | ForEach-Object BaseName | Where-Object { $optional -notcontains $_ }
} elseif ($Scene) { @($Scene) } else { throw 'Use -Scene <id> or -All' }

$raw = Join-Path $VideoRoot 'raw'
New-Item -Force -ItemType Directory $raw | Out-Null
$failures = 0

foreach ($id in $ids) {
    Invoke-Adb shell mkdir -p /data/local/tmp/demo /sdcard/demo | Out-Null
    Invoke-Adb shell "rm -f /sdcard/demo/${id}_*.mp4" | Out-Null
    Invoke-Adb push (Join-Path $VideoRoot 'tempo.json') /data/local/tmp/demo/tempo.json 2>&1 | Out-Null
    Invoke-Adb push (Join-Path $VideoRoot "scenes\$id.json") "/data/local/tmp/demo/$id.json" 2>&1 | Out-Null
    Invoke-Adb shell pm clear $AppId | Out-Null
    Invoke-Adb shell settings put system user_rotation 0 | Out-Null
    Invoke-Adb logcat -c | Out-Null

    $result = Invoke-Adb shell am instrument -w -e sceneId $id -e class com.example.cinemamap.demo.DemoSceneTest "$AppId.test/androidx.test.runner.AndroidJUnitRunner" 2>&1
    $resultLine = ($result | Where-Object { $_ -match 'OK \(|FAILURES|Error|Exception' } | Select-Object -First 1)

    $take = 1 + @(Get-ChildItem (Join-Path $raw "${id}_t*.log") -ErrorAction SilentlyContinue).Count
    $lines = @(Invoke-Adb logcat -d -s DEMO:I | ForEach-Object { if ($_ -match '(\{.*\})\s*$') { $Matches[1] } })
    Write-Utf8 (Join-Path $raw "${id}_t$take.log") (($lines -join "`n") + "`n")

    $clips = @()
    foreach ($seg in 'a', 'b', 'c', 'd') {
        $remote = "/sdcard/demo/${id}_$seg.mp4"
        $exists = Invoke-Adb shell "ls $remote 2>/dev/null"
        if (-not $exists) { continue }
        $local = Join-Path $raw "${id}_t${take}_$seg.mp4"
        Invoke-Adb pull $remote $local 2>&1 | Out-Null
        Invoke-Adb shell rm -f $remote | Out-Null
        $clips += $local
    }

    $steps = $lines | ForEach-Object { $_ | ConvertFrom-Json } | Where-Object { $_.PSObject.Properties['op'] -and $_.seg -ne 'prep' }
    $done = $lines | ForEach-Object { $_ | ConvertFrom-Json } | Where-Object { $_.PSObject.Properties['done'] } | Select-Object -Last 1
    $problems = @()
    foreach ($clip in $clips) {
        if ($Ffprobe) {
            $p = Get-Probe $clip
            $v = $p.streams | Where-Object codec_type -eq 'video' | Select-Object -First 1
            $d = Get-Duration $clip
            $size = "$($v.width)x$($v.height)"
            if (($d -le 1 -and (Get-Item $clip).Length -lt 20000) -or ($size -ne '1080x2400' -and $size -ne '2400x1080')) { $problems += "$(Split-Path $clip -Leaf) $size $($d)s" }
        } elseif ((Get-Item $clip).Length -lt 10000) { $problems += "$(Split-Path $clip -Leaf) too small" }
    }

    $badStep = $steps | Where-Object { -not $_.ok } | Select-Object -First 1
    if ($done -and $done.ok -and $clips.Count -gt 0 -and $problems.Count -eq 0) {
        $total = 0.0; foreach ($c in $clips) { if ($Ffprobe) { $total += Get-Duration $c } }
        $dur = if ($Ffprobe) { ' {0:N1}s,' -f $total } else { '' }
        Write-Output ("{0} t{1}:{2} {3}/{4} expect OK, {5} segment(s)" -f $id, $take, $dur, $done.expectOk, $done.expectTotal, $clips.Count)
    } else {
        $failures++
        if ($badStep) {
            $why = if ($badStep.PSObject.Properties['error']) { $badStep.error } else { ($badStep.failed -join ',') }
            Write-Output ("{0} t{1}: FAIL step {2} {3} {4} ({5})" -f $id, $take, $badStep.step, $badStep.op, $badStep.arg, $why)
        } elseif ($problems.Count -gt 0) {
            Write-Output ("{0} t{1}: FAIL clip {2}" -f $id, $take, ($problems -join '; '))
        } else {
            Write-Output ("{0} t{1}: FAIL {2}" -f $id, $take, $resultLine)
        }
    }
}
if ($failures -gt 0) { exit 1 }
