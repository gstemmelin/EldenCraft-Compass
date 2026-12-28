![EldenCraft Compass](https://github.com/gstemmelin/EldenCraft-Compass/blob/main/curseforge_assets/en/banner2.jpeg?raw=true)

# EldenCraft Compass

**EldenCraft Compass** adds a sleek, customizable, client-side HUD compass inspired by *Elden Ring* — complete with per-world waypoints, elevation arrows, 16 adaptive pixel-art icons, 3 live-switching themes, automatic death markers, and a drag-and-resize visual HUD editor.

**100% client-side** · Works on vanilla and modded servers (no server install required) · **MIT License** · **English & Español**

**Download:** [CurseForge](https://www.curseforge.com/minecraft/mc-mods/eldencraft-compass) · [GitHub Releases](https://github.com/gstemmelin/EldenCraft-Compass/releases)

---

## Features

### Minimalist Scrolling Compass HUD
- Smooth horizontal compass bar with **soft edge fading**, **tick marks**, and optional **degree readout**.
- Localized cardinal and intercardinal markers (`N / NE / E / SE / S / SW / W / NW` in English · `N / NE / E / SE / S / SO / O / NO` in Spanish).
- Displays the **name and distance** of the waypoint you are looking toward.
- **Elevation arrows (`↑` / `↓`)** clearly show whether a waypoint is above or below you, using a configurable height threshold (default: **`5` blocks**, range `1–256`).

![Compass HUD and Waypoints](curseforge_assets/en/01_compass_hud.png)

---

### 3 Dynamic Styles (Live Preview)
Switching themes updates **the compass bar, menus, panels, borders, buttons, and default-colored icons** in real time:
- **Gold *(default)*** — Thin, ornate antique gold & warm parchment aesthetic inspired by *Elden Ring*, keeping original icon artwork colors.
- **Gray** — Classic vanilla Minecraft stone-gray beveled panels with grayscale icons.
- **Dark** — Near-black, translucent, minimalist HUD with cool monochrome icons.

Includes an **animated live in-game preview** inside the style selector, plus an extensible `StyleRegistry` so addons or developers can register additional themes.

![3 Dynamic Styles — Gray, Gold, Dark](curseforge_assets/en/02_dynamic_styles.png)

---

### Per-World Waypoints & Dynamic Color Tints
- Persistent JSON storage separated by **world/server** and automatically **filtered by dimension** (Overworld, Nether, End, and modded dimensions).
- Quick-create at your current position (`N`) or enter exact `X / Y / Z` coordinates.
- Manage everything in-game (`B`): **hide/show**, **edit**, or **delete** waypoints anytime.
- **Color: `Default`** follows your active compass theme automatically, or pick from **8 curated dynamic tints** (`Gold`, `Crimson`, `Azure`, `Emerald`, `Amber`, `Violet`, `Teal`, `Silver`) that preserve outlines and highlights.

![Per-World Waypoints and Dynamic Color Tints](curseforge_assets/en/04_waypoints_and_colors.png)

---

### 16 Built-in Pixel-Art Icons + Custom PNGs
- Includes **16 hand-crafted `64×64` icons**: *Bonfire, Boss, Camp, Castle, Cave, Chest, Tree (Erdtree), Grace, Home, Portal, Ruins, Rune, Skull, Horse (Stable), Tower, and Village*.
- **Automatic initial fallback**: if no icon is selected, the compass renders the waypoint's first letter with automatic contrast.
- **Add your own icons without recompiling**: drop transparent RGBA `.png` files (recommended `64×64`, lowercase `[a-z0-9_]+.png`) into `config/eldenringcompass/icons/` and click **Reload** in the icon picker.

![16 Built-in Icons and Auto Initial](curseforge_assets/en/05_waypoint_icons.png)

---

### Automatic Death Waypoint
- Automatically places a **Skull** waypoint at your exact death location.
- Automatically **clears it** when you walk back onto that block (safely waits until you move away once if you respawn right on top of it).
- Both **Death waypoint** and **Auto-clear death** are enabled by default and can be toggled independently.

---

### Visual HUD Layout Editor
Customize placement directly over the live game view:
- **Drag** to reposition anywhere on screen.
- **8 edge & corner handles** to resize cleanly (`Width`: `100–600`, `Height`: `12–48`).
- **Mouse wheel** to scale (`0.50×–2.50×`).
- **Numeric fields** for `X`, `Y`, `Width`, `Height`, `Scale`, and `Opacity %` (`15%–100%`).
- **9 viewport anchor points** (*Top/Mid/Bottom × Left/Center/Right*) so the compass stays inside the screen when changing resolution or GUI scale.
- Center alignment guides, plus **Save**, **Cancel**, and **Reset**.

![Visual HUD Layout Editor](curseforge_assets/en/06_hud_editor.png)

---

### In-Game Configuration
Open settings anytime with **`O`** or via **Mod Menu** *(optional on Fabric)*:
- Toggle **Compass**, **Degrees**, **Tick marks**, **Height arrows**, **Distances**, and **Names**.
- Configure **Death waypoint**, **Auto-clear death**, and **Arrow height threshold** (`blocks`).
- Jump straight to **Edit HUD**, **Styles**, or **Waypoints**.

![In-Game Configuration Menu](curseforge_assets/en/03_config_menu.png)

---

## Default Controls
*(All keybinds are rebindable under Minecraft's **Controls** menu.)*

| Key | Action |
| :---: | :--- |
| **`O`** | Open EldenCraft Compass settings |
| **`B`** | Open waypoint manager |
| **`N`** | Quick-create a waypoint at your current position |

---

## Compatibility & Downloads

**Client-side only** — you do **not** need to install this mod on servers. Download any of the 9 pre-built `0.1.0` JARs from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/eldencraft-compass) or [GitHub Releases](https://github.com/gstemmelin/EldenCraft-Compass/releases):

| Minecraft | Loader | Java | Release JAR | Requirements / Notes |
| :---: | :---: | :---: | :--- | :--- |
| **26.2** | Fabric | 25 | `eldenringcompass-fabric-26.2-0.1.0.jar` | Fabric Loader `>=0.20.1`, **Fabric API** *(required)*, Mod Menu *(optional)* |
| **26.2** | NeoForge | 25 | `eldenringcompass-neoforge-26.2-0.1.0.jar` | NeoForge `>=26.2` |
| **26.2** | Forge | 25 | `eldenringcompass-forge-26.2-0.1.0.jar` | Forge `>=65` |
| **1.21.1** | Fabric | 21 | `eldenringcompass-fabric-1.21.1-0.1.0.jar` | Fabric Loader `>=0.20.1`, **Fabric API** *(required)*, Mod Menu *(optional)* |
| **1.21.1** | NeoForge | 21 | `eldenringcompass-neoforge-1.21.1-0.1.0.jar` | NeoForge `>=21.1` |
| **1.21.1** | Forge | 21 | `eldenringcompass-forge-1.21.1-0.1.0.jar` | Forge `>=52` |
| **1.20.1** | Fabric | 17 | `eldenringcompass-fabric-1.20.1-0.1.0.jar` | Fabric Loader `>=0.20.1`, **Fabric API** *(required)*, Mod Menu *(optional)* |
| **1.20.1** | NeoForge* | 17 | `eldenringcompass-neoforge-1.20.1-0.1.0.jar` | NeoForge `1.20.1` (`47.1.x+` — Forge `47.x` API-compatible) |
| **1.20.1** | Forge | 17 | `eldenringcompass-forge-1.20.1-0.1.0.jar` | Forge `>=47` |

*\*Note: `neoforge-1.20.1` is compiled against `net.minecraftforge:forge:1.20.1-47.4.32`, since NeoForge `1.20.1` (`47.1.106`) maintains API compatibility with Forge `47.x`.*

![In-World Gameplay — Ready for Your Modpack](curseforge_assets/en/07_in_world_live.png)

---

## Building from Source

- **Gradle Daemon:** **JDK 25** (required by Fabric Loom `1.20.2`, even when building `1.21.1` and `1.20.1` ports; Gradle toolchains handle JDK 21 / JDK 17 automatically).
- **Shared Core (`core/`):** pure Java **17** with zero loader, Minecraft, or direct GLFW imports.
- Gradle wrapper included (`9.9.4`).

```powershell
# Build core tests + Fabric 26.2
$env:JAVA_HOME = "<path-to-jdk-25>"
.\gradlew.bat build

# Launch Minecraft 26.2 (Fabric) dev client
.\gradlew.bat build :fabric:runClient

# Build any standalone port (example: NeoForge 1.21.1)
.\gradlew.bat -p ports\neoforge-1.21.1 build
```

## Project Structure

- `core/` — Pure Java 17 core logic (compass math, waypoints, styles, config, icons, platform interfaces).
- `fabric/` — Primary Fabric `26.2` implementation and shared `assets/` (textures & translations).
- `ports/` — Standalone projects for `neoforge-26.2`, `forge-26.2`, `fabric-1.21.1`, `neoforge-1.21.1`, `forge-1.21.1`, `fabric-1.20.1`, `neoforge-1.20.1`, and `forge-1.20.1`, with shared UI modules in `ports/mc1211-ui/` and `ports/mc1201-ui/`.
- See [MIGRACION.md](MIGRACION.md) *(Spanish)* for architecture details and notes on porting to future Minecraft releases (including `26.3+ / SDL3`).

---

## Modpacks & License
- Licensed under the **MIT License** — you are free to include **EldenCraft Compass** in your modpacks (just keep attribution and the license notice).
- Built by **gstemmelin** on a clean shared Java 17 core (`core/`) with zero direct GLFW calls, ready for future Minecraft updates.
- Full localization in **English (`en_us`)** and **Spanish (`es_es`)**.
- Settings are stored in `config/eldenringcompass/settings.json`.
