# Builds the OITC fork from src\ into build\one-in-the-chamber-2.7.9.jar
#   powershell -ExecutionPolicy Bypass -File C:\mc\oitc\build.ps1
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$jdk = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin'
$build = Join-Path $here 'build'
$classes = Join-Path $build 'classes'
$out = Join-Path $build 'one-in-the-chamber-2.7.9.jar'

if (Test-Path $classes) { Remove-Item $classes -Recurse -Force }
New-Item -ItemType Directory -Force $classes | Out-Null
if (Test-Path $out) { Remove-Item $out -Force }

$cp = @("$here\lib\bundled-libraries.jar") + (Get-ChildItem "$here\lib\compile" -Filter *.jar | ForEach-Object FullName)
$list = Join-Path $build 'sources.txt'
$files = Get-ChildItem "$here\src\main\java" -Recurse -Filter *.java | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }
[IO.File]::WriteAllLines($list, [string[]]$files)

& "$jdk\javac.exe" --release 8 -nowarn -encoding UTF-8 -proc:none -cp ($cp -join ';') -d $classes "@$list"
if ($LASTEXITCODE -ne 0) { throw 'Compile failed, see the errors above. No jar was made.' }

Copy-Item "$here\lib\bundled-libraries.jar" $out
& "$jdk\jar.exe" uf $out -C $classes . -C "$here\src\main\resources" .
if ($LASTEXITCODE -ne 0) { Remove-Item $out -Force; throw 'Packaging failed. No jar was made.' }

"Built $out"
