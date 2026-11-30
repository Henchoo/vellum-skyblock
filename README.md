# Vellum

A client-side Fabric mod scaffold for Hypixel SkyBlock, targeting Minecraft 26.2 and JDK 25.

In game, press **Esc** and select **Vellum** to open the mod's settings.
Drag the sliders to scale your third-person model, other players, and NPCs from 0% to 200%. At 0%, the selected models are hidden.
Close the screen with **Done** or **Esc** to save. These settings affect client rendering.
The NPC slider covers vanilla NPCs and player-shaped entities with version-2 profile UUIDs.

Use the **Held Item** section to adjust the first-person item model in either hand. Roll and yaw range from -180° to 180°, scale from 0% to 200%, and position offsets from -50 to 50 on each axis. At 0%, held items are hidden. Positive offsets move the item right, up, or toward the camera. Each slider has its own reset button. Both sections save when you close Vellum Settings with **Done** or **Esc**.

**Swing speed** adjusts your player's visible swing from 0% to 200%. At 0%, the swing is hidden. The default is 100%. Turn on **Ignore Haste** to keep Haste from speeding up the swing animation while retaining its mining effect.

With [Roughly Enough Items](https://modrinth.com/mod/rei/version/4o0NSIMj) installed, Vellum loads the live NEU SkyBlock catalog into REI. The sidebar shows each matching item and tier individually by default. To enable collapsible families, add `collapse_item_families=1` to `config/vellum-rei.properties` and restart Minecraft. Open an item's recipes to see its SkyBlock Crafting and Forge recipes. Click REI's **+** button to open the output item's in-game crafting recipe when one is listed in the catalog. In Hypixel's **Craft Item** menu, Shift-click **+** on a crafting preview to show the ingredient guide. If Firmament is still installed, turn off its REI integration to avoid competing item providers.

## Project layout

- `src/main/java/dev/skyblockcompanion/client/` holds the Fabric client entrypoint.
- `src/main/resources/fabric.mod.json` declares the mod and its entrypoint.
- `src/test/java/dev/skyblockcompanion/client/` holds the matching headless startup test.

## Development workflow

Install a JDK 25 and set `JAVA_HOME`, or place an extracted Windows JDK 25 in `.tooling/jdk-25*`. The Gradle wrapper downloads the pinned Gradle release on first use. The first build also downloads Minecraft and the project dependencies.

| Windows PowerShell | Gradle task | Purpose |
| --- | --- | --- |
| `.\dev.ps1` | `check` | Run the automated checks |
| `.\dev.ps1 test` | `test` | Run the JUnit tests without launching Minecraft |
| `.\dev.ps1 harness` | `check jar --console=plain` | Run headless checks and package the mod for local development |
| `.\dev.ps1 /replacejar` | `check jar --console=plain` | Build and replace the installed mod JAR in Prism Launcher's 26.2 instance |
| `.\dev.ps1 build` | `build` | Run the checks and package the mod in `build/libs/` |
| `.\dev.ps1 client` | `runClient` | Launch a development client using the local `run/` directory |

You can also call the wrapper directly with `gradlew.bat` on Windows or `sh ./gradlew` on macOS and Linux. Set `JAVA_HOME` to JDK 25 when invoking the wrapper directly. For IDE debugging, import the project as Gradle, set the Gradle JVM to JDK 25, and use Loom's Minecraft client run configuration.

## Headless harness

Run `.\dev.ps1 harness` after changes. The smoke test reads the processed Fabric metadata, loads the declared client entrypoint, and calls it in the test JVM. Test results are written to `build/test-results/test/`, the HTML report to `build/reports/tests/test/`, and the mod JAR to `build/libs/`.

For an optional in-game check of Fabric's startup, run `.\dev.ps1 client` and look for `Vellum initialized` in `run/logs/latest.log`.
