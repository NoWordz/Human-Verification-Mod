# 串行默认/栈预触碰 A/B

同一开发包 C50BBD23、同一 20 模组配置、同一 QA 探针和 Java 25.0.5.21。两轮串行执行，之前的 Java 进程已退出。

- 2cfd：设置 StackPreTouch=true。create、ready、world-ready、练习 32、迷宫 16、来源 60、正式入口 45、finish 均有记录；exit 0、complete true、crashFiles 空。
- cca0：默认 JVM 参数。create 后到达整合世界并打印 in-game 时间，随后在 Worker-Main-18 触发 0xC0000005；exit -1073741819、complete false、有 exception.dmp。RIP jvm.dll+0xA85727，与 35e5 的 Worker-ResourceReload-15 栈探测位置相同。

这是一组强证据，说明预触碰在一次串行完整回归中通过，而默认参数在同类冷启动中再次触发相同 JVM 栈探测路径。仍不能把 JVM 内部触发条件进一步归因到具体模组或 Minecraft 世界生成调用；默认启动参数尚未修改。
