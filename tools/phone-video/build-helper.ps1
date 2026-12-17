param([Parameter(Mandatory=$true)][string]$OutputDirectory)
$ErrorActionPreference='Stop'
$workspace=[IO.Path]::GetFullPath((Get-Location).Path)
if(!(Test-Path -LiteralPath (Join-Path $workspace 'src/main/java'))){throw 'Run from the Pulse workspace root'}
$destination=[IO.Path]::GetFullPath($OutputDirectory)
if(!$destination.StartsWith($workspace+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Output must remain inside this workspace'}
$exe=Join-Path $destination 'PulsePhoneVideo.exe'
if(Test-Path -LiteralPath $exe){throw 'Refusing to overwrite an existing video helper'}
New-Item -ItemType Directory -Path $destination -Force|Out-Null
$sources=@('MfNative.cs','VideoMedia.cs','VideoHost.cs','GameAudio.cs','AudioMux.cs')
foreach($name in $sources){if(!(Test-Path -LiteralPath (Join-Path $PSScriptRoot $name))){throw ('Missing source '+$name)}}
$arguments=@('/nologo','/target:exe','/platform:x64','/optimize+',('/out:"'+$exe+'"'),'/reference:System.dll','/reference:System.Core.dll','/reference:System.Drawing.dll','/reference:System.Web.Extensions.dll')
$arguments+=@($sources|ForEach-Object{('"'+(Join-Path $PSScriptRoot $_)+'"')})
$response=Join-Path $destination 'video-compile.rsp'
$arguments|Set-Content -LiteralPath $response -Encoding utf8
& 'C:/Windows/Microsoft.NET/Framework64/v4.0.30319/csc.exe' "@$response"
if($LASTEXITCODE -ne 0){throw 'Video helper compilation failed'}
[pscustomobject]@{File='PulsePhoneVideo.exe';Bytes=(Get-Item -LiteralPath $exe).Length;Sha256=(Get-FileHash -LiteralPath $exe -Algorithm SHA256).Hash.ToLowerInvariant()}|ConvertTo-Json
