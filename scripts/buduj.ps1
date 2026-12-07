# Buduje APK (debug), uruchamia testy jednostkowe i lint, kopiuje APK do dist\Metronom-<wersja>-arm64.apk.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$env:JAVA_HOME = 'D:\Soft\Android\jdk'
$env:ANDROID_HOME = 'D:\Soft\Android\sdk'
& D:\Soft\Android\gradle\bin\gradle.bat --offline :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
if ($LASTEXITCODE -ne 0) { throw "Gradle zakończył się błędem ($LASTEXITCODE)" }
$version = (Select-String -Path app\build.gradle.kts -Pattern 'versionName = "(.+)"').Matches[0].Groups[1].Value
New-Item -ItemType Directory -Force dist | Out-Null
$apk = "dist\Metronom-$version-arm64.apk"
Copy-Item app\build\outputs\apk\debug\app-debug.apk $apk -Force
Write-Host "Gotowe: $apk"
