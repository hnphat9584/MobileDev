# Concatenates build/*.mp4 in scene order and adds background music (if video/assets/music/music.mp3 exists).
. "$PSScriptRoot\_common.ps1"
if (-not $Ffmpeg) { Fail 'ffmpeg not found; install with: winget install Gyan.FFmpeg'; exit 1 }
$build = Join-Path $VideoRoot 'build'
$out = Join-Path $VideoRoot 'out'
New-Item -Force -ItemType Directory $out | Out-Null
$captions = Read-Json (Join-Path $VideoRoot 'captions.json')

$parts = @()
foreach ($id in @($captions.order) + @('s12')) {
    $single = Join-Path $build "$id.mp4"
    if (Test-Path $single) { $parts += "$id.mp4"; continue }
    $segs = @(Get-ChildItem (Join-Path $build "$id[a-z].mp4") -ErrorAction SilentlyContinue | Sort-Object Name)
    if ($segs.Count) { $parts += $segs | ForEach-Object Name; continue }
    if (@($captions.optional) -contains $id) { continue }
    Fail "missing build/$id.mp4 (run 03-build-scenes.ps1)"; exit 1
}
Write-Utf8 (Join-Path $build 'concat.txt') ((($parts | ForEach-Object { "file '$_'" }) -join "`n") + "`n")

Push-Location $VideoRoot
try {
    & $Ffmpeg -hide_banner -loglevel error -nostats -y -f concat -safe 0 -i build/concat.txt -c copy build/video_only.mp4
    if ($LASTEXITCODE -ne 0) {
        Write-Output 'WARN concat copy failed, re-encoding'
        & $Ffmpeg -hide_banner -loglevel error -nostats -y -f concat -safe 0 -i build/concat.txt -r 30 -c:v libx264 -crf 18 -preset medium -pix_fmt yuv420p -an build/video_only.mp4
        if ($LASTEXITCODE -ne 0) { Fail 'concat failed'; exit 1 }
    }
    $d = [double](Get-Probe 'build/video_only.mp4').format.duration
    $music = 'assets/music/music.mp3'
    if (Test-Path $music) {
        $fadeAt = ($d - 3).ToString('0.###')
        & $Ffmpeg -hide_banner -loglevel error -nostats -y -i build/video_only.mp4 -stream_loop -1 -i $music `
            -filter_complex "[1:a]volume=0.25,afade=t=in:d=1.5,afade=t=out:st=${fadeAt}:d=3[a]" `
            -map 0:v -map '[a]' -c:v copy -c:a aac -b:a 192k -t $d.ToString('0.###') -movflags +faststart out/cinema-map-demo.mp4
    } else {
        Write-Output 'WARN no music at video/assets/music/music.mp3; output has no audio'
        & $Ffmpeg -hide_banner -loglevel error -nostats -y -i build/video_only.mp4 -c copy -movflags +faststart out/cinema-map-demo.mp4
    }
    if ($LASTEXITCODE -ne 0) { Fail 'final mux failed'; exit 1 }
    $p = Get-Probe 'out/cinema-map-demo.mp4'
    $v = $p.streams | Where-Object codec_type -eq 'video' | Select-Object -First 1
    $t = [TimeSpan]::FromSeconds([double]$p.format.duration)
    Write-Output ("out/cinema-map-demo.mp4 {0}:{1:00} {2}x{3} OK" -f [int][math]::Floor($t.TotalMinutes), $t.Seconds, $v.width, $v.height)
} finally { Pop-Location }
