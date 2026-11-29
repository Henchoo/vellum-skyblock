# Development workflow

- When the user enters `/replacejar`, run `./dev.ps1 /replacejar` from the project root to build and replace the installed Vellum JAR in Prism Launcher's 26.2 instance.
- Run `./dev.ps1 harness` from the project root after changes. It runs the Gradle checks and packages the mod without starting Minecraft.
- Use `./dev.ps1 test` for a quick test run. Inspect failures in `build/test-results/test/` and rerun the harness after fixing them.
- Keep gameplay rules and parsing testable with local inputs. Use representative chat lines, scoreboard snapshots, or event data when the feature needs them.
- Launch Minecraft or connect to Hypixel only if the user asks for an in-game verification.

## Git workflow

- Start new work on a dedicated branch from `master`.
- Make logical commits as the work progresses. Keep each commit focused on one coherent change.
- When the branch is finished and verified, squash merge it into `master` as one commit.
- Delete the local working branch after verifying its changes are on `master`.

## Source layout

- Keep Fabric startup and Minecraft event registration in `dev.skyblockcompanion.client`. The entrypoint should wire features together.
- Give each feature a package named for what it does under `dev.skyblockcompanion`. Keep its rules and parsers independent of Minecraft types where possible, and pass in the inputs the feature needs.
- Mirror production packages in `src/test/java` so tests are easy to find. Put reusable test fixtures in `src/test/resources` when a test needs them.
