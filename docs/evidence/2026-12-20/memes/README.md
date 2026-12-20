# 26.3 Fabric · 2026-12-20 19:50–19:51

开发包 SHA256 802D69FEF1876A53BC2A7EADE699CD34375F77ED69618D7E40ADC6199B39E059。platforms/26.3-fabric 下执行 `./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest`；46 单测、1 GL，失败及跳过均为 0。图鉴 v1/v2/v3 样本迁移、服务分流、单选、避障扫线和水桶边界均有测试。

~~~powershell
& ./tools/qa/instance.ps1 -Instance '26.3-Fabric 0.19.5' -VersionJson 'build/instanceqa-min/26.3-Fabric 0.19.5/26.3-Fabric 0.19.5.json' -GameVersionDir D:/Myworld/.minecraft/versions/26.3-Fabric -ExtraMod @('D:/Myworld/.minecraft/versions/26.3-Fabric/mods/fabric-api-0.166.2+26.3.jar','build/atomlib-083-source/platforms/26.3-fabric/build/libs/AtomLib-Fabric-26.3-v0.8.3.jar') -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -MemePages -RuntimeJava D:/Android/Studio/jbr/bin/java.exe
~~~

56cd2a56691b4ae8b899ce72980f1f0e，Loader 0.19.5、API 0.166.2+26.3、AtomLib 0.8.3、JBR 25。中文 1080p，[练习列表](practice.png)、[步骤](steps.log)、[退出](finished.json)。六道新题：[绕开视线](row-32.png)、[落地水桶](row-33.png)、[下界](row-34.png)、[铜块](row-35.png)、[更新前后](row-36.png)、[模型审核](row-37.png)。另测 15/27/17/18/19/23/31。探针模拟输入，单选按内部状态求解，人工核对截图；未覆盖真实鼠标、英文、世界触发和图鉴 UI。

初版 b470 第 37 项点击被页脚截获；修正行距后已通过。独审发现 1 秒超时短于下落时间，修正后以 1 秒超时完成 jump、fall-zone 和提交。最终包在默认 Java 上 3508、14a7 两次资源加载阶段异常退出，见同目录退出记录。未做根因推断。

[最初目击图](https://minecraft.wiki/w/File:HerobrineInAlpha.jpg)标明至少部分内容受版权保护，[英文维基文件页](https://en.wikipedia.org/wiki/File:Herobrine_Sighting.png)为非自由用途说明。未纳入该图，改为原创山林信号灯找不同。视线题使用抽象眼睛，猪模型题使用原创几何图。
