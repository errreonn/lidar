# LiDAR Forge 26.4 handoff

Updated: 2026-12-29.

## Current repository and CI

- Repository: https://github.com/errreonn/lidar
- Checkout: `C:\Users\errreonn\Documents\Codex\2026-12-28\new-chat\lidar-github`
- Branch: `forge-26.4-rebuild`
- Latest feature commit: `053df3c3dedd7bcd5706acbf51c65262acf86b36`
- Actions #258–#265 succeeded. #265: https://github.com/errreonn/lidar/actions/runs/52452091918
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

- Audio port committed/pushed in `a6cbdc0ea1be856bfbfa0aea666441ee322fccff`; Actions #263 succeeded.
- Added only user-provided original JAR sounds `scan_start.ogg`, `scan_complete.ogg`, `presence_alert.ogg`, and `presence_near.ogg`. Scan start/end cues play locally. Server scan entity returns trigger a distant or near cue, capped to once per 10 seconds per player. `/lidar scare <targets>` sends the distant cue only to selected players; the old test chat message and translations were removed.
- `gradle --no-daemon clean build devkitJar` succeeded. JSON resources parsed successfully. Runtime audio/network behavior is still unverified in Minecraft.
- Installed the just-built devkit and copied the unchanged resource pack after checking Minecraft was not running and clearing each folder. Both folders contain exactly one LiDAR file.
- Outputs: `C:\Users\errreonn\Documents\Codex\2026-12-29\lidar-forge-26-4-c-users\outputs`
- Installed/output devkit SHA-256: `7909D0F3B59E9EC02479CF6FECAB21FDEF09F5989BEDF498D3CC5BC966573504`
- Resource-pack SHA-256: `2E5D384D778089F2381DD8655272A7BEF69F1D0BF002EA75E60EE743E0336805`
- Regular JAR SHA-256: `CEA2FCCF86B448A1CFB2F11FF8AE760EB5F73D1E2987C6CCAFFD0FC7DDBBD46A`
- Server core SHA-256: `3CC357E8433BD65370CF3AB70CE7CE0DA73A46B3C36C2F6900874C66EA6BF3D7`
- Local game paths:
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\mods\lidar-forge-2.3.0-devkit.jar`
  - `C:\Users\errreonn\AppData\Roaming\.minecraft\resourcepacks\lidar-resourcepack-26.4.zip`
- `work/` remains untracked and excluded from commits.
\n## Implemented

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

1. Four-cue audio stage build, commit, Actions #265, and installation are complete. Continue feature-by-feature from the missing campaign systems below.
2. Keep this brief updated after each implementation stage.
3. Commit only tracked source/docs/resources (never `work/`), push branch, and verify Actions through GitHub REST.
4. After the next code build/CI, refresh output JARs and reinstall latest devkit + resource pack after process check and full folder clear. Do not launch game.
5. Continue full feature port. Avoid routine questions; explain only genuine blockers.

