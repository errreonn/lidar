# LiDAR handoff: requirements, status, and next prompt

Updated: 2026-12-28, working tree based on `da9b12a8bfd6de2f08b062b22a8da54a7203d350`.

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
- Latest observed branch head before this update: `da9b12a8bfd6de2f08b062b22a8da54a7203d350`; GitHub Actions #242 passed for it.
- Latest successful GitHub Actions run before the unverified persistence commit: [run #240](https://github.com/errreonn/lidar/actions/runs/52310409378), artifact `lidar-forge-rebuild` (contains regular jar and devkit jar). Actions #241 is queued/running for the persistence commit.
- Local build command used on this machine: `gradle --no-daemon clean build devkitJar`, Gradle 9.7.1, Java 25. `runClient` uses Forge 26.4 / Forge 67.0.8.
- ForgeGradle 7.0.42 needs Java 8 visible as a Gradle toolchain while the game/client itself uses Java 25. The environment has a cached JDK 8 and a JDK 25 under `github-plugin-github-openai-curated-remote-2\work`.
- Local run directory is `run-client-dev/` and is ignored by git. Do not commit generated worlds, configs, logs, or build outputs.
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
- This session ran `gradle --no-daemon clean build devkitJar` successfully with Gradle 9.7.1 and Java 25; regular and devkit jars were produced. `runClient` could not start because this environment has no Java 8 installation, which ForgeGradle 7.0.42 requires as a launcher toolchain. TLauncher has bundled Java 21, not Java 8. No live checks of the help key, command flows, recipe, offhand behavior, or scan performance were performed this session.
- No automated tests currently exist. Keep changes small and run local `clean build devkitJar`, then runClient/world checks for runtime/API changes. Do not claim command or feature behavior is tested just because compilation passed.
- Do not bring back sphere/360 or debugger content while mining useful old assets/classes from scratch trees.

## Next actions (priority order)

1. Confirm branch clean and latest Actions artifact. Keep all work on `forge-26.4-rebuild`; do not force-push or rewrite main/default.
2. Perform a final actual client playthrough of the current commit: make a world, get scanner, authenticate with a test server key or run the devkit artifact, `/lidar on`, test all three modes, both hands, then `/lidar off`. Inspect final `latest.log` for mod errors.
3. Live-test scoreboard-backed lobby/minplayers/round state and start/stop broadcasts; verify that `/lidar on/off` still stays personal and target selectors remain admin-only.
4. Implement a proper in-game scanner help/config screen and a small, tested upgrade/card system only if it can be kept compatible with 26.4 and separate from deleted debug/sphere features.
5. Plan a staged port of “Последний скан” campaign, maps/notes/audio, friend double, arena/endings, bosses/dimensions/effects from the user's original JAR. Inventory source/assets first, then port feature-by-feature with clean compile and client/server runtime checks. Avoid bulk-copying CFR sources; 1.20.1 APIs and old obfuscated calls are incompatible.
6. Audit naming/localization and resource references; ensure all user-rejected text, x180n4/VKM, debugger, and spherical scan assets are absent.
7. Update this handoff file with actual progress, commit and push, wait for Actions success/artifact, and report exactly what's done and what's still outstanding.

## Ready-to-use prompt for the next AI

```text
Continue the LiDAR Forge 26.4 rebuild in C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github on branch forge-26.4-rebuild. Read NEXT_AI_BRIEF.md first and inspect git status/current Actions before changing anything. Speak Russian, keep the user updated, and work autonomously without asking routine permission. The user wants the complete mod, not just a successful jar, and wants you to continue until about 5% context remains; then push a clean, tested state and provide a full honest report.

Preserve all requirements in the brief: Forge 26.4 / Java 25; LiDAR by errreonn; delete all 360/sphere and debugger features/assets/text; scanner activates only in main/offhand; personal /lidar on/off; target commands permission-gated; server commands; separate keyless local devkit jar. Begin from current branch HEAD. Latest functional code commit is ba2a6259c3f59840ccda06e33f6f52e13a118284. Critical historical failure was raw Brigadier string()/integer() arguments crashing command-tree construction/world creation; current Minecraft StringArgument/IntegerArgument wrappers fixed it. Latest fully verified workflow before that functional commit is Actions #240; #241 is for the scoreboard persistence change. The full campaign/features from the original user-provided 1.20.1 JAR are still mostly unported.

First run the final live 26.4 test for current features (including the latest scoreboard persistence changes) and inspect logs. Then work through the remaining feature plan in small stages: proper help/config UI and upgrades, then campaign/maps/notes/audio/friend-double/arena/endings/bosses/dimensions/effects. Do not bulk-copy decompiled-original or lidar-rebuild CFR sources; they are legacy and incompatible. Do not bring back sphere/debugger. Run local clean build devkitJar, runtime-check, commit/push only the rebuild branch, wait for green CI and an artifact, and update NEXT_AI_BRIEF.md before reporting. Never call the whole mod complete while requested campaign pieces are still missing.
```
