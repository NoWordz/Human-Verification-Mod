#requires -Version 7
param([switch]$ExpansionPages,[switch]$WelcomeTest,[ValidateSet("off","on")][string]$BlurTest,[ValidateSet('26.3-Fabric 0.19.5','26.3-Fabriv','26.3-Fabric')][string]$Instance='26.3-Fabriv',[string]$VersionJson,[string]$GameVersionDir,[string[]]$ExtraMod,[string]$Candidate,[switch]$Launch,[switch]$Baseline,[switch]$PracticePages,[switch]$GazePage,[switch]$PigPage,[switch]$EntityPages,[switch]$MemePages,[switch]$TraceCrash,[switch]$StackPreTouch,[switch]$ScalePages,[switch]$RapidPages,[string]$RuntimeJava,[ValidateSet('zh_cn','en_us')][string]$UiLanguage='zh_cn')
$ErrorActionPreference='Stop'
if($ExpansionPages -and ($WelcomeTest -or $BlurTest -or $Baseline -or $PracticePages -or $GazePage -or $PigPage -or $EntityPages -or $MemePages -or $RapidPages -or $ScalePages)){throw 'ExpansionPages requires a separate run'}
if($PracticePages -and ($GazePage -or $PigPage -or $EntityPages -or $MemePages -or $RapidPages -or $ScalePages -or $Baseline)){throw 'PracticePages requires a separate run'}
if($GazePage -and ($PigPage -or $EntityPages -or $MemePages -or $RapidPages -or $ScalePages -or $Baseline)){throw 'GazePage requires a separate run'}
if($PigPage -and ($EntityPages -or $MemePages -or $RapidPages -or $ScalePages -or $Baseline)){throw 'PigPage requires a separate run'}
if($EntityPages -and ($MemePages -or $RapidPages -or $ScalePages -or $Baseline)){throw 'EntityPages requires a separate run'}
if($StackPreTouch -and !$TraceCrash){throw 'StackPreTouch requires TraceCrash'}
if($RapidPages -and ($Baseline -or $MemePages -or $ScalePages)){throw 'RapidPages requires a separate run'}
if($ScalePages -and ($Baseline -or $MemePages)){throw 'ScalePages requires a separate run'}
$mc='D:/Myworld/.minecraft'
$dir="$mc/versions/$Instance"
$versionFile=if($VersionJson){(Get-Item -LiteralPath $VersionJson).FullName}else{"$dir/$Instance.json"}
$v=Get-Content -LiteralPath $versionFile -Raw | ConvertFrom-Json
$loader=@($v.libraries.name | Where-Object {$_ -match '^net[.]fabricmc:fabric-loader:'})
if ($v.id -ne $Instance -or $v.mainClass -ne 'net.fabricmc.loader.impl.launch.knot.KnotClient' -or $v.javaVersion.majorVersion -ne 25 -or $v.assets -ne '34' -or $loader.Count -ne 1 -or $loader[0] -notin @('net.fabricmc:fabric-loader:0.19.5','net.fabricmc:fabric-loader:0.20.1')){throw 'Unexpected version metadata'}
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
$gameDir=if($GameVersionDir){$GameVersionDir}else{$dir}
$gameName=Split-Path $gameDir -Leaf
$game=(Get-Item -LiteralPath "$gameDir/$gameName.jar").FullName
$null=Get-Item "$mc/assets/indexes/34.json"
$mods=if($ExtraMod){@($ExtraMod | ForEach-Object {Get-Item -LiteralPath $_})}else{@(Get-ChildItem -LiteralPath "$dir/mods" -File -Filter '*.jar')}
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
$runtime=if($RuntimeJava){(Get-Item -LiteralPath $RuntimeJava).FullName}else{"$bin/java.exe"}
if($RuntimeJava){
    $release=Join-Path (Split-Path (Split-Path $runtime)) 'release'
    if((Split-Path $runtime -Leaf) -ne 'java.exe' -or !(Select-String -LiteralPath $release -Pattern '^JAVA_VERSION="25([.]|")' -Quiet)){throw 'Expected Java 25 bin/java.exe'}
}
$out=[IO.Path]::GetFullPath("$PSScriptRoot/../../build/instanceqa")
$id=[guid]::NewGuid().ToString('N')
if($Launch){$out="$out/$id"}else{$out="$out/preflight"}
$classes="$out/classes"
$null=New-Item -ItemType Directory -Force $classes
& "$bin/javac.exe" -proc:none -encoding UTF-8 --release 25 -cp "$cp;$($hv[0].FullName)" -d $classes @((Get-ChildItem $PSScriptRoot/*.java).FullName)
if($LASTEXITCODE){throw 'Probe compilation failed'}
Copy-Item "$PSScriptRoot/*.json" $classes
if($WelcomeTest -and ($BlurTest -or $Baseline -or ($PSBoundParameters.Keys -like "*Page*"))){throw "Run WelcomeTest separately"}
if($BlurTest){
    if($Baseline -or $TraceCrash -or ($PSBoundParameters.Keys -like '*Page*')){throw 'Run BlurTest separately'}
    $config=Get-Content "$classes/hvqa.mixins.json" -Raw | ConvertFrom-Json
    $config.client=@('Frame','Submit')
    $config | ConvertTo-Json | Set-Content "$classes/hvqa.mixins.json" -Encoding utf8NoBOM
    Set-Content "$out/blur-test" $BlurTest
}
if($Baseline){
    $config=Get-Content "$classes/hvqa.mixins.json" -Raw | ConvertFrom-Json
    $config.client=@('Frame')
    $config | ConvertTo-Json | Set-Content "$classes/hvqa.mixins.json" -Encoding utf8NoBOM
}
& "$bin/jar.exe" cf "$out/probe.jar" -C $classes .
if($LASTEXITCODE){throw 'Probe packaging failed'}
Write-Host "$Instance $($loader[0]); $($libs.Count) libraries; $($mods.Count) mods; $out"
if(!$Launch){return}
$run="$out/game"
if($ExpansionPages){New-Item -ItemType File "$out/expansion-pages" | Out-Null}
if($WelcomeTest){New-Item -ItemType File "$out/welcome-test" | Out-Null}
if($RapidPages){New-Item -ItemType File "$out/rapid-pages" | Out-Null}
if($ScalePages){New-Item -ItemType File "$out/scale-pages" | Out-Null}
if($PracticePages){New-Item -ItemType File "$out/practice-pages" | Out-Null}
if($GazePage){New-Item -ItemType File "$out/gaze-page" | Out-Null}
if($PigPage){New-Item -ItemType File "$out/pig-page" | Out-Null}
if($EntityPages){New-Item -ItemType File "$out/entity-pages" | Out-Null}
if($MemePages){New-Item -ItemType File "$out/meme-pages" | Out-Null}
$null=New-Item -ItemType Directory "$run/mods"
Copy-Item "$out/probe.jar" "$run/mods/"
$mods.FullName | Set-Content "$out/mods.txt"
@('onboardAccessibility:false',"lang:$UiLanguage",'enableVsync:false','maxFps:260','inactivityFpsLimit:"minimized"','renderDistance:32','simulationDistance:6','pauseOnLostFocus:false') | Set-Content "$run/options.txt" -Encoding utf8NoBOM
Push-Location $run
try {
    $started=[DateTimeOffset]::UtcNow
    [IO.File]::WriteAllText("$out/run.json",(@{id=$id;instance=$Instance;versionJson=$versionFile;loader=$loader[0];candidate=$hv.FullName;candidateSha256=(Get-FileHash -LiteralPath $hv.FullName -Algorithm SHA256).Hash;startedUtc=$started.ToString('o');java=$runtime;mods=@($mods.FullName);hashes=@(Get-FileHash -LiteralPath @($mods.FullName + @($libs | Where-Object {$_ -like '*fabric-loader-*.jar'})) | Select-Object Path,Hash);baseline=$Baseline.IsPresent;expansionPages=$ExpansionPages.IsPresent;welcomeTest=$WelcomeTest.IsPresent;practicePages=$PracticePages.IsPresent;gazePage=$GazePage.IsPresent;pigPage=$PigPage.IsPresent;entityPages=$EntityPages.IsPresent;memePages=$MemePages.IsPresent;scalePages=$ScalePages.IsPresent;rapidPages=$RapidPages.IsPresent;traceCrash=$TraceCrash.IsPresent;stackPreTouch=$StackPreTouch.IsPresent} | ConvertTo-Json -Depth 5))
    $javaArgs=@('-Xmx6G','-XX:+HeapDumpOnOutOfMemoryError',"-XX:HeapDumpPath=$out", "-XX:ErrorFile=$out/hs_err_pid%p.log",'--enable-native-access=ALL-UNNAMED',"-Dfabric.addMods=$($mods.FullName -join ';')","-Dhv.qa=$id","-Dhv.qa.baseline=$($Baseline.IsPresent)",'-cp',$cp,$v.mainClass,'--gameDir',$run,'--version','26.3','--assetsDir',"$mc/assets",'--assetIndex','34','--username','HVLocalQA','--uuid','7a56043318514a06b12a13049be90131','--accessToken','0','--width','1920','--height','1080','--disableMultiplayer','--disableChat')
    if($TraceCrash){
        # Keep closed recording chunks on abnormal exit, even without a JVM fatal log.
        $null=New-Item -ItemType Directory 'recording'
        if($StackPreTouch){$javaArgs=@('-XX:+UnlockDiagnosticVMOptions','-XX:+AlwaysPreTouchStacks')+$javaArgs}
        $javaArgs=@('-Xlog:os+thread=debug:file=threads.log:time,tid',
            '-XX:FlightRecorderOptions=repository=recording,maxchunksize=1m',
            '-XX:StartFlightRecording=settings=profile,maxsize=32m,filename=qa.jfr,dumponexit=true')+$javaArgs
        & py.exe -3 "$PSScriptRoot/dump.py" $runtime @javaArgs 1> "$out/stdout.log" 2> "$out/stderr.log"
    }else{
        & $runtime @javaArgs 1> "$out/stdout.log" 2> "$out/stderr.log"
    }
    $code=$LASTEXITCODE
    Set-Content "$out/exit.txt" $code
    $crashes=Get-ChildItem -LiteralPath $out -File -Recurse | Where-Object { $_.Name -like 'hs_err_pid*' -or $_.Extension -in '.dmp','.mdmp','.hprof' }
    $complete=Test-Path "$out/complete.txt"
    @{finishedUtc=[DateTimeOffset]::UtcNow.ToString('o');exitCode=$code;complete=$complete;crashFiles=@($crashes | ForEach-Object FullName)} | ConvertTo-Json | Set-Content "$out/finished.json"
    if($code -or !$complete){throw "Incomplete QA: $out"}
} finally {Pop-Location}
