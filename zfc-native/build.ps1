$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$sdk="$env:LOCALAPPDATA\Android\Sdk"
$b="$sdk\build-tools\35.0.0"
$j="$sdk\platforms\android-35\android.jar"
function Invoke-BuildStep { $exe=$args[0]; $params=$args[1..($args.Length-1)]; & $exe @params; if($LASTEXITCODE){throw "$exe failed"} }
New-Item -ItemType Directory -Force classes | Out-Null
Invoke-BuildStep javac -encoding UTF-8 --release 8 -cp $j -d classes Main.java Finder.java Lunar.java Panel.java Ui.java
Invoke-BuildStep jar cf app.jar -C classes .
Invoke-BuildStep "$b\d8.bat" --lib $j --min-api 26 app.jar
Invoke-BuildStep "$b\aapt2.exe" compile --dir res -o resources.zip
Invoke-BuildStep "$b\aapt2.exe" link --manifest AndroidManifest.xml -I $j -o app.apk resources.zip
Invoke-BuildStep "$b\aapt.exe" add app.apk classes.dex
Invoke-BuildStep "$b\zipalign.exe" -f 4 app.apk aligned.apk
$key="$HOME\.android\debug.keystore"
if(!(Test-Path $key)){New-Item -ItemType Directory -Force "$HOME\.android" | Out-Null; Invoke-BuildStep keytool -genkeypair -keystore $key -storepass android -keypass android -alias androiddebugkey -keyalg RSA -dname CN=Android -validity 10000}
Invoke-BuildStep "$b\apksigner.bat" sign --ks $key --ks-pass pass:android --out Moon.apk aligned.apk
Invoke-BuildStep "$b\apksigner.bat" verify Moon.apk
