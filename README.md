# FpsPingLarper

[Русский](README.ru.md)

A little client-side Fabric mod for Minecraft. Multiply the FPS you see and trim the ping displayed for your own player. It is purely cosmetic: 144 FPS at ×2.5 shows **360 FPS**, and subtracting 30 ms from an 85 ms ping shows **55 ms**.

## Features

- Custom FPS multiplier (×1–×1000, including decimals) and ping reduction (0–60,000 ms).
- Simulated FPS in F3 and shared client-side FPS and local-player latency getters, so compatible HUD mods pick up the displayed numbers too.
- Optional overlay with background and left/right alignment.
- In-game Cloth Config screen; optional Mod Menu integration.
- English and Russian translations, plus persistent settings.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for your Minecraft version.
2. Download the matching JAR from [Releases](https://github.com/crystall0v/FpsPingLarper/releases).
3. Put it in your `mods` folder along with [Fabric API](https://modrinth.com/mod/fabric-api) and [Cloth Config API](https://modrinth.com/mod/cloth-config). [Mod Menu](https://modrinth.com/mod/modmenu) is optional.

Install only one FpsPingLarper JAR per game profile; no server-side installation is needed.

| Minecraft | Java | Fabric API | Cloth Config | Mod Menu (optional) |
|---|---:|---|---|---|
| 1.21.4 | 21 | [0.119.4](https://modrinth.com/mod/fabric-api/versions?g=1.21.4) | [17.0.144](https://modrinth.com/mod/cloth-config/version/TJ6o2sr4) | [13.0.4](https://modrinth.com/mod/modmenu/version/13.0.4) |
| 1.21.11 | 21 | [0.141.4](https://modrinth.com/mod/fabric-api/versions?g=1.21.11) | [21.11.153](https://modrinth.com/mod/cloth-config/version/xuX40TN5) | [17.0.1](https://modrinth.com/mod/modmenu/version/17.0.1) |
| 26.1 | 25 | [0.145.1](https://modrinth.com/mod/fabric-api/versions?g=26.1) | [26.1.154](https://modrinth.com/mod/cloth-config/version/GFM8zh9J) | [18.0.2](https://modrinth.com/mod/modmenu/version/ZJ6YTrMY) |
| 26.2 | 25 | [0.161.2](https://modrinth.com/mod/fabric-api/version/DObWGuFb) | [26.2.171](https://modrinth.com/mod/cloth-config/version/22sdCgYy) | [20.0.5](https://modrinth.com/mod/modmenu/version/20.0.5) |
| 26.3 | 25 | [0.170.0](https://modrinth.com/mod/fabric-api/version/uim1dISX) | [26.3.172](https://modrinth.com/mod/cloth-config/version/vlfDgGDj) | [21.0.3](https://modrinth.com/mod/modmenu/version/l3vdx2pJ) |

These are tested dependency versions. Fabric Loader 0.20.1 was used in the builds.

## Usage

Run `/fpspinglarper` in-game, or open **Mods → FpsPingLarper → Configure** through Mod Menu. Set the FPS multiplier and ping reduction, then save. Settings are stored in `config/fpspinglarper.json`.

Turn off the overlay to keep the simulated values in compatible counters without adding another HUD. Turn off simulation entirely to restore the real numbers. The overlay shows a dash for missing ping, and respects F1.

## What this doesn't do

FpsPingLarper does not improve performance, change network latency, send modified packets, or change other players' pings. Minecraft's own performance telemetry and JFR profiler still use the real FPS.

Mods calling the standard client getters may display simulated values; mods that measure frame time or ping themselves may not. The server list uses a separate ping measurement. Third-party mods may also use these getters for their own logic or diagnostics, so disable simulation before benchmarking or troubleshooting. Full compatibility with every client, overlay, and modpack is not guaranteed.

## Building

Each folder under [`versions/`](versions/) is an independent Fabric project. A full **JDK 25** is needed to run the pinned Gradle/Loom build toolchain; the 1.21.x JARs still target Java 21.

From the folder for the desired Minecraft version:

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`. The mod JAR appears under `build/libs/`. The Gradle `testMetrics` task exercises the display math.
The `tools/portable_build.py` scripts provide a no-Loom build using actual official Minecraft and mod dependencies; they require Python 3, a suitable JDK via `JAVA_HOME`, and Internet access on the first run.

All five builds passed arithmetic tests and headless Fabric Loader checks of the real FPS/ping getters, settings persistence, and vanilla diagnostics. The 1.21.4 test also verified the simulated F3 text. A full graphical world, Lunar, and live multiplayer sessions have not been tested.

## License

[MIT](LICENSE).
