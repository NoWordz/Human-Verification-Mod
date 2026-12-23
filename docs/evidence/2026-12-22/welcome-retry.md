# 首次欢迎与免验重试 · 26.3 Fabric

2026-12-22 北京时间，tools/qa/instance.ps1，26.3-Fabric，HV_QA_WELCOME_RETRY=1，JDK 25，Fabric API、AtomLib 0.11.2。运行编号对应 build/instanceqa。

- 21:59，aa8ab1ead3ca46f3b1f083e2c888db8e，旧包 A2AE45C4：挖掘和放置通过后均 waiting=false，欢迎抢先打开，三次检查失败。原因是等待重试的判断原来只保护了里程碑，欢迎界面会让下个 tick 的目标校验失败。
- 22:00，平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest 成功，XML 共 75 项，失败、错误、跳过均为 0。独立静态复核未发现阻断项。
- 中间测试 fae39c0a 放置前瞄准失败，改用不同方向的目标；3bb9f7a3 将关闭动画中的欢迎页误判为里程碑，改为等待退出。候选包未变。
- 22:03–22:04，5642e418950540e28c8a3e2948651952，SHA256 9F203F230692F752BFB0E93D766FE83FB6D0572E9A9426AD1BC80E44C101AA69。挖掘、放置及两种转向场景均 waiting=true、screen=null。再次操作消费重试并观察到方块破坏或放置；转向使两种重试失效，受伤期间不弹窗。恢复后欢迎使用 Eye，提前关闭被拒绝，约 5 秒后可关闭，首次通过里程碑立即可关闭。complete=true，exitCode=0。

隔离单人创造世界。为构造首次欢迎尚未确认的窗口，探针关闭未完成的欢迎页，用 hurtTime 模拟受伤，调用原版 startAttack/startUseItem 和验证屏幕 finish()。核对客户端方块状态，未模拟物理按键、完整答题、真实伤害或远端服务器；未重跑其余三种里程碑。保持原重试规则：目标始终有效且不操作时继续等待。
