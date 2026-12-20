# 26.3 Fabric · 2026-12-20 21:16 实体预览

开发包 SHA-256 34F9AE331E60FDE08A36F178024E90821D14CB2704A1C08AB9BC05E949704FD6。平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，51 单测和 1 GL 通过。主菜单 QA 通过 Panel.preview 注册原版盔甲架，正常玩家界面没有默认示例。无需世界，不创建模型几何。Panel.reset/close 清除，静态快照在 getEntityModels() 引用变化或显式 invalidate 时重新提交。

View 接收构造独立渲染状态的工厂、每世界单位像素数、垂直偏移、偏航和俯仰（弧度），以及部件变换与材质层列表。路径从主模型根开始，以 / 分隔，空路径代表根；位置使用模型单位，旋转使用弧度，缩放为倍率。附加层重绘所选部件本身，空路径重绘全模型。标准主模型提交支持部件编辑；无主模型的特殊渲染器不可应用部件编辑。调用者负责提供与实体类型匹配的状态。只测试了盔甲架，未覆盖第三方渲染器、资源包实际重载、世界场景、Vulkan 和连续动画。

1818fc418aec42c1a834c38e67954c0a，JBR 25、AtomLib 0.8.3、Loader 0.19.5、API 0.166.2+26.3，独立 PowerShell 进程执行：

~~~powershell
$env:JDK_JAVA_OPTIONS='-XX:ActiveProcessorCount=4'
& ./tools/qa/instance.ps1 -Instance '26.3-Fabric 0.19.5' -VersionJson 'build/instanceqa-min/26.3-Fabric 0.19.5/26.3-Fabric 0.19.5.json' -GameVersionDir D:/Myworld/.minecraft/versions/26.3-Fabric -ExtraMod @('D:/Myworld/.minecraft/versions/26.3-Fabric/mods/fabric-api-0.166.2+26.3.jar','build/atomlib-083-source/platforms/26.3-fabric/build/libs/AtomLib-Fabric-26.3-v0.8.3.jar') -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -EntityPages -RuntimeJava D:/Android/Studio/jbr/bin/java.exe
~~~

[初始画面](entities.png)、[重新生成](refreshed.png)、[清除](cleared.png)、[断言](states.log)、[步骤](steps.log)、[退出](finished.json)。原始、右臂变换、右臂变换加材质、原始四张 256² 预览分别检查透明背景和非空、像素哈希首尾相同且共三个不同值、刷新后一致。无效路径按原版 ReportedException 的 cause 核对。替换与失效在提交后立即执行。完成后客户端 Stopping 阶段返回 0xC0000005，专项不能算正常退出。首版 3f17 正常退出但背景不透明；39f2 捕获类型不匹配已修；42cf、f70f 在进入菜单前退出同码。没有诊断崩溃原因。
