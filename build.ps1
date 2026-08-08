# Generic Forge/Gradle mod build script (Windows / PowerShell) - reusable template
#
# HOW TO USE FOR A NEW MOD PROJECT:
#   Copy this file into the new project's root folder (next to its build.gradle) and
#   rename it to "build.ps1". No edits needed for typical Forge 1.18-1.20 projects -
#   it auto-detects the required Java version and manages Gradle for you.
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File build.ps1
#   powershell -ExecutionPolicy Bypass -File build.ps1 -Task runClient
#   powershell -ExecutionPolicy Bypass -File build.ps1 -JavaVersion 17 -GradleVersion 8.14.2
#
# What it does:
#   1. Checks for a matching JDK. Tries winget if missing, otherwise prints a manual install link.
#   2. Checks for Gradle. Prefers the project's own gradlew.bat wrapper if present; otherwise
#      uses Gradle on PATH, or downloads a pinned version if neither is available.
#   3. Runs "gradle <Task>" (default: build) and lists the output jar in build\libs\.
#
# This script does not hardcode a project name and auto-detects the required Java version
# from build.gradle (JavaLanguageVersion.of(NN)) or gradle.properties (java_version=NN)
# when -JavaVersion is not given.

param(
    [string]$JavaVersion = "",
    [string]$GradleVersion = "8.14.2",
    [string]$Task = "build"
)

$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptDir

# ---------------------------------------------------------------------------
# 0. Figure out which Java version this project needs, unless the caller
#    already specified one with -JavaVersion.
# ---------------------------------------------------------------------------
if (-not $JavaVersion) {
    $JavaVersion = "17"
    foreach ($candidate in @("build.gradle", "gradle.properties")) {
        $path = Join-Path $scriptDir $candidate
        if (Test-Path -LiteralPath $path) {
            $text = Get-Content -LiteralPath $path -Raw
            if ($text -match 'JavaLanguageVersion\.of\((\d+)\)') {
                $JavaVersion = $Matches[1]
                break
            }
            if ($text -match '(?m)^\s*java_version\s*=\s*(\d+)\s*$') {
                $JavaVersion = $Matches[1]
                break
            }
        }
    }
}

Write-Host "== 1/3: Checking Java $JavaVersion ==" -ForegroundColor Cyan

function Test-JavaMatchesVersion($javaExe, $version) {
    # Local override: with the global $ErrorActionPreference = "Stop", stderr output from a
    # native command (like "java -version", which normally prints its banner to stderr) gets
    # turned into a terminating error as soon as it's captured via 2>&1. This override is
    # function-scoped only and does not affect the rest of the script.
    $ErrorActionPreference = "Continue"
    try {
        $out = & $javaExe -version 2>&1 | Out-String
        return $out -match "`"$version\."
    } catch {
        return $false
    }
}

function Find-JavaByVersion($version) {
    $roots = @(
        "Z:\Claude\Tools\Java",
        "C:\Program Files\Eclipse Adoptium",
        "C:\Program Files\Java",
        "C:\Program Files\Microsoft",
        "C:\Program Files\Zulu",
        "$env:LOCALAPPDATA\Programs\Eclipse Adoptium"
    )
    foreach ($root in $roots) {
        if (Test-Path -LiteralPath $root) {
            $matches = @(Get-ChildItem -LiteralPath $root -Recurse -Filter "java.exe" -ErrorAction SilentlyContinue)
            foreach ($m in $matches) {
                if ($m.FullName -like "*jdk*$version*" -or $m.FullName -like "*jdk-$version*") {
                    return $m.FullName
                }
            }
        }
    }
    return $null
}

$javaOk = $false

# 1) Already on PATH?
if (Test-JavaMatchesVersion "java" $JavaVersion) {
    Write-Host "Java $JavaVersion is already on PATH."
    $javaOk = $true
}

# 2) Not on PATH (common right after a winget install, since PATH changes need a new
#    process/login to propagate). Search common install locations instead of relying on PATH.
if (-not $javaOk) {
    $foundPath = Find-JavaByVersion $JavaVersion
    if ($foundPath -and (Test-JavaMatchesVersion $foundPath $JavaVersion)) {
        $jdkBin = Split-Path $foundPath -Parent
        $jdkHome = Split-Path $jdkBin -Parent
        $env:JAVA_HOME = $jdkHome
        $env:Path = "$jdkBin;$env:Path"
        Write-Host "Found Java $JavaVersion at $jdkHome (not yet on PATH for this session; using it directly)."
        $javaOk = $true
    }
}

# 3) Still nothing: install via winget, then search again (winget install finishes synchronously,
#    so the files should already be on disk even if PATH isn't updated yet).
if (-not $javaOk) {
    $winget = Get-Command winget -ErrorAction SilentlyContinue
    if ($winget) {
        Write-Host "Installing Temurin JDK $JavaVersion via winget..."
        winget install --id "EclipseAdoptium.Temurin.$JavaVersion.JDK" -e --accept-source-agreements --accept-package-agreements

        $foundPath = Find-JavaByVersion $JavaVersion
        if ($foundPath -and (Test-JavaMatchesVersion $foundPath $JavaVersion)) {
            $jdkBin = Split-Path $foundPath -Parent
            $jdkHome = Split-Path $jdkBin -Parent
            $env:JAVA_HOME = $jdkHome
            $env:Path = "$jdkBin;$env:Path"
            Write-Host "Installed to $jdkHome and using it directly for this run."
            $javaOk = $true
        }
    } else {
        Write-Host "winget was not found. Please install Java $JavaVersion (JDK) manually from:" -ForegroundColor Yellow
        Write-Host "  https://adoptium.net/temurin/releases/?version=$JavaVersion"
    }
}

if (-not $javaOk) {
    Write-Host "Could not find or install Java $JavaVersion. Please install it manually and re-run this script." -ForegroundColor Red
    exit 1
}
& java -version

Write-Host ""
Write-Host "== 2/3: Checking Gradle ==" -ForegroundColor Cyan

$gradlewBat = Join-Path $scriptDir "gradlew.bat"
$toolsGradleBat = Join-Path "Z:\Claude\Tools\Gradle\gradle-$GradleVersion" "bin\gradle.bat"
$gradleDir = Join-Path $env:USERPROFILE "gradle-$GradleVersion"
$gradleBat = Join-Path $gradleDir "bin\gradle.bat"

if (Test-Path -LiteralPath $gradlewBat) {
    # Prefer the project's own wrapper when present: it pins the exact Gradle version this
    # project needs, with no extra download/version-matching logic required here.
    $gradleExe = $gradlewBat
    Write-Host "Using project Gradle wrapper: $gradleExe"
} elseif (Test-Path -LiteralPath $toolsGradleBat) {
    # Prefer the fixed install under Z:\Claude\Tools\Gradle (set up by Scripts\install-tools.ps1)
    $gradleExe = $toolsGradleBat
    Write-Host "Using Z:\Claude\Tools\Gradle: $gradleExe"
} else {
    $gradleCmd = Get-Command gradle -ErrorAction SilentlyContinue
    if ($gradleCmd) {
        $gradleExe = $gradleCmd.Source
        Write-Host "Using existing Gradle: $gradleExe"
    } elseif (Test-Path $gradleBat) {
        $gradleExe = $gradleBat
        Write-Host "Using previously downloaded Gradle: $gradleExe"
    } else {
        Write-Host "Downloading Gradle $GradleVersion..."
        $zipPath = Join-Path $env:TEMP "gradle-$GradleVersion-bin.zip"
        Invoke-WebRequest -Uri "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip" -OutFile $zipPath
        Expand-Archive -Path $zipPath -DestinationPath $env:USERPROFILE -Force
        Remove-Item $zipPath
        $gradleExe = $gradleBat
    }
}

& $gradleExe -v

Write-Host ""
Write-Host "== 3/3: Running '$Task' ==" -ForegroundColor Cyan
& $gradleExe $Task --stacktrace
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed (exit code $LASTEXITCODE). Check the log above." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "===================================="
Write-Host "'$Task' succeeded."
Write-Host "===================================="
$libsDir = Join-Path $scriptDir "build\libs"
if (Test-Path $libsDir) {
    Get-ChildItem $libsDir
} else {
    Write-Host "(build\libs not found - this is normal for tasks other than 'build'.)"
}
