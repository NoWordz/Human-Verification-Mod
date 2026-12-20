# 26.3 Fabric · 第 37 题 · 2026-12-20 21:24

21:27 更新：按玩家反馈将异常猪头移到躯干正上方，调整取景以保留头脚。最终包 97B5024A44D6F5E8948F868CF650A262B8D4ACCE1E02A983348E373123BA1A30，运行 7d4bff00f1c041828274d9c56b9fd8a0，沿用下方构建和 -PigPage 命令，PigCheck 输入改用本次目录。正常猪边界不变，异常猪 (88,27)–(167,234)。[正中格](head/pigs.png) · [透明预览](head/swapped.png) · [步骤](head/steps.log) · [退出](head/finished.json)。下方为修正前的记录。

f2ae93dcbf5f412ca7a34f50e840dca4，SHA-256 1725D2FF73E49141738AF5F271A0BBBE017489CA205A87B18AB89942DEE99765。平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，51 单测与 1 GL 通过。隔离 PowerShell、JBR 25、Loader 0.19.5、API 0.166.2+26.3、AtomLib 0.8.3。

~~~powershell
$env:JDK_JAVA_OPTIONS='-XX:ActiveProcessorCount=4'
& ./tools/qa/instance.ps1 -Instance '26.3-Fabric 0.19.5' -VersionJson 'build/instanceqa-min/26.3-Fabric 0.19.5/26.3-Fabric 0.19.5.json' -GameVersionDir D:/Myworld/.minecraft/versions/26.3-Fabric -ExtraMod @('D:/Myworld/.minecraft/versions/26.3-Fabric/mods/fabric-api-0.166.2+26.3.jar','build/atomlib-083-source/platforms/26.3-fabric/build/libs/AtomLib-Fabric-26.3-v0.8.3.jar') -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -PigPage -RuntimeJava D:/Android/Studio/jbr/bin/java.exe
java tools/qa/offscreen/PigCheck.java build/instanceqa/f2ae93dcbf5f412ca7a34f50e840dca4
~~~

[控制台](dashboard.png)、[九宫格](pigs.png)、[位置](states.log)、[步骤](steps.log)、[退出](finished.json)。初版 37c2 背向，调整视角后两张透明快照可见范围分别为 (29,67)–(201,194)、(52,40)–(173,217)。正常格选择时判定为假，重置后选择异常格并提交成功。九格共用两个静态快照，复用模型，未添加世界实体。未实测世界触发、第三方资源包或 Vulkan。
