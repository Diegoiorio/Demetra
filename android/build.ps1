param($Tools="$env:TEMP\demetra-apk\android-15", $Platform="$env:TEMP\demetra-apk\android-35", $Jdk="$env:TEMP\demetra-apk\jdk17.0.21_1")
$ErrorActionPreference="Stop"
$env:JAVA_HOME=$Jdk
$env:Path="$Jdk\bin;$Tools;$env:Path"
function Check-BuildStep { if ($LASTEXITCODE -ne 0) {throw "Build fallita ($LASTEXITCODE)"} }
Push-Location $PSScriptRoot
try {
  New-Item -ItemType Directory -Force out/classes | Out-Null
  $jar="$Platform\android.jar"
  javac -encoding UTF-8 -source 8 -target 8 -classpath $jar -d out/classes MainActivity.java BleLink.java BleState.java Sprout.java Catalog.java
  Check-BuildStep
  jar cf out/code.jar -C out/classes .
  Check-BuildStep
  d8.bat --min-api 26 --lib $jar --output out out/code.jar
  Check-BuildStep
  aapt.exe package -f -M AndroidManifest.xml -S res -I $jar -F out/raw.apk
  Check-BuildStep
  Set-Location out
  aapt.exe add raw.apk classes.dex
  Check-BuildStep
  zipalign.exe -f 4 raw.apk aligned.apk
  Check-BuildStep
  $key="$HOME\.android\demetra-debug.jks"
  if (!(Test-Path $key)){
    New-Item -ItemType Directory -Force "$HOME\.android" | Out-Null
    keytool -genkeypair -keystore $key -storepass android -keypass android -alias demetra -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Demetra Debug"
    Check-BuildStep
  }
  apksigner.bat sign --ks $key --ks-pass pass:android --out ../Demetra.apk aligned.apk
  Check-BuildStep
  apksigner.bat verify --verbose ../Demetra.apk
  Check-BuildStep
} finally {Pop-Location}
