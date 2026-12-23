# Human Verification

## v1.0.1

**新增**

- 新增 Minecraft 26.2 和 26.1.2 的 Fabric 版本，请按游戏版本选择对应的 JAR。

**更改**

- 按玩法重新分配七道题，保留题号和图鉴进度，历史统计按当前服务商汇总。
- 附魔题支持自由增删书架和移除火把，讲台题用绿色粒子标出认领者。
- 未开放局域网的单人世界中，正式「暂停通知」选 Yes 会保存退出，重进同一存档后显示一次虚构邮件。
- Fabric 设置改存到 `config/human-verification-client.json`，兼容读取旧配置。

**修复**

- 修复切页误触、持续拖动时超时和多轮图片验证不重新抽取图库的问题。
- 修正路灯和限速牌边缘的判定，并补全中英文题目提示。
- 修复右键验证后丢失副手交互、欢迎页打断重试及合成材料变化后仍可免验的问题。
- 修复档案保存失败时提前同步进度、连续受伤漏判和部分成就统计错误。

----

**Added**

- Added Fabric builds for Minecraft 26.2 and 26.1.2. Choose the JAR matching your Minecraft version.

**Changed**

- Reassigned seven challenges by play style while preserving gallery progress and regrouping past stats under the current providers.
- Bookshelves can now be added and removed, torches can be cleared, and green particles identify the villager who claimed the lectern.
- Choosing Yes on a live suspension notice in singleplayer saves and exits the world unless it is open to LAN, with a one-time fictional letter on reentry.
- Fabric now saves settings to `config/human-verification-client.json` and still reads the old file.

**Fixed**

- Fixed clicks on hidden controls, timeouts during continuous drags and image pools carrying over between rounds.
- Corrected edge selections for a streetlight and a speed limit sign and clarified challenge instructions in both languages.
- Fixed missed offhand interactions, welcome screens interrupting retries and crafting retries remaining valid after ingredients changed.
- Fixed premature advancement sync after failed saves, missed consecutive damage and incorrect achievement counts.

## v1.0.0

- 完成 Minecraft 26.3 Fabric 首个 Demo：10 个操作入口、4 家服务商、71 个图鉴题型和 75 个练习入口。
- 加入生存、社区梗和原版实体渲染题，支持图鉴详情、验证手记、重玩、27 项成就和四类特殊事件。
- 调整默认概率，挖掘与放置各为 5%。支持现实素材比例、平滑滚动和多轮进度显示，统一中英文界面标点。
- 本地档案 v9 可读取 v1–v8；旧版无法读取 v9。验证只需客户端，联机原版进度同步需要服务端支持。

---

- First Minecraft 26.3 Fabric demo: 10 action hooks, four providers, 71 challenge types and 75 practice entries.
- Added survival puzzles, community references, vanilla entity previews, gallery notes and replay, 27 achievements and four milestone notices.
- Mining and placement now default to 5% each. Added photo mix controls, smooth scrolling and round counters, and revised Chinese and English UI copy.
- Local archive v9 reads v1–v8. Older clients cannot read v9. Checks run on the client; vanilla advancement sync in multiplayer requires a supporting server.
