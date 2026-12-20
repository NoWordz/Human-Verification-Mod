$ErrorActionPreference='Stop'
$base="$HOME/.gradle/caches/fabric-loom/26.3"
$mc='D:/Myworld/.minecraft'
$v=gc "$base/mojang_minecraft_info.json" -Raw | ConvertFrom-Json
$libs=foreach($lib in $v.libraries){
    $p=$lib.downloads.artifact.path.Replace('3.4.3-mojang-2.15.0','3.4.3')
    if($p -match 'natives-(?!windows.jar)|linux-|osx-|objc-bridge'){continue}
    if($p -notmatch '^[a-zA-Z0-9_./+-]+[.]jar$' -or $p.Contains('..')){throw $p}
    $file="$mc/libraries/$p"
    if(!(Test-Path $file)){$file="$HOME/.gradle/caches/modules-2/files-2.1/org.lwjgl/lwjgl-freetype/3.4.3-mojang-2.15.0/*/$(Split-Path $p -Leaf)"}
    (Get-Item $file).FullName
}
$cp=(@('.',"$base/minecraft-client.jar")+$libs) -join ';'
$dir=New-Item -Force -Type Directory "$PSScriptRoot/../../build/capture"
Push-Location $dir
try {
    if(Test-Path raw.tsv){throw 'Previous capture present; preserve it before rerunning.'}
    javac -proc:none -cp $cp -d . "$PSScriptRoot/Capture.java"
    if($LASTEXITCODE){throw 'javac'}
    @('onboardAccessibility:false','pauseOnLostFocus:false','renderDistance:5','simulationDistance:5','enableVsync:false','maxFps:60','soundCategory_master:0.0','tutorialStep:none') | Set-Content options.txt
    java -Xmx4G --enable-native-access=ALL-UNNAMED -cp $cp Capture --version 26.3 --assetsDir "$mc/assets" --assetIndex 34 --gameDir . --username Capture --accessToken 0 --width 512 --height 512 *> client.log
    if($LASTEXITCODE){throw "Client exit $LASTEXITCODE; see client.log"}
} finally {Pop-Location}
