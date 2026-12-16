param([string]$MinecraftRoot = "$env:APPDATA/.minecraft",[string]$Python = '')
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
if(!$Python){
    $cachedPython=Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe'
    if(Test-Path -LiteralPath $cachedPython){$Python=$cachedPython}else{$Python=(Get-Command python -ErrorAction Stop).Source}
}
$java = Join-Path $MinecraftRoot 'jre/zulu25.32.21-ca-jre25.0.2-win_x64/bin/java.exe'
$gameJar = Join-Path $MinecraftRoot 'versions/26.3/26.3.jar'
$libraries = Join-Path $MinecraftRoot 'libraries'
$classpath = @($gameJar, (Join-Path $root '.work/tools/mixinextras.jar'))
foreach ($version in @('26.3', 'fabric-loader-0.19.5-26.3')) {
    $metadata = Get-Content -LiteralPath (Join-Path $MinecraftRoot "versions/$version/$version.json") -Raw | ConvertFrom-Json
    foreach ($library in $metadata.libraries) {
        if ($library.downloads.artifact.path) {
            $path = Join-Path $libraries $library.downloads.artifact.path
        } else {
            $parts = $library.name.Split(':')
            $path = Join-Path $libraries ($parts[0].Replace('.', '/') + '/' + $parts[1] + '/' + $parts[2] + '/' + $parts[1] + '-' + $parts[2] + '.jar')
        }
        if (Test-Path -LiteralPath $path) { $classpath += $path }
    }
}
$classpath = @($classpath | Select-Object -Unique)
$classpath += (Get-ChildItem -Path "$root/.work/addons/*.jar", "$root/.work/addon-libs/*.jar").FullName
$classpath += Join-Path $root 'vendor/seedray-1-26.3.jar'
$classpath += Join-Path $root 'vendor/BreakInfinity-0.2.0.jar'
$classpath += Join-Path $root 'vendor/voicechat-fabric-2.6.28+26.3.jar'
$classpath += Join-Path $root 'vendor/mcphone-fabric-0.21.0+mc26.3-official.jar'
$classpath += Join-Path $root 'vendor/mcphone-libs/concentus-1.0.2.jar'
$classDir = Join-Path $root '.work/classes'
New-Item -ItemType Directory -Path $classDir -Force | Out-Null
$classDirResolved=[IO.Path]::GetFullPath($classDir)
if($classDirResolved -ne [IO.Path]::GetFullPath((Join-Path $root '.work/classes'))){throw 'Invalid compilation output path'}
Get-ChildItem -LiteralPath $classDir -File -Recurse | Remove-Item -Force
$arguments = @('-25', '-proc:none', '-warn:none', '-encoding', 'UTF-8', '-classpath', ('"' + ($classpath -join ';') + '"'), '-d', ('"' + $classDir + '"'))
$sources = @(Get-ChildItem -LiteralPath (Join-Path $root 'src/base/java'), (Join-Path $root 'src/main/java') -Recurse -Filter '*.java')
# Keep unfinished wagering prototypes out of the development client.
$excludedApps=@('CasesApp.java','HiLoApp.java','HiLoState.java','BlockCases.java','PokerClient.java','PokerHand.java','PokerCards.java','WalletTransfers.java')
$sources = @($sources | Where-Object { $_.FullName -notmatch '[\\/]phone[\\/]apps[\\/]' -or $_.Name -notin $excludedApps })
$arguments += $sources | ForEach-Object { '"' + $_.FullName + '"' }
$argFile = Join-Path $root '.work/compiler.args'
$arguments | Set-Content -LiteralPath $argFile -Encoding utf8
& $java -jar (Join-Path $root '.work/tools/ecj.jar') "@$argFile"
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
$releaseVersion=(Get-Content -LiteralPath (Join-Path $root 'src/base/resources/fabric.mod.json') -Raw|ConvertFrom-Json).version
$output = Join-Path $root "dist/pulse-$releaseVersion+26.3.jar"
& $Python (Join-Path $root 'package_mod.py')
if ($LASTEXITCODE -ne 0) { throw 'Packaging or preservation verification failed' }
($classpath -join ';') | Set-Content -LiteralPath (Join-Path $root '.work/classpath.txt') -NoNewline
Write-Output "Built $output"
