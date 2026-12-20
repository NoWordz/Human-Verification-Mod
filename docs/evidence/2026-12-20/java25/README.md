# 2026-12-20 18:46–18:51 · 三模组 Java 25 串行对照

从仓库根运行下列命令，第一轮退出后第二轮追加 -RuntimeJava D:/Android/Studio/jbr/bin/java.exe。两个运行时均为本机已有版本，javac、jar 沿用 Microsoft JDK。Loader 0.20.1、Fabric API 0.166.2+26.3、AtomLib 0.10.0-hotfix、HV 开发包及 QA，1920×1080、32 区块、隔离新世界。开启调试器和 JFR，均未传 -StackPreTouch。

~~~powershell
& ./tools/qa/instance.ps1 -Instance 26.3-Fabric -Candidate (Get-Item platforms/*/build/atomlib-consumer/libs/Human*.jar).FullName -Launch -TraceCrash -ExtraMod (Get-ChildItem D:/Myworld/.minecraft/versions/26.3-Fabric/mods -File -Filter *.jar | Where-Object Name -match '^(fabric-api-|AtomLib-)').FullName -Baseline
~~~

| 构建 | create 到 ready | 控制台、保存返回、finish | Java 退出 | 转储 |
|---|---:|---|---:|---|
| [Microsoft 25.0.5.0.2+1](ac55/summary.json) | [10.631 s](ac55/steps.log) | 完成 | 0 | 无 |
| [JetBrains 25.0.4.1 b635.79](50ef/summary.json) | [10.265 s](50ef/steps.log) | 完成 | 0 | 无 |

已比对游戏进程实际路径、启动日志、三个模组和 Loader 摘要；按 ZIP 条目名排序拼接内容的探针 SHA-256 相同。各目录 game.txt 为加载及退出摘录，原始记录按 summary.json 的 id 位于 build/instanceqa/。此次为基线，不包含全题库、重进世界和正式抽题。

按各自 threads.log 中的 stack dimensions 去重，使用 Windows VirtualQueryEx 只读统计游戏进程这些区间内 MEM_RESERVE 字节数，记录末段仍为 MEM_COMMIT 的区间。直方图键为未提交字节数，值为区间数。不是活跃线程精确计数，线程退出或地址复用可影响结果。Microsoft 首条未记录采样时间，不用于对照。

在 ready 后、world 前，[Microsoft 18:47:54](ac55/stackcounts.log) 与 [JetBrains 18:50:24](50ef/stackcounts.log) 分别有 20 和 19 个 1 MiB 栈区仍预留 880640 字节（860 KiB）。两者均观察到部分提交，未捕获异常页。每组一次且补丁版本不同，无法比较崩溃率、分离厂商和补丁影响或证明更换运行时有效。
