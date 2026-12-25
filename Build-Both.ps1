param([string]$Gradle = "", [string]$AndroidSdk = "")
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (!$env:JAVA_HOME) {
    $jbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path "$jbr\bin\java.exe") { $env:JAVA_HOME = $jbr }
}
if ($env:JAVA_HOME) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
if (!$AndroidSdk) {
    $AndroidSdk = $env:ANDROID_HOME
    if (!$AndroidSdk) { $AndroidSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
}
if (!(Test-Path (Join-Path $AndroidSdk 'platforms\android-36\android.jar'))) {
    throw "Android SDK Platform 36 not found. In Android Studio > SDK Manager, install Android API 36 or pass -AndroidSdk."
}
$env:ANDROID_HOME = $AndroidSdk
if (!$Gradle) {
    if (Test-Path '.\gradlew.bat') { $Gradle = (Resolve-Path '.\gradlew.bat').Path }
    else {
        $g = Get-Command gradle.bat -ErrorAction SilentlyContinue
        if ($g) { $Gradle = $g.Source }
        else {
            $candidates = @('C:\Gradle\gradle-8.14.4\bin\gradle.bat','C:\Android\gradle-8.14.4\bin\gradle.bat','C:\Android\altimeter-master\altimeter\gradlew.bat')
            $Gradle = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
        }
    }
}
if (!$Gradle) { throw 'Gradle not found. Open the project in Android Studio or pass -Gradle with full path to a compatible Gradle 8.14.x executable.' }
& $Gradle --version
if ($LASTEXITCODE -ne 0) { throw 'Could not run Gradle.' }
& $Gradle -p $PSScriptRoot :phone:assembleDebug :watch:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Build failed; no APKs copied.' }
$out = Join-Path $PSScriptRoot 'APKs'
New-Item -ItemType Directory -Force -Path $out | Out-Null
Copy-Item 'phone\build\outputs\apk\debug\phone-debug.apk' (Join-Path $out 'DME-Aviation-V5.15-Phone.apk') -Force
Copy-Item 'watch\build\outputs\apk\debug\watch-debug.apk' (Join-Path $out 'DME-Aviation-V5.15-Watch.apk') -Force
Write-Host "Both APKs built: $out" -ForegroundColor Green
