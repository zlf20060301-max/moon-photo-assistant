$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force classes | Out-Null
javac -encoding UTF-8 -d classes ../Lunar.java LunarTest.java
if($LASTEXITCODE){throw "Compilation failed"}
java -cp classes studio.lunafc.moon.LunarTest
if($LASTEXITCODE){throw "Tests failed"}
