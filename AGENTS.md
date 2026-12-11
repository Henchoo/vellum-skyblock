# Development workflow

- When the user enters `/replacejar`, run `./dev.ps1 /replacejar` from the project root. It builds and verifies the JAR, copies it to Downloads, and then attempts to replace the installed JAR in Prism Launcher's 26.3 instance.
- If the Prism JAR is locked, leave the verified JAR in Downloads and report that the install is pending. When the user asks to retry, reuse the version of the prepared build if its contents still match. A routine `/replacejar` and its version bookkeeping do not require independent review.
- Run `./dev.ps1 harness` from the project root after changes. It runs the Gradle checks and packages the mod without starting Minecraft.
- Keep the version for local checks. For `/replacejar`, compare the current mod changes to the build installed in Prism. Bump the version before replacing it with new changes unless the current version already covers those changes. Keep the version when reinstalling the same build.
- Treat a request to put a JAR in Downloads for sharing as a release. Bump the version when it needs to cover changes since the last shared JAR. For either a Prism update or a shared release, use a patch bump for fixes and incremental expansions of existing features, such as adding drops or aliases to the Slayer tracker. Bump the minor version and reset the patch to zero when the update introduces a distinct player-facing feature or workflow. Follow any version the user explicitly requests. Keep the version when resending the same JAR.
- For a version bump, update `mod_version` in `gradle.properties` and `CURRENT_RELEASE` in `src/main/java/dev/vellum/settings/ReleaseFeatures.java` together. Refresh the New Features entries, then run the harness before installing or sharing the versioned JAR.
- Get the user's explicit approval for the proposed version before changing to a new minor version (`0.x.0`), including for `/replacejar` and Downloads releases. A request to install or share a JAR does not by itself approve a minor bump. Patch bumps and reinstalls of the same build follow the usual rules.
- Use `./dev.ps1 test` for a quick test run. Inspect failures in `build/test-results/test/` and rerun the harness after fixing them.
- Keep gameplay rules and parsing testable with local inputs. Use representative chat lines, scoreboard snapshots, or event data when the feature needs them.
- Launch Minecraft or connect to Hypixel only if the user asks for an in-game verification.
- When adding or materially changing a user-facing feature, update the current release’s New Features entries in `src/main/java/dev/vellum/settings/ReleaseFeatures.java`. Include commands and controls that have no settings toggle.

## Testing player behavior

- For a bug fix, reproduce the reported behavior. When it can be exercised locally, add a regression test, see it fail for the reported reason, and run it again after the fix. If reproduction requires the game, record the player steps, expected result, and what was verified locally.
- For a player-facing feature, test the main player action and the most relevant edge case. For state that spans events, replay the sequence and check what the player sees afterward. For example, open chat, search, close it, and reopen it to check that the filter clears.

## Independent review before merge

- After the harness passes, delegate a read-only review to a separate agent. Give it the original request, the complete change against the branch point on `master`, and the verification results.
- Ask the reviewer to check the requested behavior and look for regressions the tests could miss. Keep small reviews brief. For changes to event handling, saved state, or rendering, trace the affected behavior from its Minecraft entry point. Each finding should identify the location, triggering conditions, expected result, and how the implementation could fail.
- Resolve findings before merging. Fix confirmed issues, add regression coverage where practical, and rerun the harness after edits. Return fixes to the reviewer for a focused recheck. If a finding does not apply, explain why.
- In the handoff, summarize what the tests and reviewer checked and identify any player behavior that still needs in-game verification.

## Git workflow

- Start new work on a dedicated branch from `master`.
- Make logical commits as the work progresses. Keep each commit focused on one coherent change.
- When the branch is finished and verified, squash merge it into `master` as one commit.
- Delete the local working branch after verifying its changes are on `master`.

## Source layout

- Start every reply to a Vellum party chat command with `[Vellum] `. Send replies through `PartyChat.reply` so the prefix is applied consistently.

- Keep Fabric startup and Minecraft event registration in `dev.vellum.client`. The entrypoint should wire features together.
- Give each feature a package named for what it does under `dev.vellum`. Keep its rules and parsers independent of Minecraft types where possible, and pass in the inputs the feature needs.
- Mirror production packages in `src/test/java` so tests are easy to find. Put reusable test fixtures in `src/test/resources` when a test needs them.
