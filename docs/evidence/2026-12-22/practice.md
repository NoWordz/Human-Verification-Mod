# 练习主路径 · 2026-12-22 北京时间

## 12 月 22 日深夜至 23 日 · 隔离客户端补测（北京时间）

沿用下文 B1949093 包，tools/qa/instance.ps1：23:54 英文 -MemePages e91f061df7ff4cd1b74f6a64e66bc609，71 个 pass、71 个 return，查看 0–70 首屏缩图。23:56 中文 -PracticePages 677944bdf33a4fc5a63c5156ac853abd，15 的洞穴和经典、27 的铜和经典、35 的经典、含水和竖向均过，35 含误选检查。合计覆盖 75 个练习入口，并非每种语言、每个随机分支各跑 75 次。23:59 -ExpansionPages 4a1bdd5a20434502adc24fcb831c811f，43 个 pass、列表滚动及动物两变体；-ScalePages 48dc3012d65346acbb19438b58ccba33，1920×1080 下 GUI 1/2/3/4/自动实际为 1/2/3/4/4，控制台和第 5 题两轮。以上均 complete=true、退出 0。

12 月 23 日 00:00，补充双语题目条件，空选提交从“跳过”改为“无匹配”，英文缩写用直撇号消除字间空隙。未改判定。离线 build hvGlTest 成功，XML 83 项无失败、错误、跳过；py -3 tools/qa/test_language.py 两项通过。候选 SHA256 C46BBDA7D4A064BBBC359FB62FA06CCE660DB03F695B9A02553B27B9F03244D1。

00:01 -RapidPages 937e25841eb342eb943ee5c8c180b0a0 通过。初跑 81a382c419a74ef6987770f063a9a6a4 在 65ms 操作延迟 4×25ms 的滑块失败。探针先检查透明时点击无效，再等待第 4 行显现，仍要求在动画中区分原始值 90 和绘制值 92。控制台和档案快速切页、动效 OFF/FULL 均过。

## 12 月 22 日 · 中文初测

23:42，图库修复包（见 sources.md），tools/qa/instance.ps1 -MemePages，57bb59eb402442a6acb3feb4e41abbb4，complete=true，退出 0。0–70 共 71 次 pass 和 71 次 return。首跑 68aecd0843ce40e5b97a53afa1a69279 于第 14 题提问页切入时点击 Yes 未进入 LETTER；脚本等待提问页动画完成后重跑，No、取消、申诉与重读均通过。未改变游戏剧情。

查看中文各题首屏截图缩图（0–14 首跑，15–70 重跑），第 53 题村民 4 上方可见绿粒子，67 题书架分散、有火把。第 56 题实际要求多选，原提示“每次只建一扇”易被理解为单选。改中英文提示，明确选全、分别判断，不改判定。

23:45，最终包 B19490930BC61ECEB6FD4EC9F4BE3F873D5390A635222130764BA79CB41AF21B。build hvGlTest 成功，XML 83 项无失败、错误或跳过；py -3 tools/qa/test_language.py 两项通过。HV_QA_SETTINGS=1，bb5f77a5e2254aeaba5e5c3f4ab42cf7 与 b0d3148f67f94963a060381f0d92fe66 均 complete=true、退出 0。中英第 56 题实机截图文字完整，单选一个正确位置判定不完整，选全通过。含第 53、67 题回归。未在文案调整后重复全套 71 题。脚本使用题面状态求解，不能证明玩家无需提示或所有变体均无歧义。
