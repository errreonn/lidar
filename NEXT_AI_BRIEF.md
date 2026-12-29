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
- Replaced the temporary 3x3/5x5/7x7 ray grids with the original runtime's sampling rates and cone profiles: precision 1250 samples/second at 10 degrees, spread 1250 at 50 degrees, and sweep 37500 at 95 degrees. Point history uses 2 cm spatial keys and the old 30-second lifetime; rendered points are 1 screen pixel.
- Fixed a scan-frame codec mismatch: the sender omitted point labels while the receiver still attempted to read them, corrupting incoming frames. The receiver now reads the compact point structure that the server sends.
- Fixed card slot coordinates (first card was shifted into label space), shortened the size label, and drew visible borders on all 36 player inventory slots. The battery slot remains centered.
- Added tracked `resourcepack/` source and `resourcepackZip` Gradle task. Restored the scanner model's original material mapping from the user-provided CFR source and old JAR; the item-atlas-only conversion had collapsed the scanner to one texture.
- `clean build devkitJar` succeeded on Java 25 after the scan-frame codec and model changes. Devkit SHA-256: `FE3F7F10C4A4112F1D359305D6A0AD069306D08F9BE7DE0BF6BB405D3A90048D`. Resource-pack SHA-256: `8A6E7031369909BFA0379E9F241B765916B06B6C1E6C32AD19BF177368F6CEC9`.
- These newest files have not been installed or tested live. Do not overwrite game files while the client is running. Previous source commit `dfa3eaa` passed Actions #279: https://github.com/errreonn/lidar/actions/runs/52485663776. Current uncommitted changes still need commit, push, and CI verification.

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


## Follow-up HUD and perception pass (2026-12-29)

- HUD now renders only while the scanner is in either hand. The enabled dark backdrop remains independent, matching the user's earlier request.
- Replaced full-screen point projection with a centered circular view and clipped projected returns to that circle.
- Initial pass briefly mislabeled F8 as ORES / ALL; this was corrected after reviewing the video. F8 is the original OFF / SOFT / TAPE presentation cycle. Perception-card tiers color scan returns: peaceful entities green, hostile entities yellow, ores orange, and water blue. A compact return category is sent by the server.
- `gradle --no-daemon clean build devkitJar` succeeded after the change. The supplied YouTube video could not be opened by the browser tool, so the exact visuals were compared against the user-provided 1.20.1 JAR decompilation and current Forge source.
- Minecraft was running during installation check; do not overwrite the installed JAR/resource pack until it is closed by the user. Local build artifacts are current; install and live visual behavior remain pending.


## Video-confirmed perception correction (2026-12-29)

- Viewed the user-provided YouTube video in the visible browser at 0:00 and 6:11. At 6:11 it shows the compact LiDAR point display and captions: peaceful mobs green, dangerous mobs yellow, ores orange, water blue; it labels this as Perception 2.
- Restored F8 OFF / SOFT / TAPE behavior and placed category colors on the scanner's perception-card tier. Server payload now carries a compact category byte for friendly/hostile entity returns.
- gradle --no-daemon clean build devkitJar succeeded. Installed devkit SHA-256: $(Get-FileHash -Algorithm SHA256 'build\libs\lidar-forge-2.3.0-devkit.jar' | Select-Object -ExpandProperty Hash). Installed resource pack still matches the build SHA-256 $(Get-FileHash -Algorithm SHA256 'build\distributions\lidar-resourcepack-26.4.zip' | Select-Object -ExpandProperty Hash).
- The user closed Minecraft; the newest devkit/resource pack were copied into the existing Minecraft folders. TLauncher remains open; unrelated mod file was preserved.

## Audit correction: scan view and perception protocol (2026-12-29)

- Old 1.20.1 uses ScanPattern to distribute ray samples inside the configured cone. It does not clip accumulated points to a circular HUD mask or draw a circle perimeter. Removed the temporary GUI circle/clip; retained the narrow initial cone through scan sampling.
- Old perception is tied to installed card tiers: tier 1 classifies friendly/hostile entities, ores and fluids; tier 2 uses block/entity palettes; tier 3 samples surface texture pixels. F8 is a separate OFF / SOFT / TAPE VHS post-process cycle. The temporary client-side block-ID guessing was removed.
- This stage now sends compact server-derived categories (friendly, hostile, ore, water, lava) for the category perception tier. Palette and texture-color tiers remain unported; current Forge code still projects the server-returned world points in the GUI instead of using the old GPU world-point renderer. Treat the full visual port as incomplete.

## Screenshot regression finding (2026-12-29)

- The Forge port's missing-profile fallback selected spread (50 degrees), while the 1.20.1 client initializes in precision (10 degrees). Changed the fallback to precision; explicit spread and sweep remain available.
