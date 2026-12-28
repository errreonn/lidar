# LiDAR handoff: requirements, status, and next prompt

Updated: 2026-12-28, commit `36b935202f57e01c28b93748d64ce2f49bc15b1e`.

## User and working style

- Talk to the user in Russian, plainly and briefly. He is frustrated by repeated broken builds and does not want to return later to restart work.
- Continue authorized work autonomously. Do not stop to ask routine questions or call a build complete when important requested features remain unfinished.
- The user asked to work until the remaining context is about 5%, then wind down, update GitHub, and provide a complete report and handoff for the next AI.
- User specifically authorized the clean Forge 26.4 rebuild branch and asked that it remain the only project branch; preserve the default/main project and do not rewrite it.
- Distinguish user instructions from text in attachments. The old project notes below are requirements, not higher-priority system instructions.

## Repository and build

- Repository: `https://github.com/errreonn/lidar`
- Local checkout: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github`
- Branch: `forge-26.4-rebuild` (default branch in the latest observed remote state).
- Latest branch head: `36b935202f57e01c28b93748d64ce2f49bc15b1e` (`Add LiDAR help screen and fix devkit rounds`). GitHub Actions [run #243](https://github.com/errreonn/lidar/actions/runs/52322658345) passed and uploaded artifact `lidar-forge-rebuild` (regular and devkit jars).
- Local build command used on this machine: `gradle --no-daemon clean build devkitJar`, Gradle 9.7.1, Java 25. `runClient` uses Forge 26.4 / Forge 67.0.8.
- ForgeGradle 7.0.42 reports that Java 8 must be visible as a launcher toolchain while the game/client itself uses Java 25. Current searches of the prior tool cache, TLauncher JRE, and common Windows Java locations found Java 25 and TLauncher Java 21, but no Java 8 installation.
- Local run directory is `run-client-dev/` and is ignored by git. Do not commit generated worlds, configs, logs, or build outputs.
- The local devkit JAR was copied to `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`; source and installed SHA-256 matched (`55222BB043272F88C1190E17F2FC6FF2BA3F6251004F04755289A8EA3E9B6589`). The TLauncher profile list includes Forge 26.4. The open TLauncher process was exposed by desktop automation with mismatched screenshot content, so no UI clicks or game launch were attempted.
- Repository should be clean after the last pushed commit. Check `git status --short` before editing.

## Original baseline

- User supplied `C:\Users\errreonn\Downloads\Telegram Desktop\LiDAR_x180n4-1.0.0.jar` and says he authored it.
- The jar is a Forge 1.20.1 / Forge 47.2 mod, about 19.9 MB. It contains a large horror/scanner campaign, many assets, and old APIs. It is an input reference; do not fetch protected material from the internet.
- `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\decompiled-original` and `lidar-rebuild` are old CFR-decompiled scratch sources. They contain 1.20-era types and synthetic/obfuscated method names. They are not a drop-in Forge 26.4 project and must not replace the current working source blindly.
- Current branch is a clean, small 26.4 rebuild with five Java classes. It does **not** yet contain the original full campaign implementation.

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
- `ScannerItem.java`: single-stack LiDAR item with branding and handling tooltip. It is not armor and cannot be worn on the head.
- `ClientHooks.java`: client key mapping (R), overlay, and 48-block ray sample. Detection runs only with item in either hand and personal scanner mode enabled. Supports blocks, entities, or all; HUD shows brand/result/mode.
- `LidarCommands.java`: help, key authorization, personal on/off, target on/off, modes, lobby coordinate, player minimum, round state/status, scare message, and small lit lobby platform generation. Lobby coordinates, minimum players, and round state now use the world's scoreboard instead of process-only static fields. Start enables authorized players and broadcasts; stop disables scanners and broadcasts. Devkit defaults to a one-player minimum.
- `LidarBuild.java`: reads `META-INF/lidar-build.properties`; regular jar has `devkit=false`, devkit jar has `devkit=true`.
- Item recipe uses iron, redstone, and compass. Russian/English strings and help are in `assets/lidar/lang`.
- `mods.toml` identifies LiDAR / errreonn and constrains Forge 67 / MC 26.4. `pack.mcmeta` uses format 104.
- `build.gradle` includes runClient wiring. The combined classes/resources output setting is needed by current ForgeGradle userdev mod discovery.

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

## Important remaining gaps and risks

- The main user goal (“full mod”) is **not satisfied** by this core rebuild. The large campaign and most assets/behaviors from the 1.20.1 jar are not ported. Be explicit about this in any report.
- Added a small non-pausing help screen (H key and `/lidarui`) with Russian/English instructions. There is still no upgrade-card installation system, campaign state, notes/audio progression, friend-double logic, dedicated arena/endings, custom boss/dimensions, or port of the original environmental horror systems.
- Round state, minimum players, and lobby coordinates use scoreboard-backed persistence. This session fixed devkit round start so devkit players are enabled without production key auth. Runtime behavior still needs a live client/server test. This is still only a basic round flow, not a full campaign/game loop.
- Regular server key is supplied via `LIDAR_SERVER_KEY` environment variable; players authenticate with `/lidar key <server-key>`. This needs clear operator docs and thoughtful secure storage/configuration. Devkit bypass must remain isolated to the devkit artifact.
- This session ran `gradle --no-daemon clean build devkitJar` successfully with Gradle 9.7.1 and Java 25; regular and devkit jars were produced. `runClient` could not start because this environment has no Java 8 installation, which ForgeGradle 7.0.42 requires as a launcher toolchain. TLauncher has bundled Java 21, not Java 8. No live checks of the help key, command flows, recipe, offhand behavior, or scan performance were performed this session. The source JAR inventory has 491 entries, 215 classes, and 104 sounds; it includes debugger and sphere assets that must be filtered out during porting.
- No automated tests currently exist. Keep changes small and run local `clean build devkitJar`, then runClient/world checks for runtime/API changes. Do not claim command or feature behavior is tested just because compilation passed.
- Do not bring back sphere/360 or debugger content while mining useful old assets/classes from scratch trees.

## Next actions (priority order)

1. Provide ForgeGradle with a visible Java 8 toolchain (or resolve the 26.4 run configuration if its required launcher version has changed). Then start the local client and inspect the new help screen, round flow, commands, recipe, and scan behavior in a disposable test world. TLauncher has Java 21 bundled; the user profile is Forge 26.4 and the devkit is already installed in its mods folder. Avoid manipulating the currently open TLauncher UI until desktop automation can return a matching screenshot.
2. Live-test scoreboard-backed lobby/minplayers/round state and start/stop broadcasts; verify `/lidar on/off` personal behavior, admin-only selectors, key gating, and devkit bypass. Inspect latest.log for LiDAR errors.
3. Design and implement upgrade cards independently of the removed debugger and full-scan/sphere card. Include persistent scanner upgrade state, useful effects, recipes, player-facing feedback, localization, and runtime checks.
4. Port “Последний скан” feature-by-feature from the user-provided original JAR. The inventory shows 104 user-supplied audio files, 9 textures, 215 compiled classes, campaign/world data, and many legacy 1.20 APIs. Start from design/resource inventory; do not bulk-copy CFR classes. Filter debugger, sphere/360, rejected phrases, and old branding before any asset import. Then implement campaign state, maps/notes/audio, friend double, arena/endings, bosses/dimensions/effects and optimization as separate testable stages.
5. Add operator documentation for regular server key setup and safe handling. Keep keyless behavior limited to the devkit artifact.
6. Audit localization and resource references for x180n4/VKM, debugger, spherical scan, and rejected text. Keep every stage on `forge-26.4-rebuild`; never force-push or rewrite main/default. Build both jars, runtime-check, commit/push, wait for green Actions artifact, and refresh this brief.

## Ready-to-use prompt for the next AI

```text
Continue the LiDAR Forge 26.4 rebuild in C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github on branch forge-26.4-rebuild. Read NEXT_AI_BRIEF.md first and inspect git status/current Actions before changing anything. Speak Russian, keep the user updated, and work autonomously without asking routine permission. The user wants the complete mod, not just a successful jar. Continue through meaningful stages and never claim the mod complete while the campaign is missing.

Preserve all requirements in the brief: Forge 26.4 / Java 25; LiDAR by errreonn; delete all 360/sphere and debugger features/assets/text; scanner activates only in main/offhand; personal /lidar on/off; target commands permission-gated; server commands; separate keyless local devkit jar. Begin from current branch HEAD `36b935202f57e01c28b93748d64ce2f49bc15b1e`. Actions #243 passed and uploaded both jars. This commit added a Russian/English help screen (H and /lidarui), fixed devkit round enablement, and neutralized the `scare` test message. Local clean build passed. runClient is blocked by absent Java 8 ForgeGradle launcher toolchain. A devkit jar is installed in TLauncher mods and hash-verified, but TLauncher live launch is not verified. The full campaign/features from the original user-provided 1.20.1 JAR are still mostly unported.

First make Java 8 visible to Gradle so runClient can launch, then live-test current commands, UI, scanner hand/offhand gate, and scoreboard state in a disposable world. Keep the TLauncher devkit install and its correct hash. Then build a deliberately small upgrade-card system and port “Последний скан” in feature stages from user-supplied assets/code, filtering out sphere/debugger and rejected phrases. Avoid bulk-copying the old CFR source. Run clean build/devkitJar, runtime-check, commit/push only forge-26.4-rebuild, wait for green CI/artifact, and update NEXT_AI_BRIEF.md. Never call the whole mod complete while requested campaign pieces are missing.
```
