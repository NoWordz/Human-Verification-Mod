# 连续拖动与空闲超时 · 26.3 Fabric

2026-12-22 北京时间，tools/qa/instance.ps1 隔离实例 26.3-Fabric，HV_QA_DRAG=1，Fabric API、AtomLib 0.11.2，JDK 25。沿用 PowerShell 5 内存适配、4 核与预触栈。运行目录位于 build/instanceqa/。

通过练习屏幕 Panel.start 打开题目，预览就绪后设置 1 秒空闲超时，向 VerificationScreen 发送鼠标按下及每隔 250 ms 一次的 6 次拖动。检查原题对象和抓取状态，再按住静止 1.1 秒，检查自动换题。新包还检查换题后未抓取时拖动及松开不刷新时钟。

|题型|旧包持续拖动|新包持续拖动|新包静止超时|
|---|---|---|---|
|32 末影人|换题|保留|换题|
|22 红石|换题|保留|换题|
|31 迷宫|换题|保留|换题|
|28 动物配对|换题|保留|换题|

- 21:35，5bac4c8896bd4456b3f4dfc7816098fe，旧包 F11A02B4，active resets=4，断言失败。
- 21:36，平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest 退出 0，XML 共 72 项，失败、错误、跳过均为 0。
- 21:36–21:37，0a0db73382a74a16983c956ae8baca1a，SHA256 79875868E620DBA0EE79DA5CC7C523F7900D33230FB5C5283BD5C31C159F5BB8。四题 active=true、idleReset=true，全部无效拖动检查通过，complete=true、exitCode=0。

独立静态复核无阻断项。测试使用合成鼠标事件，覆盖实际屏幕输入和计时，不覆盖物理鼠标、正式抽题及所有共享拖动逻辑的其他题型。
