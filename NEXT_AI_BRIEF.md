# LiDAR Forge 26.4 handoff

Updated: 2026-12-29.

## Current repository and CI

- Repository: https://github.com/errreonn/lidar
- Checkout: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github`
- Branch: `forge-26.4-rebuild`
- Last confirmed commit before current audio work: `de30f0beb5db51640f24bb3d08261755ec3ff2a2`
- Actions #258, #259, #260, #261, and #262 succeeded. #262: https://github.com/errreonn/lidar/actions/runs/52450003218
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

The current in-progress stage is a small audio port, not yet committed at handoff time:
- Extracted only user-provided original JAR sounds `scan_start.ogg`, `scan_complete.ogg`, and `presence_alert.ogg` into this mod.
- Registered the three sound events and sound assets. Scan start/stop cues play locally. `/lidar scare <targets>` sends an addressed sound-cue payload to selected players instead of the prior test chat line.
- Removed the unused test-message translations.
- A clean build passed after Java changes. Locale and README edits followed that build, so rerun `clean build devkitJar` before commit.
- Current build should be recreated then copied to outputs and game folders. Never install regular/core jars into local mods.
- Outputs: `C:\Users\errreonn\Documents\Codex\2026-12-29\lidar-forge-26-4-c-users\outputs`
- Local game paths:
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\resourcepacks\lidar-resourcepack-26.4.zip`
- Before each install, check no Minecraft Java process is running. User explicitly asked to fully clear both folders before installing; inspect contents first and delete each exact child path only after verifying it. Install only latest devkit into mods and only latest pack into resourcepacks.
- Last installed pre-audio devkit SHA-256: `0D42A36E54F38C34CE75F8F32A0D517CA6973DF235943536B7164ED583BBD555`
- Resource-pack SHA-256: `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`
- Last pre-audio build outputs: regular JAR `4BEA8FCBBF8DB4B13C79ADDCF64DF4925E32919FB20C19484C4B597B05F87122`, server core `3CC357E8433BD65370CF3AB70CE7CE0DA73A46B3C36C2F6900874C66EA6BF3D7`.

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
- Three user-provided original non-debug audio cues as noted above.
- Resource pack supplies item models/textures; it does not move rendering work onto server.

## Important limits and next feature work

The current mod is not feature-complete with the original. Still missing: campaign “Последний скан”, notes/map/audio progression, friend double, arena and endings, boss/dimension/environment effects, and other original progression systems. CFR source is at `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-rebuild`; use it only as analysis material and port feature-by-feature into this Forge 26.4 project. The original user-provided JAR is in Temp. Do not copy old 1.20 code blindly and filter forbidden debugger/sphere content.

Runtime scan, client cue playback, server sound cue delivery, hand/offhand edge cases, and valid/invalid production keys are not live tested. Build and CI are not runtime evidence. There are no automated test sources.

## Finish current stage

1. Rerun clean build after the locale/README edits.
2. Update this brief with current commit and concise state.
3. Commit only tracked source/docs/audio resources (never `work/`), push branch, and verify Actions result through GitHub REST.
4. Refresh output JARs and reinstall latest devkit + unchanged resource pack after process check and full folder clear. Do not launch game.
5. Continue full feature port. Avoid routine questions; explain only genuine blockers.
