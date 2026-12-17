# PvP Sounds (Fabric, Minecraft 1.21.11, client-side)

Press **G** (rebindable under Controls > PvP Sounds) to open the menu.

## What it does

Each of these has its own on/off switch, sound, volume and pitch:

| Event | When it plays |
|---|---|
| Hit Player | You land a hit on another player |
| Critical Hit | You land a crit (replaces the hit sound by default) |
| Shield Disable | You hit a blocking player with an axe and their shield drops |
| Throw XP Bottle | You throw an experience bottle |
| Any Splash Potion | You throw any splash potion |
| Specific Splash Potions | You throw that exact potion (e.g. Strong Healing); overrides "Any" |

Everything is off by default. Open the menu, click an event, switch Enabled to ON, and pick a sound.

## Adding your own sounds (mp3 / wav / ogg)

1. Launch the game once. A `pvpsounds` folder appears in your Minecraft folder (next to `mods`, `config`, ...).
2. Drop your `.mp3`, `.wav` or `.ogg` files in it.
3. In the menu: click an event > **Custom File** > **Refresh** > click your file (it previews when selected).
   The **Open Sounds Folder** button opens the folder for you.

Picking a Minecraft sound switches that event back to vanilla. Short clips (under ~2 seconds) work best.

## Building

Requires JDK 21.

    ./gradlew build        (Windows: gradlew.bat build)

The jar is `build/libs/pvpsounds-1.0.0.jar`. Put it in `mods/` with Fabric API.

Versions are pinned in `gradle.properties`. If one fails to resolve, copy the current values for 1.21.11
from https://fabricmc.net/develop/.

## Config

`config/pvpsounds.json` (edited automatically by the menu). `confirmWindowTicks` (default 12) is how
long the mod waits for the server to confirm a hit or shield disable; raise it if you play on high ping.

## How detection works (no mixins)

- Hit: after you swing at a player, the mod watches their hurt animation; a new one means damage landed.
- Crit: uses vanilla's crit conditions at the moment of the swing.
- Shield disable: you hit a raised shield with an axe and it lowers right after.
- Items: right-clicking with the item.

It is a heuristic: if someone else damages your target in the same instant it can count as your hit.
