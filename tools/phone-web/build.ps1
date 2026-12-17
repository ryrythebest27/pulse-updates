param([string]$Output='')
$ErrorActionPreference='Stop'
$root=(Resolve-Path "$PSScriptRoot/../..").Path
if(!$Output){$Output=Join-Path $root '.work/phone542/web-build-final'}
$out=[IO.Path]::GetFullPath($Output)
$allowed=[IO.Path]::GetFullPath((Join-Path $root '.work/phone542'))+[IO.Path]::DirectorySeparatorChar
if(!$out.StartsWith($allowed,[StringComparison]::OrdinalIgnoreCase)){throw 'Helper build output must stay in .work/phone542'}
New-Item -ItemType Directory -Path $out -Force|Out-Null
if(Test-Path -LiteralPath (Join-Path $out 'PulsePhoneWeb.exe')){throw 'Refusing to replace an existing browser helper; select a new output directory.'}
$sdk=Join-Path $root 'vendor/webview2/sdk'
$pins=@{'Microsoft.Web.WebView2.Core.dll'=@('lib/net462','e0d7ce1a7cd11f5ba3ca15986eef8fee405b40b72aa69d0fa98030baa910b9e7');'Microsoft.Web.WebView2.WinForms.dll'=@('lib/net462','8427511721a4cb7ada8d0e4466a46ef34106a20f9dfdf51f3ff0b12d969ec494');'WebView2Loader.dll'=@('runtimes/win-x64/native','aab9cedc175f7c4173a864e4d8b5708ccde7a2bd5fd07ea7365e85944e6aaff3')}
foreach($name in $pins.Keys){$file=Join-Path (Join-Path $sdk $pins[$name][0]) $name;if((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash.ToLowerInvariant() -ne $pins[$name][1]){throw "Pinned WebView2 dependency changed: $name"};Copy-Item -LiteralPath $file -Destination (Join-Path $out $name) -Force}
$compiler='C:/Windows/Microsoft.NET/Framework64/v4.0.30319/csc.exe'
$compile=@('/nologo','/target:exe','/platform:x64','/optimize+',('/out:"'+(Join-Path $out 'PulsePhoneWeb.exe')+'"'),'/reference:System.dll','/reference:System.Core.dll','/reference:System.Drawing.dll','/reference:System.Windows.Forms.dll','/reference:System.Web.Extensions.dll',('/reference:"'+(Join-Path $out 'Microsoft.Web.WebView2.Core.dll')+'"'),('/reference:"'+(Join-Path $out 'Microsoft.Web.WebView2.WinForms.dll')+'"'))
$compile+=@('WebPolicy.cs','WebWire.cs','WebInput.cs','WebUpload.cs','PhotoSelection.cs','PhoneWebHost.cs')|ForEach-Object {'"'+(Join-Path $PSScriptRoot $_)+'"'}
$response=Join-Path $out 'compile.rsp'
$compile|Set-Content -LiteralPath $response -Encoding utf8
& $compiler "@$response"
if($LASTEXITCODE -ne 0){throw 'Web helper compilation failed'}
Copy-Item -LiteralPath (Join-Path $sdk 'LICENSE.txt') -Destination (Join-Path $out 'WebView2-LICENSE.txt') -Force
Copy-Item -LiteralPath (Join-Path $sdk 'NOTICE.txt') -Destination (Join-Path $out 'WebView2-NOTICE.txt') -Force
$files=[ordered]@{}
foreach($name in @('PulsePhoneWeb.exe','Microsoft.Web.WebView2.Core.dll','Microsoft.Web.WebView2.WinForms.dll','WebView2Loader.dll','WebView2-LICENSE.txt','WebView2-NOTICE.txt')){$files[$name]=[ordered]@{sha256=(Get-FileHash -LiteralPath (Join-Path $out $name) -Algorithm SHA256).Hash.ToLowerInvariant();size=(Get-Item -LiteralPath (Join-Path $out $name)).Length}}
[ordered]@{schema=1;sdk='1.0.4402.50';width=560;height=936;files=$files}|ConvertTo-Json -Depth 4|Set-Content -LiteralPath (Join-Path $out 'manifest.json') -Encoding utf8
$runtimeSources=[ordered]@{}
foreach($runtimeName in @('WebPolicy.cs','WebWire.cs','WebInput.cs','WebUpload.cs','PhotoSelection.cs','PhoneWebHost.cs')){$runtimeFile=Join-Path $PSScriptRoot $runtimeName;$runtimeSources[$runtimeName]=[ordered]@{sha256=(Get-FileHash -LiteralPath $runtimeFile -Algorithm SHA256).Hash.ToLowerInvariant();size=(Get-Item -LiteralPath $runtimeFile).Length}}
$runtimeSources|ConvertTo-Json -Depth 4|Set-Content -LiteralPath (Join-Path $out 'runtime-sources.json') -Encoding utf8
Write-Output "Reviewed phone web helper compiled into $out; not installed or packaged."
