$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$mcDir = "G:\Minecraft\Prism launcher\GT_New_Horizons_2.9.0_Java_17-26\.minecraft"
$mods = "$mcDir\mods"
$prismLibs = "C:\Users\3plus4\AppData\Roaming\PrismLauncher\libraries"

$forge    = (Get-ChildItem -Recurse $prismLibs -Filter "forge-1.7.10-*.jar" | Select-Object -First 1).FullName
$guava    = (Get-ChildItem -Recurse $prismLibs -Filter "guava-*.jar" | Select-Object -First 1).FullName
$netty    = (Get-ChildItem -Recurse $prismLibs -Filter "netty-all-*.jar" | Select-Object -First 1).FullName
$lwjgl    = (Get-ChildItem $mods -Filter "lwjgl3ify-*.jar" | Select-Object -First 1).FullName
$fastutil = (Get-ChildItem "$mcDir\falsepattern" -Filter "*fastutil*.jar" | Select-Object -First 1).FullName
$ae2      = "$mods\appliedenergistics2-rv3-beta-1095-GTNH.jar"
$ae2fc    = "$mods\ae2fc-1.5.116-gtnh.jar"
$gtnhlib  = "$mods\gtnhlib-0.11.54.jar"
$gt       = (Get-ChildItem $mods -Filter "gregtech-*.jar" | Select-Object -First 1).FullName
$uni      = (Get-ChildItem $mods -Filter "*unimixin*.jar" | Select-Object -First 1).FullName
$nei      = (Get-ChildItem $mods -Filter "NotEnoughItems-*.jar" | Select-Object -First 1).FullName

$stubsOut = "$root\build\stubs"
$clsOut   = "$root\build\classes"
if (Test-Path $stubsOut) { Remove-Item -Recurse -Force $stubsOut }
if (Test-Path $clsOut)   { Remove-Item -Recurse -Force $clsOut }
New-Item -ItemType Directory -Force -Path $stubsOut, $clsOut | Out-Null

$cpBase = "$forge;$guava;$netty;$lwjgl;$fastutil;$ae2;$ae2fc;$gtnhlib;$gt;$uni;$nei"
$stubFiles = (Get-ChildItem -Recurse "$root\stubs" -Filter "*.java").FullName
Write-Host "Compiling stubs ($($stubFiles.Count) files)..."
& javac --release 8 -Xlint:-options -cp $cpBase -d $stubsOut $stubFiles
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$srcFiles = (Get-ChildItem -Recurse "$root\src\main\java" -Filter "*.java").FullName
Write-Host "Compiling mod sources ($($srcFiles.Count) files)..."
& javac --release 8 -Xlint:-options -cp "$stubsOut;$cpBase" -d $clsOut $srcFiles
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Copy-Item -Recurse -Force "$root\src\main\resources\*" $clsOut
$jarOut = "$root\build\advanced-me-requester-1.3.2.jar"
if (Test-Path $jarOut) { Remove-Item -Force $jarOut }
& jar cf $jarOut -C $clsOut .
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Built $jarOut successfully!"
& jar tf $jarOut
