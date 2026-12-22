# Vellum

Vellum is a client-side Fabric mod for **Hypixel SkyBlock on Minecraft 26.3**. Track rare drops, coordinate dungeon runs, and customize what you see in game.

## Getting Started

1. Set up Minecraft 26.3 with [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer and Java 25 or newer.
2. Put the Vellum and [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) JARs for 26.3 in that installation's `mods` folder.
3. Launch Minecraft with Fabric and type **`/vel`** or **`/vellum`** in chat to open settings.

## What you can do

| Feature | In game |
| --- | --- |
| **Slayer** | Run `/vel slayer` to review boss kills and rare drops. Jump straight to Enderman with `/vel slayer e`. |
| **Dungeons** | Set up automatic party callouts when you reach specific spots in the Floor 7 or Master Mode 7 boss fight. |
| **Party chat** | Type `!jc` to share your Judgement Core drop rate or `!vhelp` to see more commands. |
| **Chat history** | Search past messages and copy useful lines without scrolling through chat. |
| **Pets** | Spot your active pet in the Pets menu with a colored outline. |
| **Player view** | Shrink or hide other players, reposition held items, and adjust swing speed. |

With **[Roughly Enough Items](https://modrinth.com/mod/rei)** installed, you can also browse SkyBlock crafting and Forge recipes and see where to find each enchantment tier.

## Development

Feature branches start from the patch branch. Vellum uses one build for feature testing and releases.

Run `./dev.ps1 harness` to compile with Java lint checks, run the tests, verify that test packages mirror production packages, and package the mod. Java lint flags issues such as accidental switch fall-through and unchecked generic operations. Compiler warnings fail the build.

## Credits and sources

- [NotEnoughUpdates-REPO](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) supplies the bundled [enchantment data](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/blob/master/constants/enchants.json) used for missing-enchantment tooltips and the item catalog downloaded for REI. The bundled data includes the [MIT license notice](src/main/resources/assets/vellum/missingenchants/NEU-LICENSE.txt), copyright 2020 Moulberry. Catalog data is fetched from the upstream repository at runtime.
- The [Hypixel SkyBlock Wiki](https://hypixelskyblock.minecraft.wiki/w/Slayer) is a reference for Slayer loot tables. The positional callout reference videos are linked in `PositionalMessages.java`.

REI and Fabric are integration and platform dependencies. SBO compatibility reserves certain party commands, including `!core`. These relationships do not establish that their code or assets are bundled with Vellum. The history records when the launcher icon was added, but does not establish its original source or authorship.
