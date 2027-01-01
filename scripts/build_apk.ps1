$ErrorActionPreference = "Stop"

$ToolsRoot = "D:\AndroidBuildTools"
$DownloadsDir = Join-Path $ToolsRoot "downloads"
$JdkRoot = Join-Path $ToolsRoot "jdk17"
$SdkRoot = Join-Path $ToolsRoot "sdk"
$GradleRoot = Join-Path $ToolsRoot "gradle"
$GradleUserHome = Join-Path $ToolsRoot "gradle-home"
$ProjectDir = "D:\M55PoseCamera"
$OutputApk = "D:\M55PoseCam.apk"

New-Item -ItemType Directory -Force -Path $DownloadsDir, $SdkRoot, $GradleUserHome | Out-Null

# 0. Check disk space on D:
$driveD = Get-PSDrive D
$freeGB = [math]::Round($driveD.Free / 1GB, 2)
Write-Host "[0/6] Free space on D:\ = $freeGB GB"
if ($driveD.Free -lt 2.5GB) {
    throw "Not enough free space on D:\ ($freeGB GB). Need at least 2.5 GB."
}

# 1. Portable JDK 17 (Adoptium Temurin)
$javaExe = Get-ChildItem -Path $JdkRoot -Filter "java.exe" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $javaExe) {
    Write-Host "[1/6] Downloading Eclipse Temurin JDK 17 (Windows x64)..."
    $jdkZip = Join-Path $DownloadsDir "temurin-jdk17.zip"
    & curl.exe -fL --retry 3 -o $jdkZip "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse?project=jdk"
    if ($LASTEXITCODE -ne 0) { throw "Failed to download JDK 17" }
    New-Item -ItemType Directory -Force -Path $JdkRoot | Out-Null
    Write-Host "[1/6] Extracting JDK 17..."
    & tar.exe -xf $jdkZip -C $JdkRoot
    if ($LASTEXITCODE -ne 0) { throw "Failed to extract JDK 17" }
    $javaExe = Get-ChildItem -Path $JdkRoot -Filter "java.exe" -Recurse | Select-Object -First 1
}
$env:JAVA_HOME = (Split-Path (Split-Path $javaExe.FullName -Parent) -Parent)
$env:PATH = "$($env:JAVA_HOME)\bin;$env:PATH"
Write-Host "[1/6] JAVA_HOME = $($env:JAVA_HOME)"

# 2. Android Command-Line Tools
$sdkManager = Join-Path $SdkRoot "cmdline-tools\latest\bin\sdkmanager.bat"
if (-not (Test-Path $sdkManager)) {
    Write-Host "[2/6] Downloading Android SDK Command-Line Tools..."
    $cliZip = Join-Path $DownloadsDir "cmdline-tools.zip"
    $urls = @(
        "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip",
        "https://dl.google.com/android/repository/commandlinetools-win-13114758_latest.zip"
    )
    $downloaded = $false
    foreach ($u in $urls) {
        & curl.exe -fL --retry 2 -o $cliZip $u
        if ($LASTEXITCODE -eq 0 -and (Test-Path $cliZip) -and ((Get-Item $cliZip).Length -gt 10MB)) {
            $downloaded = $true
            break
        }
    }
    if (-not $downloaded) { throw "Failed to download Android SDK Command-Line Tools" }

    $tmpExtract = Join-Path $DownloadsDir "cli_tmp"
    if (Test-Path $tmpExtract) { Remove-Item -Recurse -Force $tmpExtract }
    New-Item -ItemType Directory -Force -Path $tmpExtract | Out-Null
    & tar.exe -xf $cliZip -C $tmpExtract
    if ($LASTEXITCODE -ne 0) { throw "Failed to extract cmdline-tools" }

    $targetLatest = Join-Path $SdkRoot "cmdline-tools\latest"
    if (Test-Path $targetLatest) { Remove-Item -Recurse -Force $targetLatest }
    New-Item -ItemType Directory -Force -Path (Join-Path $SdkRoot "cmdline-tools") | Out-Null
    Move-Item -Path (Join-Path $tmpExtract "cmdline-tools") -Destination $targetLatest
}

$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot

# 3. Install Android Platform 35, Build-Tools 35.0.0, Platform-Tools (adb)
$platform35 = Join-Path $SdkRoot "platforms\android-35\android.jar"
$buildTools35 = Join-Path $SdkRoot "build-tools\35.0.0"
if (-not (Test-Path $platform35) -or -not (Test-Path $buildTools35)) {
    Write-Host "[3/6] Accepting licenses & installing Android SDK Platform 35 + Build-Tools..."
    $yesStream = ("y`n" * 40)
    $yesStream | & $sdkManager "--sdk_root=$SdkRoot" "--licenses" | Out-Null
    $yesStream | & $sdkManager "--sdk_root=$SdkRoot" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
    if ($LASTEXITCODE -ne 0) { throw "sdkmanager failed to install SDK packages" }
}

# 4. Portable Gradle 8.9
$gradleBat = Join-Path $GradleRoot "gradle-8.9\bin\gradle.bat"
if (-not (Test-Path $gradleBat)) {
    Write-Host "[4/6] Downloading Gradle 8.9..."
    $gradleZip = Join-Path $DownloadsDir "gradle-8.9-bin.zip"
    & curl.exe -fL --retry 3 -o $gradleZip "https://services.gradle.org/distributions/gradle-8.9-bin.zip"
    if ($LASTEXITCODE -ne 0) { throw "Failed to download Gradle 8.9" }
    New-Item -ItemType Directory -Force -Path $GradleRoot | Out-Null
    & tar.exe -xf $gradleZip -C $GradleRoot
    if ($LASTEXITCODE -ne 0) { throw "Failed to extract Gradle 8.9" }
}

# 5. Configure local.properties & build APK
Write-Host "[5/6] Configuring local.properties in $ProjectDir..."
$sdkProp = ($SdkRoot -replace "\\", "\\") -replace ":", "\:"
Set-Content -Path (Join-Path $ProjectDir "local.properties") -Value "sdk.dir=$sdkProp" -Encoding ASCII

$env:GRADLE_USER_HOME = $GradleUserHome
Push-Location $ProjectDir
try {
    Write-Host "[6/6] Compiling M55PoseCamera Debug APK..."
    & $gradleBat assembleDebug --no-daemon --stacktrace
    if ($LASTEXITCODE -ne 0) { throw "Gradle assembleDebug failed!" }
} finally {
    Pop-Location
}

$builtApk = Join-Path $ProjectDir "app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $builtApk)) {
    throw "Build finished but APK not found at $builtApk"
}

Copy-Item -Path $builtApk -Destination $OutputApk -Force
$sizeMB = [math]::Round((Get-Item $OutputApk).Length / 1MB, 2)
Write-Host "SUCCESS: Built $OutputApk ($sizeMB MB)"
