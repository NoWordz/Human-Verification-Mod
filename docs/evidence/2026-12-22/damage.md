# 受伤中断与保护期 · 26.3 Fabric

2026-12-22 北京时间，tools/qa/instance.ps1，26.3-Fabric，HV_QA_DAMAGE=1，JDK 25，Fabric API、AtomLib 0.11.2。编号对应本机 build/instanceqa。

- 22:13，旧包 9F203F23，c1c22f90e30c4f2e99bec8cf867a6b8b：原版客户端伤害事件及血量更新两条路径均为 hurtTime 10→10，前者血量不变，后者 20→19。两次 interrupted=false，missed=2。
- 中间包 DB94EE22：a923be6d 两个漏判已消失，测试猪缺少 ID 导致对照失败；分配空闲 ID 后 40e20873 完成。按独立复核建议将 hurtTo 注入限定为 PUTFIELD，重新构建复测。
- 22:19，平台目录 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest 成功，75 项 XML 检查，失败、错误、跳过均 0。SHA256 325FEB9E3E07426C921DCDD80982E549F527C03687145DCFAAF5FFE42678C7CD。
- 最终包 edc88030 通过；复核后加强每击扣血断言，22:21–22:22，8e611e33414d4c3bb203fb5b8db65d16，complete=true、exitCode=0。两条同值路径均中断，含 finish 后关闭中受伤；默认 30 秒保护，按策略时钟检查截止前 1 ms 拦截、截止时恢复。回血和测试猪受伤未中断。
- 内置服连续两击 20→18→16，累计受伤中断由 2 增至 3；着火、中毒后依次为 4、5。死亡重生、传送下界、断线均未执行被拦截操作，离线后无绑定档案和保护期。

范围：直接打开正式验证屏幕，使用原版客户端处理方法注入同值事件；实际服务端伤害在隔离存档中施加。验证私有暂停后，在测试进程内将 multiplayerScope 设为 LAN，确认客户端不再暂停。未对外开放端口、未测试真实远端延迟或其他玩家加入。独立静态复核未发现阻断项。
