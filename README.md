# Celestia

A client-side Fabric mod for Hypixel SkyBlock, targeting Minecraft 26.3 and JDK 25.

In game, enter `/celestia` or `/cel` to open settings. With Mod Menu installed, you can also open settings from Celestia's mod entry.
In party chat, type `!chelp` for the command list or `!celestia` for the installed version.

For the first Prism upgrade from a differently named build, run `./dev.ps1 /replacejar -PreviousModId <old-jar-prefix>` with Minecraft closed. Use the part of the installed JAR filename before the version. The installer copies existing settings, tracker data, and chat history to their Celestia filenames and keeps the originals. Reapply any custom keybinds in Celestia Key Binds.
Run `/cel slayer` to choose a Slayer recap in chat, or enter a boss type directly with its name or initial, such as `/cel slayer enderman` or `/cel slayer e`.
Drag the sliders to scale your third-person model, other players, and NPCs from 0% to 200%. At 0%, the selected models are hidden.
Close the screen with **Done** or **Esc** to save. These settings affect client rendering.
The NPC slider covers vanilla NPCs and player-shaped entities with version-2 profile UUIDs.

Use the **Held Item** section to adjust the first-person item model in either hand. Roll and yaw range from -180° to 180°, scale from 0% to 200%, and position offsets from -50 to 50 on each axis. At 0%, held items are hidden. Positive offsets move the item right, up, or toward the camera. Each slider has its own reset button. Both sections save when you close Celestia Settings with **Done** or **Esc**.

**Swing speed** adjusts your player's visible swing from 0% to 200%. At 0%, the swing is hidden. The default is 100%. Turn on **Ignore Haste** to keep Haste from speeding up the swing animation while retaining its mining effect.

With [Roughly Enough Items](https://modrinth.com/mod/rei/version/rKsAE6bX) installed, Celestia loads the live NEU SkyBlock catalog into REI. The sidebar shows each matching item and tier individually by default. To enable collapsible families, add `collapse_item_families=1` to `config/celestia-rei.properties` and restart Minecraft. Open an item's recipes to see its SkyBlock Crafting and Forge recipes. Click REI's **+** button to open the output item's in-game crafting recipe when one is listed in the catalog. In Hypixel's **Craft Item** menu, Shift-click **+** on a crafting preview to show the ingredient guide. If Firmament is still installed, turn off its REI integration to avoid competing item providers.

## Project layout

- `src/main/java/dev/celestia/client/` holds the Fabric client entrypoint.
- `src/main/resources/fabric.mod.json` declares the mod and its entrypoint.
- `src/test/java/dev/celestia/client/` holds the matching headless startup test.

## Development workflow

Install a JDK 25 and set `JAVA_HOME`, or place an extracted Windows JDK 25 in `.tooling/jdk-25*`. The Gradle wrapper downloads the pinned Gradle release on first use. The first build also downloads Minecraft and the project dependencies.

| Windows PowerShell | Gradle task | Purpose |
| --- | --- | --- |
| `.\dev.ps1` | `check` | Run the automated checks |
| `.\dev.ps1 test` | `test` | Run the JUnit tests without launching Minecraft |
| `.\dev.ps1 harness` | `check jar --console=plain` | Run headless checks and package the mod for local development |
| `.\dev.ps1 /replacejar` | `check jar --console=plain` | Build and replace the installed mod JAR in Prism Launcher's 26.3 instance |
| `.\dev.ps1 build` | `build` | Run the checks and package the mod in `build/libs/` |
| `.\dev.ps1 client` | `runClient` | Launch a development client using the local `run/` directory |

You can also call the wrapper directly with `gradlew.bat` on Windows or `sh ./gradlew` on macOS and Linux. Set `JAVA_HOME` to JDK 25 when invoking the wrapper directly. For IDE debugging, import the project as Gradle, set the Gradle JVM to JDK 25, and use Loom's Minecraft client run configuration.

## Headless harness

Run `.\dev.ps1 harness` after changes. Fabric Loader applies the required mixins to the game classes in the test JVM. The suite exercises the declared client entrypoint, chat and preset screen input, and saved data. A separate JVM loads REI and Mod Menu and checks SkyBlock registration against a local catalog fixture. Results are under `build/test-results/test/` and `build/test-results/optionalTest/`. The port builds `build/libs/celestia-0.1.1-mc26.3.jar`.

### Port coverage

The port keeps 20 required mixins. Three of the 23 hooks registered in 26.2 now use Fabric events.

| Feature | 26.3 entry points and timing |
| --- | --- |
| Chat copy, timestamps, search and tabs | ChatComponent accessors and extraction capture wrapped rows and their bounds. ChatScreen handles input after suggestions where appropriate, builds search and tab widgets, and clears the filter on removal. CommandSuggestions exposes its usage list. Fabric's end-client-tick event updates tab scope. |
| Chat history and gameplay cues | ChatComponent filters, compacts and records messages. ChatListener observes signed timestamps and logged server text for slayer and dungeon cues. The packet listener observes burrows before other chat handlers can cancel a message. Fabric's play-join event loads the archive. HUD disconnect flushes and saves before vanilla would clear chat. Client close saves the final state. |
| Dungeons | The particle packet handler reads the original count, spreads and speeds. Fabric's end-client-tick event updates waypoints. Dragon render-state extraction supplies the outline color to vanilla model submission. |
| Held items, models and time | First-person submission transforms both held-model paths and the separate map draw. LivingEntity supplies swing duration and progress. LivingEntityRenderer scales or hides models, with InventoryScreen marking the preview extraction. The Overworld visual timeline samples the client clock for Always Night. |
| Inventory and recipes | The container slot pass draws the crafting guide with slot-local coordinates. REI uses the hovered-slot invoker for SkyBlock item lookup. Its common plugin registers the entry type, bridge and display serializer, and its client plugin registers entries, categories, displays and transfer handlers. |

## In-game checks for 26.3

- In a 26.3 instance with saved Celestia data, open chat and recall a sent line. Check colors and timestamps on older messages. Disconnect, reconnect, then restart and check that history appears once. Celestia reads `celestia-chat-history.json` from the game directory and settings, presets, favorites and account trackers from `config/celestia-*` files.
- Enable chat tools and right-click a wrapped line, then double-right-click it for its timestamp. Check Ctrl-hover highlighting at different GUI scales. Search, type an accented or IME character, press Enter, recall sent lines with Up/Down, then close and reopen chat. Check that the search clears and the draft follows the vanilla save-draft option.
- On SkyBlock, switch Party, Guild and Private tabs with a draft in each. Check immediate typing, routing, unread borders and the new-message line. Change servers with a draft open and check that the old destination cannot receive it.
- Search settings, open Presets, paste a code and type its name immediately. Save it, check Tab, Shift-Tab, Enter and Esc in the load confirmation, and reopen settings to verify values and favorites.
- In first person, try a normal item, a crossbow, an empty map and a filled map in both hands. Check position, rotation, zero scale, swing speed and Ignore Haste. Check third-person self, other players, NPCs and the inventory preview at zero and non-default scale. Toggle Always Night and verify that the Overworld sky follows the setting.
- In M7, check the Wither King phase start, flame cue, stack line, dragon outline and phase end. After a burrow dig or mob cue and a Slayer quest, check the recap commands and persistence after reconnect. Run `/cel slayer` and select a boss in chat to check that it opens the same recap as entering the boss name directly.
- With [REI 26.3.824](https://modrinth.com/mod/rei/version/rKsAE6bX) and its dependencies, inspect a SkyBlock inventory item, its crafting, forge, shop and drop displays, and the **+** and **Shift-click +** actions in **Craft Item**. With [Mod Menu 21.0.2](https://modrinth.com/mod/modmenu/version/Gu63yAGP), open Celestia's settings. Check `/celestia` with both optional mods removed.
