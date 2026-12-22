**简体中文** · [English](README_EN.md)

<p align="center">
  <img src="docs/evidence/2026-12-20/meme-copper/inspection-35-CLASSIC.png" width="720" alt="铜方块系列实机截图：极简物品名、还可以含水、创造力测试">
</p>

<h1 align="center">Human Verification</h1>
<p align="center"><em>进世界前先证明你不是机器人。能分清钻石矿和发光地衣吗？</em></p>

<p align="center">
  <a href="https://github.com/NoWordz/Human-Verification-Mod/releases"><strong>GitHub 下载</strong></a> ·
  <a href="#使用说明">使用说明</a> ·
  <a href="docs/DESIGN-ROADMAP.md">路线图</a>
</p>

## 这是什么

人机验证是一个 Minecraft 客户端整蛊模组。创建世界、加入服务器，甚至上床睡觉时，都可能弹出一道验证题。题目只出现在自己的客户端，服务器无需安装，也不会要求其他玩家答题。

## 主要功能

- **熟悉的验证，熟悉的坑。** 在九宫格里找钻石矿，按氧化程度排列铜块，或者找出那个「会限制玩家创造力」的方块。
- **不只点图片。** 绕开末影人的视线、落地前放水、听声音辨认来源，或记住苦力怕炸掉了哪三种方块。听声题可切换文字线索。
- **自己决定什么时候被打断。** 分别调整十种操作的触发概率，开关四家服务商，设置冷却时间和动效。
- **75 个练习入口，71 个图鉴题型。** 同一玩法的不同题面可以单独练习。身份信任中心按存档或服务器记录世界内正式验证，练习不计入。单人及装有 HV 的服务器可在原版 L 中查看进度。

## 兼容性

| Minecraft | 加载器 | Java | 安装侧 | 必需前置 |
| --- | --- | --- | --- | --- |
| 26.3 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | 客户端，进度同步可选装服务端 | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.166.2+26.3 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |

当前为 **v1.0.0 Demo**，尚未公开发布。[触发条件、联机与兼容性审计](docs/DEMO-AUDIT.md) · [更新记录](CHANGELOG.md)

安装 Fabric 后，将 Human Verification、Fabric API 和 AtomLib 对应 26.3 Fabric 的三个 JAR 放入同一客户端实例的 `mods` 目录，再启动游戏。

### 可选联动

[Mod Menu](https://modrinth.com/mod/modmenu) 可从模组列表打开设置，方便在进入世界之前调整触发策略。

## 使用说明

1. 在游戏中输入 `/hv` 打开配置控制台。按 **H** 打开身份信任中心，查看图鉴、统计和成就。每个存档、服务器首次进入时显示引导，5 秒后可按「确定」。
2. 打开「测试验证」→「reCRAFTCHA」→「钻石矿与发光地衣」。想试铜系列，切换到「Bedrock Labs」。
3. 在「触发设置」调整出现频率，在「验证设置」开关服务商或调整二次验证概率，最后点击「保存更改」。

## 开发与构建

所有目标共用 `main`。题库和规则在 [shared](shared)，加载器入口在 [layers](layers)，各平台在 [platforms](platforms) 独立构建。[目标矩阵](versions/targets.json) 目前只登记 26.3 Fabric。

使用 JDK 25，将 `ATOMLIB_MAVEN_REPO` 指向包含 `com/atom/lib` 的 AtomLib 0.11.2 本地 Maven 仓库。以下为 Windows 构建命令：

~~~powershell
cd platforms/26.3-fabric
./gradlew.bat build hvGlTest
~~~

成品位于平台目录下的 `build/atomlib-consumer/libs/`。详见[架构](ARCHITECTURE.md)和[验证记录](docs/STATUS.md)。

## 第三方组件与致谢

界面使用 [AtomLib](https://github.com/NoWordz/AtomLib-Mod) 和 [Skija](https://github.com/HumbleUI/Skija)。题图来源、摄影者与许可见[素材说明](shared/src/main/resources/assets/humanverification/photos/SOURCES.txt)和[照片清单](shared/src/main/resources/assets/humanverification/photos/field.tsv)。

## 许可证

[MIT](LICENSE) · Copyright © 2026 無言
