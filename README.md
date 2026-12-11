# MiniHUD Structures Neo

A focused NeoForge port of MiniHUD's structure bounding-box overlay for
Minecraft 26.3.

Source and issue tracker:
https://github.com/JenderLuo/MC-structure-shape-overlay

## Download / 下载 Mod

- [Download the latest release / 下载最新版](https://github.com/JenderLuo/MC-structure-shape-overlay/releases/latest)
- [Download v0.4.1 JAR / 下载 v0.4.1 Mod 文件](https://github.com/JenderLuo/MC-structure-shape-overlay/releases/download/v0.4.1/MiniHUD-Structures-Neo-0.4.1-mc26.3-neoforge26.3.0.119.jar)

This project intentionally implements only the structure overlay. It does not
port MiniHUD's info lines, shape editor, light-level overlay, or other HUD
features.

## Requirements

- Minecraft 26.3
- NeoForge 26.3.0.119
- Java 25
- Client side only

## Usage

1. Install the built JAR in the client `mods` folder.
2. Press `H` to toggle the overlay. The key can be changed in Minecraft's
   Controls screen.
3. Open the mod config screen to change the component fill color and opacity,
   render-through mode, scan radius, and update interval.

The overlay shows every structure piece as a filled, translucent cuboid. The
overall structure bounding box is intentionally not rendered. The fill color is
configurable in `#RRGGBB` or `#AARRGGBB` form. Opacity has a separate 0-100%
setting and overrides the alpha channel in the color string, so both can be
changed without rebuilding the mod.

## Multiplayer and Servux

Single-player worlds read structure data directly from the integrated server.
On multiplayer servers, the mod is compatible with Servux's
`servux:structures` channel (protocol version 3).

The server needs Servux enabled with structure data available. The client mod
performs the metadata handshake, reassembles split packets, and decodes the
compressed structure data automatically. No NeoForge mod is required on the
server.

Use the `Use Servux structure data` config option to disable this integration
when it is not wanted.

## Build

```powershell
.\gradlew.bat build
```

The output JAR is written to `build/libs/`.

## Attribution

The feature behavior and structure-bound handling were informed by MiniHUD by
masa, maintained by Sakura-Ryoko and contributors:

- https://github.com/sakura-ryoko/minihud
- https://www.curseforge.com/minecraft/mc-mods/minihud

MiniHUD is licensed under LGPL-3.0. This derivative project is distributed
under the same license. See `LICENSE.txt` and `NOTICE.txt`.
