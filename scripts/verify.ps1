param(
    [switch]$Connected,
    [switch]$SkipScreenshots
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$gradleWrapper = Join-Path $projectRoot 'gradlew.bat'
$verificationDir = Join-Path $projectRoot 'build\verification'
$reportPath = Join-Path $verificationDir 'verification-report.md'

if (-not (Test-Path -LiteralPath $gradleWrapper)) {
    throw "Gradle wrapper not found: $gradleWrapper"
}

$androidStudioJava = 'C:\Program Files\Android\Android Studio\jbr'
if (-not $env:JAVA_HOME -and (Test-Path -LiteralPath $androidStudioJava)) {
    $env:JAVA_HOME = $androidStudioJava
}

$defaultAndroidSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if (-not $env:ANDROID_HOME -and (Test-Path -LiteralPath $defaultAndroidSdk)) {
    $env:ANDROID_HOME = $defaultAndroidSdk
}

New-Item -ItemType Directory -Force -Path $verificationDir | Out-Null
$results = [System.Collections.Generic.List[object]]::new()

function Invoke-Gate {
    param(
        [Parameter(Mandatory)][string]$Name,
        [Parameter(Mandatory)][scriptblock]$Action
    )

    Write-Host "`n== $Name ==" -ForegroundColor Cyan
    $started = Get-Date
    try {
        & $Action
        if ($LASTEXITCODE -ne 0) {
            throw "$Name exited with code $LASTEXITCODE"
        }
        $results.Add([pscustomobject]@{
            Name = $Name
            Status = 'PASS'
            Seconds = [math]::Round(((Get-Date) - $started).TotalSeconds, 2)
            Detail = ''
        })
    } catch {
        $results.Add([pscustomobject]@{
            Name = $Name
            Status = 'FAIL'
            Seconds = [math]::Round(((Get-Date) - $started).TotalSeconds, 2)
            Detail = $_.Exception.Message
        })
        throw
    }
}

Push-Location $projectRoot
try {
    Invoke-Gate 'Unit and Robolectric UI tests' {
        & $gradleWrapper testDebugUnitTest --stacktrace
    }

    if ($SkipScreenshots) {
        $results.Add([pscustomobject]@{
            Name = 'Screenshot regression'
            Status = 'SKIPPED'
            Seconds = 0
            Detail = 'Skipped by explicit -SkipScreenshots option.'
        })
    } else {
        Invoke-Gate 'Screenshot regression' {
            & $gradleWrapper verifyRoborazziDebug --stacktrace
        }
    }

    Invoke-Gate 'Lint' {
        & $gradleWrapper lintDebug --stacktrace
    }

    Invoke-Gate 'Coverage report' {
        & $gradleWrapper jacocoTestReport --stacktrace
    }

    Invoke-Gate 'Debug APK' {
        & $gradleWrapper assembleDebug --stacktrace
    }

    Invoke-Gate 'Whitespace and patch hygiene' {
        & git diff --check
    }

    if ($Connected) {
        Invoke-Gate 'Connected device tests' {
            & $gradleWrapper connectedDebugAndroidTest --stacktrace
        }
    } else {
        $results.Add([pscustomobject]@{
            Name = 'Connected device tests'
            Status = 'SKIPPED'
            Seconds = 0
            Detail = 'Run verify.ps1 -Connected when a stable device or emulator is available.'
        })
    }
} finally {
    Pop-Location

    $lines = [System.Collections.Generic.List[string]]::new()
    $lines.Add('# Verification report')
    $lines.Add('')
    $lines.Add("Generated: $((Get-Date).ToString('yyyy-MM-dd HH:mm:ss zzz'))")
    $lines.Add('')
    $lines.Add('| Gate | Status | Seconds | Detail |')
    $lines.Add('|---|---:|---:|---|')
    foreach ($result in $results) {
        $detail = ($result.Detail -replace '\|', '\|') -replace "`r?`n", ' '
        $lines.Add("| $($result.Name) | $($result.Status) | $($result.Seconds) | $detail |")
    }
    $lines | Set-Content -LiteralPath $reportPath -Encoding utf8
    Write-Host "`nReport: $reportPath" -ForegroundColor Green
}

