# 生存与社区梗题 · 26.3 Fabric

候选包 48676F25E383E6A0D56DF9D5D3F55CA9DD5EAED50936280B765620DEA93C2A0E，2026-12-21 UTC。JDK 25，平台目录离线 build hvGlTest，60 单测、1 GL，无失败或跳过。含 v5 累计及当日 50 行迁移、66 行再保存、服务商可达性、练习格不重叠、错误选项、重置与独立水流模拟。首次迁移测试的旧统计样本不满足合法历史约束，修正样本后通过。

- 15:05 [中文](zh-steps.log) / [退出](zh-finished.json)，15:09 [英文](en-steps.log) / [退出](en-finished.json)：从练习菜单逐题打开 50–65，依生成场景操作，检查通过和返回。覆盖 38–49 旧题回归。测试按场景数据选择，不识别截图文字。
- [羊群里的大明星](flock.png)：八只白羊、一只粉红羊。原版 SheepRenderState 和羊毛层，墨镜在静态预览上叠绘，已按实机眼睛位置修正。致敬 ExplosiveTNT 视频中的羊梗。
- 15:12 [单人世界正式验证与回放](world-steps.log) / [退出](world-finished.json)：测试存档清除后按睡觉动作调用 VerificationScreen.ask。仅在 QA 进程内将该动作设为 100%，每题重置抽取历史并指定随机种子，实际执行品牌、题型抽取、输入、结算、磁盘回读和[图鉴前段](world-gallery-first.png)、[末段](world-gallery-last.png)渲染。每题通过一次，图鉴回放第 65 题未重复计数。同路径重建提示回归通过。不代表真实睡觉事件、自然概率、多人或第三方资源包测试。

构建在 platforms/26.3-fabric 执行，隔离实测在仓库根执行：

~~~powershell
./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest
./tools/qa/instance.ps1 -Instance 26.3-Fabric -ExpansionPages -TraceCrash -StackPreTouch -Launch -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods/*.jar | Where-Object Name -match '^(AtomLib-|fabric-api-)').FullName -Candidate (Get-Item platforms/26.3-fabric/build/atomlib-consumer/libs/Human*.jar).FullName
./tools/qa/instance.ps1 -Instance 26.3-Fabric -ExpansionPages -TraceCrash -StackPreTouch -Launch -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods/*.jar | Where-Object Name -match '^(AtomLib-|fabric-api-)').FullName -Candidate (Get-Item platforms/26.3-fabric/build/atomlib-consumer/libs/Human*.jar).FullName -UiLanguage en_us
./tools/qa/instance.ps1 -Instance 26.3-Fabric -WelcomeTest -Launch -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods/*.jar | Where-Object Name -match '^(AtomLib-|fabric-api-)').FullName -Candidate (Get-Item platforms/26.3-fabric/build/atomlib-consumer/libs/Human*.jar).FullName -TraceCrash -StackPreTouch
~~~
