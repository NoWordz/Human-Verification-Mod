# Human Verification · 第三方声明 / Third-party notices

本项目自有代码采用 MIT 许可证。第三方组件、照片、游戏画面和其他素材保留各自的版权与许可，不因随本项目分发而改用 MIT。

The MIT license covers the project's own code. Third-party software, photographs, game imagery and other assets retain their respective rights and terms. The paths below are relative to the JAR root or to shared/src/main/resources in the repository.

## 组件 / Components

- [Fabric Loader](https://github.com/FabricMC/fabric-loader) and [Fabric API](https://github.com/FabricMC/fabric) by FabricMC and contributors: loading, events, commands and networking.
- [AtomLib](https://github.com/NoWordz/AtomLib-Mod) provides the rendering bridge, fonts and [Skija](https://github.com/HumbleUI/Skija) / [Types](https://github.com/HumbleUI/Types) by HumbleUI (Apache-2.0). [LWJGL](https://www.lwjgl.org/) provides the OpenGL bindings (BSD-3-Clause).
- [Mod Menu](https://github.com/TerraformersMC/ModMenu) by TerraformersMC and contributors: optional settings entry. These components are external dependencies, not redistributed inside this JAR.

## 照片及游戏素材 / Photographs and game imagery

- **Bidgee**, [LED traffic light.jpg](https://commons.wikimedia.org/wiki/File:LED_traffic_light.jpg), [CC BY 3.0 Unported](https://creativecommons.org/licenses/by/3.0/). The original JPEG is renamed to 1.jpg; the UI crops and scales it for display. The other signal photos, uploaded by Velela and Wazouille, are public domain. See `assets/humanverification/photos/signals/SOURCES.txt`.
- **Evan-Amos**: public-domain controller and handheld photographs via Wikimedia Commons. Source pages, thumbnail details and display rotations: `assets/humanverification/rotation/SOURCES.txt`.
- **Photos-Public-Domain.com** (public domain) and individual **iNaturalist** photographers ([CC0](https://creativecommons.org/publicdomain/zero/1.0/)): per-file author, source, terms and checksum in `assets/humanverification/photos/field.tsv`.
- **scikit-image** sample imagery: Stefan van der Walt, Rachel Michetti, SpaceX, NASA and CC0 Textures. See `assets/humanverification/photos/SOURCES.txt` and `assets/humanverification/photos/real.tsv` for the existing inventory, source references and license notes.
- **Minecraft** game captures, models, textures and sounds remain subject to their respective rights. Capture details: `assets/humanverification/photos/scenes.tsv`. Human Verification is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
