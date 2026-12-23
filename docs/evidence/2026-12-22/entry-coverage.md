# 十个真实操作入口：已有证据与补测清单 · 26.3 Fabric

按 [A01–A10](../../TEST-CASES.md#A-十个真实操作入口) 和 [交接要求](../../NEXT-SESSION.md) 核对。**4 项有部分原版结果，2 项仅有受控交互，4 项未找到真实入口运行证据。没有一项能据此勾完全部场景。** 本次只读仓库源码、测试和历史记录，未构建、未启动游戏。不同候选包的结果只说明当时覆盖范围，不代表当前包通过。

入口编号为 [Hooks](../../../platforms/26.3-fabric/src/main/java/com/niuqu/humanverification/mixin/Hooks.java) 传给 [VerificationScreen](../../../platforms/26.3-fabric/src/main/java/com/niuqu/humanverification/VerificationScreen.java) 的 action。下表“未见”限于仓库现有证据。

|用例 / action|真实路径与已有证据|仍需从玩家操作补测|
|---|---|---|
|A01 / 0 打开|部分。探针调用 WorldOpenFlows.openWorld，勾选后 phase 1→3 并重进世界，[aa68 步骤](../2026-12-20/rapid/aa68/steps.log#L614)、[完成且退出 0](../2026-12-20/rapid/aa68/finished.json)；[档案重连](archive-sync.md)也回到原世界。|从列表按钮、双击和键盘进入；Esc 回列表。用两个隔离存档核对所选 ID，只加载一次，下一次打开仍可触发。|
|A02 / 1 创建|未见。拦截 CreateWorldScreen.openFresh 的三参数重载；探针 createFreshLevel 直接造测试世界，绕过此入口。|点创建先验证，通过仅打开一次创建页；分别取消验证和退出创建页，均不生成世界；再设唯一名称和种子，确认只生成一个且参数正确。|
|A03 / 2 加入|未见。ConnectScreen.startConnecting；内置服重进不算。|隔离测试服列表、直接连接分别测，区分状态查询和登录。核对原地址、参数及服务端登录次数，未通过 0 次，通过 1 次。|
|A04 / 3 删除确认|未见。WorldListEntry.deleteWorld；清除信任档案不是此入口。|只选隔离空世界。取消验证不进确认；通过只进一次原版确认，点取消并重进原世界。不执行删除。|
|A05 / 4 挖掘|部分。[欢迎重试](welcome-retry.md) 调原版 startAttack，创造主手再次调用后方块消失；转向使重试失效。|生存长按走 continueAttack，核对裂纹、掉落和同一目标判定次数；创造秒破、换目标、松开重按。通过后持续按住不能消费，重新按下才破坏。|
|A06 / 5 放置|部分。同上，主手 startUseItem 再次调用后出现石头，转向失效。|主副手、潜行对箱子、换面或手持变化；持续按住走 handleKeybinds 的重复分支，不能提前放置、开箱或扣物；新按下一次才放置。|
|A07 / 6 功能方块|部分。[右键恢复](use-continuation.md) 原版拉杆跨帧通电，500 ms 后仍通电；另有受控返回值测试。|空手、持物分别开箱子和工作台，核对容器只开一次、无额外用物。拉杆最终状态不能证明调用次数。|
|A08 / 7 合成|未见真实 AbstractContainerScreen.slotClicked → 非空 ResultSlot。RetryGateTest 只测令牌。|背包、工作台各测普通和 Shift 批量，记录材料、产物、光标和容器。通过只恢复界面，同槽、索引、按钮和输入类型的新点击才免验；改点击、换容器、关闭菜单、结果或光标变化后不得沿用。对照原版数量，取消不吞物、不复制。|
|A09 / 8 实体|受控。[右键恢复](use-continuation.md) 对猪从 startUseItem 拦截，替换 interact 等方法记顺序；副手起步直接调 use。|隔离联机对村民主副手交易，未通过不开交易，通过只与原村民交互一次，无额外用物；移走目标或换手后不重放。|
|A10 / 9 床|受控。同上，床的 useItemOn 是记录替身，未证明入睡。|夜间可用床，6 和 9 同设必验，只出现 9，原床只发起一次睡眠；另测白天原版拒绝和目标失效。|

## 可复用操作

- 复用 [隔离脚本](../../../tools/qa/instance.ps1) 和 [Probe](../../../tools/qa/Probe.java)，仅用新建测试世界。各环境开关分轮运行，分支会提前结束。A01 复用 open → enter → verified → rejoined 或 -WelcomeTest 的 reload → verify-world → rejoin；保留选中世界和实际加载次数记录。
- A05/A06 复用 HV_QA_WELCOME_RETRY=1 的布置目标、瞄准、触发、消费和转向检查（5642e418）。A07、A09、A10 复用 HV_QA_USE=1 的拉杆和 [UseCheck](../../../tools/qa/UseCheck.java)（32f3cd48，三类合计 45 项）。两轮均模拟通过；要验完整流程，改走实际输入和答题，保留原版游戏模式，处理首次通过里程碑。
- 每项分别做成功、答错、Esc 取消，记录验证前、未通过、恢复后的原版状态和实际执行次数。答错或取消不能执行原操作。4、5、7 设必验、零冷却，第一次有效新输入后再对仍有效的目标操作，须重新验证；另做失效再返回。生存挖掘或可重复合成便于保持目标有效。
- [RetryGateTest](../../../shared/src/test/java/com/niuqu/humanverification/RetryGateTest.java) 可复用一次消费、输入不符、失效后不复活的断言；[策略探针](policy.md) 可复用取消、冷却及连击边界。策略采样、直接 ask、构造屏幕、手动 arm 均不证明真实入口。
