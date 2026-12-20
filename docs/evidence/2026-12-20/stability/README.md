# 26.3 Fabric · 2026-12-20（本地时间）

原开发包与 00:56 验收包 SHA-256 相同。实际文件见 sha256.txt。AtomLib 来源为 D:/AtomLib 的 v0.8.3（2dc7fc2bc967cf18d998dd8165afdd9f6901adc6），用 Gradle 9.6.1、JDK 25 在导出目录执行 --offline -p platforms/26.3-fabric distributionJar。原目录未切换。未使用手制 POM 启动游戏。

最低组合：从 26.3-Fabric 的 JSON 生成 QA 元数据，仅替换 id 和唯一 Loader 项为 0.19.5，沿用其余运行库、客户端和资源索引 34。独立游戏目录只有探针；通过 fabric.addMods 加载 API、AtomLib、HV。离线占位身份会触发 Realms 401，未测在线服务。

~~~powershell
& ./tools/qa/instance.ps1 -Instance '26.3-Fabric 0.19.5' -VersionJson 'build/instanceqa-min/26.3-Fabric 0.19.5/26.3-Fabric 0.19.5.json' -GameVersionDir D:/Myworld/.minecraft/versions/26.3-Fabric -ExtraMod @('D:/Myworld/.minecraft/versions/26.3-Fabric/mods/fabric-api-0.166.2+26.3.jar','build/atomlib-083-source/platforms/26.3-fabric/build/libs/AtomLib-Fabric-26.3-v0.8.3.jar') -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -MemePages
~~~

- 062bb7170e5449989a3b4c9fc98504a5，16:48:54–16:49:33：以 062b/latest.log 确认实际加载版本，steps.log 记录菜单、练习及 17/18/19/23/31 打开、提交、返回。row-17.png 为原始游戏截图。完成标记及 Java 退出码均通过。
- c1fb61155d4f412cbae021ff6598e124，16:42，同一依赖，改为 -Baseline：无 create 记录，-1073741819 (0xC0000005)，无 hs_err 或 dump。此前 5906 运行收集器异常，虽有 finish，退出码不明；两次运行时间有重叠，不能排除负载影响。
- 289ee8d09ce94910a3d2bccab81f45e4：移除 AtomLib，保留 HV，Loader 明确拒绝；关闭错误窗口后退出 1。
- d8d5b43a28da47b79cd20bc6b270a0c2，16:50–16:53：以 -Instance 26.3-Fabric -Launch -TraceCrash 启动 20 模组完整流程。create、ready、schedule 均出现，rapid-console-settled 失败，Java 退出 0 仍记作未完成。game.txt 节选运行版本与世界日志。该次用固定 600 ms 检查，设计时长 605 ms；未记录失败帧进度，不能确定唯一原因。

原始输出在 build/instanceqa/<完整 ID>/，包括 game/logs/latest.log。-TraceCrash 使用 Windows x64 Python 3，监视本次 Java 子进程，二次机会异常尝试写 exception.dmp，非零退出没有异常转储时尝试写 exit.dmp。后者可能已经失去故障线程。调试器会改变时序，不能拿这类帧时间评估性能。转储只留本地。无效 JVM 参数自检产生 exit.dmp（20934 字节），不属于游戏崩溃。

6657a09cc444400fbc3ec13a7c3a0afa：将上述 -MemePages 换为 -Baseline -TraceCrash，16:53:19–16:55:43，实际四个输入摘要见 6657/inputs.json。新建隔离世界，ready、控制台、保存、标题及 finish 均出现，退出 0，无转储。面板采样期间页签有变化，未作为操作断言。另用同名目录模拟转储拒写，记录 Permission denied 且保留子进程退出码 37。

## 133f057ef3c948dc90b5f3b9de2e8635 · 原故障复现

16:56–16:58，tools/qa/instance.ps1 -Instance 26.3-Fabric -Candidate <C50BBD23…> -Launch -TraceCrash。20 模组，切页检查已改用设计值，尚未执行到该检查。steps.log 仅 create；游戏已记录进入世界，未到探针 ready。debug.log 为事件类型、线程 ID、异常码、地址。退出 -1073741819，未完成。原始文件保留于 build/instanceqa/133f057ef3c948dc90b5f3b9de2e8635/。

- exception.dmp 1237064 字节，SHA-256 63D29BE654CE5894F3FD74C1965A832CA557A21BB18B35D51B07865C2AC3ADFA。读取 MINIDUMP ThreadList、ThreadNames、ModuleList：TID 31720 = Worker-Main-3，RIP 0x7ff95a7ee8c2 与二次机会事件一致，RAX=0。模块基址 0x7ff95a510000，偏移 0x2de8c2。
- Microsoft JDK 25.0.5.21 HotSpot jvm.dll SHA-256 59A0A8319B3398143CB4195110F41A2B6FBCBEBEB58E217A604B9CF7D30DE929。磁盘 PE 时间戳 a3652555、映像大小 f3d000、校验和 ecfbfb 与转储相符。objdump -d --start-address=0x1802de8b0 --stop-address=0x1802de8dc jvm.dll：偏移处 80 38 d5（cmpb $0xd5,(%rax)），即空地址读取。
- RSP 0x37205e3f40 低于保存的栈起点 0x37205e6000。缺故障栈顶和匹配符号；不能从残留地址拼接调用链。未证实栈耗尽、JVM 缺陷、特定模组或队列时序。没有依据将 c1fb 归为同源。下一步补匹配符号、线程栈边界与异常前采样。
