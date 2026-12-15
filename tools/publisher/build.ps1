$ErrorActionPreference='Stop'
$root=(Resolve-Path "$PSScriptRoot/../..").Path
$java="$env:APPDATA/.minecraft/jre/zulu25.32.21-ca-jre25.0.2-win_x64/bin/java.exe"
$gson="$root/vendor/gson-2.14.0.jar"
if((Get-FileHash -LiteralPath $gson -Algorithm SHA256).Hash.ToLowerInvariant() -ne '2cbd119bf1961c28788310963dc80ba65f58cdeec1dd139c8bdb1240faa2c36f'){throw 'Gson dependency changed'}
$out="$root/.work/publisher/classes"
New-Item -ItemType Directory -Path $out -Force|Out-Null
$sources=@('StrictJson','ReleaseVersion','SignedRelease','SafeUpdateFiles')|ForEach-Object {'"'+$root+'/src/main/java/ultrafps/pulse/update/core/'+$_+'.java"'}
$argsFile="$root/.work/publisher/compile.args"
@('-25','-proc:none','-warn:none','-encoding','UTF-8','-classpath',('"'+$gson+'"'),'-d',('"'+$out+'"'))+$sources+('"'+$PSScriptRoot+'/PublisherTool.java"')|Set-Content -LiteralPath $argsFile -Encoding utf8
& $java -jar "$root/.work/tools/ecj.jar" "@$argsFile"
if($LASTEXITCODE -ne 0){throw 'Publisher compilation failed'}
Write-Output 'Publisher tool compiled; private keys and release publication are separate explicit commands.'
