[简体中文](README.md) · **English**

<p align="center">
  <img src="docs/evidence/2026-12-20/meme-copper/inspection-35-CLASSIC.png" width="720" alt="Three in-game copper challenges: block names, waterlogging and creativity">
</p>

<h1 align="center">Human Verification</h1>
<p align="center"><em>Before you enter the world, prove you’re human. Can you tell diamond ore from glow lichen?</em></p>

<p align="center">
  <a href="https://github.com/NoWordz/Human-Verification-Mod/releases"><strong>GitHub downloads</strong></a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="docs/DESIGN-ROADMAP.md">Roadmap (中文)</a>
</p>

## What it is

Human Verification is a playful client-side Minecraft mod. Creating a world, joining a server or even getting into bed can trigger a challenge. Only you see the prompt. The server and other players don’t need the mod.

## Features

- **Familiar puzzles with a Minecraft twist.** Pick diamond ore out of a grid, sort copper by oxidation or find the block that “limits player creativity.”
- **More than image grids.** Avoid eye contact, time a water bucket clutch, identify a sound or remember which three blocks a creeper blew up. Sound challenges also offer text clues.
- **Choose when to be interrupted.** Set the chance for ten actions independently and choose which providers to enable. Adjust difficulty, cooldowns and motion.
- **75 practice choices across 71 challenge types.** Try individual variants directly. The Trust Center tracks in-world checks per save or server. Vanilla advancements are available in singleplayer and on servers running HV. Practice doesn’t affect your record.

## Compatibility

| Minecraft | Loader | Java | Install on | Required mods |
| --- | --- | --- | --- | --- |
| 26.3 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | Client; server optional for advancements | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.166.2+26.3 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |

**v1.0.0 Demo** has not been published as a release. [Changelog](CHANGELOG.md)

Install Fabric, then place the 26.3 Fabric JARs for Human Verification, Fabric API and AtomLib in the same client instance’s `mods` folder and launch Minecraft.

### Optional integrations

[Mod Menu](https://modrinth.com/mod/modmenu) lets you open settings from the mod list and adjust triggers before entering a world.

## Getting started

1. Run `/hv` in game to open settings. Press **H** for the Trust Center, collection, statistics and achievements. On the first visit to each world or server, the notice unlocks after five seconds.
2. Open **Practice → reCRAFTCHA → Diamond or Lichen?** For the copper challenges, switch to **Bedrock Labs**.
3. Adjust frequency under **Triggers** and providers under **Verification**, then save your changes.

## Development

All targets share `main`. [shared](shared) contains challenges and rules, [layers](layers) contains loader entry points, and [platforms](platforms) holds independent builds. The [target matrix](versions/targets.json) currently lists only 26.3 Fabric.

Use JDK 25 and set `ATOMLIB_MAVEN_REPO` to the local AtomLib 0.11.2 Maven repository containing `com/atom/lib`. On Windows:

~~~powershell
cd platforms/26.3-fabric
./gradlew.bat build hvGlTest
~~~

Find the JAR in `build/atomlib-consumer/libs/` under the platform directory. See [architecture](ARCHITECTURE.md) and [test records](docs/STATUS.md) (Chinese).

## Third-party components and acknowledgements

The UI uses [AtomLib](https://github.com/NoWordz/AtomLib-Mod) and [Skija](https://github.com/HumbleUI/Skija). For image sources, credits and licenses, see [asset notes](shared/src/main/resources/assets/humanverification/photos/SOURCES.txt) and the [photo inventory](shared/src/main/resources/assets/humanverification/photos/field.tsv).

## License

[MIT](LICENSE) · Copyright © 2026 無言
