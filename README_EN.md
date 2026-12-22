[简体中文](README.md) · **English**

<p align="center">
  <img src="shared/src/main/resources/assets/humanverification/mod_logo.png" width="160" height="160" alt="Human Verification Logo">
</p>

<h1 align="center">Human Verification</h1>
<p align="center"><em>Verify that you are not a robot in Minecraft.</em></p>

<p align="center">
  <a href="https://github.com/NoWordz/Human-Verification-Mod/releases"><strong>GitHub downloads</strong></a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="docs/TRUST.md">Trust Center (中文)</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>

## What it is

Human Verification is a Minecraft mod made for fun. You might be asked to prove you’re human when you join a server, open a chest or try to go to bed. Only you see the challenges, and the server doesn’t need the mod.

## Features

- **Solve 71 types of challenges.** Spot a pink sheep in sunglasses, match animals to their food or build a cobblestone generator. All puzzles take place inside the verification screen.
- **Choose when checks appear.** Set separate chances for ten actions, pick from four providers and adjust cooldowns, follow-up checks and the mix of Minecraft images and photographs.
- **Build your collection.** Pass a challenge in a world to unlock its notes. Replay it from the gallery or try one of 75 practice entries without changing your stats. Track 27 achievements per world or server.

## Compatibility

| Minecraft | Loader | Java | Install on | Required mods |
| --- | --- | --- | --- | --- |
| 26.3 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | Client | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.166.2+26.3 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |

Install Fabric and put the matching Human Verification, Fabric API and AtomLib JARs in your client’s `mods` folder.

### Optional integrations

- [Mod Menu](https://modrinth.com/mod/modmenu) lets you open settings from the title screen before entering a world.
- Singleplayer and servers running Human Verification can show your achievements in the vanilla advancements screen (**L**). On other servers, use **H** to view them locally.

## Getting started

1. Join a world or server. On your first visit, the welcome screen unlocks after five seconds.
2. Run `/hv` and choose **Practice → 勾验Jeetest → Feeding Time** to try a challenge.
3. Adjust the chances under **Triggers** and providers under **Verification**, then save. Press **H** in game to open the Trust Center.

## Development

All targets share `main`. [shared](shared) contains challenges and rules, [layers](layers) contains loader entry points, and [platforms](platforms) holds independent builds. The [target matrix](versions/targets.json) currently lists only 26.3 Fabric.

Use JDK 25 and set `ATOMLIB_MAVEN_REPO` to the local AtomLib 0.11.2 Maven repository containing `com/atom/lib`. On Windows:

~~~powershell
cd platforms/26.3-fabric
./gradlew.bat build hvGlTest
~~~

Find the JAR in `build/atomlib-consumer/libs/` under the platform directory. See [architecture](ARCHITECTURE.md) and [test records](docs/STATUS.md) (Chinese).

## Third-party components and acknowledgements

| Project or contributor | Contribution |
| --- | --- |
| [Fabric](https://fabricmc.net/) · [Mod Menu](https://github.com/TerraformersMC/ModMenu) | Mod loading, game events and the optional settings entry |
| [AtomLib](https://github.com/NoWordz/AtomLib-Mod) · [Skija](https://github.com/HumbleUI/Skija) · [LWJGL](https://www.lwjgl.org/) | Font loading, UI drawing and OpenGL bindings |
| [Photos-Public-Domain.com](https://www.photos-public-domain.com/) · [iNaturalist](https://www.inaturalist.org/) · [scikit-image](https://scikit-image.org/) | Photographs for image challenges, with individual credits in the [inventory](shared/src/main/resources/assets/humanverification/photos/field.tsv) and [source notes](shared/src/main/resources/assets/humanverification/photos/SOURCES.txt) |
| [Wikimedia Commons](https://commons.wikimedia.org/) | [Rotation photos](shared/src/main/resources/assets/humanverification/rotation/SOURCES.txt) by Evan-Amos and [traffic lights](shared/src/main/resources/assets/humanverification/photos/signals/SOURCES.txt) from Velela, Bidgee and Wazouille |

Bidgee’s [LED traffic light.jpg](https://commons.wikimedia.org/wiki/File:LED_traffic_light.jpg) is licensed under [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/). The game crops and scales it for display. See [third-party notices](THIRD_PARTY_NOTICES.md) for sources and license details.

## License

Authors: 扭曲（E33EPUS） & 無言（NoWordz）

Human Verification’s own code is licensed under the [MIT License](LICENSE). Copyright © 2026 無言. Third-party software and assets retain their original licenses and credits.
