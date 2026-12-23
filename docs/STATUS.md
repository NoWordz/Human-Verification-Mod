# Human Verification / 人机验证 · 项目状态

## 2026-12-23 · v1.0.1 候选（26.3 Fabric）

- 北京时间 12:41–12:43，平台目录离线 build hvGlTest 成功，XML 84 项，无失败、错误或跳过；py -3 tools/qa/test_language.py 通过 2 项。成品 SHA-256 FA3AFD0EF79856FEFFFF0612138EC75F101AA0AD8074CE56576731994DA350DE。已查 fabric.mod.json、压缩完整性、许可文件、79 张照片哈希、300 张场景和 40 道分割图引用。原站许可未逐页复核。
- tools/qa/instance.ps1 隔离实测：HV_QA_CRAFT=1（2f987c7e），Modern UI、Sodium、Mod Menu、ImmediatelyFast、FerriteCore 同装；原版背包结果槽取消、材料变化、普通和 Shift 合成通过，3 原木得到 12 木板。旧包 71101860 在材料数量变化后仍保留免验，修正后 0529aaa1、a774dff3 及本次均通过。HV_QA_MAIL=1（78397fcc）同档一次、他档无信、Esc、无重放均通过。两项 v1.0.1 运行均正常退出。
- 升版前同一生产代码的隔离验证（12:29–12:34）：HV_QA_MENU=1（fb2fa4f0）取消/通过，创建页打开、原版删除确认取消、重进原档；加入仅恢复至本机端口 0 的预期连接失败页。HV_QA_WORLD=1（74fb13bb）拉杆、床重生点、村民交易；HV_QA_WELCOME_RETRY=1（6fe70dfd）五模组同装，挖掘放置的试验使用模拟通过，实测重试和转向失效。未覆盖远端登录、真实 LAN、所有第三方容器或全部长按输入。此次新增改动由主线程自审。

## 2026-12-23 · 26.3 Fabric 本地部署

已替换下方实例同名包，SHA256 8287BFD45DDF04948EDA29C5C9E78D76160DD6203C154A96883857BC01A9F317，回滚 humanverification-rollback/BB1C3A9E.jar，两者哈希核对通过。离线 build hvGlTest 成功，XML 83 项无失败、错误、跳过。00:30 北京时间，HV_QA_MAIL=1 tools/qa/instance.ps1 隔离运行 976e1d30cf364c3e97e2f3db15732a61，使用实例 AtomLib 0.10.0-hotfix 和 Fabric API，complete=true、退出 0。第 14 题直接构造正式 action 6，点击 Yes 保存退出，另档无信，原档 LETTER 截图确认，Esc 后再进不弹，原操作回调 0 次。旧包 516d22e1 在 LETTER 断言失败。其余正式入口仅静态复核。存档 humanverification/<UUID>.suspension 只记录动作编号，写入失败记警告并原地显示；损坏标记需排查。未启动玩家实例。

## 2026-12-22 · 当前状态与会话交接

**[下次会话待办](NEXT-SESSION.md)** 已汇总审计问题、验收缺口与待选方案。先讨论交互恢复，再讨论档案写入失败时的进度同步。下方按时间倒序保留历史证据，旧版的“当前”与“待验”仅适用于该条记录。

- v1.0.0 Demo，26.3 Fabric，Java 25，未公开发布。main 已推送至 d9f0425（双语 README）；ce56bf0 包含 Logo、作者、Credits、MIT 与第三方声明；4e26dc9 为 Demo 收尾与代码审计。当前 71 题、75 个练习入口、27 项成就，档案 v9。
- 当前安装文件：D:/Myworld/.minecraft/versions/26.3-Fabric/mods/Human Verification-Fabric-26.3-v1.0.0.jar。清理后再次核对，仅一份，和平台构建包 SHA-256 均为 BB1C3A9EC9DC454F72867D03CC51776336A9E66897CC11AF83004DEA82EF024E。上一个可回滚包为实例 humanverification-rollback/17B31955.jar。
- 沿用 2026-12-22 平台目录离线 build hvGlTest 成功记录，清理前核对测试 XML：71 单测及 1 GL，失败、错误、跳过均为 0。09:44–09:45 UTC 对 BB1C3A9E 使用 tools/qa/instance.ps1 隔离加载 Mod Menu 21.0.1，核对[实际列表](evidence/2026-12-22/metadata/mod-info.png)、[步骤](evidence/2026-12-22/metadata/steps.log)与[正常退出](evidence/2026-12-22/metadata/finished.json)。此后仅改 README。较早的 71 题与 43 题双语回归对应下方各自的包，不是对 BB1C3A9E 重跑。此次交接未修改运行代码、重建或启动游戏。
- 10:03 UTC 清理：51 个隔离 QA 运行目录、临时图和日志、构建中间产物、旧开发包及过期回滚包，共 84 项、10,748 个文件、4,876,250,283 字节。全部移入 Windows 回收站，逐项核对来源、原路径消失及回收项存在。保留源码、当前成品、最近回滚包、两套 AtomLib Maven 输入、Gradle 共享缓存、测试结果与 docs/evidence。清理回执在本机 build/cleanup-20261222.json。
- 清理前后实测可用空间（字节）：C 129885573120 → 129885200384，D 106401394688 → 106398744576。未清空回收站，移入体积不等于释放空间。

## 2026-12-22 · v1.0.0 Demo 首次部署（历史）

- Minecraft 26.3 Fabric，Java 25，71 个图鉴题型、75 个练习入口、27 项进度。完成[代码和触发审计](DEMO-AUDIT.md)、[一百万次策略模拟](distribution-v1.txt)、[中英文更新记录](../CHANGELOG.md)和[路线图整理](DESIGN-ROADMAP.md)。未更改触发策略或添加新入口。
- 09:16 UTC 已核对 26.3-Fabric 实例中仅一份 Human Verification-Fabric-26.3-v1.0.0.jar，SHA-256 为 17B31955B144EAE9BB513A96370BA42EDDC482A1D1FC3134E0EA79FBA0398F9E，旧包备份 humanverification-rollback/A8B5F9EE.jar。未启动玩家实例。档案 v9，旧版不能读取 v9。
- 平台目录执行 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，71 单测和 1 GL 测试通过，无跳过。核对包内 Fabric 版本、27 份进度、637 个中文和 728 个英文键、各 71 条独立手记及共用键的格式参数。中文档案部分内联，未使用的两个中文旧键没有英文对照。
- 隔离 26.3-Fabric，Fabric API + AtomLib + 候选包，tools/qa/instance.ps1 -Launch -TraceCrash -StackPreTouch。09:10–09:11 UTC，08BEAF24 的 -MemePages [中文](evidence/2026-12-22/demo/zh-all-steps.log)和[英文](evidence/2026-12-22/demo/en-all-steps.log)均完成 71 题操作。截图发现[进度错误](evidence/2026-12-22/demo/zh-all-row-61.png)，自动解题不能代替文案核验。
- 仅修正第 54 和 61 题语言资源及相应 QA 断言后，09:15 UTC 最终包 -ExpansionPages [中文](evidence/2026-12-22/demo/zh-final-steps.log)、[英文](evidence/2026-12-22/demo/en-final-steps.log)各通过 43 题，四次均 complete=true、退出 0。核对[第 54 题](evidence/2026-12-22/demo/zh-final-row-54.png)、[中文进度](evidence/2026-12-22/demo/zh-final-row-61.png)、[英文进度](evidence/2026-12-22/demo/en-final-row-61.png)和[申诉信](evidence/2026-12-22/demo/zh-all-suspension.png)。没有逐一跑完所有随机组合、真实十种操作、多人和第三方模组矩阵。旧版截图和动画保留为历史记录。
- 仍需讨论主副手恢复、保存失败后的同步、短超时拖动、成就边界与第三方适配，详见审计。历史原生异常尚无根因结论。

## 2026-12-22 · 列表滚动与动物配对（已部署）

08:49 UTC 部署至 D:/Myworld/.minecraft/versions/26.3-Fabric。安装包 SHA-256 A8B5F9EE81579602C9F1699235C680C25F6DEA8DF03A121FD3D27453F778102D，旧包 humanverification-rollback/D20C18E7.jar，均已核对。恢复动态选图提示，测试验证和图鉴按行平滑滚动、支持拖动滑块；开饭了使用原版牛、猪、鸡、猫模型。[练习记录](evidence/2026-12-22/scroll/practice-steps.log)。

08:50 UTC 使用同一安装包运行隔离 WelcomeTest，[五种弹窗实录](evidence/2026-12-22/popups/all-popups.mp4)，[步骤](evidence/2026-12-22/popups/steps.log)。仅录制时延后自动关闭，集齐图鉴和全成就预置至最后一项。

## 2026-12-22 · 生存题与旧题改造（已部署）

08:19 UTC 已部署至 D:/Myworld/.minecraft/versions/26.3-Fabric。安装包 SHA-256 D20C18E751DCC08C1555C16A1B23879516C71216D93453043FF6B76AFBE7C5D4，旧包保存在 humanverification-rollback/48676F25.jar，两者均已核对。未启动玩家实例，未修改配置。旧版无法读取 v9 档案。

D20C18E7，71 个图鉴题型、75 个练习入口。新增 66–70，改造 9、15、20、21、22、24、26、28。档案 v9。离线 build hvGlTest：71 单测、1 GL 通过。08:13 UTC 中文隔离 [ExpansionPages](evidence/2026-12-22/workshop/practice-steps.log) 和 08:14 [WelcomeTest](evidence/2026-12-22/workshop/world-steps.log) 均完整退出 0，覆盖新增题正式验证、练习、末页手记与回放。首次回归的羊手记滚动坐标已修正。未测多人和英文实机。

## 2026-12-22 · 图鉴详情与进度位置（未部署）

2B02E5CD，离线 build hvGlTest 通过（67 单测、1 GL）。包内中英文各 66 条独立手记。首次欢迎 Eye.class 与部署包 48676F25 逐字节一致，保留原 5 秒等待和独立的特殊事件动画。07:42 UTC 中文隔离 [WelcomeTest](evidence/2026-12-22/gallery/steps.log) 和 [PracticePages](evidence/2026-12-22/gallery/practice-steps.log) 均退出 0。覆盖未发现、未通过和已通过详情、图鉴重玩不记档、原列表位置、关闭动画反转、底部轮次与点选进度。未逐页实测全部语言和缩放。

## 2026-12-22 · 特殊事件弹窗（未部署）

CF7289CE，首次欢迎沿用原 Eye.java 和 5 秒等待；[四个特殊事件](TRUST.md#特殊事件弹窗)使用独立动画。离线 build hvGlTest 通过（67 单测、1 GL）。07:20 UTC，26.3 Fabric 最小组合 WelcomeTest，启用 TraceCrash 和 StackPreTouch，[步骤](evidence/2026-12-22/milestones/steps.log)、[退出 0](evidence/2026-12-22/milestones/finished.json)。首次通过和反制走正式验证，图鉴及全成就在隔离档预置到最后一项再结算。重试延后使用模拟目标，未实测多人。v8 存储待展示事件，旧版不能读回。

## 2026-12-22 · 题面间距与多轮切换（未部署）

候选 9EE87D26，离线 build hvGlTest 通过，65 单测、1 GL。无说明的网格直接使用横幅下方空间，多轮显示当前轮次，换轮时平移答题区。单轮不显示计数，补图不增加轮次。

06:37 UTC [中文布局 66 题](evidence/2026-12-22/rounds/layout-steps.log)（46AD0D1B，加入多轮动效前），06:39 [中文多轮练习](evidence/2026-12-22/rounds/zh-steps.log)（DF21DEBA）。打包与英文测试同时占用开发包导致一次失败，重建后以最终包复测：[英文 66 题](evidence/2026-12-22/rounds/en-steps.log)、[中文单人正式验证](evidence/2026-12-22/rounds/world-steps.log)退出 0。隔离脚本指定轮次及种子，检查切换期间输入、关闭动效、配对和猪题换轮、每场只记一次。未覆盖多人及所有缩放组合。

## 2026-12-22 · 成就条件调整（未部署）

候选 4F512B15，[27 项条件核对](TRUST.md)，调整 6 项。26.3 Fabric 离线 build hvGlTest 通过，65 单测和 1 GL 无跳过。旧代码首场功能方块无误通过触发 0、1、26，新版只授予 0。05:30 UTC 隔离 WelcomeTest 固定触发普通功能方块验证，逐项检查成就标志，[实机截图](evidence/2026-12-22/awards/award-toast.png)和[步骤](evidence/2026-12-22/awards/steps.log)，[退出 0](evidence/2026-12-22/awards/finished.json)。连续三夜、断档与 v6 迁移由单测验证，未在多人或实际连续三夜中实测。

## 2026-12-21 23:15 UTC+8 · 26.3-Fabric 本地已部署

实例 mods 内 JAR 与已验收构建 SHA-256 一致：48676F25E383E6A0D56DF9D5D3F55CA9DD5EAED50936280B765620DEA93C2A0E。旧包已核验，保存在实例 humanverification-rollback/D98D1861.jar。部署后回读触发率为 100/85/65/100/1/1/10/5/10/30%。未启动玩家实例，未公开发布。

48676F25：[新增 16 道生存与社区梗题](evidence/2026-12-21/survival/README.md)，现有 66 个图鉴题型、70 个练习入口。60 单测、1 GL、中英文练习和单人隔离正式抽题通过。档案升至 v6，兼容读取 v1–v5；旧版不能读回 v6。保留触发配置、服务商权重及去重规则，池内新增候选会改变题型占比。

[开屏复现与布局验证](evidence/2026-12-21/rebuild-layout/README.md) · [默认概率及逐题审计](ROUND-AUDIT.md)。单人已读标记改存档内，旧档升级后会再提示一次。多人地址规则不变。候选 171B3A82 调低创建、加入、挖掘、放置默认概率，离线 build hvGlTest 通过（57 单测、1 GL），模拟百万次请求。题库、抽题权重、去重及已部署 JAR 未变。已有配置优先，本机单独重置了十项触发率，尚未实机复测触发频率。

## 2026-12-21 · 上一版部署记录

已核对实例 mods 目录中的 Human Verification-Fabric-26.3-v0.0.0-dev.jar 与构建产物，SHA-256 均为 D98D18614C912D667E7ECF803EF89363ADF096F9775E1672E126873C92834E5D。上一版 DD7E3EEF 保留用于回滚。未公开发布。

部署包有四个服务商、50 个图鉴题型、54 个练习入口。按玩家和存档绝对路径或服务器地址判重，显示满 5 秒即记已读；已复现同路径重建漏弹。[下一轮](DESIGN-ROADMAP.md#下一轮玩家反馈)。

## 2026-12-21 · 键盘与进度回归（当前部署包）

D98D1861…，离线 build hvGlTest 通过（56 单测、1 GL）。13:44 UTC [RapidPages](evidence/2026-12-21/simplified/a5d4-steps.log) 通过拖动、松手、Home、End、左右键和 Shift 步进。13:46 UTC [WelcomeTest](evidence/2026-12-21/simplified/1cc3-steps.log) 通过 26.3 按键事件、跨档往返及内置服 27 项同步和撤销。全量同步使用测试档案，不代表逐项完成自然解锁。首次探针误用旧键码、将移除后仍保留的客户端缓存当成活跃进度，修正为检查原版树、内置服和存档。两份存档退出后均无残余 HV 进度。远程联机待验。

## 2026-12-21 · 精简版（历史候选包）

开发包 A88B267E…，离线 build hvGlTest：56 单测和 1 GL 通过。隔离实例 tools/qa/instance.ps1（26.3-Fabric，Java 25）：[WelcomeTest](evidence/2026-12-21/simplified/dfce-steps.log) 10:24 UTC 完成，首次倒计时、控制台四页、档案三页、保存、世界外不计数、正式验证、L 进度、自绘通知、练习不计数、A→B→A 恢复、清除与撤销通过。[RapidPages](evidence/2026-12-21/simplified/9611-states.log) 10:22 UTC 完成，滑条原坐标 90、绘制位置 92，松手未跳值。09:48 UTC 的 [ExpansionPages](evidence/2026-12-21/simplified/15cd-steps.log) 沿用候选包 5ACE36C5 的铜块及 12 道新增题验证，后续未更改横幅和判题。多人、全部成就逐个授予和真实高分辨率皮肤待验。

## 2026-12-21 · [四服务商、50 题、54 练习与原时序回归](evidence/2026-12-21/update/README.md)

开发包 DD7E3EEF…，55 单测、1 GL 通过，隔离测试范围见链接。旧部署记录不代表已安装本轮包。

## 2026-12-21 · [首帧优化、H 档案与首次提示](evidence/2026-12-21/first-open/README.md)

当时开发包 2957E29D…，55 单测和 1 GL 通过。按 H 打开身份信任中心，/hv 打开配置。首次提示按本机玩家与单人存档路径或服务器地址分别记录，满 5 秒后写入。单人隔离实测通过，多人待验。以下部署记录为历史版本。

**当前基线**：26.3 Fabric，42 个练习入口，38 个图鉴题型。下方按时间倒序记录各次实测，旧包的待办和安装路径只适用于当次记录。[剩余工作](DESIGN-ROADMAP.md)包括弱设备、Modern UI 扩展组合和真实操作入口；原生退出排查暂停。

已核对部署包与构建输出 SHA-256 一致：`E4A90FFE9740C5FB1E93032B8B8F0188F3928F59D102BF3949044EEFED9E58F2`。复核客户端依赖、10 个入口与注入类、79 张 field.tsv 照片摘要及共用翻译键的 %s 参数。语言文件不完全对称：108 个英文 trust.* 键的中文文案由 TrustPanel 提供；中文 trapPrompt、counter 两个旧键未找到直接调用。

## 2026-12-20 22:33 · MC 题面与铜系列

[附魔台与记忆墙](evidence/2026-12-20/meme-copper/inspection-row-16.png)、[听声与交易](evidence/2026-12-20/meme-copper/inspection-row-29.png)、[三种铜题](evidence/2026-12-20/meme-copper/inspection-35-CLASSIC.png)已接入正式抽题和练习。42 个入口、38 个图鉴编号。候选 E4A90FFE…，build hvGlTest 通过（55 单测、1 GL）。隔离 26.3 / Loader 0.19.5 / API 0.166.2+26.3 / AtomLib 0.8.3，-PracticePages 中文[解题、返回](evidence/2026-12-20/meme-copper/steps.log)及[退出 0](evidence/2026-12-20/meme-copper/finished.json)。[播放事件](evidence/2026-12-20/meme-copper/states.log)与村民选项一致，不代表九种音效均已试听；英文、世界触发未复测。

## 2026-12-20 22:18 · [练习题面拆分](evidence/2026-12-20/practice-split/practice.png)

测试验证 → reCRAFTCHA 直接选钻石矿与发光地衣、偶数点选、铜块氧化排序、月相排序。练习共 40 个入口；正式验证保留 38 个题型与随机分流，图鉴仍按原编号合并统计。构建 `99AEBF02…`，52 单测及 1 GL 通过。隔离客户端 26.3 / Loader 0.19.5 / API 0.166.2+26.3 / AtomLib 0.8.3，-PracticePages 中文实测四项[打开、解题、返回](evidence/2026-12-20/practice-split/steps.log)，[退出 0](evidence/2026-12-20/practice-split/finished.json)。未复测英文和世界触发。

## 2026-12-20 21:50 · [第 32 题末影人视线](evidence/2026-12-20/gaze/gaze.png)

EntityPreview 调用客户端原版末影人渲染器及眼睛层。第 36 题按要求保留隧道。平台目录执行 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，51 单测 + 1 GL 通过；开发包 921F8D7E082AEB8FC663E2501E74E794C8DE6ED4C206F958226ACF2DB070425E。沿用[猪题隔离命令](evidence/2026-12-20/pig-renderer/README.md)，将 -PigPage 换成 -GazePage。5186e4c455b045628d56d3d674775aea 中文主菜单[直穿失败、绕行提交、返回释放](evidence/2026-12-20/gaze/steps.log)，[退出 0](evidence/2026-12-20/gaze/finished.json)。未实测世界触发、第三方资源包及 Vulkan。

## 2026-12-20 21:24 · [第 37 题原版实体预览](evidence/2026-12-20/pig-renderer/README.md)

猪题已改用 EntityPreview 和客户端原版猪渲染器，取代旧几何预览。中文主菜单误选、重置、正确提交、返回与正常退出通过。盔甲架仅 QA 使用。第 32、36 题未变。

## 2026-12-20 21:16 · [通用实体预览](evidence/2026-12-20/entity-preview/README.md)

Panel.preview 使用原版 EntityRenderDispatcher.submit、独立渲染队列及透明离屏目标。盔甲架原始、局部变换、追加材质、恢复及缓存刷新通过实机像素检查；完成后退出 0xC0000005。仅专项调用，未替换题目模型。

## 2026-12-20 20:45 · [猪题绘制与离屏证据](evidence/2026-12-20/pig/README.md)

第 37 题原创模型改用客户端 ModelPart.render，正常和长高互换两种网格通过离屏检查；未换原版猪模型。第 32、36 题未换角色。初版菜单启动在加载资源时异常退出，最终包未实机验证。

## 2026-12-20 20:28–20:31 · 控制台、题面与动画间距

26.3 Fabric 执行 `./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest`，最终包 FCF28DA380DC1CE3FE0DC15665E5853223BD2A691A51F16B8A602FC1E7FB6F4F，51 单测 + 1 GL 通过。独审指出的列表入场覆盖页脚问题已限制位移并补测，复核通过。

沿用[最低依赖 JBR 菜单命令](evidence/2026-12-20/memes/README.md)。位移修正前 054F3EF083B12F064135CEABCD75C4282063956DF8B6C90801287F2F7AB7CA8B，-UiLanguage en_us，550ad22bf6a148f6978f8ac44885e3fd，[控制台](evidence/2026-12-20/controls/console-2.png)、[练习](evidence/2026-12-20/controls/practice.png)、[末行编辑](evidence/2026-12-20/controls/edit-last.png)、信任中心、条款及 28 道练习[步骤](evidence/2026-12-20/controls/steps.log)完成，[退出正常](evidence/2026-12-20/controls/finished.json)。最终包中文 [df67](evidence/2026-12-20/controls/df67eca6b78d465c8887715e12b9e6a9.json)、[7bd5](evidence/2026-12-20/controls/7bd5bbc84fb842c5ad5cf8fd2e61c5b9.json) 均在资源加载时退出 0xC0000005，未到菜单；动态页脚点击与最终包实机待验。

## 2026-12-20 20:17–20:20 · 排版、隧道与猪模型

正文使用字体实测宽度断行、整组适配，段间距 layout.gap，行高 type.line / compact_line。覆盖条款、隐私、邮件、申诉、题干与信任中心部分页面；单行控件仍保留适宽。候选详情：[中文](evidence/2026-12-20/layout/zh-candidate.png)、[英文](evidence/2026-12-20/layout/en-candidate.png)。第 36 题换为实拍山壁叠加 2×2 隧道，第 37 题为原创立体猪投影，未使用原版猪模型或白眼角色。

26.3 Fabric 离线 build hvGlTest（同下方构建命令），48 单测和 1 GL 通过。最终包 BABB3835D5AE067B9862658C106CC5B2E81CE988D8F387B816920D2E0569F716。[最低依赖 JBR 菜单命令](evidence/2026-12-20/memes/README.md)追加 -UiLanguage zh_cn / en_us。两组均完成候选档案、隐私、条款和 17 个练习入口。34ec760d8781492780c0c8335403d763 [中文步骤](evidence/2026-12-20/layout/zh-steps.log)完成后 [退出 0xC0000005](evidence/2026-12-20/layout/zh-finished.json)，不能算正常退出；c0f7ca6ad9954f8da980f4825d2e97fe [英文步骤](evidence/2026-12-20/layout/en-steps.log)及[退出](evidence/2026-12-20/layout/en-finished.json)正常。未覆盖所有缩放、系统字体、世界触发和每个档案状态。

## 2026-12-20 20:02 · 实景题与提示审查

- [视线回避](evidence/2026-12-20/prompts/row-32.png)复用诡异森林实拍和客户端物品、准星；[更新前后](evidence/2026-12-20/prompts/row-36.png)复用针叶林实拍，红石火把在 UI 中叠加。未使用目击图或角色复刻。
- 核对 38 入口中英文题干、操作提示、练习名称和图鉴，收紧 11–15、17、19、32–34、36–37 的提示。[下界](evidence/2026-12-20/prompts/row-34.png)不指明方块，[申诉](evidence/2026-12-20/prompts/mail-appeal.png)不标出时间矛盾。保留操作、任务要求与完成反馈。
- 沿用[最低依赖 JBR 菜单命令](evidence/2026-12-20/memes/README.md)，4eb796eccfad4d35933ab20722ef2ab5，包 4C46D5B1E044A32ABFBB6EBAD4AB32B3C03A7F657CC057DCF233D6B043C7276C，中文 1080p [17 题](evidence/2026-12-20/prompts/steps.log)通过，[正常退出](evidence/2026-12-20/prompts/finished.json)。之后仅调整图鉴 13、14 揭示条件，独审复核通过；最终包 0E1F42E2176D634FF89D19F160EC1F374CFA8DA06B60AA9B017839A906E39C77，26.3 Fabric 离线 build hvGlTest（同下方命令）46 单测 + 1 GL 通过。未实测图鉴条件、英文界面和世界触发。

## 2026-12-20 19:51 · [六道 MC 梗题与实测边界](evidence/2026-12-20/memes/README.md)

练习与图鉴扩至 38 项。图鉴写入 v4，读取兼容 v1–v3；旧版不能读取 v4。修正练习末行被页脚截获、落地水桶在短超时下提前重置。独审复核通过。最低依赖 JBR 25 菜单 13 项通过；默认 Java 两次加载资源时异常退出，原生异常继续搁置。

## 2026-12-20 19:24–19:25 · 矿洞辨识与铜块排序

- 26.3 Fabric 无序点选、图片排序各增加一种 MC 题面，保留偶数、月相。图鉴按原玩法汇总，正式与练习沿用同一出题与判题逻辑。服务权重、入口与题型 ID 未变。
- 在 platforms/26.3-fabric 执行 `./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest`，42 单测 + 1 GL 通过，无跳过。开发包 SHA-256：A3E0E1B79962ABB6591455586536ECB46E8CAAD85C93E05409C6AA311FB18A59。
- 使用[最低组合的 -MemePages 命令](evidence/2026-12-20/stability/README.md)，运行 09886e2ef50f423c99d4aa1d5edb8ca0。七题[提交、返回](evidence/2026-12-20/cave/steps.log)，[正常退出](evidence/2026-12-20/cave/finished.json)。中文 1080p 截图：[矿洞](evidence/2026-12-20/cave/row-15.png)上中、正中为真矿；[铜块](evidence/2026-12-20/cave/row-27.png)依次左下、右上、左上、右下。仅菜单练习，未实测世界触发、图鉴详情、英文或第三方资源包。
- 0xC0000005 已按决定暂停调查，未确认根因。保留旧证据，正常游玩出现同类反馈再评估。

## 2026-12-20 18:46–18:51 · [Java 25 运行时对照](evidence/2026-12-20/java25/README.md)

Microsoft 25.0.5.0.2 与 JetBrains 25.0.4.1 在相同三模组、默认栈策略下各完成一次隔离基线，均到达 ready、打开控制台、保存返回并退出 0。两者均有部分提交的栈区；未复现 0xC0000005，不据此更换运行时。QA 可用 -RuntimeJava 单独指定游戏 Java，未改玩家配置。

## 2026-12-20 18:43 · [串行缩减矩阵](evidence/2026-12-20/matrix/README.md)

默认栈策略下，三模组首轮 pass-12 状态检查失败，复跑完整通过；加入 Modern UI 后四模组完整通过。核对输入与探针后沿用 20 模组串行对照：默认栈策略 cca0 崩溃，预触碰 2cfd 通过。两份栈探测转储的故障页均位于已提交区下方一页。未确定触发原因，未更改玩家参数。

## 2026-12-20 18:11–18:22 · 默认/栈预触碰串行 A/B

- **预触碰串行通过**：[2cfd](evidence/2026-12-20/repeated/2cfd/finished.json) 同一 20 模组配置下 create、ready、world-ready、32 个练习、16 个迷宫、60 次来源检查、45 次正式入口和 finish 全部完成，退出 0，无转储。
- **默认串行复现**：[cca0](evidence/2026-12-20/repeated/cca0/finished.json) 在同类冷启动、进入整合世界后于 Worker-Main-18 以 0xC0000005 退出；转储 RIP 为 jvm.dll+0xA85727，与 35e5 的栈探测指令相同。两轮串行，之前 Java 进程均已退出。该证据支持“栈页预触碰改变了本次故障结果”，尚不能归因到具体模组或世界生成调用。默认启动参数没有修改。

## 2026-12-20 17:28–17:50 · 快速切页及原生异常

- [切页专项与取证](evidence/2026-12-20/rapid/README.md)：复现首绘进度为零及 MERGED 正常合并被误判。仅调整 QA 采样时点和分档断言。最终 2d16 控制台和信任中心两档共 12 次中断、4 次收敛通过，独审通过。不能追认 bea3 当时是哪种情况。
- 35e5 新转储显示资源加载线程在 jvm.dll+0xA85727 探测栈页时写入未提交区域。与 133f 不同；默认参数 5107 也同码退出但无栈。仅隔离 JVM 开启 AlwaysPreTouchStacks 的 aa68 完整回归通过（最终收敛等待调整前），不能认定已修复。默认启动参数未改。

## 2026-12-20 17:12–17:21 · 资源恢复与隔离复查

- 已从 b28b4a0 恢复清单仍引用的 79 张题图。正常 0.11.2 构建、40 项单测和 1 项隐藏 GL 测试通过；强制打包后 SHA-256 与原验收包一致。源码、包内文件逐张匹配 field.tsv。见[核对记录](evidence/2026-12-20/followup/checks.txt)。
- 20 模组 bea3 已过 ready 和控制台快速切页，32 个练习和 16 次迷宫折返后 rapid-trust-2 失败，整轮未通过。另一次无 Modern UI 的 7b12 在资源加载时以 0xC0000005 退出，未开监视，无栈。历史 133f 故障仍未定因。
- [缩放复查](evidence/2026-12-20/followup/README.md)：1080p 中文，Modern UI 开关各五档均通过页签与滑块事件；开启时设置 1 实际为 2。未覆盖物理鼠标、跨 DPI、英文和系统字体。性能保护观察到降低模糊成本；未测弱设备预算。

## 2026-12-20 下午 · 隔离复测

- **16:58 原故障已复现并取得转储**：[133f](evidence/2026-12-20/stability/133f/finished.json) 在 20 模组下仅记录 create，未到 ready，0xC0000005。Worker-Main-3 在 Microsoft JDK 25.0.5.21 的 jvm.dll+0x2DE8C2 读取空地址。栈顶未被转储覆盖，触发原因未确认。两轮完整流程均未完成，切页检查改用设计时长后尚未跑到该步骤。
- **最低依赖启动与验证界面已实测通过**。原开发包 C50BBD23…，Windows x64、Java 25、Minecraft 26.3、Loader 0.19.5、Fabric API 0.166.2+26.3、AtomLib v0.8.3（tag 2dc7fc2，26.3 distributionJar）。16:48–16:49 菜单进入练习，五题截图、解题、返回，退出 0。16:53–16:55 单独新建世界、打开控制台、保存返回，退出 0。后者采样中页签有变化，原因未知。见[运行记录](evidence/2026-12-20/stability/README.md)、[题面](evidence/2026-12-20/stability/062b/row-17.png)、[基线](evidence/2026-12-20/stability/6657/steps.log)。不代表任意冷启动稳定。
- **0xC0000005 同码复现，根因未确认**。最低组合 c1fb 在记录 create 之前退出，无 hs_err。与历史 create 后、ready 前的故障不能认定同源。20 模组 d8d5 越过 ready，快速切页断言失败，进程退出 0 仍判失败。隔离脚本现在记录每轮输入、标准输出、错误、步骤和退出状态；-TraceCrash 另抓 Windows 小型转储。
- **独立构建问题**：用临时依赖覆盖链接 0.8.3 的 compileJava、hvGlTest 通过，普通单测 39/40，SceneDeckTest.java:89 找不到资源。4cdb759 移除了 field.tsv 仍引用的 79 张图片；原开发包中 79/79 与清单摘要匹配。此轮实机使用该原包，不能据此认定当前源码重新打包可用。未改动题库。

## 2026-12-20 · 玩家试玩确认

- 26.3-Fabriv 已安装开发包，SHA-256 C50BBD23303AEB49D1CB363AB7F0B850CF7F35456EC95D7A049E62B017A41D87。AtomLib 0.11.2 构建、0.10.0-hotfix 实测，最低声明 0.8.3 尚未实机验证。
- 2026-12-20 00:56 在 platforms/26.3-fabric 执行 gradlew.bat --offline -PatomlibMavenRepo=../../build/atomlib-0.11.2-maven build hvGlTest，41 项通过，无失败或跳过。
- 01:10–01:15 执行 tools/qa/instance.ps1 -Candidate <上述开发包> -Launch，隔离运行 230129459faf47c09f8dee4c723d1024 正常退出。32 个练习入口通过，16 次迷宫岔路折返，45 次功能方块验证入口抽题，146 张截图。后者直接调用验证入口，不代表实际操作了 45 次方块。见[步骤](evidence/2026-12-20/steps.log)、[截图](evidence/2026-12-20/review.png)及[整帧采样](evidence/2026-12-20/percentiles.csv)。归档测试 XML 已移除机器名。
- 前三次完整测试在创建世界后、ready 前退出（0xC0000005），停用 GPU 计时仍可复现；新旧包基线和菜单专项均通过。延后构建测试队列后完整流程通过一次，不足以断定根因。下一步见[路线图](DESIGN-ROADMAP.md)。

## 历史记录 · 2026-12-19（以下为首个基线，当时的待办及安装路径已过时）
### 初始基线

- 仓库：`D:/Human Verification-Main`，当前分支 `main`，本次收尾前无提交；本次创建首个基线提交。
- 产品：客户端自娱的 26.3 Fabric 模组，ID `humanverification`，前置 AtomLib；普通服务器不需安装。
- 构建：Fabric 26.3 工程可构建；AtomLib 本地开发仓库及现有游戏运行库均由本机环境提供。
- 最新安装包：`D:/Myworld/.minecraft/versions/26.3-Fabric 0.19.5/mods/Human Verification-Fabric-26.3-v0.0.0-dev.jar`，SHA-256 `A0B4CDDA6A2DBCFFD1B64D0BBC8AB326E1F5ACC1A2065691EF04BD9CFD07F2FC`（来自 2026-12-18 已核验证据；本轮未重新部署）。

### 已实现且有现存证据

- 横向 720×500 控制台、10 个验证场景页签、独立权重、数值直接编辑、双语文案、Noto 默认及系统字体选项。
- 四套原创戏仿品牌视觉；验证页面和控制台使用自有图标、hover/按压状态、渐变高光与柔和阴影。
- 默认全局保护冷却为 0；多种题型与 Minecraft 运行时贴图、少量透明旋转物品素材已接入。
- 局内世界存在时屏蔽原版全屏背景模糊的正式修改已完成构建；开/关原版背景模糊的隔离实测支持该改动方向。
- 用户本轮确定的产品方向已记录在 `docs/DESIGN-ROADMAP.md`：一本正经的无厘头搞笑；UI 内完成全部题目；品牌/玩法/主题分离；Classic/Meme/Troll 60/30/10；Troll 独有负面影响；分阶段顺序为趣味与玩家体验、视觉交互动效、性能、背景。

### 关键验收证据与限制

- `docs/evidence/2026-12-18/tabs1/`：归档本轮 UI 探针 trace、正常退出状态、截图、按标签输入的探针源码及原运行日志。已触达七种验证页及七个控制台标签；10 个场景权重切换、现实图库占比直编、旋转题 0/100% 抽样通过。此探针不等同于真实挖掘、开箱、合成等 Minecraft 操作链回归，也不证明设置重启持久化。
- `docs/evidence/2026-12-18/ui720a/`：归档用户提供的 720p 控制台参考截图。
- `docs/evidence/2026-12-18/worldPerf/`：归档隔离自然世界性能 A/B 原始 trace 与探针日志。无原版全屏模糊的面板/九宫格样本帧耗时低于启用模糊样本。此为插桩候选包测量，不是最终无插桩构建确认，也不单独代表 CPU/GPU 完整分项。
- `docs/evidence/2026-12-18/tests/`：归档最近单测 XML，2 个测试类、16 项测试，失败 0、错误 0、跳过 0。报告时间早于最新交互探针，不证明后续最终源码再次运行全套单测；最新 tabs1 交互探针进程正常退出（exit 0）。
- `platforms/26.3-fabric/build/atomlib-consumer/test-results/test`：2026-12-18 最近一轮单测 XML 共 2 个测试类、16 项测试，失败 0、错误 0、跳过 0。该报告时间为当日 14:07 UTC 左右，不能证明后续源码最终版再次运行了全套单测；最新 tabs1 交互探针进程正常退出（exit 0）。
- HTML 与游戏画面的 SSIM 99–100% 尚无测量证据；Modern UI 共存尚未实机验收；现实场景图库完整接线、题库素材数量、真实操作触发链和最终无插桩性能复测未完成。均不得报告为已验收。

### 初始实施优先级（历史）

1. 趣味性与玩家体验：优先做顺序点选及少量高质量样板（Cookie 双关、67、铜梗、苦力怕/猫 UI 小游戏），逐项决定哪些题型进入游戏；扩展故事候选不自动成为玩法。
2. 视觉、交互与动效：盘点 UI/组件/动效/文字族群，建立 HV 分层 token 与 JSON→Java/CSS/GLSL 设计源，统一可逆 shell 动画、语义组 Zoom 错峰与配置交互。
3. 性能：按 RTX 5060 Laptop 环境实测并优化 Kawase、图片和布局缓存；先前提出的分辨率预算是目标，需重新验证后才能作为承诺。
4. 背景设定：最后扩展服务商档案、互相矛盾的来源记录和身份信任中心。世界观只作文案/表现，不增加玩法、不影响抽题和判题。

### 本次工作树与验证

- 初始项目没有 Git 提交，所有源码、素材、HTML 原型、架构/实施/测试文档此前均未跟踪。本次全部纳入首个提交，不能将其描述为仅提交本轮路线图。
- 本轮新增项目状态和设计路线图；清理仅移入 Windows 回收站，保留仍需复核的轻量截图/性能/UI 探针及当前依赖库和构建结果。
- 本轮为文档、状态和清理收尾，没有改动生产 Java 代码；不重复构建或启动游戏。提交前执行差异空白检查、仓库状态和提交内容核对。
