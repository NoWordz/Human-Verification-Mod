**简体中文** · [English](README_EN.md)

<p align="center">
  <img src="shared/src/main/resources/assets/humanverification/mod_logo.png" width="160" height="160" alt="Human Verification Logo">
</p>

<h1 align="center">Human Verification</h1>
<p align="center"><em>在 Minecraft 中验证你不是机器人。</em></p>

<p align="center">
  <a href="https://github.com/NoWordz/Human-Verification-Mod/releases"><strong>GitHub 下载</strong></a> ·
  <a href="#使用说明">使用说明</a> ·
  <a href="docs/TRUST.md">身份信任中心</a> ·
  <a href="CHANGELOG.md">更新日志</a>
</p>

## 这是什么

这是一个娱乐向模组。加入服务器、打开箱子，甚至准备上床睡觉时，你都可能遇到一道人机验证。只有你会看到题目，服务器和其他玩家无需安装。

## 主要功能

- **挑战 71 种题型**：从羊群中找出戴墨镜的粉红羊，给动物配对食物，或者摆好水和岩浆搭一台刷石机。所有操作都在验证界面内完成。
- **决定何时验证**：为十种操作分别设置触发概率，选择四家服务商，调整冷却时间、二次验证概率和现实素材占比。
- **收集图鉴和成就**：在世界中通过验证后解锁对应的验证手记。可以从图鉴重玩，也可以通过 75 个练习入口直接试题，练习不计入正式记录。每个存档或服务器独立记录 27 项成就。

## 兼容性

| Minecraft | 加载器 | Java | 安装侧 | 必需前置 |
| --- | --- | --- | --- | --- |
| 26.3 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | 客户端 | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.166.2+26.3 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |

安装 Fabric 后，将对应版本的 Human Verification、Fabric API 和 AtomLib 三个 JAR 放入客户端实例的 `mods` 目录。

### 可选联动

- [Mod Menu](https://modrinth.com/mod/modmenu)：从主菜单的模组列表打开设置，进世界前就能调整触发概率。
- 单人游戏和装有本模组的服务器支持在原版进度页（**L**）查看成就。其他服务器上也可以按 **H** 查看本地记录。

## 使用说明

1. 首次进入存档或服务器时，等待 5 秒即可关闭欢迎提示。
2. 输入 `/hv`，打开「测试验证 → 勾验Jeetest → 开饭了」，试着给动物配对食物。
3. 在「触发设置」调整出现频率，在「验证设置」选择服务商，保存更改。游戏中按 **H** 打开身份信任中心。

## 开发与构建

所有目标共用 `main`。题库和规则在 [shared](shared)，加载器入口在 [layers](layers)，各平台在 [platforms](platforms) 独立构建。[目标矩阵](versions/targets.json) 目前只登记 26.3 Fabric。

使用 JDK 25，将 `ATOMLIB_MAVEN_REPO` 指向包含 `com/atom/lib` 的 AtomLib 0.11.2 本地 Maven 仓库。以下为 Windows 构建命令：

~~~powershell
cd platforms/26.3-fabric
./gradlew.bat build hvGlTest
~~~

成品位于平台目录下的 `build/atomlib-consumer/libs/`。详见[架构](ARCHITECTURE.md)和[验证记录](docs/STATUS.md)。

## 第三方组件与致谢

| 项目或贡献者 | 用途或贡献 |
| --- | --- |
| [Fabric](https://fabricmc.net/) · [Mod Menu](https://github.com/TerraformersMC/ModMenu) | 模组加载、游戏事件和可选的设置入口 |
| [AtomLib](https://github.com/NoWordz/AtomLib-Mod) · [Skija](https://github.com/HumbleUI/Skija) · [LWJGL](https://www.lwjgl.org/) | 字体加载、界面绘制和 OpenGL 绑定 |
| [Photos-Public-Domain.com](https://www.photos-public-domain.com/) · [iNaturalist](https://www.inaturalist.org/) · [scikit-image](https://scikit-image.org/) | 图片题使用的照片，摄影者及出处见[照片清单](shared/src/main/resources/assets/humanverification/photos/field.tsv)和[素材说明](shared/src/main/resources/assets/humanverification/photos/SOURCES.txt) |
| [维基共享资源](https://commons.wikimedia.org/) | Evan-Amos 的[旋转题照片](shared/src/main/resources/assets/humanverification/rotation/SOURCES.txt)，以及 Velela、Bidgee、Wazouille 提供的[交通灯照片](shared/src/main/resources/assets/humanverification/photos/signals/SOURCES.txt) |

Bidgee 拍摄的 [LED traffic light.jpg](https://commons.wikimedia.org/wiki/File:LED_traffic_light.jpg) 采用 [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) 许可，游戏中裁剪、缩放后显示。详细出处与许可见[第三方声明](THIRD_PARTY_NOTICES.md)。

## 许可证

作者：扭曲（E33EPUS） & 無言（NoWordz）

Human Verification 自有代码采用 [MIT 许可证](LICENSE)。Copyright © 2026 無言。第三方组件和素材保留各自的许可证与署名。
