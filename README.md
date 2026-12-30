<div style="display: inline">
  <img src="https://img.shields.io/badge/Minecraft-26.3-white">
  <img src="https://img.shields.io/badge/Fabric_Loader-0.20.1-white">
  <img src="https://img.shields.io/github/actions/workflow/status/dark-lion-jp/light-level-2025/build.yml?branch=26.3">
</div>

# Light Level 2025

Press **F9** to see the block light levels.

Inspired by [LightLevel By parzivail](https://github.com/Parzivail-Modding-Team/LightLevel), with
some improvements implemented.

![Screenshot for Over World](https://raw.githubusercontent.com/dark-lion-jp/light-level-2025/refs/heads/main/src/main/resources/assets/light_level_2025/screenshot-for-overworld.png)

## Dependencies

You can find the dependencies in the description of each release.

Minecraft 26.3 requires Java 25. Building this branch also requires JDK 25.
Use the checked-in Gradle wrapper. The game is no longer obfuscated, so this
branch uses its official names without Yarn mappings.

- **Fabric Loader 0.20.1 or later**
  [Download](https://fabricmc.net/use/installer/) from fabricmc.net

## Features

### Dimension-Specific Color Coding

The colors used to represent the light levels can be customized in `config/light-level-2025.yaml` as
hex color codes.

#### Overworld

- **Hostile mobs cannot spawn**
    - color: green
    - conditions:
        - block light >= 1
    - config field: `text.color.safe`

- **Hostile mobs can spawn at night**
    - color: yellow
    - conditions:
        - block light = 0
        - sky light >= 8
    - config field: `text.color.warning`

- **Hostile mobs can always potentially spawn**
    - color: red
    - conditions:
        - block light = 0
        - sky light <= 7
    - config field: `text.color.danger`

#### The Nether

Magma cubes ignore light and can spawn at any light level.

- **Safe from mobs that require block light <= 11**
    - color: green
    - conditions:
        - block light >= 12
    - config field: `text.color.safe`

- **Mobs can always potentially spawn**
    - color: red
    - conditions:
        - block light <= 11
    - config field: `text.color.danger`

#### The End

- **Mobs cannot spawn**
    - color: green
    - conditions:
        - block light >= 1
    - config field: `text.color.safe`

- **Mobs can always potentially spawn**
    - color: red
    - conditions:
        - block light = 0
    - config field: `text.color.danger`

### Adjustable Text Height

If a block that doesn't have a collision box is above the target block and its appearance
obstructs the text, the light
level will be shown above its visual.

### Debug Mode

Press **F3** to show both the block light and the sky light levels.

## Technical Features

### Block Exclusion Conditions

The mod checks the floor and the two blocks above it using Minecraft's spawn rules for
magma cubes in the Nether, endermen in the End and zombies elsewhere.

The light level is skipped if:

- The floor is in `block.blacklist`, even if it is also in `block.whitelist`.
- The floor fails the mob's spawn check and is not in `block.whitelist`.
- The block at the mob's feet has a collision shape.
- The block at the mob's feet or head fails Minecraft's empty spawn block check.

### Caching

This mod caches information about block positions and the text to be rendered, storing it in memory
for faster access.

By setting the cache update frequency in frames, the update rate automatically adjusts based on
FPS — updating more frequently in high-FPS environments and less frequently in low-FPS environments.

You can change the update frequency via `cache.update_interval_frames` in the config file.

### Rendering Culling

This mod does not render the light level for a target block that is invisible to the player.

## Configuration

### Mod Menu

![Light Level 2025 settings opened from Mod Menu](https://raw.githubusercontent.com/dark-lion-jp/light-level-2025/refs/heads/main/src/main/resources/assets/light_level_2025/screenshot-for-mod-menu.png)

With [Mod Menu](https://modrinth.com/mod/modmenu) installed, open Mods, select Light Level 2025, and
press the settings button. Save writes the changes to `config/light-level-2025.yaml` and applies
them immediately. Cancel discards your edits.

You can also customize the mod behavior via `config/light-level-2025.yaml`.

### Options

- `render_distance`
    - `horizontal`: Maximum horizontal distance for rendering
        - Default: `16`
    - `vertical`: Maximum vertical distance for rendering
        - Default: `4`

- `block`
    - `blacklist`: Never show light levels above these blocks
        - Default: `[]`
    - `whitelist`: Skip only the floor spawn check for these blocks
        - Default: `[]`

- `text`
    - `color`:
        - `safe`: Light level where hostile mobs cannot spawn
            - Default: `40FF40`
        - `warning`: Light level where hostile mobs can spawn at night in Overworld
            - Default: `FFFF40`
        - `danger`: Light level where hostile mobs can always potentially spawn
            - Default: `FF4040`
        - `neutral`: Display color for unknown or unsupported dimensions
            - Default: `FFFFFF`
    - `scale`:
        - `normal`: Text size for normal state
            - Default: `0.03125`
        - `debug`: Text size for debug screen
            - Default: `0.020833334`
    - `offset_y_base`: Height to offset the text from the block
        - Default: `0.1`
    - `hide_safe`: Hides light level values that are considered "safe"
        - Default: `false`

- `cache`
    - `update_interval_frames`: Frequency in frames to update the block cache
        - Default: `20`

## Contribution

We welcome contributions from the community!

To contribute, please fork the repository and create a pull request on GitHub.
We appreciate your help in making this project even better!

Please note that when we use a LLM for code proofreading, aspects of the code might change.
This isn't a reflection of any dissatisfaction or shortcomings with your original code.
