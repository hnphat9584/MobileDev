# Automated checks of the finished video. Never looks at frames: uses JSON, logs, ffprobe and
# analysis filters. Writes out/video-report.md and out/chapters.txt.
. "$PSScriptRoot\_common.ps1"
if (-not $Ffmpeg) { Fail 'ffmpeg not found; install with: winget install Gyan.FFmpeg'; exit 1 }
$out = Join-Path $VideoRoot 'out'
$build = Join-Path $VideoRoot 'build'
$final = Join-Path $out 'cinema-map-demo.mp4'
$rows = New-Object System.Collections.Generic.List[object]
function Add-Row([string]$check, [string]$status, [string]$detail) {
    $rows.Add([pscustomobject]@{ Check = $check; Status = $status; Detail = $detail })
}
function Has([object]$o, [string]$name) { return $null -ne $o -and $null -ne $o.PSObject.Properties[$name] }

# 1. Configuration
try {
    $captions = Read-Json (Join-Path $VideoRoot 'captions.json')
    Read-Json (Join-Path $VideoRoot 'tempo.json') | Out-Null
    Get-ChildItem (Join-Path $VideoRoot 'scenes\*.json') | ForEach-Object { Read-Json $_.FullName | Out-Null }
    $tags = @($captions.order | ForEach-Object { @($captions.scenes.$_.tags) } | Select-Object -Unique)
    $need = 'pan', 'zoom', 'select', 'sheet', 'sync', 'filter', 'reset', 'rotate'
    $missing = @($need | Where-Object { $tags -notcontains $_ })
    $bom = @(Get-ChildItem (Join-Path $VideoRoot 'text\*.txt') | Where-Object {
        $b = [IO.File]::ReadAllBytes($_.FullName); $b.Length -ge 3 -and $b[0] -eq 0xEF -and $b[1] -eq 0xBB -and $b[2] -eq 0xBF })
    if ($missing.Count -eq 0 -and $bom.Count -eq 0) { Add-Row 'Configuration' 'PASS' 'JSON parses, 8/8 tags, text files without BOM' }
    else { Add-Row 'Configuration' 'FAIL' "missing tags: $($missing -join ','); BOM files: $($bom.Count)" }
} catch { Add-Row 'Configuration' 'FAIL' $_.Exception.Message }

# 2. Functional evidence from the chosen takes
$evidence = @{}
$bad = @()
foreach ($id in @($captions.order)) {
    $scene = $captions.scenes.$id
    $logs = @(Get-ChildItem (Join-Path $VideoRoot "raw\${id}_t*.log") -ErrorAction SilentlyContinue | Sort-Object { [int]($_.BaseName -replace '^.*_t', '') } -Descending)
    if (Has $scene 'take') { $logs = @($logs | Where-Object { $_.BaseName -eq "${id}_t$($scene.take)" }) }
    $chosen = $null
    foreach ($log in $logs) {
        $lines = @(Get-Content -Encoding UTF8 $log.FullName | Where-Object { $_.Trim() } | ForEach-Object { $_ | ConvertFrom-Json })
        $done = $lines | Where-Object { Has $_ 'done' } | Select-Object -Last 1
        if ($done -and $done.ok) { $chosen = $lines; break }
    }
    if (-not $chosen) { if (@($captions.optional) -notcontains $id) { $bad += "$id no passing take" }; continue }
    foreach ($s in $chosen | Where-Object { (Has $_ 'op') -and $_.seg -ne 'prep' -and $_.ok }) {
        foreach ($e in @($s.expect)) { $evidence["$id|$e"] = $true; $evidence["*|$($e -replace '=.*','=')"] = $true; $evidence["*|$e"] = $true }
    }
}
$required = @('*|seatFixedOnScreen=', '*|scaleAtMax', '*|scaleAtMin', 's05|selected+J7', '*|emptyState=visible', 's09|stateSameAsBefore', 's10|stateSameAsBefore')
$lack = @($required | Where-Object { -not $evidence.ContainsKey($_) })
if ($bad.Count -eq 0 -and $lack.Count -eq 0) { Add-Row 'Functional evidence' 'PASS' 'every expect OK; zoom focus, min/max, select after zoom, empty state, state kept on reset and rotation' }
else { Add-Row 'Functional evidence' 'FAIL' (($bad + $lack) -join '; ') }

if (-not (Test-Path $final)) {
    Add-Row 'Output file' 'FAIL' 'out/cinema-map-demo.mp4 missing (run 04-assemble.ps1)'
} else {
    $p = Get-Probe $final
    $v = $p.streams | Where-Object codec_type -eq 'video' | Select-Object -First 1
    $a = @($p.streams | Where-Object codec_type -eq 'audio')
    $d = [double]$p.format.duration

    # 3. Duration
    if ($d -lt 60 -or $d -gt 300) { Add-Row 'Total duration' 'FAIL' ('{0:N1}s (must be 60-300s)' -f $d) }
    elseif ($d -lt 150 -or $d -gt 210) { Add-Row 'Total duration' 'WARN' ('{0:N1}s (target 150-210s)' -f $d) }
    else { Add-Row 'Total duration' 'PASS' ('{0:N1}s' -f $d) }

    # 4. Format
    $fps = $v.r_frame_rate
    $fmtOk = $v.width -eq 1920 -and $v.height -eq 1080 -and $v.codec_name -eq 'h264' -and $v.pix_fmt -eq 'yuv420p' -and $fps -eq '30/1'
    $fmt = "$($v.width)x$($v.height) $($v.codec_name) $($v.pix_fmt) $fps"
    if (-not $fmtOk) { Add-Row 'Format' 'FAIL' $fmt }
    elseif ($a.Count -eq 1 -and $a[0].codec_name -eq 'aac') { Add-Row 'Format' 'PASS' "$fmt + aac" }
    else { Add-Row 'Format' 'WARN' "$fmt, no aac audio stream (music missing)" }

    # 5. Scene lengths and chapters
    $chapters = @(); $clock = 0.0; $sceneBad = @()
    $parts = Get-Content (Join-Path $build 'concat.txt') | ForEach-Object { $_ -replace "^file '(.*)'$", '$1' }
    foreach ($part in $parts) {
        $sd = Get-Duration (Join-Path $build $part)
        $id = $part -replace '[a-z]?\.mp4$', ''
        $max = if ($id -eq 's00' -or $id -eq 's12') { 8 } else { 30 }
        $isSeg = $part -match '^s\d\d[a-z]\.mp4$'
        $min = if ($isSeg) { 1 } else { 3 }
        if ($sd -lt $min -or $sd -gt $max) { $sceneBad += ('{0} {1:N1}s' -f $part, $sd) }
        if (-not $isSeg -or $part -match 'a\.mp4$') {
            $label = if ($id -eq 's12') { $captions.labels.outroChapter } else { $captions.scenes.$id.chapter }
            $t = [TimeSpan]::FromSeconds($clock)
            $chapters += ('{0}:{1:00} {2}' -f [int][math]::Floor($t.TotalMinutes), $t.Seconds, $label)
        }
        $clock += $sd
    }
    Write-Utf8 (Join-Path $out 'chapters.txt') (($chapters -join "`n") + "`n")
    if ($sceneBad.Count -eq 0) { Add-Row 'Scene lengths' 'PASS' "$($parts.Count) parts in range; chapters.txt written" }
    else { Add-Row 'Scene lengths' 'FAIL' ($sceneBad -join '; ') }

    # 6-8. Analysis filters (stderr filtered to the lines that matter)
    Push-Location $out
    try {
        $log = & $Ffmpeg -hide_banner -nostats -i 'cinema-map-demo.mp4' -vf 'blackdetect=d=0.3:pix_th=0.10' -an -f null - 2>&1 | ForEach-Object { "$_" }
    } finally { Pop-Location }
    $black = @($log | Select-String 'black_start')
    if ($black.Count -eq 0) { Add-Row 'Black frames' 'PASS' '0 segments' } else { Add-Row 'Black frames' 'FAIL' (($black | Select-Object -First 3) -join ' | ') }

    # Freeze is measured per scene on the phone-clip area only: the clip covers about a fifth of
    # the 1920x1080 frame, so a seat tap or a popover is below the noise floor of the full frame.
    $freeze = @(); $clock = 0.0
    foreach ($part in $parts) {
        $file = Join-Path $build $part
        $sd = Get-Duration $file
        $id = $part -replace '[a-z]?\.mp4$', ''
        $crop = if ($id -eq 's12') { $null } elseif ($part -match '^s\d\db\.mp4$') { 'crop=1440:648:240:150' } else { 'crop=438:972:1302:54' }
        if ($crop) {
            Push-Location $build
            try { $flog = & $Ffmpeg -hide_banner -nostats -i $part -vf "$crop,freezedetect=n=0.003:d=6" -an -f null - 2>&1 | ForEach-Object { "$_" } } finally { Pop-Location }
            $flog | Select-String 'freeze_start' | ForEach-Object {
                $at = $clock + [double]($_ -replace '.*freeze_start:\s*', '')
                $freeze += ('{0} at {1:N1}s' -f $part, $at)
            }
        }
        $clock += $sd
    }
    if ($freeze.Count -eq 0) { Add-Row 'Freeze > 6s' 'PASS' '0 segments (phone area, per scene)' } else { Add-Row 'Freeze > 6s' 'FAIL' ($freeze -join ', ') }

    if ($a.Count -gt 0) {
        $vol = & $Ffmpeg -hide_banner -nostats -i $final -vn -af volumedetect -f null - 2>&1 | ForEach-Object { "$_" } | Select-String 'mean_volume'
        $mean = [double](($vol -replace '.*mean_volume:\s*', '') -replace '\s*dB.*', '')
        if ($mean -ge -30 -and $mean -le -14) { Add-Row 'Volume' 'PASS' "mean $mean dB" } else { Add-Row 'Volume' 'FAIL' "mean $mean dB (want -30 to -14)" }
    } else { Add-Row 'Volume' 'WARN' 'no audio stream' }
}

$lines = @('# Video report', '', "Generated: $((Get-Date).ToString('yyyy-MM-dd HH:mm:ss zzz'))", '', '| Check | Status | Detail |', '|---|---|---|')
$rows | ForEach-Object { $lines += "| $($_.Check) | $($_.Status) | $($_.Detail -replace '\|', '/') |" }
New-Item -Force -ItemType Directory $out | Out-Null
Write-Utf8 (Join-Path $out 'video-report.md') (($lines -join "`n") + "`n")
$rows | ForEach-Object { Write-Output ("{0,-5} {1}: {2}" -f $_.Status, $_.Check, $_.Detail) }
if (@($rows | Where-Object Status -eq 'FAIL').Count -gt 0) { exit 1 }
