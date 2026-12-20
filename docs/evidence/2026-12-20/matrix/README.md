# 26.3 Fabric 缩减矩阵 · 2026-12-20（北京时间）

各次串行运行 tools/qa/instance.ps1 -Instance 26.3-Fabric -Candidate <开发包> -Launch -TraceCrash。三、四模组用 -ExtraMod 显式传入 API、AtomLib 及可选 Modern UI，HV 由 Candidate 加入。顶层数量不含 QA 探针及嵌套库。默认指不启用 -StackPreTouch，所有组都有调试器和 JFR。各目录 game.txt 摘录 Loader 清单，summary.json 记录输入与结果；原始运行目录 build/instanceqa/ 下按 id 查找。

| 组 | 运行 | 观察 |
|---|---|---|
| 3 默认 | [7d64](7d64/failed.txt) 18:25–18:28 | ready 后 12 个 pass。submit-12 已是 12:3，pass-12 检查时回到 -1:0，探针失败，Java 退出 0，无原生转储。未确认帧延迟原因。 |
| 4 默认 | [425a](425a/summary.json) 18:29–18:36 | 加 Modern UI 3.13.0.16，完整通过。 |
| 3 默认 | [88b3](88b3/summary.json) 18:37–18:43 | 同一探针复跑，完整通过。 |
| 20 默认 | [cca0](cca0/summary.json) 18:19–18:20 | 沿用此前串行轮，create 后 ready 前退出 0xC0000005。 |
| 20 预触碰 | [2cfd](2cfd/summary.json) 18:11–18:17 | 沿用此前串行轮，加 -StackPreTouch，完整通过。 |

五轮 JDK 路径一致，重新逐项比对 run.json 中所有输入摘要与现有文件，探针按 ZIP 条目名排序拼接内容的 SHA-256 相同。完整通过均有 finish、完成标记、退出 0，32 个练习、16 次迷宫、60 次来源检查、45 次验证入口调用、146 张截图。未实际操作 45 个方块。之前四个并发进程不纳入矩阵。

cca0 转储 SHA-256 073C8561555AA2E09DECC0500AD9F39192F4D13C0AED1AC47E0B77F57471C5E3。线程 42804 Worker-Main-18，jvm.dll+0xA85727，R11=0xA0154DE000。MemoryInfoList 显示栈底 0xA015400000，0xA015404000 起 0xDB000 字节为 MEM_RESERVE，0xA0154DF000 起 0x21000 字节已提交。故障位置在已提交区下方一页，与 [35e5](../rapid/35e5/context.txt) 布局一致，未解释为何未扩展。与 133f 的空地址读取分开追踪。

三、四模组都有通过样本，不能排除偶发故障。先前 [7b12](../followup/7b12/finished.json) 三模组未挂监视也曾同码退出，无栈，不可判为同源。没有依据把原因归给 Modern UI 或其余 16 个模组，也不足以建议全局更换 JDK 或强制预触碰。
