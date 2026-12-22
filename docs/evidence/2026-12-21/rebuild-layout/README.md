# 26.3 Fabric 隔离验证 · 2026-12-21 UTC

- 14:17 部署包 D98D1861：[同路径重建缺失提示](3fc0-failed.txt)，[原档重连和切档](3fc0-steps.log)。移走测试存档后按原名、原种子建档，检查目录无自动后缀。
- 14:23 CE87AC0C：[路径断言及重建通过](8829-steps.log)，[提示截图](8829-rebuilt.png)，[退出 0](8829-finished.json)。沿用至最终包：后续仅调整题面和滑块操作，不涉及欢迎卡、存档或连接逻辑。
- 14:26–27 5A689223：[中文](b2e7-steps.log)、[英文](f57e-steps.log)完成操作，但两次退出均为 0xC0000005。另有启动期同码退出，原因未定。[图片题](row-2.png)恢复 909316a 的 gridTitle 与品牌参数；[滑块旧间距](row-5.png)已被下版替代。
- 14:32 BCE1D31F：[滑块新间距](c6b0-row-5.png)，[中文练习操作](c6b0-steps.log)，[退出 0](c6b0-finished.json)。横幅、图片、滑轨宽 312，纵向间距 16。最终包未复测英文、多人和全部缩放。离线 build hvGlTest 通过，56 单测、1 GL，0 跳过。

JDK 25，平台目录构建，根目录测试；开屏使用 -WelcomeTest 及 JetBrains Java 25，不加跟踪参数。最终中文实测命令：

~~~powershell
./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest
./tools/qa/instance.ps1 -Instance 26.3-Fabric -PracticePages -TraceCrash -StackPreTouch -Launch -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods/*.jar | Where-Object Name -match '^(AtomLib-|fabric-api-)').FullName -Candidate (Get-Item platforms/26.3-fabric/build/atomlib-consumer/libs/Human*.jar).FullName
~~~
