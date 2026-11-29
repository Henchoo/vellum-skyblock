# SkyBlock Companion

A client-side Fabric mod scaffold for Hypixel SkyBlock, targeting Minecraft 26.2 and JDK 25.

## Development workflow

Install a JDK 25 and set `JAVA_HOME`, or place an extracted Windows JDK 25 in `.tooling/jdk-25*`. The Gradle wrapper downloads the pinned Gradle release on first use. The first build also downloads Minecraft and the project dependencies.

| Windows PowerShell | Gradle task | Purpose |
| --- | --- | --- |
| `.\dev.ps1` | `check` | Run the automated checks |
| `.\dev.ps1 test` | `test` | Run the JUnit tests without launching Minecraft |
| `.\dev.ps1 build` | `build` | Run the checks and package the mod in `build/libs/` |
| `.\dev.ps1 client` | `runClient` | Launch a development client using the local `run/` directory |

You can also call the wrapper directly with `gradlew.bat` on Windows or `sh ./gradlew` on macOS and Linux. Set `JAVA_HOME` to JDK 25 when invoking the wrapper directly. For IDE debugging, import the project as Gradle, set the Gradle JVM to JDK 25, and use Loom's Minecraft client run configuration.

## Smoke test

Run `.\dev.ps1 client`, wait for the title screen, then close the client. Check `run/logs/latest.log` for `SkyBlock Companion initialized` to confirm that Fabric discovered and invoked the entrypoint in the development client. The JUnit smoke test calls the same entrypoint directly.
