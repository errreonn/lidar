# LiDAR

LiDAR by errreonn for Minecraft Forge 26.4 / Java 25.

## Use

- Keep LiDAR in either hand. It does nothing from the inventory or armor slots.
- Shift + right-click LiDAR to open the restored wide setup screen. Install one battery and upgrade cards in their matching slots.
- Hold **R** to scan while the server has enabled scanning for you and the scanner has battery charge. The top-right status shows `OFF`, `NO BATTERY`, `STBY`, or `SCAN`; the HUD shows a compact grid and occasional 3D return points at the server's hit locations. Returns remain while LiDAR is held, can be cleared with **C** or the setup-screen button, and disappear when LiDAR leaves both hands or scanning is disabled.
- Original LiDAR audio cues play when a scan starts and ends, with local/sweep loops while scanning. Switching scan filters or profiles plays the mode cue. Entity returns trigger a server-selected distant, near, or approaching presence cue based on return distance, rate-limited per player. `/lidar scare <targets>` sends the distant cue only to selected players.
- The battery lasts about **8 hours** while enabled and held idle, or about **2 hours** of continuous scanning. Its capacity is 28,800 charge units; active scanning drains four units each second and idle operation drains one.
- On ordinary death with `keepInventory` disabled, the scanner and its installed battery/cards are restored on respawn. Other inventory and death drops follow the world's normal rules.
- Battery and upgrade-card recipes are intentionally not included while the crafting system is being redesigned.
- Upgrade cards change server scan behavior: memory sets return capacity, perception extends range, speed increases the allowed refresh rate, and size widens the scan grid. Higher tiers must be installed in order.
- The separate `lidar-resourcepack-26.4.zip` supplies item models and textures. It uses compact 32×32 pixel art based on the previous pack's charcoal, worn-metal, and red-signal style.
- The scanner's 3D model and held-item transforms are restored from the original LiDAR JAR and use the new resource-pack texture.
- Production uses the regular LiDAR JAR plus `lidar-forge-core-2.3.0.jar` on the dedicated server. The server-only core verifies the Ed25519 private key in `config/lidar-server.key` against LiDAR's embedded public key; without a match, player authorization stays off. The key stays on the server and is never sent to players.
- This is a Forge server-core integration module, not a Bukkit/Paper plugin message bridge. The matching private key must come from the trusted server integration deployment.
- The separate `-devkit.jar` bypasses server integration and is intended for local development. It does not weaken the regular production JAR.
- Press **H** or use `/lidarui` for the guide. Server commands are restricted to server administrators.

## Administrator commands

`/lidar` toggles the caller. `/lidar on <targets>` and `/lidar off <targets>` enable or disable selected players. `/lidar mode blocks|entities|all` filters scan returns; `/lidar mode precision|spread|sweep` selects the scan profile for the caller. The same profile command is available under `/lidar pattern`.

`/lidar setlobby <x> <y> <z>`, `/lidar minplayers <count>`, `/lidar start`, `/lidar stop`, and `/lidar status` control the round. `/lidar scare <targets>` plays the presence alert for selected players. `/lidar buildmap` builds the small lit lobby platform.

All `/lidar` commands require server administrator permission. There is no player-facing key-entry command.

## Port status

The current build restores the scanner model, setup layout, status indicator, basic precision/spread/sweep profiles, and eight original audio resources: start/end cues, local/sweep loops, a mode-switch cue, and three distance-based presence cues. Scan rays are sampled by the server and only compact results are sent to the client. Entity detections can trigger a rate-limited, distance-based presence cue. The original campaign and most environmental horror systems are still being ported; this build is not yet feature-complete with the original JAR.

## Server and client workload

The client sends a small scan request while **R** is held. The server validates scanner hand, enabled state, and battery, casts the rays, and returns grid coordinates, quantized distances and hit offsets, return type, and short labels. The client draws the HUD and a rate-limited set of 3D point particles; a resource pack cannot move rendering to the server.

## Builds

Run `gradle --no-daemon clean build devkitJar`. This also builds the separate server-only core JAR. `runClient` uses the regular build source set, so it tests production gating rather than the devkit artifact.
