# 快速切页与线程栈复测 · 2026-12-20

每个目录的 inputs.json 对应 build/instanceqa/ 下的完整运行 ID；使用相同开发包，运行时 Loader 0.20.1、API 0.166.2、AtomLib 0.10.0-hotfix、Modern UI 3.13.0.16。完整组加载 20 模组，切页专项只加载四个顶层模组与 QA 探针。复跑命令（仓库根，PowerShell 7）：

~~~powershell
& ./tools/qa/instance.ps1 -Instance 26.3-Fabric -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -RapidPages -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods -File -Filter *.jar | Where-Object Name -match '^(fabric-api-|AtomLib-|ModernUI-)').FullName
~~~

- [0885](0885/states.log)：点击后首绘才开始计时。FULL 下信任中心切页首绘和采样同为 11906622，进度 0；旧探针从点击计时，误判未错峰。
- [af1d](af1d/states.log)：先过首绘再计时，正常信任中心三次中断通过。注入连续超预算样本后 MERGED 下进度与两行透明度均为 1，旧断言要求进度小于 1 而失败。历史 bea3 缺少该帧状态，不能追认其具体原因。
- [dd09](dd09/states.log)：首绘到采样相隔 389 ms，超过首行 380 ms 动画时长，坐标 93 已归位。首行位移检查移至首绘，保留原区间；后续仍验证中断、顺序和外壳不重播。
- [090c](090c/states.log)：移位检查改时点前，未挂调试器，完整和合并各六次中断通过。专项第一轮关闭草稿保护，第二轮开启并向真实 HvShell.sample 输入 540 个 3 ms 样本（预算 1.5 ms），不写玩家配置。不代表实际帧耗时。

## 35e5：17:40:42 资源加载时原生退出

标准 -Launch -TraceCrash，未进入 create。exception.dmp 6301824 字节，SHA-256 124EFA39BD49507F274FFE1B1F49E917DB6E7948BAC67BB45F06145B14A30ADC。读 ThreadList / ThreadNames / ModuleList / MemoryInfoList，核对磁盘 PE 时间戳、映像大小和校验和。见[上下文](35e5/context.txt)、[指令](35e5/instruction.txt)、[线程日志](35e5/thread.log)。寄存器数组按 x64 CONTEXT 的 RAX、RCX、RDX、RBX、RSP、RBP、RSI、RDI、R8–R15、RIP 排列。

TID 35332 Worker-ResourceReload-15，RIP 为 jvm.dll+0xa85727。栈探测循环写 R11=0x73e4bde000，该页在 1 MiB 栈预留区内，位于已提交区下方一页。转储时该页 MEM_RESERVE，非栈底保护区，不能判定栈空间用尽。没有解释此页为何未正常扩展。与 133f 的线程、指令和阶段不同，不能当作同源证明。JFR 前两段可读，最后一段未封闭，无法用它还原异常前最后调用。原始转储仅保留本机。

## 预触碰对照与最终检查

仅在隔离 PowerShell 子进程设置 JAVA_TOOL_OPTIONS 为 -XX:+UnlockDiagnosticVMOptions -XX:+AlwaysPreTouchStacks，未设置系统变量或改玩家启动参数。完整组命令同 35e5。专项命令同上并加 -TraceCrash。

- [aa68](aa68/finished.json)，17:41–17:48，jcmd VM.flags 确认标志生效；一次 VirtualQueryEx 抽查仅按线程日志中的栈区统计保留字节，76 个区间剩 16 KiB，部分仍有约 1 MiB，不能代表所有线程均已预提交。完整组 [步骤](aa68/steps.log) 覆盖 32 个练习、16 次迷宫折返、60 次来源检查、重进世界、45 次正式入口调用（非实际方块操作），146 张截图。控制台、信任中心均为 FULL。hover 记录没有证明物理悬停。退出 0、有完成标记。这一轮在最终 settled 等待调整前执行。
- [5107](5107/finished.json) 默认参数、不挂调试器，资源加载时同码退出，未到切页，无转储。不能与 35e5 合并归因。
- [3a28](3a28/failed.txt) 预触碰专项，固定等待 605 ms 后收敛检查失败。没有当时的帧时间，无法确认具体原因。最终按首绘时钟检查达到 605 ms 的绘制帧，2 秒停滞报错，保留页面和进度断言。
- [2d16](2d16/states.log) 17:50 最终专项，预触碰与调试器开启。FULL 和 MERGED 各 6 次中断检查；四次收敛帧时间 619、609、608、621 ms，options 均为 1。[完成退出 0](2d16/finished.json)。最终等待变更只补测了受影响的两页两档。以上样本不能证明预触碰修复或解决默认环境稳定性。
