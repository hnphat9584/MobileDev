# Builds one 1920x1080 clip per recorded segment (build/<id>.mp4, s10 -> s10a/b/c) plus the outro s12.
# Trim points and the checklist tick time come from the structured DEMO log of the chosen take.
param([string]$Only)
. "$PSScriptRoot\_common.ps1"
if (-not $Ffmpeg) { Fail 'ffmpeg not found; install with: winget install Gyan.FFmpeg'; exit 1 }

$build = Join-Path $VideoRoot 'build'
$textDir = Join-Path $VideoRoot 'text'
New-Item -Force -ItemType Directory $build, $textDir | Out-Null
$captions = Read-Json (Join-Path $VideoRoot 'captions.json')
$tempo = Read-Json (Join-Path $VideoRoot 'tempo.json')
$captionHold = [double]$tempo.captionHoldMs * [double]$tempo.speed
$lead = [double]$tempo.recordLeadMs

$style = $captions.style
$bg = $style.background; $ink = $style.ink; $muted = $style.muted; $accent = $style.accent; $off = $style.off
$frameColor = $style.frame; $fw = [int]$style.frameWidth; $radius = [int]$style.radius
$fontBold = 'assets/fonts/geist_semibold.ttf'
$fontRegular = 'assets/fonts/geist_regular.ttf'

function Has([object]$o, [string]$name) { return $null -ne $o -and $null -ne $o.PSObject.Properties[$name] }
function Text([string]$name, [string]$value) {
    Write-Utf8 (Join-Path $textDir "$name.txt") $value
    return "text/$name.txt"
}
function Fmt([double]$v) { return $v.ToString('0.###', [Globalization.CultureInfo]::InvariantCulture) }

# Text files for the checklist and the outro.
for ($i = 0; $i -lt 8; $i++) { Text "check_$($i + 1)" $captions.checklist[$i] | Out-Null }
for ($i = 0; $i -lt $captions.outro.Count; $i++) { Text "outro_$($i + 1)" $captions.outro[$i] | Out-Null }
Text 'label_landscape' $captions.labels.landscape | Out-Null
Text 'label_portrait' $captions.labels.portrait | Out-Null

# Rounded masks (rendered once) for the device frame and the clip inside it.
# Portrait: clip 414x920 in a 446x952 frame. Landscape: clip 1408x634 in a 1440x666 frame.
$layouts = @{
    portrait  = @{ cw = 414; ch = 920; fx = 1920 - 180 - (414 + 2 * $fw); fy = [int]((1080 - (920 + 2 * $fw)) / 2) }
    landscape = @{ cw = 1408; ch = 634; fx = [int]((1920 - (1408 + 2 * $fw)) / 2); fy = 150 }
}
function New-Mask([string]$path, [int]$w, [int]$h, [int]$r) {
    $expr = "if(gt(abs(X-W/2),W/2-$r)*gt(abs(Y-H/2),H/2-$r),if(lte(hypot(abs(X-W/2)-(W/2-$r),abs(Y-H/2)-(H/2-$r)),$r),255,0),255)"
    Push-Location $VideoRoot
    try { & $Ffmpeg -hide_banner -loglevel error -nostats -y -f lavfi -i "color=c=black:s=${w}x${h}:d=1" -vf "format=gray,geq=lum='$expr'" -frames:v 1 $path } finally { Pop-Location }
}
# Background-music credit: Lucide "music" icon (ISC, same set as the app) drawn with GDI+,
# plus a text line. Configured by captions.json "bgm"; omitted when that key is missing.
$bgmFilters = @()
if (Has $captions 'bgm') {
    Add-Type -AssemblyName System.Drawing
    $iconSize = 26
    $scale = $iconSize / 24.0
    $bmp = New-Object System.Drawing.Bitmap $iconSize, $iconSize
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Transparent)
    $hex = $muted -replace '^0x', ''
    $color = [System.Drawing.Color]::FromArgb(255, [Convert]::ToInt32($hex.Substring(0, 2), 16), [Convert]::ToInt32($hex.Substring(2, 2), 16), [Convert]::ToInt32($hex.Substring(4, 2), 16))
    $pen = New-Object System.Drawing.Pen $color, ([single](1.75 * $scale))
    $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    $pts = @(@(9, 18), @(9, 5), @(21, 3), @(21, 16)) | ForEach-Object { New-Object System.Drawing.PointF ([single]($_[0] * $scale)), ([single]($_[1] * $scale)) }
    $g.DrawLines($pen, [System.Drawing.PointF[]]$pts)
    foreach ($c in @(@(6, 18), @(18, 16))) { $g.DrawEllipse($pen, [single](($c[0] - 3) * $scale), [single](($c[1] - 3) * $scale), [single](6 * $scale), [single](6 * $scale)) }
    $g.Dispose()
    $bmp.Save((Join-Path $build 'bgm_icon.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    $bgmText = Text 'bgm' $captions.bgm.text
    $bx = [int]$captions.bgm.x; $by = [int]$captions.bgm.y
    $bgmFilters = @(
        "null[pre];movie=build/bgm_icon.png[ic];[pre][ic]overlay=x=${bx}:y=${by}",
        "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${bgmText}:x=$($bx + $iconSize + 10):y=$($by + 3):fontsize=22:fontcolor=${muted}"
    )
}

foreach ($k in @('portrait', 'landscape')) {
    $l = $layouts[$k]
    New-Mask "build/mask_${k}_clip.png" $l.cw $l.ch ($radius - $fw / 2)
    New-Mask "build/mask_${k}_frame.png" ($l.cw + 2 * $fw) ($l.ch + 2 * $fw) $radius
}

function Get-Take([string]$id) {
    $scene = $captions.scenes.$id
    $raw = Join-Path $VideoRoot 'raw'
    $logs = @(Get-ChildItem (Join-Path $raw "${id}_t*.log") -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.BaseName -replace '^.*_t', '') } -Descending)
    if (Has $scene 'take') { $logs = @($logs | Where-Object { $_.BaseName -eq "${id}_t$($scene.take)" }) }
    foreach ($log in $logs) {
        $lines = @(Get-Content -Encoding UTF8 $log.FullName | Where-Object { $_.Trim() } | ForEach-Object { $_ | ConvertFrom-Json })
        $done = $lines | Where-Object { Has $_ 'done' } | Select-Object -Last 1
        if ($done -and $done.ok) {
            return [pscustomobject]@{ Take = [int]($log.BaseName -replace '^.*_t', ''); Steps = @($lines | Where-Object { (Has $_ 'op') -and $_.seg -ne 'prep' }); Segments = @($done.segments) }
        }
    }
    return $null
}

function Checklist-Filters([int]$doneBefore, [int]$tickLine, [double]$tickAt, [int]$size, [int]$x, [int]$y0, [int]$gap) {
    $parts = @()
    $box = [math]::Round($size * 0.82)
    for ($i = 1; $i -le 8; $i++) {
        $y = $y0 + ($i - 1) * $gap
        $tf = "text/check_$i.txt"
        $tx = $x + $box + [math]::Round($size * 0.55)
        $ty = $y - [math]::Round(($size - $box) / 2) - 1
        if ($i -le $doneBefore) {
            $parts += "drawbox=x=${x}:y=${y}:w=${box}:h=${box}:color=${accent}:t=fill"
            $parts += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${tf}:x=${tx}:y=${ty}:fontsize=${size}:fontcolor=${ink}"
        } elseif ($i -eq $tickLine) {
            $at = Fmt $tickAt
            $parts += "drawbox=x=${x}:y=${y}:w=${box}:h=${box}:color=${off}:t=2:enable='lt(t,$at)'"
            $parts += "drawbox=x=${x}:y=${y}:w=${box}:h=${box}:color=${accent}:t=fill:enable='gte(t,$at)'"
            $parts += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${tf}:x=${tx}:y=${ty}:fontsize=${size}:fontcolor=${off}:enable='lt(t,$at)'"
            $parts += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${tf}:x=${tx}:y=${ty}:fontsize=${size}:fontcolor=${ink}:enable='gte(t,$at)'"
        } else {
            $parts += "drawbox=x=${x}:y=${y}:w=${box}:h=${box}:color=${off}:t=2"
            $parts += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${tf}:x=${tx}:y=${ty}:fontsize=${size}:fontcolor=${off}"
        }
    }
    return $parts
}

function Device-Chain($l, [double]$start, [double]$dur) {
    # Clip trimmed by filter (screenrecord clips are VFR and may hold one frame), masked to
    # rounded corners; the frame is a solid colour with the larger rounded mask.
    return "[1:v]fps=30,tpad=stop_mode=clone:stop_duration=30,trim=start=$(Fmt $start):duration=$(Fmt $dur),setpts=PTS-STARTPTS," +
        "scale=$($l.cw):$($l.ch),setsar=1,format=rgba[c0];[4:v]format=gray[cm];[c0][cm]alphamerge[clip];" +
        "[2:v]format=rgba[f0];[3:v]format=gray[fm];[f0][fm]alphamerge[frame]"
}
function Device-Overlay($l) {
    return "[0:v][frame]overlay=x=$($l.fx):y=$($l.fy):shortest=1[b];[b][clip]overlay=x=$($l.fx + $fw):y=$($l.fy + $fw):shortest=1"
}

function Invoke-Render([string]$name, [string[]]$inputs, [string]$graph, [double]$duration) {
    $filterPath = Join-Path $build "$name.filter.txt"
    Write-Utf8 $filterPath $graph
    $out = "build/$name.mp4"
    Push-Location $VideoRoot
    try {
        $ffArgs = @('-hide_banner', '-loglevel', 'error', '-nostats', '-y') + $inputs +
            @('-/filter_complex', "build/$name.filter.txt", '-map', '[v]', '-t', (Fmt $duration), '-r', '30',
              '-c:v', 'libx264', '-crf', '18', '-preset', 'medium', '-pix_fmt', 'yuv420p', '-an', $out)
        & $Ffmpeg @ffArgs
        if ($LASTEXITCODE -ne 0) { throw "ffmpeg failed for $name" }
    } finally { Pop-Location }
    $d = Get-Duration (Join-Path $VideoRoot $out)
    Write-Output ("{0} -> build/{0}.mp4 {1:N1}s OK" -f $name, $d)
}

$ids = @($captions.order)
if ($Only) { $ids = @($Only) }
$maxDone = 0
$failed = 0
foreach ($id in @($captions.order)) {
    $scene = $captions.scenes.$id
    $newTick = if ([int]$scene.checklistDone -gt $maxDone) { [int]$scene.checklistDone } else { 0 }
    $doneBefore = if ($newTick) { $newTick - 1 } else { $maxDone }
    $maxDone = [math]::Max($maxDone, [int]$scene.checklistDone)
    if ($ids -notcontains $id) { continue }

    $take = Get-Take $id
    if (-not $take) {
        if (@($captions.optional) -contains $id) { Write-Output "SKIP $id (optional, no passing take)"; continue }
        Fail "$id has no take with every expect OK"; $failed++; continue
    }
    $title = Text "${id}_title" $scene.title
    $subs = @(); for ($i = 0; $i -lt @($scene.sub).Count; $i++) { $subs += Text "${id}_sub$($i + 1)" @($scene.sub)[$i] }
    $tickSeg = if (Has $scene 'tickSeg') { $scene.tickSeg } else { 'a' }
    $multi = $take.Segments.Count -gt 1

    foreach ($seg in $take.Segments) {
        $clip = "raw/${id}_t$($take.Take)_$seg.mp4"
        $probe = Get-Probe (Join-Path $VideoRoot $clip)
        $video = $probe.streams | Where-Object codec_type -eq 'video' | Select-Object -First 1
        $clipDur = Get-Duration (Join-Path $VideoRoot $clip)
        $landscape = [int]$video.width -gt [int]$video.height
        $steps = @($take.Steps | Where-Object { $_.seg -eq $seg })
        $work = @($steps | Where-Object { $_.op -ne 'segment' })
        if ($seg -eq 'a') {
            $start = [math]::Max(0, ([double]$work[0].t0 - $captionHold - 300)) / 1000
        } else {
            $start = [math]::Max(0, $lead - 300) / 1000
        }
        if (Has $scene 'trimStart') { $start = [double]$scene.trimStart }
        $last = $steps[-1]
        $endMs = if (Has $last 't2') { [math]::Max([double]$last.t1 + 1000, [double]$last.t2 + 400) } else { [double]$last.t1 + 1000 }
        $end = $endMs / 1000
        if (Has $scene 'trimEnd') { $end = [double]$scene.trimEnd }
        $dur = $end - $start

        $tickAt = 9999
        if ($newTick -and $seg -eq $tickSeg) {
            $tickStep = if (Has $scene 'tickStep') { $steps | Where-Object { $_.step -eq $scene.tickStep } | Select-Object -First 1 }
                        else { $steps | Where-Object { @($_.expect).Count -gt 0 } | Select-Object -First 1 }
            $tickAt = [math]::Max(0.1, [double]$tickStep.t1 / 1000 - $start)
        }
        # Segments before the tick segment show the line unticked (tick time beyond the clip).
        $tickLine = $newTick
        $before = $doneBefore

        $name = if ($multi) { "$id$seg" } else { $id }
        $fadeOut = Fmt ($dur - 0.25)
        $textAlpha = "alpha='min(1,t/0.25)'"
        $chain = @()
        if ($landscape) {
            $l = $layouts.landscape
            $chain += (Device-Chain $l $start $dur)
            $chain += (Device-Overlay $l)
            $chain += "drawtext=expansion=none:fontfile=${fontBold}:textfile=${title}:x=(w-text_w)/2:y=835:fontsize=48:fontcolor=${accent}:$textAlpha"
            if ($subs.Count -gt 0) {
                $line = (@($scene.sub) -join ('   ' + [char]0x00B7 + '   '))
                $joined = Text "${id}_subline" $line
                $chain += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=${joined}:x=(w-text_w)/2:y=905:fontsize=30:fontcolor=${muted}:$textAlpha"
            }
            $chain += "drawtext=expansion=none:fontfile=${fontBold}:textfile=text/label_landscape.txt:x=(w-text_w)/2:y=70:fontsize=34:fontcolor=${accent}:enable='lt(t,1.2)'"
        } else {
            $l = $layouts.portrait
            $chain += (Device-Chain $l $start $dur)
            $chain += (Device-Overlay $l)
            if ($id -eq 's00') {
                $a = "alpha='if(lt(t,0.25),t/0.25,if(lt(t,3.75),1,max(0,(4-t)/0.25)))'"
                $chain += "drawtext=expansion=none:fontfile=${fontBold}:textfile=${title}:x=140:y=420:fontsize=72:fontcolor=${accent}:$a"
                for ($i = 0; $i -lt $subs.Count; $i++) { $chain += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=$($subs[$i]):x=140:y=$(530 + 50 * $i):fontsize=36:fontcolor=${muted}:$a" }
            } else {
                $chain += (Checklist-Filters $before $tickLine $tickAt 22 140 90 34)
                $chain += "drawtext=expansion=none:fontfile=${fontBold}:textfile=${title}:x=140:y=430:fontsize=60:fontcolor=${accent}:$textAlpha"
                for ($i = 0; $i -lt $subs.Count; $i++) { $chain += "drawtext=expansion=none:fontfile=${fontRegular}:textfile=$($subs[$i]):x=140:y=$(520 + 46 * $i):fontsize=32:fontcolor=${muted}:$textAlpha" }
                if ($multi -and $seg -ne 'a') {
                    $chain += "drawtext=expansion=none:fontfile=${fontBold}:textfile=text/label_portrait.txt:x=140:y=370:fontsize=30:fontcolor=${accent}:enable='lt(t,1.2)'"
                }
            }
        }
        $chain += $bgmFilters
        $chain += "fade=t=in:d=0.25:color=${bg}"
        $chain += "fade=t=out:st=${fadeOut}:d=0.25:color=${bg},format=yuv420p[v]"
        # First element ends with a label; the rest form one comma-joined chain.
        $graph = $chain[0] + ";`n" + ($chain[1..($chain.Count - 1)] -join ",`n")
        $kind = if ($landscape) { 'landscape' } else { 'portrait' }
        $inputs = @('-f', 'lavfi', '-i', "color=c=${bg}:s=1920x1080:r=30:d=$(Fmt $dur)", '-i', $clip,
            '-f', 'lavfi', '-i', "color=c=${frameColor}:s=$($l.cw + 2 * $fw)x$($l.ch + 2 * $fw):r=30:d=$(Fmt $dur)",
            '-loop', '1', '-i', "build/mask_${kind}_frame.png", '-loop', '1', '-i', "build/mask_${kind}_clip.png")
        try { Invoke-Render $name $inputs $graph $dur } catch { Fail $_.Exception.Message; $failed++ }
    }
}

if (-not $Only -or $Only -eq 's12') {
    $chain = @("[0:v]null")
    $chain += (Checklist-Filters 8 0 0 30 140 300 52)
    $ys = @(400, 490, 550)
    for ($i = 0; $i -lt $captions.outro.Count; $i++) {
        $font = if ($i -eq 0) { $fontBold } else { $fontRegular }
        $size = if ($i -eq 0) { 60 } else { 34 }
        $color = if ($i -eq 0) { $accent } else { $ink }
        $chain += "drawtext=expansion=none:fontfile=${font}:textfile=text/outro_$($i + 1).txt:x=1000:y=$($ys[$i]):fontsize=${size}:fontcolor=${color}"
    }
    $chain += $bgmFilters
    $chain += "fade=t=in:d=0.25:color=${bg}"
    $chain += "fade=t=out:st=5.75:d=0.25:color=${bg},format=yuv420p[v]"
    $graph = $chain -join ",`n"
    try { Invoke-Render 's12' @('-f', 'lavfi', '-i', "color=c=${bg}:s=1920x1080:r=30:d=6") $graph 6 } catch { Fail $_.Exception.Message; $failed++ }
}
if ($failed) { exit 1 }
