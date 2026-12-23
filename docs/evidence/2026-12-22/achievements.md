# 直接反制与半本图鉴 · 26.3 Fabric

2026-12-22 北京时间。以下客户端运行编号对应本机 build/instanceqa。两个改动分包验证。

## 直接反制

tools/qa/instance.ps1，26.3-Fabric，HV_QA_COUNTER=1。隔离世界直接打开 action=4、题号 13 的正式验证屏幕，模拟点击，走正常结算；不覆盖随机抽题和实际挖掘入口。

- 21:41，58fdaa6981044d5ea313d28e2e29b477：旧包先选真人，1 秒超时后反制，passed=1 direct=1，断言失败。
- 21:43，c7d65dcf8f7a49c58eb05fa92df6dace，F6B5FC6E：同场超时后普通/直接计数为 1/0，随后三场为 2/1、3/2、4/3，仅最后一场解锁。内存和磁盘一致，complete=true，exitCode=0。独立静态复核无阻断项。

## 半本图鉴

21:49，平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" test --tests "*TrustBookTest"，修改实现前 16 项中 2 项失败，35/71 和旧版 7/15 均提前授予。改后同参数运行 build hvGlTest 退出 0，XML 共 75 项，失败、错误、跳过均为 0。JAR SHA256 A2AE45C49724B912D5CF6C6C64CECE549F3765644636FF3204FEB0BE7C8BF746。

覆盖 35 种后重读与重复发现不解锁、第 36 种未通过也能解锁、已持有的 35 种旧奖保留且不重复授予；构造 v1、v2 档案检查 7/15、8/15、15/32、16/32 和转存重读。仅档案逻辑与构建检查，未重跑客户端成就界面或远端同步。
