# Shared paths and helpers for the demo-video pipeline. Keep this file ASCII-only (PowerShell 5.1).
Set-StrictMode -Version Latest
$VideoRoot = Split-Path $PSScriptRoot -Parent
$RepoRoot = Split-Path $VideoRoot -Parent
$AppId = 'com.example.cinemamap'
$Utf8NoBom = New-Object System.Text.UTF8Encoding $false

$Adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if (-not (Test-Path $Adb)) { $Adb = (Get-Command adb -ErrorAction SilentlyContinue).Source }

function Find-Tool([string]$Name) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $link = Join-Path $env:LOCALAPPDATA "Microsoft\WinGet\Links\$Name.exe"
    if (Test-Path $link) { return $link }
    $pkg = Get-ChildItem (Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Packages') -Directory -Filter 'Gyan.FFmpeg*' -ErrorAction SilentlyContinue |
        ForEach-Object { Get-ChildItem $_.FullName -Recurse -Filter "$Name.exe" -ErrorAction SilentlyContinue } | Select-Object -First 1
    if ($pkg) { return $pkg.FullName }
    return $null
}
$Ffmpeg = Find-Tool 'ffmpeg'
$Ffprobe = Find-Tool 'ffprobe'

if (-not $env:JAVA_HOME) {
    $jbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr }
}

function Invoke-Adb { $ErrorActionPreference = 'Continue'; & $Adb @args 2>&1 | ForEach-Object { "$_" } }
function Pass([string]$Message) { Write-Output "PASS $Message" }
function Fail([string]$Message) { Write-Output "FAIL $Message" }
function Read-Json([string]$Path) { Get-Content -Raw -Encoding UTF8 $Path | ConvertFrom-Json }
function Write-Utf8([string]$Path, [string]$Text) { [IO.File]::WriteAllText($Path, $Text, $Utf8NoBom) }

function Get-Probe([string]$File) {
    $json = & $Ffprobe -v error -show_entries 'stream=codec_type,codec_name,width,height,pix_fmt,r_frame_rate' -show_entries 'format=duration' -of json $File
    return ($json -join "`n") | ConvertFrom-Json
}
[Threading.Thread]::CurrentThread.CurrentCulture = [Globalization.CultureInfo]::InvariantCulture

# screenrecord only writes frames when the screen changes, so a static clip may report no
# duration. Fall back to the last packet time, then to 0.
function Get-Duration([string]$File) {
    $p = Get-Probe $File
    $d = 0.0
    if ($p.format.PSObject.Properties["duration"] -and [double]::TryParse("$($p.format.duration)", [ref]$d)) { return $d }
    $last = & $Ffprobe -v error -select_streams v:0 -show_entries packet=pts_time -of csv=p=0 $File | Where-Object { $_ -match '^[0-9.]+$' } | Select-Object -Last 1
    if ($last) { return [double]$last }
    return 0.0
}
