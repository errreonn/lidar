# LiDAR Forge 26.4 handoff

Updated: 2026-12-29.

## Current repository and CI

- Repository: https://github.com/errreonn/lidar
- Checkout: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github`
- Branch: `forge-26.4-rebuild`
- Latest feature commit: `ba26dc827e30f63332bc9d7c04a9694f1859b704`
- Actions #258–#275 succeeded. #275: https://github.com/errreonn/lidar/actions/runs/52468801808
- `gh` CLI is unavailable; query GitHub Actions with the REST API in PowerShell.
- Gradle 9.7.1: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\tools\gradle-9.7.1\bin\gradle.bat`
- Java 25: `C:\Users\errreonn\AppData\Roaming\.minecraft\runtime\java-runtime-epsilon\windows\java-runtime-epsilon`
- Required verification: `gradle --no-daemon clean build devkitJar`
- Never commit `work/`; it contains temporary references. Keep the default project branch intact.

## User goal and constraints

Continue updating the user's original LiDAR mod in Forge 26.4 / Java 25. This is not a request for a similar replacement mod. Port every old feature the user did not explicitly reject. Work autonomously; do not ask routine questions or wait for commands. User tests Minecraft. Never start or close Minecraft.

Preserve LiDAR branding and author errreonn. Scanner only works in either hand, cannot deal damage or break blocks, and Shift+right-click opens the battery/card setup. Battery drains during scan and slowly at idle; no battery or card recipes until the new recipe plan. Regular server jar requires a real server integration/key; devkit bypasses it. Keep the resource pack's current textures.

Do not restore 360/spherical scan, debugger and its resources/commands, rejected messages, or old brand. Keep all commands administrator-only. In final status, distinguish what compiled, what CI verified, and what was not tested live. Never claim the original full mod is restored while features below remain.

## Latest working tree and installation

- Scanner recovery stage committed/pushed in `ba26dc827e30f63332bc9d7c04a9694f1859b704`; Actions #275 succeeded.
- Added only user-provided original JAR sounds: start/end cues, local/sweep loops, a mode-switch cue, and three presence distances. Loops play only while R scanning, switch for sweep, and stop on release or scanner/battery deactivation. Server scan entity returns select distant/near/approaching cues by returned distance and cap alerts to once per 10 seconds per player. `/lidar scare <targets>` sends the distant cue only to selected players; the old test chat message and translations were removed.
- `gradle --no-daemon clean build devkitJar` succeeded. JSON resources parsed successfully. Runtime audio/network behavior is still unverified in Minecraft.
- Installed the just-built devkit and copied the unchanged resource pack after checking Minecraft was not running and clearing each folder. Both folders contain exactly one LiDAR file.
- Outputs: `C:\Users\errreonn\Documents\Codex\2026-12-29\lidar-forge-26-4-c-users\outputs`
- Installed/output devkit SHA-256: `E0001B8159EAF5817E6BD229F97C249FDFEC5D4C4B789CB1E542BBABF33D4BA4`
- Resource-pack SHA-256: `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`
- Regular JAR SHA-256: `2390EFB48CB80BF55D4E66257718425E8EF4FC0C1C4AD2DD023027330E3FDFFB`
- Server core SHA-256: `3CC357E8433BD65370CF3AB70CE7CE0DA73A46B3C36C2F6900874C66EA6BF3D7`
- Local game paths:
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\resourcepacks\lidar-resourcepack-26.4.zip`
- `work/` remains untracked and excluded from commits.

## Latest visual and GUI pass from the user's reference video (2026-12-29)

- Visually inspected the linked 30:41 video at representative scenes throughout: intro/scan at 0:02 and 0:46, device/readout at 1:29, beam fan/cards at 2:27, card at 3:53, point field at 5:07 and 9:49, terrain return at 14:40 and 19:35, colored point display at 24:27, dense point cloud at 29:18. Reference behavior: black LiDAR view while enabled (including standby), crosshair and normal game HUD remain visible, scan returns build into persistent point-cloud memory after releasing R; screen reports readiness/cone/memory.
- Added a black scanner backdrop beneath vanilla crosshair/hotbar overlays; moved the technical readout to top left and status to top right. Project server hits into the view and retain up to 4096 unique world returns until C clears them.
- Increased baseline ray grids to precision 3x3, spread 5x5, sweep 7x7, with payload cap 96. This makes the default spread profile show a usable cloud while keeping the packet bound.
- Fixed card slot coordinates (first card was shifted into label space), shortened the size label, and drew visible borders on all 36 player inventory slots. The battery slot remains centered.
- Added tracked `resourcepack/` source and `resourcepackZip` Gradle task. The pack now contains the restored 8-part scanner model, using only the item texture atlas, and retains the current scanner/card/battery art.
- `clean build devkitJar` succeeded on Java 25. Latest devkit SHA-256: `FFAAAFD70FE02EA357DBB017FF56CDB2835630A8B260DFDF53ACE39A5C519377`. Latest resource-pack SHA-256: `F2DC55A5B6CF00469C76715D3223B25AA61C7E212F836E6F97C1AA42F6837CAC`.
- These newest files have not been installed or tested live. The user had Minecraft open in the latest screenshot, and the previous attempts to write into `.minecraft` were rejected by the execution policy. Do not overwrite game files while the client is running. Previous commit `f729928` had Actions #278 success. Current source commit `6d8d413` passed Actions #279: https://github.com/errreonn/lidar/actions/runs/52485663776.

## Implemented

- Forge scanner item, hand-only use; no scanner damage/mining.
- Shift+right-click scanner GUI with battery and 12 cards across four families. No battery/card crafting recipes.
- Battery capacity 28,800; drains 1/s enabled idle and 4/s actively scanning.
- R scan, H guide, C clears returns, HUD status OFF / NO BATTERY / STBY / SCAN.
- Eight-part scanner model and wide screen restored from old JAR, using current pack's charcoal/metal/red texture style.
- Precision/spread/sweep profiles; block/entity/all filters; card effects.
- Server-authoritative scan ray sampling; compact quantized return frames back to client; capped, rate-limited 3D return particles at server hit locations.
- Basic scoreboard-backed admin round commands, lobby/map tools. Ordinary players cannot run LiDAR commands.
- Devkit jar bypasses production authorization. Separate server-only Forge core module verifies an Ed25519 key file proof against an embedded public key; key absent from client/artifacts. This is not a Bukkit/Paper messaging adapter and has no live runtime test.
- Eight user-provided original non-debug audio resources as noted above, including local/sweep scan loops, mode switch, and three server-selected presence distances. Scanner ItemStack is registry-codec saved on ordinary player death when keepInventory is disabled, scanner drops are filtered, and the complete item stack is restored on respawn.
- Resource pack supplies item models/textures; it does not move rendering work onto server.

## Important limits and next feature work

The current mod is not feature-complete with the original. Still missing: campaign “Последний скан”, notes/map/audio progression, friend double, arena and endings, boss/dimension/environment effects, and other original progression systems. CFR source is at `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-rebuild`; use it only as analysis material and port feature-by-feature into this Forge 26.4 project. The original user-provided JAR is in Temp. Do not copy old 1.20 code blindly and filter forbidden debugger/sphere content.

Runtime scan, client cue playback, server sound cue delivery, hand/offhand edge cases, scanner death/respawn, and valid/invalid production keys are not live tested. Build and CI are not runtime evidence. There are no automated test sources.

## Finish current stage

1. Eight-resource audio stage build, commit, Actions #273, and installation are complete. Scanner death recovery build, commit, Actions #275, and installation are complete. Continue feature-by-feature from the missing campaign systems below.
2. Keep this brief updated after each implementation stage.
3. Commit only tracked source/docs/resources (never `work/`), push branch, and verify Actions through GitHub REST.
4. After the next code build/CI, refresh output JARs and reinstall latest devkit + resource pack after process check and full folder clear. Do not launch game.
5. Continue full feature port. Avoid routine questions; explain only genuine blockers.

