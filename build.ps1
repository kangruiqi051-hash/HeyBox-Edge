#requires -Version 7.4
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
if (!$env:JAVA_HOME -or !$env:ANDROID_HOME) { throw 'Set JAVA_HOME and ANDROID_HOME first.' }
$bin="$env:JAVA_HOME\bin"
$bt="$env:ANDROID_HOME\build-tools\35.0.0"
$jar="$env:ANDROID_HOME\platforms\android-35\android.jar"
$stage=Join-Path $PSScriptRoot ("build/"+[guid]::NewGuid())
New-Item -ItemType Directory -Force $stage | Out-Null
Copy-Item "$PSScriptRoot/src" $stage -Recurse
Push-Location $stage
try {
Invoke-WebRequest 'https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar' -OutFile api-82.jar
if ((Get-FileHash api-82.jar).Hash -ne 'F48C635F1C7469FDEC0E00AD2EA0B7A6B2F5B55065784A35B7CA3A84615E8E25') { throw 'Xposed API checksum mismatch' }
New-Item -ItemType Directory -Force classes | Out-Null
& "$bin\javac.exe" --release 11 -cp "$jar;api-82.jar" -d classes src/Entry.java
& "$bin\jar.exe" cf app.jar -C classes .
& "$bt\d8.bat" --lib $jar --classpath api-82.jar --min-api 30 --output . app.jar
& "$bt\aapt2.exe" compile --dir src/res -o res.zip
& "$bt\aapt2.exe" link -I $jar --manifest src/AndroidManifest.xml -A src/assets -o raw.apk res.zip
& "$bt\aapt.exe" add raw.apk classes.dex
& "$bt\zipalign.exe" -f 4 raw.apk aligned.apk
if (!(Test-Path ../debug.p12)) {
 & "$bin\keytool.exe" -genkeypair -keystore ../debug.p12 -storepass android -alias local -keyalg RSA -keysize 3072 -validity 9000 -dname "CN=HeyBoxBars local"
}
& "$bt\apksigner.bat" sign --ks ../debug.p12 --ks-pass pass:android --out ../HeyBox-Edge-debug.apk aligned.apk
& "$bt\apksigner.bat" verify --verbose ../HeyBox-Edge-debug.apk

} finally { Pop-Location }
