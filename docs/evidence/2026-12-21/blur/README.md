# 2026-12-21 动态菜单模糊 A/B（RTX 对照）

Windows DXGI 最低功耗第一项 Intel UHD 无输出，RTX 5060 Laptop 有输出。Microsoft JDK 25 和 JBR 25 临时设置 GpuPreference=1 后 OpenGL 都报告 NVIDIA，已恢复原偏好。无 Intel 实测结果。

14:11–14:13，隔离新进程，JBR 25，Fabric API 0.166.2+26.3、AtomLib 0.10.0-hotfix、同一 HV 包。复测时分别传 off、on，核对 device.txt，不以偏好代替实际设备：

~~~powershell
./tools/qa/instance.ps1 -Instance 26.3-Fabric -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods/*.jar | Where-Object Name -match '^(AtomLib-|fabric-api-)').FullName -Candidate (Get-Item platforms/26.3-fabric/build/atomlib-consumer/libs/Human*.jar).FullName -RuntimeJava D:/Android/Studio/jbr/bin/java.exe -Launch -BlurTest off
~~~

[关](off/percentiles.csv) / [开](on/percentiles.csv)，单位 ns。各一轮，未清系统缓存。startup 从首个 runTick 尾到标题页就绪，启动到标题页总墙钟 23.540 / 20.763 s，模糊在其后才设置。cold-panel、first-image 各约 650 ms，panel、image 各 5 s。相同九图，关闭保护，开组半分辨率 5 pass。菜单上限 60 FPS。CPU 为 GameRenderer.render 墙钟（含等待），GPU 为同段时间戳，整帧为相邻 runTick 尾间隔，含限帧，不含触发动作之前的耗时。三者不能相加。未覆盖世界静态缓存或无探针性能。
