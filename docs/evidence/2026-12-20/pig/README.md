# 第 37 题 · 2026-12-20 20:42–20:45

26.3 Fabric，原创几何经客户端 ModelPart.render 和 VertexConsumer 投影到 Skija，不调用 PigRenderer，不改世界模型。初版 2509a00a4c5a467a88172d61ab353d9b 在加载资源时[退出 0xC0000409](finished.json)，未进入菜单，不能推断原因。补画布恢复后的最终包 FBC41DCA233410776DAE1619D2316FF8C95CDF42DD3C11ED9FD06A4962F40AA2，平台目录执行 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，51 单测和 1 GL 通过。独审复核通过。

仓库根目录执行以下离屏检查，使用与题格相同的绘制方法，4 倍尺寸每格 416×328。左右非背景像素边界分别为 (54,83)–(342,258)、(113,43)–(321,292)。[离屏图](pig-preview.png)。未覆盖游戏内实际合成和交互。

~~~powershell
. ./tools/qa/instance.ps1 -Instance '26.3-Fabric 0.19.5' -VersionJson 'build/instanceqa-min/26.3-Fabric 0.19.5/26.3-Fabric 0.19.5.json' -GameVersionDir D:/Myworld/.minecraft/versions/26.3-Fabric -ExtraMod @('D:/Myworld/.minecraft/versions/26.3-Fabric/mods/fabric-api-0.166.2+26.3.jar','build/atomlib-083-source/platforms/26.3-fabric/build/libs/AtomLib-Fabric-26.3-v0.8.3.jar') -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -RuntimeJava D:/Android/Studio/jbr/bin/java.exe
$skija=Get-ChildItem '~/.gradle/caches/modules-2/files-2.1/io.github.humbleui' -Recurse -Filter *.jar | Where-Object {$_.Name -in 'skija-windows-x64-0.143.18.jar','types-0.2.0.jar','skija-shared-0.143.18.jar'}
$previewCp=(@($classes,$hv.FullName,$cp)+$skija.FullName) -join ';'
& javac -proc:none -cp $previewCp -d $classes tools/qa/offscreen/PigCheck.java
if($LASTEXITCODE){throw 'compile'}
& java --enable-native-access=ALL-UNNAMED -cp $previewCp com.niuqu.humanverification.PigCheck build/pig-preview.png
~~~
