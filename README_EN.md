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

Found diamonds? First, select every image with a streetlight. Human Verification brings familiar web CAPTCHAs into Minecraft. Loading a world, mining a block, trading with a villager or going to bed can all trigger a challenge.

**Just here for the minigames?** Run `/hv` and open **Practice** to choose from 75 entries. Practice doesn’t affect your stats.

**Client-side:** Only you see the challenges. The server and other players don’t need to install the mod.

## Features

- **Try 71 types of challenges.** Select every image with a streetlight, slide a puzzle piece into place or rotate a controller until it’s upright. Alongside familiar CAPTCHAs, you’ll find original Minecraft puzzles like matching animals to their food and wiring a redstone lamp.
- **Choose when to verify.** Want a check when you join a server but none while you’re mining? Set a separate chance for each of ten actions, or set it to 0% to turn it off.
- **Customize the challenges.** Choose from four providers, adjust how often a second check appears and set the mix of real photos and Minecraft screenshots for puzzles that support both.
- **Fill your gallery.** Challenges you encounter in a world appear in your gallery. Pass one to unlock its notes, or replay it for fun. Each world or server tracks your collection and 27 achievements separately.

## Compatibility

| Minecraft | Loader | Java | Install on | Required mods |
| --- | --- | --- | --- | --- |
| 26.3 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | Client | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.166.2+26.3 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |
| 26.2 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | Client | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.161.0+26.2 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |
| 26.1.2 | [Fabric Loader](https://fabricmc.net/use/installer/) ≥ 0.19.5 | ≥ 25 | Client | [Fabric API](https://modrinth.com/mod/fabric-api) ≥ 0.155.3+26.1.2 · [AtomLib](https://github.com/NoWordz/AtomLib-Mod/releases) ≥ 0.8.3 |

Install Fabric and put the matching Human Verification, Fabric API and AtomLib JARs in your client’s `mods` folder.

### Optional integrations

- [Mod Menu](https://modrinth.com/mod/modmenu) lets you open settings from the title screen before entering a world.
- Singleplayer and servers running Human Verification can show your achievements in the vanilla advancements screen (**L**). On other servers, use **H** to view them locally.

## Getting started

Run `/hv` to open the control panel. In **Practice**, pick a provider based on what you like to play:

| Provider | Challenge style | Try this |
| --- | --- | --- |
| reCRAFTCHA | Checkboxes and image recognition | Spot the green particles to find the villager who claimed the lectern |
| Bedrock Labs | Spatial puzzles and game mechanics | Arrange bookshelves to unlock level 30 enchantments |
| Jeetest | Ordered clicks and dragging | Match animals to food or wire a redstone lamp |
| Claudeflare | Access checks and status updates | Watch the server save progress and spot a rollback |

- **After a check:** Repeat the action to mine, place a block or craft. For crafting, leave the ingredients, output and cursor stack unchanged and click the result slot the same way as before.
- **Change the settings:** Set the chances under **Triggers** and choose providers under **Verification**, then save your changes.
- **Revisit a challenge:** Press **H** to open the Trust Center. Select a gallery entry to read its notes or play it again.

**Will the suspension notice close my world?** In a singleplayer world that isn’t open to LAN, choosing Yes during a live check saves and exits the world. The next time you load that save, a fictional letter appears once. Closing it won’t replay your action. In practice, menus and multiplayer, the letter appears immediately. Your account is unaffected.

Fabric stores settings in `config/human-verification-client.json`. If that file is missing, the mod reads `config/humanverification.json` and keeps the old file when you save. See [storage and settings (中文)](docs/TRUST.md).

## Development

All targets share `main`. [shared](shared) contains challenges and rules, [layers](layers) contains loader entry points, and [platforms](platforms) holds independent builds. The [target matrix](versions/targets.json) lists Fabric 26.3, 26.2 and 26.1.2. Use the corresponding platform directory below.

Use JDK 25 and set `ATOMLIB_MAVEN_REPO` to the local AtomLib 0.11.2 Maven repository containing `com/atom/lib`. On Windows:

~~~powershell
cd platforms/26.3-fabric  # or use 26.2-fabric or 26.1.2-fabric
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
