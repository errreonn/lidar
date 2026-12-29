# LiDAR handoff: requirements, status, and next prompt

Updated: 2026-12-29, branch head is `2b25ae63eb04c3e3cd18e63cb87965d23d41b192` (`Add scanner setup menu and battery system`). Actions run #247 passed and uploaded `lidar-forge-rebuild`.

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
- Latest branch head: `2b25ae63eb04c3e3cd18e63cb87965d23d41b192` (`Add scanner setup menu and battery system`). GitHub Actions [run #247](https://github.com/errreonn/lidar/actions/runs/52413172755) passed and uploaded artifact `lidar-forge-rebuild` (regular and devkit jars).
- Local build command used on this machine: `gradle --no-daemon clean build devkitJar`, Gradle 9.7.1, Java 25. `runClient` uses Forge 26.4 / Forge 67.0.8.
- ForgeGradle 7.0.42 requires Java 8 visible as a launcher toolchain while the game/client itself uses Java 25. An official Eclipse Temurin 8 archive was downloaded and extracted under this checkout's local `work/temurin8`; a temporary `org.gradle.java.installations.paths` entry was used for `runClient` and has since been removed from `gradle.properties`. The archive/extraction remain untracked under `work/` and must not be committed.
- Local run directory is `run-client-dev/` and is ignored by git. Do not commit generated worlds, configs, logs, or build outputs.
- The latest devkit JAR was copied to `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`. Source and installed SHA-256 match: `71E10B5BACD0502FA12F606735C37EEDC092FD8FE47C630157CF695352EC4B45`. The user said they will test it; do not launch Minecraft.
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
- `ScannerItem.java`: single-stack LiDAR item. The custom screenshot tooltip was removed. Shift + right-click opens the scanner setup menu; ordinary use pings the server while R scanning is active. It is not armor and cannot be worn on the head.
- `ClientHooks.java`: client key mappings (R scan, H help), overlay, and ray sample. Detection requires the scanner in either hand, a nonempty battery, and personal scanner mode enabled. It pings the server during active scans so the server can apply the higher battery drain. HUD shows result, mode, and battery charge.
- `menu/ScannerMenu.java` and `client/ScannerScreen.java`: Shift + right-click container screen, with one battery slot and 12 upgrade-card slots. The battery and card contents are stored on the scanner item. Card slots require the lower tier first and prevent removing a lower tier while a higher tier remains.
- `BatteryItem.java` / `ScannerBattery.java`: 28,800 charge capacity. Server drains 1 unit per second while enabled and held idle, or 4 units per second while R scanning is active: about 8 hours idle or 2 hours continuous scan. An empty battery is removed from the slot. There are no battery or card recipes yet.
- `UpgradeCardItem.java` and `scanner/UpgradeType.java`: 12 cards across memory, perception, speed, and size families. They can be inserted and persisted, but their effects on scan behavior are not implemented yet.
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
- This session's live Forge smoke test reached menu and a disposable `LiDAR-smoke-test` world. The first launch found duplicate registration of the `lidar:main` key category when H was added; `ClientHooks` now holds one static category shared by H and R. After this fix, menu/world launch, `/lidarui`, and H-opened help screen worked. Controls showed H as `Not Bound` in the test profile; manually binding H opened the help screen. Check default/persistence in a fresh profile. R remains scan key.
- The regular `runClient` world login showed the expected `LIDAR_SERVER_KEY` warning. Setting a PowerShell env var before Gradle did not reach the child Forge JVM, so regular key acceptance, scan mode, and round commands remain untested. `runClient` uses `sourceSets.main` explicitly; a devkit JAR in the Minecraft mods directory does not change this userdev variant. Do not describe that run as a devkit test. Regular key gating did reject `/lidar key` because the server environment did not contain a key. The scanner can be given with `/give @s lidar:scanner`; its current model renders missing-texture magenta/black, so art is still needed.
- Fresh `gradle --no-daemon clean build devkitJar` after the key-category fix succeeded. The resulting devkit JAR was copied to the TLauncher mods folder; source and installed copy SHA-256 both `E6A299DFE04520CC532CA86FD503ACACBDAF2D90FB0CBFF8F523BA85F0FD9D24`. The TLauncher GUI instance was not relaunched with this updated copy; live test was Gradle userdev.
- Commit `2b25ae6` adds a scanner container opened by Shift + right-click, 12 persistent upgrade-card slots, one persistent battery slot, and a battery HUD indicator. The card families are memory, perception, speed, and size (tiers I–III); cards currently persist in the scanner but their gameplay effects are not implemented. Battery capacity is 28,800 units; server drain is 1 unit/second while enabled and held idle, and 4/second during active R scanning (about 8 hours idle, 2 hours continuous scan). Empty cells are removed. No card or battery recipes were added. Local `clean build devkitJar` passed; Actions #247 passed and uploaded both jars. No Minecraft client was started. User will do the runtime test.

## Important remaining gaps and risks

- The main user goal (“full mod”) is **not satisfied** by this core rebuild. The large campaign and most assets/behaviors from the 1.20.1 jar are not ported. Be explicit about this in any report.
- Added a non-pausing help screen (H key and `/lidarui`) and a scanner setup menu. Card items can be installed and persist, but have no scan effects yet. Campaign state, notes/audio progression, friend-double logic, dedicated arena/endings, custom boss/dimensions, and original environmental horror systems are still missing.
- Round state, minimum players, and lobby coordinates use scoreboard-backed persistence. This session fixed devkit round start so devkit players are enabled without production key auth. Runtime behavior still needs a live client/server test. This is still only a basic round flow, not a full campaign/game loop.
- Normal server activation checks only whether the server process has a nonblank `LIDAR_SERVER_KEY`; the key is never entered by players and `/lidar key` was removed. This is operator-side presence gating, not a handshake against an external plugin's expected key. Devkit bypass remains isolated to the devkit artifact.
- This session ran `gradle --no-daemon clean build devkitJar` successfully with Gradle 9.7.1 and Java 25. Java 8 is locally available under `work/temurin8` for ForgeGradle. Live help UI, corrected key category startup, world creation, scanner item give and regular server key rejection were checked. Regular key acceptance, scan results, offhand activation, crafting, round flow and selector permissions remain unverified. The source JAR inventory has 491 entries, 215 classes, and 104 sounds; it includes debugger and sphere assets that must be filtered out during porting.
- No automated tests currently exist. Keep changes small and run local `clean build devkitJar`, then runClient/world checks for runtime/API changes. Do not claim command or feature behavior is tested just because compilation passed.
- Do not bring back sphere/360 or debugger content while mining useful old assets/classes from scratch trees.

## Next actions (priority order)

1. Commit and push the verified `ClientHooks` key-category fix and this brief update to `forge-26.4-rebuild`; monitor Actions and confirm a green build plus uploaded artifact. Ensure `gradle.properties` is restored and keep `work/` out of git.
2. The latest built devkit JAR was installed to `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`. The user said they will do the client-side testing, so do not start a Minecraft client. Ask for their results only after they volunteer them.
3. Live-test scoreboard-backed lobby/minplayers/round state and start/stop broadcasts; verify personal and selector commands, regular key gating, and devkit bypass. Inspect latest.log for LiDAR errors.
4. Fix scanner icon/model and implement effects for the stored memory/perception/speed/size cards. Recipes remain pending while the user redesigns them.
5. Port “Последний скан” feature-by-feature from the user-provided original JAR. Start from resource/design inventory; do not bulk-copy CFR classes. Filter debugger, sphere/360, rejected phrases, and old branding. Implement campaign, maps/notes/audio, friend double, arena/endings, bosses/dimensions/effects and optimization as testable stages.
6. Document regular server key setup and safe handling. Keep keyless behavior limited to the devkit artifact.
7. Let the user test the installed devkit in TLauncher. Do not start a client. Gather their reported results, fix only the failures, implement upgrade card effects after the user confirms the card setup, and redesign card/battery recipes only when the user gives the planned recipe changes. Keep `forge-26.4-rebuild`; preserve main/default. Build both jars, commit/push, verify Actions, and refresh this brief.

## Ready-to-use prompt for the next AI

```text
Continue the LiDAR Forge 26.4 rebuild in C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github on branch forge-26.4-rebuild. Read NEXT_AI_BRIEF.md first and inspect git status/current Actions before changing anything. Speak Russian, keep the user updated, and work autonomously without asking routine permission. The user said they will test the installed jar themselves; do not start Minecraft or another client.

Preserve all requirements in the brief: Forge 26.4 / Java 25; LiDAR by errreonn; delete all 360/sphere and debugger features/assets/text; scanner activates only in main/offhand; personal /lidar on/off; target commands permission-gated; server commands; separate keyless local devkit jar. Current head is `2b25ae6`; Actions #247 passed. Commit `2b25ae6` adds persistent card and battery slots to a Shift + right-click menu, 12 card items, and 28,800-unit battery with 1/s idle and 4/s active drain. No recipes yet. Cards currently store but do not change scanner behavior. Latest devkit is installed at TLauncher mods, source/installed SHA-256 `71E10B5BACD0502FA12F606735C37EEDC092FD8FE47C630157CF695352EC4B45`. User will manually test; do not launch a client. Regular key activation remains server-side env-presence gating and does not validate an external plugin key. Campaign and most requested features remain unported.

Wait for user-provided test results from the installed devkit. Do not run Minecraft. Fix any reported menu/battery/scan issue and build both jars. Upgrade cards currently have no gameplay effects; implement after the user confirms desired card behavior, and leave all recipes absent until supplied. Fix scanner model (currently missing texture), then port “Последний скан” feature-by-feature from the user JAR, filtering debugger, 360/sphere, rejected messages and old branding. Preserve Forge 26.4 and `forge-26.4-rebuild`; build, push and verify CI in stages. Never claim completion while campaign requirements are missing.
```
