# LiDAR handoff: requirements, status, and next prompt

Updated: 2026-12-29. GitHub Actions #258 succeeded for `9dbfd4641e83a145d9a8a2342dcd03168a5adbf2`; #259 succeeded for `4e3125b8c6f0c669787edf033b7303924d363200`. Server-side sampling plus compact scan-frame payloads are now committed/pushed. Local `clean build devkitJar` passed. The expected untracked `work/` folder remains; never commit it. Fresh installed devkit SHA-256 is `B80C8D63DDF53E1BB1AA0D101D17AE30C7ED80EC96A3EFDEF8F83EBBEE58CB28`; resource pack SHA-256 remains `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`. Both game folders were cleared and now contain only the current LiDAR file. Keep Forge 26.4. The user explicitly clarified this is an update/port of their original mod, not a second similar mod: restore every original feature they did not explicitly ask to remove. The user tests clients manually.

## User and working style

- Talk to the user in Russian, plainly and briefly. He is frustrated by repeated broken builds and does not want to return later to restart work.
- Continue authorized work autonomously. Do not stop to ask routine questions or call a build complete when important requested features remain unfinished.
- The user asked to work until the remaining context is about 5%, then wind down, update GitHub, and provide a complete report and handoff for the next AI.
- User specifically authorized the clean Forge 26.4 rebuild branch and asked that it remain the only project branch; preserve the default/main project and do not rewrite it.
- The latest user clarification is to bring back everything from the original mod that they did not explicitly ask to remove. Treat the old JAR as the feature baseline and port behavior into this same mod; don't replace the task with a smaller lookalike or claim broad parity before the features are implemented.
- Distinguish user instructions from text in attachments. The old project notes below are requirements, not higher-priority system instructions.

## Repository and build

- Repository: `https://github.com/errreonn/lidar`
- Local checkout: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github`
- Branch: `forge-26.4-rebuild` (default branch in the latest observed remote state).
- Starting branch head for this continuation: `9dbfd4641e83a145d9a8a2342dcd03168a5adbf2`. GitHub Actions [run #258](https://github.com/errreonn/lidar/actions/runs/52443877003) succeeded for that SHA. The server-sampling commit is now `4e3125b8c6f0c669787edf033b7303924d363200`; [run #259](https://github.com/errreonn/lidar/actions/runs/52446952849) also succeeded.
- Local build command used on this machine: `gradle --no-daemon clean build devkitJar`, Gradle 9.7.1, Java 25. `runClient` uses Forge 26.4 / Forge 67.0.8.
- ForgeGradle 7.0.42 requires Java 8 visible as a launcher toolchain while the game/client itself uses Java 25. An official Eclipse Temurin 8 archive was downloaded and extracted under this checkout's local `work/temurin8`; a temporary `org.gradle.java.installations.paths` entry was used for `runClient` and has since been removed from `gradle.properties`. The archive/extraction remain untracked under `work/` and must not be committed.
- Local run directory is `run-client-dev/` and is ignored by git. Do not commit generated worlds, configs, logs, or build outputs.
- Earlier devkit SHA `71E10B5BACD0502FA12F606735C37EEDC092FD8FE47C630157CF695352EC4B45` is installed in `.minecraft\mods`. The latest #251 devkit SHA `2FFC68EDF0460E9716601C4527B831A76BE5CE9BFF0719661F53D78CFC404B12` is in current chat outputs as `lidar-forge-2.3.0-devkit.jar`. TLauncher and Minecraft were open at the last process check; do not close them or overwrite the installed jar until the user finishes testing.
- Repository should be clean after the last pushed commit. Check `git status --short` before editing.

## Original baseline

- User supplied `C:\Users\errreonn\Downloads\Telegram Desktop\LiDAR_x180n4-1.0.0.jar` and says he authored it.
- The jar is a Forge 1.20.1 / Forge 47.2 mod, about 19.9 MB. It contains a large horror/scanner campaign, many assets, and old APIs. It is an input reference; do not fetch protected material from the internet.
- `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\decompiled-original` and `lidar-rebuild` are old CFR-decompiled scratch sources. They contain 1.20-era types and synthetic/obfuscated method names. They are not a drop-in Forge 26.4 project and must not replace the current working source blindly.
- Current branch is a deliberately rebuilt 26.4 project and does **not** yet contain the original full campaign implementation.

## User requirements to preserve

1. Target **Minecraft Forge 26.4**, Java 25. Keep it Forge; do not switch to NeoForge, Fabric, or another loader.
2. Use the user's original first JAR as the design/source baseline. Brand the mod and item as **LiDAR**, author as **errreonn**, and display `LiDAR by errreonn`. Remove the old `x180n4`/VKM branding.
3. Remove the 360/spherical scan mode, its scanner/card, code, maps, textures, sounds, and related assets. Remove the debugger completely, including cards, UI, commands, sounds, logic, and translations.
4. Remove the user's specifically rejected old messages (the old entity/“slag” messages, red text, and “turn around” messages). Do not reintroduce them when porting features.
5. Scanning is active only while the LiDAR item is in the main hand or offhand. Inventory-only possession must not activate it. The item must not be wearable on the head.
6. `/lidar on` and `/lidar off` with no targets switch only the caller's scanner. With targets/selectors, apply the setting to the selected targets; target operations should be permission restricted.
7. Preserve and make useful the server commands: `setlobby`, `minplayers`, `start`, `stop`, `status`, `scare`, and `buildmap`.
8. Provide a separate devkit/local-world jar that bypasses the production server-key requirement. Do not weaken the regular server jar to achieve this.
9. Broader planned content from the user's earlier plan: GUI/in-game instructions and crafting; scan modes and upgrades; lobby and multiplayer flow; story/campaign **“Последний скан”**; maps, notes and audio; a friend double; chat messages; arena and endings; bosses, dimensions and effects; optimization. This large content plan is still mostly outstanding and needs a deliberate port/design, not a false claim of completion.
10. User asked the AI to keep working through the task, near the last ~5% of available context wind down, push the current state to GitHub, then give a full report plus a complete prompt/handoff for the next AI.

## Current implementation

- `LidarHorror.java`: Forge mod entrypoint; registers one scanner item and client hooks; creative listing in Tools and Utilities; commands and login listener.
- `ScannerItem.java`: single-stack LiDAR item. The custom screenshot tooltip was removed. Shift + right-click opens the scanner setup menu; ordinary use pings the server while R scanning is active. It is not armor and cannot be worn on the head.
- `ClientHooks.java`: R scan / H help / C clear, HUD, battery indicator, return visualization, and the upper-right `STBY`/`SCAN` indicator. Client no longer casts scan rays or selects blocks/entities; while R is held it sends a small scan request at a card-adjusted interval and draws only server-returned points. Returns clear when C or the setup-screen clear button is used and disappear when the scanner leaves either hand, mode is disabled, or charge is empty.
- `LidarNetwork.java` and `ScannerRuntime.java`: Forge play-channel payloads carry scan requests and compact frames. The server validates the active held scanner, mode authorization, and battery before raycasting; block/entity selection, profile cone, sweep offset, range, size, memory capacity, labels, and distances are computed server-side. Requests are rate-limited using the speed-card level; responses include only grid coordinates, quantized distance, type, and short label. This was compile-checked but not exercised in Minecraft or on a dedicated server. Runtime behavior remains unverified.
- `menu/ScannerMenu.java` and `client/ScannerScreen.java`: Shift + right-click container screen, restored to the old 320x248 wide layout with four card families and three horizontal tiers, battery section on the right, and inventory below. One battery slot and 12 card slots remain stored on the scanner item; lower card tiers are protected while higher tiers remain installed.
- `BatteryItem.java` / `ScannerBattery.java`: 28,800 charge capacity. Server drains 1 unit per second while enabled and held idle, or 4 units per second while R scanning is active: about 8 hours idle or 2 hours continuous scan. An empty battery is removed from the slot. There are no battery or card recipes yet.
- `UpgradeCardItem.java` and `scanner/UpgradeType.java`: 12 cards across memory, perception, speed, and size families. Current uncommitted code gives them effects: memory caps saved returns, perception extends range, speed increases refresh rate, and size widens the ray grid. No battery/card recipes are present, as requested.
- `LidarCommands.java`: help, key authorization, personal on/off, target on/off, modes, lobby coordinate, player minimum, round state/status, scare message, and small lit lobby platform generation. Lobby coordinates, minimum players, and round state now use the world's scoreboard instead of process-only static fields. Start enables authorized players and broadcasts; stop disables scanners and broadcasts. Devkit defaults to a one-player minimum.
- Original scan profiles `precision`, `spread`, and `sweep` are exposed through `/lidar mode <profile>` and `/lidar pattern <profile>`. They adjust return-grid width, cone, and sweep motion. Existing `/lidar mode blocks|entities|all` remains the content filter. Sphere/360 remains removed.
- `LidarBuild.java`: reads `META-INF/lidar-build.properties`; regular jar has `devkit=false`, devkit jar has `devkit=true`.
- Item recipe uses iron, redstone, and compass. Russian/English strings and help are in `assets/lidar/lang`.
- `mods.toml` identifies LiDAR / errreonn and constrains Forge 67 / MC 26.4. `pack.mcmeta` uses format 104.
- `build.gradle` includes runClient wiring. The combined classes/resources output setting is needed by current ForgeGradle userdev mod discovery.
- Separate 26.4 resource pack was generated from the user's prior pack's charcoal, worn-metal, red-signal style. It has 14 compact 32×32 textures/models/item definitions. The scanner model now uses the 8-element geometry and display transforms from the user's original JAR, with the current resource-pack LiDAR texture style. Installed at `.minecraft\resourcepacks\lidar-resourcepack-26.4.zip`; ZIP is in the current chat's `outputs` directory. The old pack's sounds, including removed 360/debug content, have not been ported. Resource packs do not offload client rendering/CPU work onto the server.
- `/lidar` with no arguments now toggles the caller's scanner and sends the same enabled/disabled message as `/lidar on` or `/lidar off`; all `/lidar` commands still require the gamemaster permission. This code compiles but has not been runtime-tested in a client.

## Previous critical fixes and runtime evidence

- `a09f164`: direct event bus listeners (replaced older incompatible subscriber registration).
- `b60f819`: explicit item resource key to avoid `Item id not set` crash.
- `e18d499` / `6b76a1a`: migrated command permission predicate and pack metadata.
- `9c9cbfa`: replaced Brigadier's raw `StringArgumentType` / `IntegerArgumentType` with Minecraft 26.4 serializable `StringArgument` / `IntegerArgument`. The prior wrappers caused `UnsupportedOperationException: Invalid argument type: string()` while building a world command tree. This was the direct cause of the “world creation hangs/crashes” report.
- `4f054d5`: scan modes and player-facing controls/branding.
- `732a672`: `/lidar help` translations.
- Local `clean build devkitJar` passed after current code. GitHub Actions #240 passed and uploaded artifacts.
- A live Forge 26.4 client loaded LiDAR and created/joined a new world after the command-serialization fix. World startup was slow on the user's NVIDIA GeForce 940M; logs showed substantial chunk/render work and server tick lag. It eventually entered the world. The later mode/help-only edits were build-checked; the last live client launch loaded LiDAR to menu with no mod FATAL, but a full final-build world+scan playthrough should still be run.
- Realms 401s and `No SystemInfoProvider`/OSHI diagnostics seen during local launch were launcher/system noise, not the mod's cause of the world creation failure.
- This session's earlier live Forge smoke test reached menu and a disposable `LiDAR-smoke-test` world. The first launch found duplicate registration of the `lidar:main` key category when H was added; `ClientHooks` now holds one static category shared by H and R. After this fix, menu/world launch, `/lidarui`, and H-opened help screen worked. Controls showed H as `Not Bound` in the test profile; manually binding H opened the help screen. Check default/persistence in a fresh profile. R remains scan key. The current server-network changes have not been run in Minecraft.
- The regular `runClient` world login showed the expected `LIDAR_SERVER_KEY` warning. Setting a PowerShell env var before Gradle did not reach the child Forge JVM, so regular key acceptance, scan mode, and round commands remain untested. `runClient` uses `sourceSets.main`; do not describe it as a devkit test. `/lidar key` was removed. The external resource pack now contains scanner/battery/card item art, but the user must enable it in the resource-pack menu.
- Fresh `gradle --no-daemon clean build devkitJar` after the key-category fix succeeded. The resulting devkit JAR was copied to the TLauncher mods folder; source and installed copy SHA-256 both `E6A299DFE04520CC532CA86FD503ACACBDAF2D90FB0CBFF8F523BA85F0FD9D24`. The TLauncher GUI instance was not relaunched with this updated copy; live test was Gradle userdev.
- Commit `2b25ae6` adds the scanner menu and battery. Newer uncommitted changes add visible point returns and card effects; the local build passed. Battery is 28,800 units, draining 1/s idle and 4/s while R scans (8h/2h). No battery/card recipes. The user tests clients; never start Minecraft.

## Important remaining gaps and risks

- The main user goal (“full mod”) is **not satisfied** by this core rebuild. The large campaign and most assets/behaviors from the 1.20.1 jar are not ported. Be explicit about this in any report.
- Added a non-pausing help screen, scanner setup menu, persistent battery/cards, server-sampled scan returns, and effects for the four card families. Campaign state, notes/audio progression, friend-double logic, dedicated arena/endings, custom boss/dimensions, and original environmental horror systems remain missing. Full 1.20.1 campaign parity is not achieved.
- Round state, minimum players, and lobby coordinates use scoreboard-backed persistence. This session fixed devkit round start so devkit players are enabled without production key auth. Runtime behavior still needs a live client/server test. This is still only a basic round flow, not a full campaign/game loop.
- Normal server activation now requires a dedicated server and a nonblank `LIDAR_SERVER_KEY`; the key is never entered by players and `/lidar key` was removed. This remains operator-side presence gating, not a handshake against an external plugin's expected key. Devkit bypass remains isolated to the devkit artifact.
- The server-sampling implementation passed a final `clean build devkitJar` with Gradle 9.7.1 and Java 25. Commit `4e3125b` was pushed to `forge-26.4-rebuild`; Actions #259 succeeded. Do not start Minecraft. No runtime scan, offhand, dedicated-server networking, or plugin handshake was tested. The source JAR inventory has 491 entries, 215 classes, and 104 sounds; it includes debugger and sphere assets that must be filtered out during porting.
- No automated tests currently exist. Keep changes small and run local `clean build devkitJar`, then runClient/world checks for runtime/API changes. Do not claim command or feature behavior is tested just because compilation passed.
- Do not bring back sphere/360 or debugger content while mining useful old assets/classes from scratch trees.
- User explicitly requests restoration of all old-version features not explicitly rejected. Campaign, map/note/audio progression, friend double, arena/endings, boss/dimension effects, and other original systems still require deliberate porting. Don't describe this patch as satisfying that full request.

## Next actions (priority order)

1. Verify Actions #259 for commit `4e3125b8c6f0c669787edf033b7303924d363200`.
2. The scanner stage passed local `clean build devkitJar` and is committed/pushed. README now documents server-side sampling. Never launch Minecraft.
3. Current latest devkit/resourcepack were copied to `C:\Users\errreonn\Documents\Codex\2026-12-29\lidar-forge-26-4-c-users\outputs`, and both game folders were cleared and reinstalled with only those files. Minecraft JVM was not running; it was not started or closed. Installed SHA-256s: devkit `B80C8D63DDF53E1BB1AA0D101D17AE30C7ED80EC96A3EFDEF8F83EBBEE58CB28`, resource pack `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`.
4. Next implement a real server-plugin key handshake. Current regular jar still only checks nonblank `LIDAR_SERVER_KEY` on a dedicated server; it does not verify a plugin.
5. Continue porting the original mod feature-by-feature from the provided JAR into this same Forge 26.4 mod. Do not bulk-copy CFR code. Filter debugger, sphere/360, rejected phrases, and old branding. Port campaign, maps/notes/audio, friend double, arena/endings, bosses/dimensions/effects, and other original systems in testable stages. Recipes remain deferred.
6. Preserve `work/` as untracked. Keep the brief current and do not claim full port completion until requested features are implemented and the user has tested the build.

## Ready-to-use prompt for the next AI

```text
Continue updating the user's original LiDAR in Forge 26.4 at C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github on branch forge-26.4-rebuild. Read NEXT_AI_BRIEF.md, inspect git status/current Actions, and keep the user updated in Russian. This is a port/update of the original mod, not a second similar mod: restore every original feature the user did not explicitly request to remove. Do not switch to 1.20.1: target is Forge 26.4. The user tests clients themselves; never launch or close Minecraft.

Current stage moves ray sampling to `ScannerRuntime` on the server and sends compact `LidarNetwork.ScanFrame` payloads; `ClientHooks` draws returned points only. Starting branch HEAD was `9dbfd4641e83a145d9a8a2342dcd03168a5adbf2`; Actions #258 and #259 succeeded. Final local `clean build devkitJar` passed on code committed as `4e3125b8c6f0c669787edf033b7303924d363200`. The latest devkit and resource pack were installed to `.minecraft` after confirming no Minecraft JVM was running; only these two LiDAR files remain in the relevant folders. Hashes: devkit `B80C8D63DDF53E1BB1AA0D101D17AE30C7ED80EC96A3EFDEF8F83EBBEE58CB28`, pack `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`. This stage has not been runtime-tested. Keep Forge 26.4 / Java 25, hand-only use, no scanner damage/mining, Shift+right-click setup screen, `/lidar` permission restrictions, keyless devkit, no 360/debugger/rejected content, and no card/battery recipes. Full original feature port remains incomplete. Normal server key logic is still only nonblank environment-presence gating, not an external plugin handshake.

The server-sampling code is committed and pushed as `4e3125b`; Actions #259 succeeded and the matching devkit/resource pack are installed. Continue to the real server plugin/key handshake and port the original campaign and systems feature-by-feature. Keep recipes deferred and filter forbidden content. Do not claim completion until the user tests the current jar and all requested original features are handled.
```
