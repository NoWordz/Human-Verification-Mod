# 九宫格图库 · 2026-12-22 23:35 北京时间

按 IMPLEMENTATION.md 第 43 行，Panel.start 首抽，Panel.result 通过后进入下一轮才重抽九宫格来源；reset 只重建同轮题面。动态题正常只有一轮，配置控制补图数。第 23 题不抽来源，Challenge.mixed 和权重不变。

隔离客户端 HV_QA_SOURCES=1，tools/qa/instance.ps1 -Instance 26.3-Fabric -Launch，使用本地 Fabric API、AtomLib 和候选包。旧包 661f13ea7e784d29a463e0dcb16ab6f3 第一题从 0% 切到 100%，第二轮首格仍为 wild8_247.jpg，断言失败。新包 1a951831ae2848fe99c1958e85b318f9 完整退出 0。测试直接设置 total=2、切换概率、调用 replace/result/update，检查两方向换轮、动态补图、答错重试、超时生成空题和第 23 题来源标记。动态换轮仅为模拟。另从练习页进入 1–5 题，在 0/100% 各一次、默认 30% 各十次，逐格比对实际素材与来源；默认抽到现实素材分别 5、4、2、3、5 次，不作为分布检验。

build hvGlTest 成功，XML 83 项，失败、错误、跳过均 0。JAR SHA256 3247FECA6E7CF78E42C5E1F4D84BDCA2295819E127062048A881CEB50DDB4283。
## 复核补测

23:38 同包 2f52002c71e34cafa343d73b65ca8943，退出 0。改为分开记录 round-sources.tsv 与 sources.tsv。前者逐格核对初始 36、补图后 81、答错后 36、超时空题 36、换轮后 36，共 225 条；后者 252 条，默认各十次抽到现实 3、2、3、2、5 次。
