#requires -Version 7
param([ValidateSet('26.3-Fabric 0.19.5','26.3-Fabriv')][string]$Instance='26.3-Fabriv',[string]$Candidate,[switch]$Launch,[switch]$Baseline,[switch]$MemePages)
$ErrorActionPreference='Stop'
$mc='D:/Myworld/.minecraft'
$dir="$mc/versions/$Instance"
$v=Get-Content -LiteralPath "$dir/$Instance.json" -Raw | ConvertFrom-Json
if ($v.id -ne $Instance -or $v.mainClass -ne 'net.fabricmc.loader.impl.launch.knot.KnotClient' -or $v.javaVersion.majorVersion -ne 25 -or $v.assets -ne '34' -or $v.libraries.name -notcontains 'net.fabricmc:fabric-loader:0.20.1'){throw 'Unexpected version metadata'}
$libs=foreach($lib in $v.libraries){
    if ($lib.rules -and $lib.rules.os.name -notcontains 'windows'){continue}
    if ($lib.name -match ':natives-' -and $lib.name -notmatch ':natives-windows$'){continue}
    $path=$lib.downloads.artifact.path
    if (!$path){
        $g,$a,$n=$lib.name.Split(':')
        $path="$($g.Replace('.','/'))/$a/$n/$a-$n.jar"
    }
    if ($path -notmatch '^[a-zA-Z0-9_./+-]+\.jar$' -or $path.Contains('..') -or $path.StartsWith('/')){throw "Bad library path: $path"}
    (Get-Item -LiteralPath "$mc/libraries/$path").FullName
}
$game=(Get-Item -LiteralPath "$dir/$Instance.jar").FullName
$null=Get-Item "$mc/assets/indexes/34.json"
$mods=@(Get-ChildItem -LiteralPath "$dir/mods" -File -Filter '*.jar')
function ModId($file){
    $zip=[IO.Compression.ZipFile]::OpenRead($file.FullName)
    try {
        $entry=$zip.GetEntry('fabric.mod.json')
        if(!$entry){return}
        $reader=[IO.StreamReader]::new($entry.Open())
        try { ($reader.ReadToEnd() | ConvertFrom-Json -AsHashtable).id } finally {$reader.Dispose()}
    } finally {$zip.Dispose()}
}
$old=@($mods | Where-Object {(ModId $_) -eq 'humanverification'})
$mods=@($mods | Where-Object {$_.FullName -notin $old.FullName})
$hv=if($Candidate){Get-Item -LiteralPath $Candidate}elseif($old.Count -eq 1){$old[0]}else{throw 'Specify -Candidate'}
if($hv.Extension -ne '.jar' -or (ModId $hv) -ne 'humanverification'){throw 'Not a Human Verification candidate'}
$archive=[IO.Compression.ZipFile]::OpenRead($hv.FullName)
try {
    $missing=@('Suspension','TrustPanel' | Where-Object {!$archive.GetEntry("com/niuqu/humanverification/$_.class")})
    if($missing.Count){throw "QA requires a newer candidate. Missing: $missing"}
} finally {$archive.Dispose()}
$mods+=$hv
if($mods.FullName -match ';'){throw 'Unsupported path separator in mod path'}
Write-Host "Selected HV: $($hv.FullName); removed $($old.Count) from launch list"
$cp=($libs + $game) -join ';'
$bin=Split-Path (Get-Command javac.exe).Source
$out=[IO.Path]::GetFullPath("$PSScriptRoot/../../build/instanceqa")
$id=[guid]::NewGuid().ToString('N')
if($Launch){$out="$out/$id"}else{$out="$out/preflight"}
$classes="$out/classes"
$null=New-Item -ItemType Directory -Force $classes
& "$bin/javac.exe" -proc:none -encoding UTF-8 --release 25 -cp "$cp;$($hv[0].FullName)" -d $classes @((Get-ChildItem $PSScriptRoot/*.java).FullName)
if($LASTEXITCODE){throw 'Probe compilation failed'}
Copy-Item "$PSScriptRoot/*.json" $classes
if($Baseline){
    $config=Get-Content "$classes/hvqa.mixins.json" -Raw | ConvertFrom-Json
    $config.client=@('Frame')
    $config | ConvertTo-Json | Set-Content "$classes/hvqa.mixins.json" -Encoding utf8NoBOM
}
& "$bin/jar.exe" cf "$out/probe.jar" -C $classes .
if($LASTEXITCODE){throw 'Probe packaging failed'}
Write-Host "$Instance loader 0.20.1; $($libs.Count) libraries; $($mods.Count) mods; $out"
if(!$Launch){return}
$run="$out/game"
if($MemePages){New-Item -ItemType File "$out/meme-pages" | Out-Null}
$null=New-Item -ItemType Directory "$run/mods"
Copy-Item "$out/probe.jar" "$run/mods/"
$mods.FullName | Set-Content "$out/mods.txt"
@('onboardAccessibility:false','lang:zh_cn','enableVsync:false','maxFps:260','inactivityFpsLimit:"minimized"','renderDistance:32','simulationDistance:6','pauseOnLostFocus:false') | Set-Content "$run/options.txt" -Encoding utf8NoBOM
Push-Location $run
try {
    & "$bin/java.exe" -Xmx6G --enable-native-access=ALL-UNNAMED "-Dfabric.addMods=$($mods.FullName -join ';')" "-Dhv.qa=$id" "-Dhv.qa.baseline=$($Baseline.IsPresent)" -cp $cp $v.mainClass --gameDir $run --version 26.3 --assetsDir "$mc/assets" --assetIndex 34 --username HVLocalQA --uuid 7a56043318514a06b12a13049be90131 --accessToken 0 --width 1920 --height 1080 --disableMultiplayer --disableChat
    [IO.File]::WriteAllText("$out/exit.txt",[string]$LASTEXITCODE)
    if($LASTEXITCODE -or !(Test-Path "$out/complete.txt")){throw "Incomplete QA: $out"}
} finally {Pop-Location}
